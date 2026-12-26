package com.example.totembot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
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

    enum State { IDLE, RECORDING, PLAYING }

    // ile tickow czekac po zakonczeniu trasy, zanim ruszy od nowa (20 tickow = 1 s)
    static final int PAUSE_BETWEEN_LOOPS = 20 * 5;

    private final List<Frame> recording = new ArrayList<>();
    private State state = State.IDLE;
    private int playIndex = 0;
    private int pauseLeft = 0;

    private KeyBinding recordKey;
    private KeyBinding playKey;

    @Override
    public void onInitializeClient() {
        recordKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.totembot.record", GLFW.GLFW_KEY_J, "category.totembot"));
        playKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.totembot.play", GLFW.GLFW_KEY_K, "category.totembot"));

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

        // zabezpieczenie: otwarty ekran (czat, GUI) zatrzymuje odtwarzanie
        if (state == State.PLAYING && mc.currentScreen != null) {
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
            if (state == State.PLAYING) stopPlaying(mc);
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
        if (state == State.PLAYING) {
            stopPlaying(mc);
            msg(mc, "Odtwarzanie wylaczone");
        } else {
            if (recording.isEmpty()) {
                msg(mc, "Najpierw nagraj trase (J)");
                return;
            }
            state = State.PLAYING;
            playIndex = 0;
            pauseLeft = 0;
            msg(mc, "Odtwarzanie w petli (K aby zatrzymac)");
        }
    }

    private void playFrame(MinecraftClient mc, ClientPlayerEntity p) {
        // przerwa miedzy kolejnymi przebiegami
        if (pauseLeft > 0) {
            releaseAll(mc);
            pauseLeft--;
            return;
        }

        if (playIndex >= recording.size()) {
            releaseAll(mc);
            playIndex = 0;
            pauseLeft = PAUSE_BETWEEN_LOOPS;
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
