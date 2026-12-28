package dev.bkclient.ui.hud.impl;

import dev.bkclient.BKClientInit;
import dev.bkclient.framework.base.UIContext;
import dev.bkclient.framework.msdf.Font;
import dev.bkclient.framework.msdf.Fonts;
import dev.bkclient.framework.objects.BorderRadius;
import dev.bkclient.systems.localization.Localizator;
import dev.bkclient.systems.modules.modules.bkmods.AutoMarket;
import dev.bkclient.systems.modules.modules.bkmods.AutoMarketHistoryManager;
import dev.bkclient.systems.setting.settings.BooleanSetting;
import dev.bkclient.systems.setting.settings.ButtonSetting;
import dev.bkclient.systems.setting.settings.ModeSetting;
import dev.bkclient.systems.setting.settings.SliderSetting;
import dev.bkclient.systems.setting.settings.ModeSetting.Value;
import dev.bkclient.ui.components.LucideIcons;
import dev.bkclient.ui.hud.HudList;
import dev.bkclient.ui.hud.HudTheme;
import dev.bkclient.ui.hud.impl.island.IslandContent;
import dev.bkclient.utility.colors.ColorRGBA;
import dev.bkclient.utility.colors.Colors;
import dev.bkclient.utility.gui.GuiUtility;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Formatting;
import net.minecraft.util.Util;

public class AutoMarketHud extends HudList implements IslandContent {
   private static final float WIDTH = 115.0F;
   private static final float HEADER_HEIGHT = 22.0F;
   private static final float ROW_HEIGHT = 18.0F;
   private static final float HISTORY_HEADER_HEIGHT = 15.0F;
   private static final float SIDE_PADDING = 7.0F;
   private static final ColorRGBA OLD_ROW_BACKGROUND = new ColorRGBA(21.0F, 21.0F, 21.0F, 128.0F);
   private final BooleanSetting alwaysDisplay = new BooleanSetting(this, "hud.always_display");
   private final ModeSetting style = new ModeSetting(this, "hud.market.style");
   private final Value styleDefault = new Value(this.style, "hud.market.style.default").select();
   private final Value styleCompact = new Value(this.style, "hud.market.style.compact");
   private static final float C_WIDTH = 142.0F;
   private static final float C_PAD = 7.0F;
   private static final float C_HEADER = 18.0F;
   private static final float C_WALLET = 24.0F;
   private static final float C_STATS = 22.0F;
   private static final float C_HIST_HEAD = 12.0F;
   private static final float C_ROW = 13.0F;
   private final BooleanSetting bought = new BooleanSetting(this, "hud.market.bought").enable();
   private final BooleanSetting sold = new BooleanSetting(this, "hud.market.sold").enable();
   private final BooleanSetting listed = new BooleanSetting(this, "hud.market.listed").enable();
   private final BooleanSetting profit = new BooleanSetting(this, "hud.market.profit").enable();
   private final BooleanSetting wallet = new BooleanSetting(this, "hud.market.wallet").enable();
   private final SliderSetting historyLimit = new SliderSetting(this, "hud.market.history_limit").min(0.0F).max(10.0F).step(1.0F).currentValue(3.0F);
   private final BooleanSetting status = new BooleanSetting(this, "Status").enable();
   private final ButtonSetting clearHistory = new ButtonSetting(this, "hud.market.clear_history").action(() -> {
      AutoMarketHistoryManager history = AutoMarketHistoryManager.getInstance();
      if (history != null) {
         history.resetStats();
         this.nextSnapshot = 0L;
         this.refreshSnapshot();
      }
   });
   private List<AutoMarketHud.Metric> liveMetrics = List.of(
      new AutoMarketHud.Metric("Bought", "0"),
      new AutoMarketHud.Metric("Sold", "0"),
      new AutoMarketHud.Metric("Listed", "0"),
      new AutoMarketHud.Metric("Profit", "$0"),
      new AutoMarketHud.Metric("Wallet", "---"),
      new AutoMarketHud.Metric("Status", "IDLE")
   );
   private List<AutoMarketHud.HistoryRow> liveHistory = List.of();
   private long nextSnapshot;
   private List<AutoMarketHud.Metric> metricsCache;
   private List<AutoMarketHud.Metric> metricsSource;
   private int metricsMask = -1;
   private List<AutoMarketHud.HistoryRow> historyCache;
   private List<AutoMarketHud.HistoryRow> historySource;
   private int historyCacheLimit = -1;
   private static List<AutoMarketHud.HistoryRow> sampleHistory;
   private static final ColorRGBA ISLAND_RUNNING = new ColorRGBA(74.0F, 222.0F, 128.0F);

   private AutoMarket market() {
      BKClientInit client = BKClientInit.getInstance();
      return client != null && client.getModuleManager() != null ? client.getModuleManager().getModule(AutoMarket.class) : null;
   }

   private void refreshSnapshot() {
      long now = Util.getMeasuringTimeMs();
      if (now >= this.nextSnapshot) {
         this.nextSnapshot = now + 250L;
         AutoMarketHistoryManager history = AutoMarketHistoryManager.getInstance();
         AutoMarket module = this.market();
         if (history != null) {
            double balance = mc.world == null ? -1.0 : history.getWalletBalance();
            double result = history.getTotalProfit();
            String state = module != null && module.isEnabled() ? Formatting.strip(module.getAutoMarketController().getCurrentStatus()) : "OFF";
            this.liveMetrics = List.of(
               new AutoMarketHud.Metric("Bought", Integer.toString(history.getBoughtCount())),
               new AutoMarketHud.Metric("Sold", Integer.toString(history.getSoldCount())),
               new AutoMarketHud.Metric("Listed", Integer.toString(history.getListedCount())),
               new AutoMarketHud.Metric("Profit", (result > 0.0 ? "+" : "") + money(result)),
               new AutoMarketHud.Metric("Wallet", balance < 0.0 ? "---" : money(balance)),
               new AutoMarketHud.Metric("Status", state)
            );
            this.liveHistory = history.getHistory()
               .stream()
               .map(entry -> new AutoMarketHud.HistoryRow(entry.stack(), entry.name(), entry.count(), money(entry.price())))
               .toList();
         }
      }
   }

   private static String money(double value) {
      return "$" + AutoMarketHistoryManager.formatPrice(value);
   }

   private List<AutoMarketHud.Metric> metrics() {
      BooleanSetting[] settings = new BooleanSetting[]{this.bought, this.sold, this.listed, this.profit, this.wallet, this.status};
      int mask = 0;

      for (int i = 0; i < settings.length; i++) {
         if (settings[i].isEnabled()) {
            mask |= 1 << i;
         }
      }

      if (this.metricsCache != null && this.metricsSource == this.liveMetrics && this.metricsMask == mask) {
         return this.metricsCache;
      } else {
         ArrayList<AutoMarketHud.Metric> result = new ArrayList<>();

         for (int ix = 0; ix < settings.length; ix++) {
            if ((mask & 1 << ix) != 0) {
               result.add(this.liveMetrics.get(ix));
            }
         }

         this.metricsSource = this.liveMetrics;
         this.metricsMask = mask;
         return this.metricsCache = result;
      }
   }

   private List<AutoMarketHud.HistoryRow> history() {
      int limit = (int)this.historyLimit.getCurrentValue();
      List<AutoMarketHud.HistoryRow> source = this.liveHistory.isEmpty() && mc.currentScreen instanceof ChatScreen ? sampleHistory() : this.liveHistory;
      if (this.historyCache != null && this.historySource == source && this.historyCacheLimit == limit) {
         return this.historyCache;
      } else {
         this.historySource = source;
         this.historyCacheLimit = limit;
         return this.historyCache = source.stream().limit(limit).toList();
      }
   }

   private static List<AutoMarketHud.HistoryRow> sampleHistory() {
      if (sampleHistory == null) {
         sampleHistory = List.of(
            new AutoMarketHud.HistoryRow(new ItemStack(Items.field_8477, 64), "Diament", 64, "12 800$"),
            new AutoMarketHud.HistoryRow(new ItemStack(Items.field_8288), "Totem nieśmiertelności", 1, "4 500$"),
            new AutoMarketHud.HistoryRow(new ItemStack(Items.field_8367, 8), "Zaklęte złote jabłko", 8, "9 600$")
         );
      }

      return sampleHistory;
   }

   public AutoMarketHud() {
      super("hud.automarket", "icons/hud/buy.png");
   }

   @Override
   public void update(UIContext context) {
      this.refreshSnapshot();
      if (!this.styleCompact.isSelected()) {
         this.width = 115.0F;
         this.height = this.listTop(22.0F)
            + this.metrics().size() * this.listStride(18.0F)
            + (this.history().isEmpty() ? 2.0F : 15.0F + this.history().size() * this.listStride(18.0F));
         super.update(context);
      } else {
         this.width = 142.0F;
         this.height = 18.0F
            + (!this.wallet.isEnabled() && !this.profit.isEnabled() ? 0.0F : 24.0F)
            + (!this.bought.isEnabled() && !this.sold.isEnabled() && !this.listed.isEnabled() ? 0.0F : 22.0F)
            + (this.history().isEmpty() ? 4.0F : 12.0F + this.history().size() * 13.0F + 4.0F);
         super.update(context);
      }
   }

   @Override
   protected void renderContent(UIContext context) {
      if (this.styleCompact.isSelected()) {
         this.renderCompact(context);
      } else {
         super.renderContent(context);
         float y = this.y + this.listTop(22.0F);

         for (AutoMarketHud.Metric metric : this.metrics()) {
            this.renderMetricRow(context, metric, y);
            y += this.listStride(18.0F);
         }

         if (!this.history().isEmpty()) {
            this.renderHistoryHeader(context, y);
            y += 15.0F;

            for (AutoMarketHud.HistoryRow row : this.history()) {
               this.renderHistoryRow(context, row, y);
               y += this.listStride(18.0F);
            }
         }
      }
   }

   private void renderCompact(UIContext context) {
      HudTheme.drawPanel(context, this.x, this.y, this.width, this.height, this.animation.getValue(), this.dragAnim.getValue(), 8.0F, false);
      ColorRGBA text = HudTheme.strongTextColor();
      ColorRGBA muted = HudTheme.textColor().withAlpha(140.0F);
      ColorRGBA accent = Colors.getAccent();
      float left = this.x + 7.0F;
      float right = this.x + this.width - 7.0F;
      float y = this.y;
      Font title = Fonts.SEMIBOLD.getFont(7.0F);
      context.drawTexture(BKClientInit.id(this.icon), left, y + 5.0F + 1.0F, 8.0F, 8.0F, accent);
      context.drawText(title, Localizator.translate(this.name), left + 11.0F, y + GuiUtility.getMiddleOfBox(title.height(), 18.0F) + 1.0F, text);
      if (this.status.isEnabled()) {
         String state = this.liveMetrics.get(5).value();
         boolean running = !"OFF".equals(state) && !"IDLE".equals(state) && !state.isBlank();
         ColorRGBA dot = running ? new ColorRGBA(74.0F, 222.0F, 128.0F) : new ColorRGBA(150.0F, 150.0F, 160.0F);
         Font small = Fonts.MEDIUM.getFont(5.5F);
         String shown = this.trimToWidth(small, state, 52.0F);
         float sw = small.width(shown);
         context.drawText(small, shown, right - sw, y + GuiUtility.getMiddleOfBox(small.height(), 18.0F) + 1.0F, muted);
         context.drawRoundedRect(right - sw - 6.0F, y + 9.0F - 0.5F, 3.5F, 3.5F, BorderRadius.all(1.75F), dot);
      }

      y += 18.0F;
      if (this.wallet.isEnabled() || this.profit.isEnabled()) {
         Font label = Fonts.MEDIUM.getFont(5.5F);
         Font big = Fonts.SEMIBOLD.getFont(10.0F);
         if (this.wallet.isEnabled()) {
            context.drawText(label, Localizator.translate("hud.market.wallet"), left, y + 1.0F, muted);
            context.drawText(big, this.liveMetrics.get(4).value(), left, y + 8.0F, text);
         }

         if (this.profit.isEnabled()) {
            String value = this.liveMetrics.get(3).value();
            ColorRGBA tone = value.startsWith("+")
               ? new ColorRGBA(74.0F, 222.0F, 128.0F)
               : (!value.startsWith("-") && !value.startsWith("$-") ? muted : new ColorRGBA(248.0F, 113.0F, 113.0F));
            Font pf = Fonts.SEMIBOLD.getFont(6.0F);
            float pw = pf.width(value) + 8.0F;
            float py = y + 8.0F;
            context.drawRoundedRect(right - pw, py, pw, 11.0F, BorderRadius.all(3.0F), tone.withAlpha(42.0F));
            context.drawText(pf, value, right - pw + 4.0F, py + GuiUtility.getMiddleOfBox(pf.height(), 11.0F), tone);
            context.drawRightText(label, Localizator.translate("hud.market.profit"), right, y + 1.0F, muted);
         }

         y += 24.0F;
      }

      List<AutoMarketHud.Metric> cols = new ArrayList<>();
      List<String> keys = new ArrayList<>();
      if (this.bought.isEnabled()) {
         cols.add(this.liveMetrics.get(0));
         keys.add("hud.market.bought");
      }

      if (this.sold.isEnabled()) {
         cols.add(this.liveMetrics.get(1));
         keys.add("hud.market.sold");
      }

      if (this.listed.isEnabled()) {
         cols.add(this.liveMetrics.get(2));
         keys.add("hud.market.listed");
      }

      if (!cols.isEmpty()) {
         context.drawRect(left, y, right - left, 0.5F, HudTheme.textColor().withAlpha(14.0F));
         float colW = (right - left) / cols.size();
         Font value = Fonts.SEMIBOLD.getFont(7.5F);
         Font labelx = Fonts.MEDIUM.getFont(5.0F);

         for (int i = 0; i < cols.size(); i++) {
            float cx = left + colW * i + colW / 2.0F;
            context.drawCenteredText(value, cols.get(i).value(), cx, y + 4.0F, accent);
            context.drawCenteredText(labelx, Localizator.translate(keys.get(i)), cx, y + 13.5F, muted);
            if (i > 0) {
               context.drawRect(left + colW * i, y + 5.0F, 0.5F, 12.0F, HudTheme.textColor().withAlpha(14.0F));
            }
         }

         y += 22.0F;
      }

      if (!this.history().isEmpty()) {
         context.drawRect(left, y, right - left, 0.5F, HudTheme.textColor().withAlpha(14.0F));
         Font head = Fonts.MEDIUM.getFont(5.5F);
         context.drawText(head, "History", left, y + 4.0F, muted);
         y += 12.0F;
         Font nameFont = Fonts.REGULAR.getFont(6.0F);
         Font priceFont = Fonts.SEMIBOLD.getFont(6.0F);

         for (AutoMarketHud.HistoryRow row : this.history()) {
            context.drawItem(row.stack(), left - 1.0F, y - 1.0F, 0.6F);
            float pw = priceFont.width(row.price());
            String name = this.trimToWidth(nameFont, row.name() + " x" + row.count(), right - pw - 6.0F - (left + 12.0F));
            float ty = y + GuiUtility.getMiddleOfBox(nameFont.height(), 13.0F) - 2.0F;
            context.drawText(nameFont, name, left + 12.0F, ty, HudTheme.textColor());
            context.drawRightText(priceFont, row.price(), right, ty, accent);
            y += 13.0F;
         }
      }
   }

   private void oldStatBox(UIContext context, float x, float y, float width, AutoMarketHud.Metric metric) {
      ColorRGBA rowBackground = OLD_ROW_BACKGROUND;
      context.drawRoundedRect(x, y, width, 18.0F, BorderRadius.all(4.0F), rowBackground);
      Font valueFont = Fonts.SEMIBOLD.getFont(6.0F);
      Font labelFont = Fonts.MEDIUM.getFont(5.5F);
      context.drawText(valueFont, metric.value(), x + 4.0F, y + 3.5F, Colors.getAccent());
      context.drawText(labelFont, metric.label(), x + 4.0F, y + 11.0F, HudTheme.textColor().withAlpha(140.0F));
      context.drawRoundedRect(x + width - 5.5F, y + 3.0F, 2.5F, 2.5F, BorderRadius.all(1.25F), Colors.getAccent());
   }

   private void oldInfoRow(UIContext context, float x, float y, float width, char icon, AutoMarketHud.Metric metric) {
      context.drawRoundedRect(x, y, width, 13.0F, BorderRadius.all(4.0F), OLD_ROW_BACKGROUND);
      Font font = Fonts.MEDIUM.getFont(6.0F);
      context.drawIcon(Fonts.ICONS, icon, x + 4.0F, y + 3.0F, 7.0F, Colors.getAccent());
      float textY = y + GuiUtility.getMiddleOfBox(font.height(), 13.0F);
      context.drawText(font, metric.label(), x + 14.0F, textY, HudTheme.textColor());
      context.drawRightText(font, metric.value(), x + width - 4.0F, textY, Colors.getAccent());
   }

   private void oldHistoryRow(UIContext context, float x, float y, float width, AutoMarketHud.HistoryRow row) {
      context.drawRoundedRect(x, y, width, 13.0F, BorderRadius.all(4.0F), OLD_ROW_BACKGROUND);
      context.drawItem(row.stack(), x + 4.0F, y + 3.0F, 0.4375F);
      Font font = Fonts.MEDIUM.getFont(6.0F);
      float textY = y + GuiUtility.getMiddleOfBox(font.height(), 13.0F);
      float priceWidth = font.width(row.price());
      String name = this.trimToWidth(font, row.name(), width - priceWidth - 31.0F);
      context.drawText(font, name, x + 14.0F, textY, HudTheme.textColor());
      context.drawText(font, " x" + row.count(), x + 14.0F + font.width(name), textY, Colors.getAccent());
      context.drawRightText(font, row.price(), x + width - 4.0F, textY, Colors.getAccent());
   }

   private void renderMetricRow(UIContext context, AutoMarketHud.Metric metric, float y) {
      Font labelFont = Fonts.REGULAR.getFont(7.0F);
      Font valueFont = Fonts.MEDIUM.getFont(6.5F);
      this.drawRowSeparator(context, y);
      context.drawText(labelFont, metric.label(), this.x + 7.0F, y + GuiUtility.getMiddleOfBox(labelFont.height(), 18.0F), HudTheme.textColor());
      this.drawValueBadge(context, valueFont, metric.value(), y);
   }

   private void renderHistoryHeader(UIContext context, float y) {
      Font font = Fonts.MEDIUM.getFont(6.5F);
      context.drawRect(this.x, y, this.width, 0.5F, HudTheme.textColor().withAlpha(12.0F));
      float textY = y + GuiUtility.getMiddleOfBox(font.height(), 15.0F);
      context.drawText(font, "History", this.x + 7.0F, textY, HudTheme.textColor());
      context.drawRightText(font, String.valueOf(this.history().size()), this.x + this.width - 7.0F, textY, Colors.getAccent());
   }

   private void renderHistoryRow(UIContext context, AutoMarketHud.HistoryRow row, float y) {
      Font nameFont = Fonts.REGULAR.getFont(7.0F);
      Font valueFont = Fonts.MEDIUM.getFont(6.5F);
      this.drawRowSeparator(context, y);
      context.drawItem(row.stack(), this.x + 6.0F, y + 1.0F, 0.72F);
      float nameX = this.x + 22.0F;
      String count = " x" + row.count();
      float badgeWidth = valueFont.width(row.price()) + 7.0F;
      float available = this.x + this.width - badgeWidth - 8.0F - nameX - nameFont.width(count);
      String name = this.trimToWidth(nameFont, row.name(), available);
      float textY = y + GuiUtility.getMiddleOfBox(nameFont.height(), 18.0F);
      context.drawText(nameFont, name, nameX, textY, HudTheme.textColor());
      context.drawText(nameFont, count, nameX + nameFont.width(name), textY, Colors.getAccent());
      this.drawValueBadge(context, valueFont, row.price(), y);
   }

   private void drawRowSeparator(UIContext context, float y) {
      context.drawRect(this.x, y, this.width, 0.5F, HudTheme.textColor().withAlpha(5.1F));
   }

   private void drawValueBadge(UIContext context, Font font, String value, float y) {
      float badgeWidth = font.width(value) + 7.0F;
      float badgeX = this.x + this.width - badgeWidth - 6.0F;
      context.drawRoundedRect(badgeX, y + 4.0F, badgeWidth, 10.0F, BorderRadius.all(4.0F), Colors.getAccent().withAlpha(190.0F));
      context.drawCenteredText(font, value, badgeX + badgeWidth / 2.0F, y + GuiUtility.getMiddleOfBox(font.height(), 18.0F), HudTheme.strongTextColor());
   }

   private String trimToWidth(Font font, String value, float maxWidth) {
      if (font.width(value) <= maxWidth) {
         return value;
      } else {
         String trimmed = value;

         while (!trimmed.isEmpty() && font.width(trimmed + "...") > maxWidth) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
         }

         return trimmed + "...";
      }
   }

   @Override
   public boolean show() {
      AutoMarket module = this.market();
      return mc.currentScreen instanceof ChatScreen || this.alwaysDisplay.isEnabled() || module != null && module.isEnabled();
   }

   @Override
   public List<IslandContent.Entry> islandEntries() {
      AutoMarket module = this.market();
      boolean editor = mc.currentScreen instanceof ChatScreen;
      if (editor || module != null && module.isEnabled()) {
         String state = this.liveMetrics.get(5).value();
         boolean running = !"OFF".equals(state) && !"IDLE".equals(state) && !state.isBlank();
         String shownState = state.length() > 22 ? state.substring(0, 21) + "…" : state;
         return List.of(
            IslandContent.Entry.text("state", LucideIcons.CART, shownState, running ? ISLAND_RUNNING : null),
            IslandContent.Entry.text("bought", LucideIcons.BUY, this.liveMetrics.get(0).value(), null),
            IslandContent.Entry.text("sold", LucideIcons.SELL, this.liveMetrics.get(1).value(), null),
            IslandContent.Entry.text("profit", LucideIcons.COINS, this.liveMetrics.get(3).value(), null)
         );
      } else {
         return List.of();
      }
   }

   @Override
   public LucideIcons islandIcon() {
      return LucideIcons.CART;
   }

   private record HistoryRow(ItemStack stack, String name, int count, String price) {
   }

   private record Metric(String label, String value) {
   }
}
