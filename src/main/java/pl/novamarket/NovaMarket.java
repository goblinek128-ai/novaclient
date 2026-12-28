package pl.novamarket;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class NovaMarket implements ClientModInitializer {
    public static final MarketConfig CONFIG = new MarketConfig();
    private static KeyBinding openKey;
    @Override public void onInitializeClient() {
        CONFIG.load();
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.novamarket.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.novamarket"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.wasPressed()) client.setScreen(new NovaMarketScreen());
            MarketEngine.tick(client);
        });
    }
}
