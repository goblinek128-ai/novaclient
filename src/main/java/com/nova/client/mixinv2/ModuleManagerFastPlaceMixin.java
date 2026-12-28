package com.nova.client.mixinv2;

import com.nova.client.module.Module;
import com.nova.client.module.ModuleManager;
import com.nova.client.module.impl.FastPlace;
import java.util.List;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModuleManager.class)
public abstract class ModuleManagerFastPlaceMixin {
    @Shadow @Final public static List<Module> MODULES;

    @Inject(method = "init", at = @At("TAIL"))
    private static void novaclient$registerFastPlace(CallbackInfo ci) {
        if (ModuleManager.get(FastPlace.class) == null) {
            MODULES.add(new FastPlace());
        }
    }
}
