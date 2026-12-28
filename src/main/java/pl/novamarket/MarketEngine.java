package pl.novamarket;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Item;
import net.minecraft.screen.slot.Slot;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Scans an open market container and optionally selects matching offers. */
public final class MarketEngine {
    private static long lastScan;
    private static long lastPurchase;
    private static int lastSyncId = -1;
    private static boolean purchasePending;
    private MarketEngine() {}

    public static void tick(MinecraftClient client) {
        MarketConfig cfg = NovaMarket.CONFIG;
        if (!cfg.enabled || !(client.currentScreen instanceof HandledScreen<?> screen) || client.player == null || client.interactionManager == null) {
            purchasePending = false; lastSyncId = -1; return;
        }
        long now = System.currentTimeMillis();
        if (now - lastScan < Math.max(25, cfg.scanDelayMs)) return;
        lastScan = now;
        int sync = screen.getScreenHandler().syncId;
        if (sync != lastSyncId) { lastSyncId = sync; purchasePending = false; }
        for (Slot slot : screen.getScreenHandler().slots) {
            if (!slot.hasStack()) continue;
            ItemStack stack = slot.getStack();
            for (MarketConfig.Rule rule : cfg.rules) {
                if (!rule.enabled || rule.itemName == null || rule.itemName.isBlank()) continue;
                String name = stack.getName().getString().toLowerCase(Locale.ROOT);
                if (!name.contains(rule.itemName.toLowerCase(Locale.ROOT))) continue;
                double price = readPrice(stack, cfg.lorePricePattern);
                if (price < 0 || price > rule.maxPrice) continue;
                if (cfg.autoBuy && !purchasePending && now - lastPurchase >= cfg.confirmDelayMs) {
                    purchasePending = true; lastPurchase = now;
                    int slotId = slot.id;
                    client.execute(() -> {
                        if (client.currentScreen instanceof HandledScreen<?> current && current.getScreenHandler().syncId == sync)
                            client.interactionManager.clickSlot(sync, slotId, 0, net.minecraft.screen.slot.SlotActionType.PICKUP, client.player);
                        purchasePending = false;
                    });
                }
                return;
            }
        }
    }
    private static double readPrice(ItemStack stack, String regex) {
        String lore = stack.getTooltip(Item.TooltipContext.DEFAULT, null, net.minecraft.item.tooltip.TooltipType.BASIC).stream().map(t -> t.getString()).reduce("", (a,b) -> a + " " + b);
        try { Matcher m = Pattern.compile(regex).matcher(lore); if (!m.matches() || m.groupCount() < 1) return -1; String raw=m.group(1).replace(" ", "").replace(",", ".").toLowerCase(Locale.ROOT); double mult=1; if(raw.endsWith("k")){mult=1_000;raw=raw.substring(0,raw.length()-1);} else if(raw.endsWith("m")){mult=1_000_000;raw=raw.substring(0,raw.length()-1);} else if(raw.endsWith("b")){mult=1_000_000_000;raw=raw.substring(0,raw.length()-1);} else if(raw.endsWith("t")){mult=1_000_000_000_000d;raw=raw.substring(0,raw.length()-1);} return Double.parseDouble(raw)*mult; } catch(Exception e) { return -1; }
    }
}
