package pl.novamarket;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Standalone NovaMarket screen. Layout follows the original AutoMarket's two-panel structure. */
public final class NovaMarketScreen extends Screen {
    private static final int PANEL = 0xF012141B;
    private static final int PANEL_INNER = 0xFF191D27;
    private static final int LINE = 0xFF292F3D;
    private static final int MUTED = 0xFF858D9D;
    private static final int ACCENT = 0xFF9B7BFF;
    private static final int GREEN = 0xFF56D68B;

    private TextFieldWidget itemName;
    private TextFieldWidget maxPrice;
    private TextFieldWidget search;
    private ButtonWidget enabledButton;
    private ButtonWidget buyButton;
    private int panelX, panelY;
    private final java.util.List<Integer> visibleRuleIndices = new java.util.ArrayList<>();

    public NovaMarketScreen() { super(Text.literal("NovaMarket")); }

    @Override protected void init() {
        clearChildren();
        int totalW = 620, totalH = 350;
        panelX = (width - totalW) / 2;
        panelY = (height - totalH) / 2;
        int left = panelX + 12;
        int right = panelX + 448;
        int top = panelY;

        search = new TextFieldWidget(textRenderer, left + 10, top + 55, 190, 19, Text.literal("Search items"));
        search.setPlaceholder(Text.literal("Search configured items..."));
        addDrawableChild(search);

        itemName = new TextFieldWidget(textRenderer, right + 12, top + 105, 160, 20, Text.literal("Item name"));
        itemName.setPlaceholder(Text.literal("Item name / substring"));
        addDrawableChild(itemName);
        maxPrice = new TextFieldWidget(textRenderer, right + 12, top + 151, 160, 20, Text.literal("Maximum price"));
        maxPrice.setPlaceholder(Text.literal("Maximum price"));
        addDrawableChild(maxPrice);

        addDrawableChild(ButtonWidget.builder(Text.literal("+ Add item"), b -> addRule())
                .dimensions(right + 12, top + 184, 160, 21).build());
        enabledButton = ButtonWidget.builder(enabledLabel(), b -> {
            NovaMarket.CONFIG.enabled = !NovaMarket.CONFIG.enabled;
            NovaMarket.CONFIG.save(); b.setMessage(enabledLabel());
        }).dimensions(right + 12, top + 232, 160, 21).build();
        addDrawableChild(enabledButton);
        buyButton = ButtonWidget.builder(buyLabel(), b -> {
            NovaMarket.CONFIG.autoBuy = !NovaMarket.CONFIG.autoBuy;
            NovaMarket.CONFIG.save(); b.setMessage(buyLabel());
        }).dimensions(right + 12, top + 260, 160, 21).build();
        addDrawableChild(buyButton);
        addDrawableChild(ButtonWidget.builder(Text.literal("Save & close"), b -> { NovaMarket.CONFIG.save(); close(); })
                .dimensions(right + 12, top + 315, 160, 21).build());
    }

    private Text enabledLabel() { return Text.literal("AutoMarket  •  " + (NovaMarket.CONFIG.enabled ? "ON" : "OFF")); }
    private Text buyLabel() { return Text.literal("AutoBuy  •  " + (NovaMarket.CONFIG.autoBuy ? "ON" : "OFF")); }

    private void addRule() {
        String name = itemName.getText().trim();
        try {
            double price = Double.parseDouble(maxPrice.getText().trim().replace(',', '.'));
            if (!name.isEmpty() && price >= 0) {
                NovaMarket.CONFIG.rules.add(new MarketConfig.Rule(name, price));
                NovaMarket.CONFIG.save(); itemName.setText(""); maxPrice.setText("");
            }
        } catch (NumberFormatException ignored) { }
    }

    @Override public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        renderBackground(c, mouseX, mouseY, delta);
        int x = panelX, y = panelY;
        // Main market list panel and settings sidebar.
        rounded(c, x, y, 426, 350, PANEL);
        rounded(c, x + 436, y, 184, 350, PANEL);
        rounded(c, x + 1, y + 1, 424, 38, PANEL_INNER);
        rounded(c, x + 437, y + 1, 182, 38, PANEL_INNER);
        c.drawText(textRenderer, "✦", x + 13, y + 13, ACCENT, false);
        c.drawText(textRenderer, "NovaMarket", x + 31, y + 12, 0xFFF3F1FA, false);
        c.drawText(textRenderer, "AUTOMARKET", x + 13, y + 44, MUTED, false);
        c.drawText(textRenderer, "ITEM RULES", x + 13, y + 81, MUTED, false);
        c.drawText(textRenderer, "SETTINGS", x + 448, y + 13, 0xFFF3F1FA, false);
        c.drawText(textRenderer, "Configure your market", x + 448, y + 27, MUTED, false);
        c.fill(x + 12, y + 77, x + 414, y + 78, LINE);
        c.fill(x + 436, y + 43, x + 620, y + 44, LINE);
        c.drawText(textRenderer, "Configured items", x + 24, y + 87, 0xFFE7E8EF, false);
        c.drawText(textRenderer, NovaMarket.CONFIG.rules.size() + " rules", x + 370, y + 87, MUTED, false);

        int rowY = y + 111;
        visibleRuleIndices.clear();
        String filter = search == null ? "" : search.getText().toLowerCase();
        int shown = 0;
        for (int i = 0; i < NovaMarket.CONFIG.rules.size(); i++) {
            MarketConfig.Rule rule = NovaMarket.CONFIG.rules.get(i);
            if (!rule.itemName.toLowerCase().contains(filter)) continue;
            if (shown >= 10) break;
            visibleRuleIndices.add(i);
            rounded(c, x + 12, rowY, 402, 25, PANEL_INNER);
            c.fill(x + 20, rowY + 8, x + 23, rowY + 17, rule.enabled ? GREEN : MUTED);
            c.drawText(textRenderer, rule.itemName, x + 31, rowY + 8, 0xFFE8EAF1, false);
            c.drawText(textRenderer, "≤ " + String.format(java.util.Locale.US, "%.0f", rule.maxPrice), x + 290, rowY + 8, GREEN, false);
            c.drawText(textRenderer, "×", x + 394, rowY + 7, 0xFFCF8290, false);
            rowY += 29; shown++;
        }
        if (shown == 0) c.drawText(textRenderer, filter.isEmpty() ? "No item rules yet. Add one in the panel." : "No matching items.", x + 24, y + 126, MUTED, false);

        c.drawText(textRenderer, "NEW ITEM RULE", x + 448, y + 76, MUTED, false);
        c.drawText(textRenderer, "Item name", x + 448, y + 92, 0xFFE5E6ED, false);
        c.drawText(textRenderer, "Maximum price", x + 448, y + 138, 0xFFE5E6ED, false);
        c.drawText(textRenderer, "MODULE", x + 448, y + 215, MUTED, false);
        c.drawText(textRenderer, "AutoBuy is optional", x + 448, y + 291, MUTED, false);
        c.fill(x + 448, y + 304, x + 608, y + 305, LINE);
        c.drawText(textRenderer, "Right Shift  ·  NovaMarket", x + 13, y + 333, MUTED, false);
        super.render(c, mouseX, mouseY, delta);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= panelX + 392 && mouseX <= panelX + 416
                && mouseY >= panelY + 111 && mouseY < panelY + 111 + visibleRuleIndices.size() * 29) {
            int row = (int) ((mouseY - (panelY + 111)) / 29);
            if (row >= 0 && row < visibleRuleIndices.size()) {
                NovaMarket.CONFIG.rules.remove((int) visibleRuleIndices.get(row));
                NovaMarket.CONFIG.save();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static void rounded(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 3, y, x + w - 3, y + h, color);
        c.fill(x, y + 3, x + w, y + h - 3, color);
        c.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
    }

    @Override public boolean shouldPause() { return false; }
}
