package com.example.totembot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import com.example.totembot.mixin.BossBarHudAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.ClientBossBar;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.effect.StatusEffectInstance;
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
    // sygnaly wygranego raidu (patrz detectRaidWin)
    private int lastHeroDur = -1;
    private boolean hadVictoryBar = false;

    // --- znacznik "tu pij Bad Omen" (klawisz L podczas nagrywania) ---
    private boolean pendingMark = false;
    private int drinkIndex = -1;      // indeks klatki, w ktorej bot ma pic (-1 = brak znacznika)
    private boolean drinking = false; // bot wlasnie pije
    private boolean drinkDone = false;
    private int drinkTicks = 0;

    // slot hotbaru, w ktorym byla butelka podczas nagrywania (-1 = brak)
    private int bottleSlot = -1;
    // slot, z ktorego bot faktycznie pije w tym przebiegu
    private int actualSlot = -1;
    // ticki czekania po przeniesieniu butelki do hotbaru
    private int prepTicks = 0;

    // ustawiane z watku czatu gdy przyjdzie wiadomosc o osiagnieciu
    private volatile boolean advancementSeen = false;

    private KeyBinding recordKey;
    private KeyBinding playKey;
    private KeyBinding markKey;
    private KeyBinding runNowKey;

    @Override
    public void onInitializeClient() {
        recordKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("TotemBot: nagrywaj trase (start/stop)", GLFW.GLFW_KEY_J, "TotemBot"));
        playKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("TotemBot: wlacz/wylacz bota", GLFW.GLFW_KEY_K, "TotemBot"));
        markKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("TotemBot: tu pij Bad Omen (przy nagrywaniu)", GLFW.GLFW_KEY_G, "TotemBot"));
        runNowKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("TotemBot: ruszaj trase teraz", GLFW.GLFW_KEY_L, "TotemBot"));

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
        while (markKey.wasPressed()) markDrink(mc);
        while (runNowKey.wasPressed()) runNow(mc);

        // wygrany raid = pasek raidu "Victory" LUB (od)nowiony efekt Hero of the Village
        // LUB komunikat o osiagnieciu (osiagniecie wpada tylko raz na swiat)
        boolean raidWon = detectRaidWin(mc, player);

        if (state == State.WAITING && raidWon) {
            msg(mc, "Raid wygrany - ruszam trase");
            startRun(mc, player);
        }

        // otwarty ekran (ekwipunek, czat itd.) NIE zatrzymuje bota.
        // Jedyne zabezpieczenie: smierc gracza.
        if ((state == State.PLAYING || state == State.WAITING) && !player.isAlive()) {
            stopPlaying(mc);
            msg(mc, "Bot zatrzymany (nie zyjesz)");
            return;
        }

        if (state == State.RECORDING) {
            recordFrame(mc, player);
        } else if (state == State.PLAYING) {
            playFrame(mc, player);
        }
    }

    // ---------- wykrywanie wygranego raidu ----------

    // czy na ekranie jest pasek raidu z napisem "Victory" (dziala w kazdym jezyku)
    private boolean victoryBarVisible(MinecraftClient mc) {
        String victory = Text.translatable("event.minecraft.raid.victory").getString();
        var bars = ((BossBarHudAccessor) mc.inGameHud.getBossBarHud()).totembot$getBossBars();
        for (ClientBossBar bar : bars.values()) {
            if (bar.getName().getString().contains(victory)) return true;
        }
        return false;
    }

    private int heroDuration(ClientPlayerEntity p) {
        StatusEffectInstance e = p.getStatusEffect(StatusEffects.HERO_OF_THE_VILLAGE);
        return e == null ? -1 : e.getDuration();
    }

    // zapamietaj aktualny stan sygnalow, zeby stare wartosci nie odpalily bota
    private void syncRaidSignals(MinecraftClient mc, ClientPlayerEntity p) {
        lastHeroDur = heroDuration(p);
        hadVictoryBar = victoryBarVisible(mc);
        advancementSeen = false;
    }

    // true w ticku, w ktorym pojawil sie NOWY sygnal wygranego raidu
    private boolean detectRaidWin(MinecraftClient mc, ClientPlayerEntity p) {
        // efekt Hero trwa 40 min, wiec przy kolejnym raidzie jest juz aktywny -
        // wygrana to moment, w ktorym jego czas skoczyl w gore (efekt odnowiony)
        int dur = heroDuration(p);
        boolean heroRenewed = dur >= 0 && dur > lastHeroDur;
        lastHeroDur = dur;

        boolean bar = victoryBarVisible(mc);
        boolean barEdge = bar && !hadVictoryBar;
        hadVictoryBar = bar;

        boolean adv = advancementSeen;
        advancementSeen = false;

        return heroRenewed || barEdge || adv;
    }

    // ---------- nagrywanie ----------

    private void toggleRecord(MinecraftClient mc) {
        if (state == State.RECORDING) {
            state = State.IDLE;
            if (drinkIndex >= 0) {
                // slot, w ktorym trzymasz butelke w momencie znacznika
                bottleSlot = recording.get(drinkIndex).slot;
                msg(mc, "Nagrano " + recording.size() + " tickow, picie w ticku " + drinkIndex);
            } else {
                // brak znacznika L: tryb awaryjny - slot z pierwszej klatki z PPM
                bottleSlot = -1;
                for (Frame f : recording) {
                    if (f.use) { bottleSlot = f.slot; break; }
                }
                msg(mc, "Nagrano " + recording.size() + " tickow (bez znacznika G - pije tak jak nagrano)");
            }
        } else {
            if (state == State.PLAYING || state == State.WAITING) stopPlaying(mc);
            recording.clear();
            drinkIndex = -1;
            pendingMark = false;
            state = State.RECORDING;
            msg(mc, "Nagrywanie... G = tu pij Bad Omen, J = koniec");
        }
    }

    // klawisz G: zaznacza moment picia (tylko podczas nagrywania)
    private void markDrink(MinecraftClient mc) {
        if (state != State.RECORDING) {
            info(mc, "G dziala podczas nagrywania: wcisnij w momencie, w ktorym bot ma pic Bad Omen");
            return;
        }
        if (drinkIndex >= 0) {
            info(mc, "Moment picia jest juz zaznaczony (nagraj od nowa, zeby zmienic)");
            return;
        }
        pendingMark = true;
        info(mc, "Zaznaczono moment picia Bad Omen");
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
        if (pendingMark) {
            drinkIndex = recording.size();
            pendingMark = false;
        }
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
            syncRaidSignals(mc, mc.player);
            msg(mc, "Czekam na wygrany raid... (K = wylacz, L = ruszaj teraz)");
        }
    }

    // reczne odpalenie trasy (np. na pierwszy raz, zeby wypic pierwsza butelke)
    private void runNow(MinecraftClient mc) {
        // w vanilli L otwiera okno osiagniec - zamykamy je, zeby nie zatrzymalo bota
        if (mc.currentScreen instanceof net.minecraft.client.gui.screen.advancement.AdvancementsScreen) {
            mc.setScreen(null);
        }
        if (recording.isEmpty() || state == State.RECORDING) return;
        msg(mc, "Ruszam trase (reczny start)");
        startRun(mc, mc.player);
    }

    private void startRun(MinecraftClient mc, ClientPlayerEntity p) {
        playIndex = 0;
        prepTicks = 0;
        drinking = false;
        drinkDone = false;
        drinkTicks = 0;
        actualSlot = bottleSlot;

        // tryb awaryjny (bez znacznika): butelke szukamy od razu na starcie
        if (drinkIndex < 0 && bottleSlot >= 0) {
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
        int target = bottleSlot >= 0 ? bottleSlot : 0;

        // 1) butelka juz jest w slocie z nagrania
        if (isBottle(inv.getStack(target))) {
            actualSlot = target;
            return true;
        }
        // 2) butelka jest w innym slocie hotbaru
        for (int h = 0; h < 9; h++) {
            if (isBottle(inv.getStack(h))) {
                actualSlot = h;
                info(mc, "Butelka w hotbarze, slot " + (h + 1));
                return true;
            }
        }
        // 3) butelka jest w glownym ekwipunku -> zamien ja do slotu z nagrania
        for (int i = 9; i < 36; i++) {
            if (isBottle(inv.getStack(i))) {
                mc.interactionManager.clickSlot(
                        p.playerScreenHandler.syncId, i, target, SlotActionType.SWAP, p);
                actualSlot = target;
                prepTicks = 10; // chwila na synchronizacje z serwerem
                info(mc, "Butelka z ekwipunku (slot " + i + ") przeniesiona do hotbaru, slot " + (target + 1));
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
        GameOptions o = mc.options;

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
            syncRaidSignals(mc, p);
            msg(mc, "Trasa skonczona - czekam na wygrany raid");
            return;
        }

        // ---- miejsce zaznaczone klawiszem L: pij Bad Omen ----
        if (drinkIndex >= 0 && playIndex == drinkIndex && !drinkDone) {
            Frame mk = recording.get(drinkIndex);

            if (!drinking) {
                releaseAll(mc);
                if (!prepareBottle(mc, p)) {
                    stopPlaying(mc);
                    msg(mc, "Brak Ominous Bottle - bot wylaczony");
                    return;
                }
                drinking = true;
                drinkTicks = 0;
                if (prepTicks > 0) return; // poczekaj na przeniesienie butelki
            }

            // przy otwartym ekranie gra nie obsluguje PPM - czekamy az go zamkniesz
            if (mc.currentScreen != null) {
                releaseAll(mc);
                return;
            }

            // stoimy w miejscu, trzymamy butelke i PPM
            releaseAll(mc);
            p.setYaw(mk.yaw);
            p.setPitch(mk.pitch);
            p.getInventory().selectedSlot = actualSlot;
            o.useKey.setPressed(true);
            drinkTicks++;

            // koniec picia: skonczylo sie uzywanie przedmiotu (albo timeout)
            if ((drinkTicks > 5 && !p.isUsingItem()) || drinkTicks > 80) {
                o.useKey.setPressed(false);
                drinking = false;
                drinkDone = true;
                if (!p.hasStatusEffect(StatusEffects.BAD_OMEN)) {
                    info(mc, "Uwaga: po piciu nie widze efektu Bad Omen");
                }
            }
            return;
        }

        Frame f = recording.get(playIndex++);
        o.forwardKey.setPressed(f.fwd);
        o.backKey.setPressed(f.back);
        o.leftKey.setPressed(f.left);
        o.rightKey.setPressed(f.right);
        o.jumpKey.setPressed(f.jump);
        o.sneakKey.setPressed(f.sneak);
        o.sprintKey.setPressed(f.sprint);
        // ze znacznikiem L: picie robi tylko bot w znaczonym miejscu, nagranego PPM nie odtwarzamy
        o.useKey.setPressed(drinkIndex >= 0 ? false : f.use);
        p.setYaw(f.yaw);
        p.setPitch(f.pitch);

        int slot = (bottleSlot >= 0 && (f.use || f.slot == bottleSlot)) ? actualSlot : f.slot;
        p.getInventory().selectedSlot = slot;
    }

    private void stopPlaying(MinecraftClient mc) {
        state = State.IDLE;
        drinking = false;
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
