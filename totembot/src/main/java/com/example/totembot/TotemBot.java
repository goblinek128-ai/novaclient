package com.example.totembot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.effect.StatusEffects;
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

        // wykrycie wygranego raidu: gracz dostaje efekt Hero of the Village
        boolean hasHero = player.hasStatusEffect(StatusEffects.HERO_OF_THE_VILLAGE);
        boolean raidWon = hasHero && !hadHero;
        hadHero = hasHero;

        if (state == State.WAITING && raidWon) {
            state = State.PLAYING;
            playIndex = 0;
            msg(mc, "Raid wygrany - ruszam trase");
        }

        // zabezpieczenie: otwarty ekran (czat, GUI) zatrzymuje odtwarzanie
        if ((state == State.PLAYING || state == State.WAITING) && mc.currentScreen != null) {
            stopPlaying(mc);
            msg(mc, "Odtwarzanie zatrzymane (otwarty ekran)");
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
            msg(mc, "Nagrano " + recording.size() + " tickow (" + recording.size() / 20 + " s)");
        } else {
            if (state == State.PLAYING || state == State.WAITING) stopPlaying(mc);
            recording.clear();
            state = State.RECORDING;
            msg(mc, "Nagrywanie... (J aby zakonczyc)");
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

    // ---------- odtwarzanie ----------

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
            msg(mc, "Czekam na wygrany raid... (K aby wylaczyc, L = ruszaj teraz)");
        }
    }

    // reczne odpalenie trasy (np. na pierwszy raz, zeby wypic pierwsza butelke)
    private void runNow(MinecraftClient mc) {
        if (recording.isEmpty() || state == State.RECORDING) return;
        state = State.PLAYING;
        playIndex = 0;
        msg(mc, "Ruszam trase (reczny start)");
    }

    private void playFrame(MinecraftClient mc, ClientPlayerEntity p) {
        // koniec trasy: puszczamy klawisze i wracamy do czekania na kolejny raid
        if (playIndex >= recording.size()) {
            releaseAll(mc);
            playIndex = 0;
            state = State.WAITING;
            hadHero = p.hasStatusEffect(StatusEffects.HERO_OF_THE_VILLAGE);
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
        p.getInventory().selectedSlot = f.slot;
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

    private void msg(MinecraftClient mc, String s) {
        mc.player.sendMessage(Text.literal("[TotemBot] " + s), true);
    }
}
