package com.nova.client.mixinv2;

import com.nova.client.module.ModuleManager;
import com.nova.client.module.impl.FastPlace;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class FastPlaceMixin {
    @Shadow private int itemUseCooldown;

    @Inject(method = "tick", at = @At("HEAD"))
    private void novaclient$fastPlaceCooldown(CallbackInfo ci) {
        FastPlace fastPlace = ModuleManager.get(FastPlace.class);
        MinecraftClient client = (MinecraftClient) (Object) this;

        if (fastPlace == null || !fastPlace.isEnabled()
                || client.player == null || client.world == null
                || client.currentScreen != null
                || !client.options.useKey.isPressed()) {
            return;
        }

        // Minecraft runs client ticks at roughly 20 TPS, so tick-based placement
        // cannot guarantee 30 real placements per second.
        int intervalTicks = Math.max(0, 20 / fastPlace.getCps());
        if (itemUseCooldown > intervalTicks) {
            itemUseCooldown = intervalTicks;
        }
    }
}
