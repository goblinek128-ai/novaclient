package pl.blazej.xray;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexRendering;
import org.lwjgl.glfw.GLFW;
import java.util.Set;

public class XrayClient implements ClientModInitializer {
    private static boolean enabled = false;
    private static KeyBinding toggle;
    private static final Set<Block> ORES = Set.of(Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE,
        Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE,
        Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE,
        Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE,
        Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE, Blocks.ANCIENT_DEBRIS);

    @Override public void onInitializeClient() {
        toggle = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.xray.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, "category.xray"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> { while (toggle.wasPressed()) enabled = !enabled; });
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (!enabled || context.world() == null || context.camera() == null) return;
            var player = net.minecraft.client.MinecraftClient.getInstance().player;
            if (player == null) return;
            BlockPos center = player.getBlockPos();
            int radius = 24;
            Vec3d cam = context.camera().getPos();
            var matrices = context.matrixStack();
            if (matrices == null || context.consumers() == null) return;
            VertexConsumer lines = context.consumers().getBuffer(RenderLayer.getLines());
            BlockPos.Mutable pos = new BlockPos.Mutable();
            for (int x = -radius; x <= radius; x++) for (int y = -radius; y <= radius; y++) for (int z = -radius; z <= radius; z++) {
                pos.set(center.getX()+x, center.getY()+y, center.getZ()+z);
                Block block = context.world().getBlockState(pos).getBlock();
                if (!ORES.contains(block)) continue;
                Box box = new Box(pos.getX(),pos.getY(),pos.getZ(),pos.getX()+1,pos.getY()+1,pos.getZ()+1).offset(-cam.x,-cam.y,-cam.z);
                float red = block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE ? 0.1f : 1f;
                float green = block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE ? 1f : 0.65f;
                float blue = block == Blocks.LAPIS_ORE || block == Blocks.DEEPSLATE_LAPIS_ORE ? 1f : 0.1f;
                VertexRendering.drawBox(matrices, lines, box, red, green, blue, 1.0f);
            }
        });
    }
}
