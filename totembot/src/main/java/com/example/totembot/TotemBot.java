package com.example.totembot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class TotemBot implements ClientModInitializer {

    // jedna klatka = stan wszystkich inputow w jednym ticku
    static class Frame {
        boolean fwd, back, left, right, jump, sneak, sprint, use;
        float yaw, pitch;
        int slot;
    }

    enum State { IDLE, RECORDING, WAITING, PLAYING }

    private final List<Frame> recording = new ArrayList<>();
    private State state = State.IDLE;
    private int playIndex = 0;
    private boolean hadHero = false;

    // slot hotbaru, w ktorym byla butelka podczas nagrywania (-1 = brak picia w nagraniu)
    private int bottleSlot = -1;
    // slot, z ktorego bot faktycznie pije w tym przebiegu
    private int actualSlot = -1;
    // ticki czekania po przeniesieniu butelki do hotbaru
    private int prepTicks = 0;

    // ustawiane z watku czatu gdy przyjdzie wiadomosc o osiagnieciu
    private volatile boolean advancementSeen = false;

    private KeyBinding recordKey;
    private KeyBinding playKey;
    private KeyBinding runNowKey;

    @Override
    public void onInitializeClient() {
        recordKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.totembot.record", GLFW.GLFW_KEY_J, "category.totembot"));
        playKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.totembot.play", GLFW.GLFW_KEY_K, "category.totembot"));
        runNowKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.totembot.runnow", GLFW.GLFW_KEY_L, "category.totembot"));

        // wiadomosc "<gracz> has made the advancement [Hero of the Village]"
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;
            String t = message.getString();
            boolean isHero = t.contains("Hero of the Village") || t.contains("Bohater wioski");
            if (isHero && t.contains(mc.player.getName().getString())) {
                advancementSeen = true;
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null) {
            state = State.IDLE;
            return;
        }

        while (recordKey.wasPressed()) toggleRecord(mc);
        while (playKey.wasPressed()) togglePlay(mc);
        while (runNowKey.wasPressed()) runNow(mc);

        // wygrany raid = komunikat o osiagnieciu LUB nowy efekt Hero of the Village
        // (osiagniecie w grze wpada tylko raz na swiat, efekt wpada za kazdym razem)
        boolean hasHero = player.hasStatusEffect(StatusEffects.HERO_OF_THE_VILLAGE);
        boolean raidWon = (hasHero && !hadHero) || advancementSeen;
        hadHero = hasHero;
        advancementSeen = false;

        if (state == State.WAITING && raidWon) {
            msg(mc, "Raid wygrany - ruszam trase");
            startRun(mc, player);
        }

        // zabezpieczenie: otwarty ekran (czat, GUI) zatrzymuje bota
        if ((state == State.PLAYING || state == State.WAITING) && mc.currentScreen != null) {
            stopPlaying(mc);
            msg(mc, "Bot zatrzymany (otwarty ekran)");
            return;
        }

        if (state == State.RECORDING) {
            recordFrame(mc, player);
        } else if (state == State.PLAYING) {
            playFrame(mc, player);
        }
    }

    // ---------- nagrywanie ----------

    private void toggleRecord(MinecraftClient mc) {
        if (state == State.RECORDING) {
            state = State.IDLE;
            // slot z butelka = slot z pierwszej klatki, w ktorej trzymasz PPM
            bottleSlot = -1;
            for (Frame f : recording) {
                if (f.use) { bottleSlot = f.slot; break; }
            }
            msg(mc, "Nagrano " + recording.size() + " tickow (" + recording.size() / 20 + " s)");
        } else {
            if (state == State.PLAYING || state == State.WAITING) stopPlaying(mc);
            recording.clear();
            state = State.RECORDING;
            msg(mc, "Nagrywanie... (J aby zakonczyc). Trzymaj butelke w rece przy piciu.");
        }
    }

    private void recordFrame(MinecraftClient mc, ClientPlayerEntity p) {
        GameOptions o = mc.options;
        Frame f = new Frame();
        f.fwd = o.forwardKey.isPressed();
        f.back = o.backKey.isPressed();
        f.left = o.leftKey.isPressed();
        f.right = o.rightKey.isPressed();
        f.jump = o.jumpKey.isPressed();
        f.sneak = o.sneakKey.isPressed();
        f.sprint = o.sprintKey.isPressed();
        f.use = o.useKey.isPressed();
        f.yaw = p.getYaw();
        f.pitch = p.getPitch();
        f.slot = p.getInventory().selectedSlot;
        recording.add(f);
    }

    // ---------- sterowanie botem ----------

    private void togglePlay(MinecraftClient mc) {
        if (state == State.PLAYING || state == State.WAITING) {
            stopPlaying(mc);
            msg(mc, "Bot wylaczony");
        } else {
            if (recording.isEmpty()) {
                msg(mc, "Najpierw nagraj trase (J)");
                return;
            }
            state = State.WAITING;
            hadHero = mc.player.hasStatusEffect(StatusEffects.HERO_OF_THE_VILLAGE);
            advancementSeen = false;
            msg(mc, "Czekam na wygrany raid... (K = wylacz, L = ruszaj teraz)");
        }
    }

    // reczne odpalenie trasy (np. na pierwszy raz, zeby wypic pierwsza butelke)
    private void runNow(MinecraftClient mc) {
        if (recording.isEmpty() || state == State.RECORDING) return;
        msg(mc, "Ruszam trase (reczny start)");
        startRun(mc, mc.player);
    }

    private void startRun(MinecraftClient mc, ClientPlayerEntity p) {
        playIndex = 0;
        prepTicks = 0;
        actualSlot = bottleSlot;

        if (bottleSlot >= 0) {
            if (!prepareBottle(mc, p)) {
                stopPlaying(mc);
                msg(mc, "Brak Ominous Bottle w ekwipunku - bot wylaczony");
                return;
            }
        }
        state = State.PLAYING;
    }

    // znajduje butelke w ekwipunku i w razie potrzeby przenosi ja do hotbaru
    private boolean prepareBottle(MinecraftClient mc, ClientPlayerEntity p) {
        var inv = p.getInventory();

        // 1) butelka juz jest w slocie z nagrania
        if (isBottle(inv.getStack(bottleSlot))) {
            actualSlot = bottleSlot;
            info(mc, "Butelka w hotbarze, slot " + (actualSlot + 1));
            return true;
        }
        // 2) butelka jest w innym slocie hotbaru
        for (int h = 0; h < 9; h++) {
            if (isBottle(inv.getStack(h))) {
                actualSlot = h;
                info(mc, "Butelka w hotbarze, slot " + (h + 1) + " (zamiast " + (bottleSlot + 1) + ")");
                return true;
            }
        }
        // 3) butelka jest w glownym ekwipunku -> zamien ja do slotu z nagrania
        for (int i = 9; i < 36; i++) {
            if (isBottle(inv.getStack(i))) {
                mc.interactionManager.clickSlot(
                        p.playerScreenHandler.syncId, i, bottleSlot, SlotActionType.SWAP, p);
                actualSlot = bottleSlot;
                prepTicks = 10; // chwila na synchronizacje z serwerem
                info(mc, "Butelka z ekwipunku (slot " + i + ") przeniesiona do hotbaru, slot " + (bottleSlot + 1));
                return true;
            }
        }
        info(mc, "Nie znalazlem Ominous Bottle ani w hotbarze, ani w ekwipunku");
        return false;
    }

    private boolean isBottle(ItemStack s) {
        return !s.isEmpty() && s.isOf(Items.OMINOUS_BOTTLE);
    }

    // ---------- odtwarzanie ----------

    private void playFrame(MinecraftClient mc, ClientPlayerEntity p) {
        // czekamy az butelka dojdzie do hotbaru
        if (prepTicks > 0) {
            releaseAll(mc);
            prepTicks--;
            return;
        }

        // koniec trasy: puszczamy klawisze i wracamy do czekania na kolejny raid
        if (playIndex >= recording.size()) {
            releaseAll(mc);
            playIndex = 0;
            state = State.WAITING;
            hadHero = p.hasStatusEffect(StatusEffects.HERO_OF_THE_VILLAGE);
            advancementSeen = false;
            msg(mc, "Trasa skonczona - czekam na wygrany raid");
            return;
        }

        Frame f = recording.get(playIndex++);
        GameOptions o = mc.options;
        o.forwardKey.setPressed(f.fwd);
        o.backKey.setPressed(f.back);
        o.leftKey.setPressed(f.left);
        o.rightKey.setPressed(f.right);
        o.jumpKey.setPressed(f.jump);
        o.sneakKey.setPressed(f.sneak);
        o.sprintKey.setPressed(f.sprint);
        o.useKey.setPressed(f.use);
        p.setYaw(f.yaw);
        p.setPitch(f.pitch);

        // gdy nagranie mialo w reku butelke, uzyj slotu, w ktorym ona teraz jest
        int slot = (bottleSlot >= 0 && (f.use || f.slot == bottleSlot)) ? actualSlot : f.slot;
        p.getInventory().selectedSlot = slot;
    }

    private void stopPlaying(MinecraftClient mc) {
        state = State.IDLE;
        releaseAll(mc);
    }

    private void releaseAll(MinecraftClient mc) {
        GameOptions o = mc.options;
        o.forwardKey.setPressed(false);
        o.backKey.setPressed(false);
        o.leftKey.setPressed(false);
        o.rightKey.setPressed(false);
        o.jumpKey.setPressed(false);
        o.sneakKey.setPressed(false);
        o.sprintKey.setPressed(false);
        o.useKey.setPressed(false);
    }

    private void info(MinecraftClient mc, String s) {
        if (mc.player != null) mc.player.sendMessage(Text.literal("[TotemBot] " + s), false);
    }

    private void msg(MinecraftClient mc, String s) {
        if (mc.player != null) mc.player.sendMessage(Text.literal("[TotemBot] " + s), true);
    }
}
