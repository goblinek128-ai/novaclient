package dev.bkclient.mixin.minecraft.network;

import dev.bkclient.systems.modules.modules.bkmods.automarket.AutoMarketController;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.InventoryS2CPacket;
import net.minecraft.network.packet.s2c.play.ScreenHandlerSlotUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public class AutoMarketPacketMixin {
   @Inject(method = "onScreenHandlerSlotUpdate", at = @At("TAIL"))
   private void bkclient$autoMarketSlot(ScreenHandlerSlotUpdateS2CPacket packet, CallbackInfo ci) {
      if (packet.getSyncId() > 0 && packet.getSlot() >= 0 && MinecraftClient.getInstance().isOnThread()) {
         AutoMarketController.onSlotPacket(packet.getSyncId(), packet.getSlot());
      }
   }

   @Inject(method = "onInventory", at = @At("TAIL"))
   private void bkclient$autoMarketInventory(InventoryS2CPacket packet, CallbackInfo ci) {
      if (packet.getSyncId() > 0 && MinecraftClient.getInstance().isOnThread()) {
         AutoMarketController.onSlotPacket(packet.getSyncId(), -1);
      }
   }
}
