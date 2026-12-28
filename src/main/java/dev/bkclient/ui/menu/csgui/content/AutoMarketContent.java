package dev.bkclient.ui.menu.csgui.content;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import dev.bkclient.BKClientInit;
import dev.bkclient.framework.base.UIContext;
import dev.bkclient.framework.msdf.Font;
import dev.bkclient.framework.msdf.Fonts;
import dev.bkclient.framework.objects.BorderRadius;
import dev.bkclient.framework.objects.MouseButton;
import dev.bkclient.systems.localization.Localizator;
import dev.bkclient.systems.modules.modules.bkmods.AutoMarket;
import dev.bkclient.systems.modules.modules.bkmods.automarket.MarketSearch;
import dev.bkclient.systems.modules.modules.bkmods.config.AutoCFGOverridesManager;
import dev.bkclient.systems.modules.modules.visuals.Interface;
import dev.bkclient.systems.setting.GuiSaveBatch;
import dev.bkclient.systems.setting.settings.SliderSetting;
import dev.bkclient.systems.setting.settings.StringSetting;
import dev.bkclient.systems.setting.settings.rynek.PriceEntry;
import dev.bkclient.ui.clicksys.AutoMarketControls;
import dev.bkclient.ui.clicksys.AutoMarketEnchantSelectors;
import dev.bkclient.ui.clicksys.AutoMarketServerSelector;
import dev.bkclient.ui.clicksys.ClickSysMaterial;
import dev.bkclient.ui.clicksys.ClickSysSounds;
import dev.bkclient.ui.clicksys.port.api.Theme;
import dev.bkclient.ui.clicksys.port.enums.SoundEvent;
import dev.bkclient.ui.clicksys.port.module.CategoryType;
import dev.bkclient.ui.components.textfield.TextField;
import dev.bkclient.ui.menu.automarket.ListReorder;
import dev.bkclient.ui.menu.clickgui.ClickGuiV2Theme;
import dev.bkclient.ui.menu.csgui.CsTheme.Color;
import dev.bkclient.ui.menu.csgui.widget.CsSlider;
import dev.bkclient.utility.colors.ColorRGBA;
import dev.bkclient.utility.gui.ScrollHandler;
import dev.bkclient.utility.interfaces.IMinecraft;
import dev.bkclient.utility.inventory.ItemStackExtractor;
import dev.bkclient.utility.render.DrawUtility;
import dev.bkclient.utility.render.ScissorUtility;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class AutoMarketContent implements IMinecraft {
   private final boolean clickSysStyle;
   private final AutoMarketControls controls;
   private static final float PANEL_RADIUS = 8.0F;
   private static final float BORDER_THICKNESS = 0.05F;
   private static final float PANEL_GAP = 8.0F;
   private static final float PAD = 8.0F;
   private static final ColorRGBA PANEL_TINT = new ColorRGBA(255.0F, 255.0F, 255.0F, 2.55F);
   private static final ColorRGBA PANEL_FILL = new ColorRGBA(10.0F, 10.0F, 10.0F, 153.0F);
   private static final ColorRGBA PANEL_BORDER = new ColorRGBA(255.0F, 255.0F, 255.0F, 20.4F);
   private static final ColorRGBA PANEL_GLASS = new ColorRGBA(10.0F, 10.0F, 10.0F, 127.5F);
   private ColorRGBA WHITE_75 = new ColorRGBA(255.0F, 255.0F, 255.0F, 191.25F);
   private ColorRGBA WHITE_50 = new ColorRGBA(255.0F, 255.0F, 255.0F, 127.5F);
   private ColorRGBA WHITE_25 = new ColorRGBA(255.0F, 255.0F, 255.0F, 63.75F);
   private ColorRGBA SUB_FILL = new ColorRGBA(10.0F, 10.0F, 10.0F, 153.0F);
   private ColorRGBA SUB_BORDER = new ColorRGBA(255.0F, 255.0F, 255.0F, 12.75F);
   private static final ColorRGBA GREEN = new ColorRGBA(76.0F, 217.0F, 100.0F, 255.0F);
   private static final String[] ALL_ENCHANTS = new String[]{
      "protection",
      "fire_protection",
      "feather_falling",
      "blast_protection",
      "projectile_protection",
      "respiration",
      "aqua_affinity",
      "thorns",
      "depth_strider",
      "frost_walker",
      "binding_curse",
      "sharpness",
      "smite",
      "bane_of_arthropods",
      "knockback",
      "fire_aspect",
      "looting",
      "sweeping",
      "efficiency",
      "silk_touch",
      "unbreaking",
      "fortune",
      "power",
      "punch",
      "flame",
      "infinity",
      "luck_of_the_sea",
      "lure",
      "loyalty",
      "impaling",
      "riptide",
      "channeling",
      "multishot",
      "piercing",
      "quick_charge",
      "mending",
      "vanishing_curse",
      "density",
      "breach",
      "wind_burst"
   };
   private final TextField marketSearch = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField enchantSearch = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField bannedSearch = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField nameField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField materialField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField loreField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField bannedLoreField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField maxBuyField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField minBuyField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField sellPriceField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField minSellField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField marketCommandField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField customTitleField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField sellCommandField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField loreRegexField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField sellerRegexField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField confirmItemField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField sortingKeywordField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField passwordField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final TextField loginCommandField = new TextField(Fonts.MEDIUM.getFont(6.5F));
   private final ScrollHandler marketScroll = new ScrollHandler();
   private final ScrollHandler enchantScroll = new ScrollHandler();
   private final ScrollHandler bannedScroll = new ScrollHandler();
   private final ScrollHandler editScroll = new ScrollHandler();
   private final ScrollHandler settingsScroll = new ScrollHandler();
   private final CsSlider refreshSlider = new CsSlider("Refresh Rate", 10.0, 1000.0, 77.0, v -> Math.round(v) + "ms");
   private final CsSlider confirmSlider = new CsSlider("Confirm Delay", 0.0, 1000.0, 173.0, v -> Math.round(v) + "ms");
   private final CsSlider restartSlider = new CsSlider("Restart Delay", 0.0, 5000.0, 1500.0, v -> Math.round(v) + "ms");
   private final CsSlider sellIntervalSlider = new CsSlider("Sell Interval", 0.1, 5.0, 1.0, v -> String.format(Locale.ROOT, "%.1fs", v));
   private final CsSlider sellTaxSlider = new CsSlider("Sell Tax", 0.0, 25.0, 2.0, v -> String.format(Locale.ROOT, "%.1f%%", v));
   private final CsSlider reconnectDelaySlider = new CsSlider("Reconnect Delay", 0.0, 30.0, 5.0, v -> Math.round(v) + "s");
   private final CsSlider confirmSlotSlider = new CsSlider("Confirm Slot", 0.0, 53.0, 10.0, v -> String.valueOf(Math.round(v)));
   private final CsSlider sortingSlotSlider = new CsSlider("Sorting Slot", 0.0, 53.0, 53.0, v -> String.valueOf(Math.round(v)));
   private final CsSlider refreshSlotSlider = new CsSlider("Refresh Slot", 0.0, 53.0, 51.0, v -> String.valueOf(Math.round(v)));
   private final CsSlider nextPageSlotSlider = new CsSlider("Next Page Slot", 0.0, 53.0, 53.0, v -> String.valueOf(Math.round(v)));
   private final CsSlider minestarNextSlotSlider = new CsSlider("MineStar Next", 0.0, 53.0, 53.0, v -> String.valueOf(Math.round(v)));
   private final CsSlider minestarPrevSlotSlider = new CsSlider("MineStar Prev", 0.0, 53.0, 52.0, v -> String.valueOf(Math.round(v)));
   private final CsSlider autoCfgBuyMarginSlider = new CsSlider("Buy Margin %", 0.0, 90.0, 0.0, v -> String.format(Locale.US, "%.0f%%", v));
   private final CsSlider autoCfgSellMarginSlider = new CsSlider("Sell Margin %", -50.0, 90.0, 0.0, v -> String.format(Locale.US, "%.0f%%", v));
   private PriceEntry autoCfgSliderEntry;
   private final CsSlider minDaysSlider = new CsSlider("Min Days Left", 0.0, 60.0, 0.0, v -> Math.round(v) <= 0L ? "off" : String.valueOf(Math.round(v)));
   private PriceEntry minDaysSliderEntry;
   private final List<AutoMarketContent.EntryHit> entryHits = new ArrayList<>();
   private final List<AutoMarketContent.ActionHit> actionHits = new ArrayList<>();
   private PriceEntry selectedEntry;
   private PriceEntry syncedEditorEntry;
   private String syncedEditorNameText = "";
   private String syncedEditorLoreText = "";
   private AutoMarket syncedSettingsModule;
   private String syncedSettingsProfile;
   private boolean editMode;
   private final AutoMarketServerSelector serverSelector = new AutoMarketServerSelector();
   private final AutoMarketEnchantSelectors enchantSelectors = new AutoMarketEnchantSelectors();
   private float marketListX;
   private float marketListY;
   private float marketListW;
   private float marketListH;
   private final ListReorder<PriceEntry> reorder = new ListReorder<>();
   private long reorderFrame;
   private float enchantListX;
   private float enchantListY;
   private float enchantListW;
   private float enchantListH;
   private float bannedListX;
   private float bannedListY;
   private float bannedListW;
   private float bannedListH;
   private float editPanelX;
   private float editPanelY;
   private float editPanelW;
   private float editPanelH;
   private float settingsPanelX;
   private float settingsPanelY;
   private float settingsPanelW;
   private float settingsPanelH;
   private static final float ROW_H = 14.0F;
   private static final float DETAILS_H = 97.0F;
   private static final Map<Character, Character> SMALL_FONT_MAP = new HashMap<Character, Character>() {
      {
         this.put('ᴀ', 'a');
         this.put('ʙ', 'b');
         this.put('ᴄ', 'c');
         this.put('ᴅ', 'd');
         this.put('ᴇ', 'e');
         this.put('ꜰ', 'f');
         this.put('ɢ', 'g');
         this.put('ʜ', 'h');
         this.put('ɪ', 'i');
         this.put('ᴊ', 'j');
         this.put('ᴋ', 'k');
         this.put('ʟ', 'l');
         this.put('ᴍ', 'm');
         this.put('ɴ', 'n');
         this.put('ᴏ', 'o');
         this.put('ᴘ', 'p');
         this.put('ʀ', 'r');
         this.put('ꜱ', 's');
         this.put('ᴛ', 't');
         this.put('ᴜ', 'u');
         this.put('ᴠ', 'v');
         this.put('ᴡ', 'w');
         this.put('ʏ', 'y');
         this.put('ᴢ', 'z');
      }
   };

   public AutoMarketContent() {
      this(false);
   }

   public AutoMarketContent(boolean clickSysStyle) {
      this.clickSysStyle = clickSysStyle;
      this.controls = clickSysStyle ? new AutoMarketControls() : null;
   }

   private ColorRGBA accent() {
      return this.clickSysStyle && ClickGuiV2Theme.active() ? ClickGuiV2Theme.current().accent : Color.accent();
   }

   public void deactivate() {
      this.enchantSelectors.deactivate();
      this.reorder.cancel();
      this.handleRelease();
      this.unfocusAllTextFields();
      this.unfocusAllSliders();
   }

   public void render(UIContext context, float x, float y, float w, float h, float alpha) {
      this.serverSelector.beginFrame();
      this.enchantSelectors.beginFrame();
      if (this.clickSysStyle && ClickGuiV2Theme.active()) {
         ClickGuiV2Theme theme = ClickGuiV2Theme.current();
         this.WHITE_75 = theme.text;
         this.WHITE_50 = theme.text;
         this.WHITE_25 = theme.text;
         this.SUB_FILL = theme.field;
         this.SUB_BORDER = theme.border;
      }

      this.releaseSlidersWhenMouseIsUp();
      if (this.reorder.pressed() != null && !mouseIsDown()) {
         this.handleRelease();
      }

      AutoMarket module = this.module();
      this.entryHits.clear();
      this.actionHits.clear();
      this.ensureSelected(module);
      float panelW = (w - 32.0F) / 3.0F;
      float panelH = h - 16.0F;
      float py = y + 8.0F;
      float p0 = x + 8.0F;
      float p1 = p0 + panelW + 8.0F;
      float p2 = p1 + panelW + 8.0F;
      this.panel(context, p0, py, panelW, panelH, alpha);
      this.panel(context, p1, py, panelW, panelH, alpha);
      this.panel(context, p2, py, panelW, panelH, alpha);
      this.renderMarket(context, module, p0, py, panelW, panelH, alpha);
      this.renderAutoActions(context, module, p1, py, panelW, panelH, alpha);
      this.renderSettings(context, module, p2, py, panelW, panelH, alpha);
   }

   private void renderMarket(UIContext context, AutoMarket module, float x, float y, float w, float h, float alpha) {
      float cx = x + 8.0F;
      float cw = w - 16.0F;
      List<PriceEntry> entries = this.filteredEntries(module);
      float cy = this.header(context, x, y, w, '!', Localizator.translate("Market") + " (" + entries.size() + ")", alpha, 11.0F, 9.0F);
      this.divider(context, cx, cy, cw, alpha);
      cy += 7.0F;
      this.searchField(context, this.marketSearch, cx, cy, cw, alpha);
      cy += 18.0F;
      this.marketListX = cx - 3.0F;
      this.marketListY = cy - 3.0F;
      this.marketListW = cw + 6.0F;
      this.marketListH = Math.max(42.0F, y + h - 8.0F - cy);
      PriceEntry held = this.reorder.held();
      if (held != null && (module == null || !module.itemRegistry.getValue().contains(held))) {
         this.reorder.cancel();
      }

      if (this.reorder.held() != null) {
         this.renderHeldList(context, entries, cx, cy, cw, this.marketListH, alpha);
      } else {
         this.renderMarketList(context, entries, cx, cy, cw, this.marketListH, alpha);
      }
   }

   private float reorderSeconds() {
      long now = System.nanoTime();
      float seconds = Math.min(0.05F, (float)(now - this.reorderFrame) / 1.0E9F);
      this.reorderFrame = now;
      return seconds;
   }

   private float detailsAbove(List<PriceEntry> entries, PriceEntry entry) {
      for (PriceEntry other : entries) {
         if (other == entry) {
            return 0.0F;
         }

         if (other == this.selectedEntry) {
            return 97.0F;
         }
      }

      return 0.0F;
   }

   private void scrollMarketTo(float scroll) {
      this.marketScroll.setTargetValue(-scroll);
      this.marketScroll.setValue(-scroll);
      this.marketScroll.getScrollAnimation().setValue(-scroll);
   }

   private void renderHeldList(UIContext context, List<PriceEntry> entries, float x, float y, float w, float h, float alpha) {
      PriceEntry held = this.reorder.held();
      float seconds = this.reorderSeconds();
      float scrollY = this.reorder.frame(entries, y, h, 14.0F, (float)this.marketScroll.getValue(), this.detailsAbove(entries, held), seconds);
      this.scrollMarketTo(scrollY);
      float heldY = this.reorder.heldY();
      ScissorUtility.push(context.getMatrices(), this.marketListX, this.marketListY, this.marketListW, h + 3.0F);
      context.drawRoundedRect(
         x - 3.0F, y + this.reorder.gap() * 14.0F - scrollY - 1.0F, w + 6.0F, 12.0F, BorderRadius.all(4.0F), this.WHITE_75.withAlpha(10.2F * alpha)
      );
      float[] rows = new float[entries.size()];
      int i = 0;

      for (int slot = 0; i < rows.length; i++) {
         if (entries.get(i) != held) {
            if (slot == this.reorder.gap()) {
               slot++;
            }

            rows[i] = y - scrollY + this.reorder.slide(entries.get(i), slot++ * 14.0F, seconds);
         }
      }

      for (int part = 0; part < 2; part++) {
         float from = part == 0 ? this.marketListY : heldY + 11.0F;
         float to = part == 0 ? heldY - 1.0F : this.marketListY + h + 3.0F;
         if (!(to <= from)) {
            ScissorUtility.push(context.getMatrices(), this.marketListX, from, this.marketListW, to - from);

            for (int ix = 0; ix < rows.length; ix++) {
               if (entries.get(ix) != held && rows[ix] + 11.0F > from && rows[ix] - 1.0F < to) {
                  this.marketRow(context, x, rows[ix], w, entries.get(ix), alpha);
               }
            }

            context.draw();
            ScissorUtility.pop();
         }
      }

      ScissorUtility.pop();
      this.raisedRow(context, x, heldY, w, held, alpha);
   }

   private void raisedRow(UIContext context, float x, float y, float w, PriceEntry entry, float alpha) {
      float lift = this.reorder.lift();
      ClickGuiV2Theme theme = ClickGuiV2Theme.current();
      boolean dark = theme == null || theme.dark;
      DrawUtility.drawSoftShadow(
         context.getMatrices(), x - 3.0F, y - 0.5F, w + 6.0F, 12.0F, 7.0F, 4.0F, ColorRGBA.BLACK.withAlpha((dark ? 90.0F : 50.0F) * lift * alpha)
      );
      context.drawRoundedRect(
         x - 3.0F, y - 1.0F, w + 6.0F, 12.0F, BorderRadius.all(4.0F), (theme != null ? theme.surface : PANEL_FILL).withAlpha(255.0F * lift * alpha)
      );
      context.drawRoundedRect(
         x - 3.0F, y - 1.0F, w + 6.0F, 12.0F, BorderRadius.all(4.0F), this.WHITE_75.withAlpha(255.0F * (dark ? 0.12F : 0.05F) * lift * alpha)
      );
      this.marketRow(context, x, y, w, entry, alpha);
   }

   private void renderMarketList(UIContext context, List<PriceEntry> entries, float x, float y, float w, float h, float alpha) {
      float rowH = 14.0F;
      float detailsH = 92.0F;
      float scrollY = (float)this.marketScroll.getValue();
      boolean settling = this.reorder.settling();
      float seconds = settling ? this.reorderSeconds() : 0.0F;
      float raisedY = Float.NaN;
      ScissorUtility.push(context.getMatrices(), this.marketListX, this.marketListY, this.marketListW, h + 3.0F);
      if (entries.isEmpty()) {
         Font empty = Fonts.MEDIUM.getFont(6.5F);
         context.drawText(
            empty,
            Localizator.translate("No items configured"),
            x + 2.0F,
            y + 1.0F,
            this.WHITE_25.withAlpha(255.0F * (this.clickSysStyle ? 0.55F : 0.25F) * alpha)
         );
      }

      float contentH = 0.0F;

      for (PriceEntry entry : entries) {
         float glide = 0.0F;
         if (settling) {
            glide = this.reorder.slide(entry, contentH, seconds) - contentH;
         } else if (this.reorder.pressed() != null) {
            this.reorder.note(entry, contentH);
         }

         float rowY = y + contentH + glide - scrollY;
         if (settling && entry == this.reorder.raised()) {
            raisedY = rowY;
         } else if (rowY + rowH >= y && rowY <= y + h) {
            this.marketRow(context, x, rowY, w, entry, alpha);
         }

         contentH += rowH;
         if (entry == this.selectedEntry) {
            float detailsY = y + contentH + glide - scrollY;
            if (detailsY + detailsH >= y && detailsY <= y + h) {
               this.marketDetails(context, entry, x, detailsY, w, detailsH, settling ? alpha * (1.0F - this.reorder.lift()) : alpha);
            }

            contentH += detailsH + 5.0F;
         }
      }

      if (raisedY + rowH >= y && raisedY <= y + h) {
         this.raisedRow(context, x, raisedY, w, this.reorder.raised(), alpha);
      }

      if (settling) {
         this.reorder.settle(seconds);
      }

      ScissorUtility.pop();
      this.marketScroll.setMax(Math.min(0.0, (double)(h - contentH)));
      this.marketScroll.update();
   }

   private void marketDetails(UIContext context, PriceEntry entry, float x, float y, float w, float h, float alpha) {
      if (this.clickSysStyle) {
         context.draw();
         ClickSysMaterial.panel(AutoMarketControls.matrix(context), x * 2.0F, y * 2.0F, w * 2.0F, h * 2.0F, 12.0F, Theme.background(), Theme.border(), alpha);
         float inset = 7.0F;
         float innerWidth = w - inset * 2.0F;
         this.pricesBlock(context, entry, x + inset, y + 7.0F, innerWidth, alpha);
         this.divider(context, x + inset, y + 39.0F, innerWidth, alpha);
         this.infoBlock(context, x + inset, y + 46.0F, innerWidth, "LIMIT", this.limitText(entry), alpha);
         this.divider(context, x + inset, y + 66.0F, innerWidth, alpha);
         this.infoBlock(context, x + inset, y + 73.0F, innerWidth, "ENCHANTMENTS", this.enchantText(entry), alpha);
      } else {
         BorderRadius cr = BorderRadius.all(5.0F);
         context.drawRoundedRect(x - 2.5F, y, w + 5.0F, h, cr, this.SUB_FILL.withAlpha(this.SUB_FILL.getAlpha() * alpha));
         float py = y + 6.0F;
         this.pricesBlock(context, entry, x + 2.0F, py, w, alpha);
         this.divider(context, x, py + 31.0F, w, alpha);
         this.infoBlock(context, x + 2.0F, py + 41.0F, w, "LIMIT", this.limitText(entry), alpha);
         this.divider(context, x, py + 63.0F, w, alpha);
         this.infoBlock(context, x + 2.0F, py + 73.0F, w, "ENCHANTMENTS", this.enchantText(entry), alpha);
      }
   }

   private void marketRow(UIContext context, float x, float y, float w, PriceEntry entry, float alpha) {
      Font font = Fonts.SEMIBOLD.getFont(6.5F);
      float centerY = y + 5.0F;
      boolean selected = entry == this.selectedEntry;
      if (selected) {
         context.drawRoundedRect(x - 3.0F, y - 1.0F, w + 6.0F, 12.0F, BorderRadius.all(4.0F), this.accent().withAlpha(20.4F * alpha));
      }

      ItemStack icon = this.iconStack(entry);
      if (icon != null && !icon.isEmpty()) {
         context.drawItem(icon, x - 1.5F, centerY - 7.0F, 0.75F);
      }

      String name = this.trim(this.displayName(entry), font, w - 57.0F);
      context.drawText(font, name, x + 13.0F, centerY - font.height() / 2.0F, this.WHITE_75.withAlpha(255.0F * (this.clickSysStyle ? 1.0F : 0.75F) * alpha));
      float tx = x + w - 38.0F;
      this.miniToggle(context, entry, tx, centerY, entry != null && entry.isEnabled(), alpha);
      if (this.clickSysStyle) {
         this.controls.actions(context, entry, x + w - 22.0F, centerY, alpha);
      } else {
         context.drawIcon(Fonts.ICONS, 'L', x + w - 22.0F, centerY - 5.0F, 9.5F, this.WHITE_25.withAlpha(255.0F * (this.clickSysStyle ? 0.55F : 0.25F) * alpha));
         context.drawIcon(
            Fonts.ICONS, '5', x + w - 10.0F, centerY - 5.7F, 10.5F, this.WHITE_25.withAlpha(255.0F * (this.clickSysStyle ? 0.55F : 0.25F) * alpha)
         );
      }

      this.entryHits
         .add(
            new AutoMarketContent.EntryHit(
               entry,
               x - 3.0F,
               y - 1.0F,
               w + 6.0F,
               12.0F,
               tx - 3.0F,
               centerY - 6.0F,
               18.0F,
               12.0F,
               x + w - 24.0F,
               centerY - 7.0F,
               12.0F,
               12.0F,
               x + w - 11.0F,
               centerY - 7.0F,
               12.0F,
               12.0F
            )
         );
   }

   private void pricesBlock(UIContext context, PriceEntry entry, float x, float y, float w, float alpha) {
      if (this.clickSysStyle) {
         Font heading = Fonts.SEMIBOLD.getFont(6.0F);
         context.drawText(heading, Localizator.translate("PRICES"), x, y, this.WHITE_25.withAlpha(140.0F * alpha));
         float gap = 8.0F;
         float columnWidth = (w - gap) / 2.0F;
         this.marketPrice(context, "Buy", entry != null ? entry.getMaxPrice() : 0.0, CategoryType.MARKET_BUY, x, y + 12.0F, columnWidth, alpha);
         this.marketPrice(
            context, "Sell", entry != null ? entry.getSellPrice() : 0.0, CategoryType.MARKET_SELL, x + columnWidth + gap, y + 12.0F, columnWidth, alpha
         );
      } else {
         Font small = Fonts.SEMIBOLD.getFont(6.5F);
         Font lbl = Fonts.MEDIUM.getFont(7.0F);
         Font amt = Fonts.SEMIBOLD.getFont(6.5F);
         context.drawText(small, Localizator.translate("PRICES"), x, y, this.WHITE_25.withAlpha(255.0F * (this.clickSysStyle ? 0.55F : 0.25F) * alpha));
         float rowY = y + 11.0F;
         float iconSz = 10.0F;
         float iconY = rowY + 1.0F;
         context.drawIcon(Fonts.ICONS, '6', x - 1.0F, iconY - 1.5F, iconSz + 3.0F, ColorRGBA.GREEN.withAlpha(255.0F * alpha));
         float bx = x + iconSz + 4.0F;
         context.drawText(lbl, Localizator.translate("Buy"), bx, rowY, this.WHITE_75.withAlpha(255.0F * (this.clickSysStyle ? 1.0F : 0.75F) * alpha));
         context.drawText(amt, this.price(entry != null ? entry.getMaxPrice() : 0.0), bx, rowY + 7.0F, GREEN.withAlpha(255.0F * alpha));
         float sx = x + w * 0.52F;
         context.drawIcon(Fonts.ICONS, '7', sx - 1.5F, iconY - 1.5F, iconSz + 4.0F, this.accent().withAlpha(255.0F * alpha));
         float sbx = sx + iconSz + 4.0F;
         context.drawText(lbl, Localizator.translate("Sold"), sbx, rowY, this.WHITE_75.withAlpha(255.0F * (this.clickSysStyle ? 1.0F : 0.75F) * alpha));
         context.drawText(amt, this.price(entry != null ? entry.getSellPrice() : 0.0), sbx, rowY + 7.0F, this.accent().withAlpha(255.0F * alpha));
      }
   }

   private void marketPrice(UIContext context, String label, double value, CategoryType icon, float x, float y, float width, float alpha) {
      AutoMarketControls.icon(context, icon, x, y + 2.0F, 11.0F, Theme.foreground(), alpha * 0.8F);
      Font labelFont = Fonts.MEDIUM.getFont(6.5F);
      Font valueFont = Fonts.SEMIBOLD.getFont(6.5F);
      float textX = x + 15.0F;
      context.drawText(labelFont, Localizator.translate(label), textX, y, this.WHITE_50.withAlpha(170.0F * alpha));
      context.drawText(
         valueFont, this.trim(this.price(value), valueFont, Math.max(0.0F, width - 15.0F)), textX, y + 9.0F, this.WHITE_75.withAlpha(255.0F * alpha)
      );
   }

   private void infoBlock(UIContext context, float x, float y, float w, String title, String value, float alpha) {
      Font small = Fonts.SEMIBOLD.getFont(6.0F);
      Font val = Fonts.SEMIBOLD.getFont(6.5F);
      context.drawText(small, Localizator.translate(title), x, y, this.WHITE_25.withAlpha(255.0F * (this.clickSysStyle ? 0.55F : 0.25F) * alpha));
      context.drawText(val, this.trim(value, val, w - 4.0F), x, y + 8.0F, this.WHITE_50.withAlpha(255.0F * (this.clickSysStyle ? 0.7F : 0.5F) * alpha));
   }

   private void renderAutoActions(UIContext context, AutoMarket module, float x, float y, float w, float h, float alpha) {
      float cx = x + 8.0F;
      float cw = w - 16.0F;
      float cy = this.header(context, x, y, w, '8', this.editMode ? "Edit Item" : "Auto Actions", alpha, 11.0F, 9.0F);
      PriceEntry entry = this.selectedEntry;
      this.divider(context, cx, cy, cw, alpha);
      cy += 6.0F;
      if (entry == null) {
         Font empty = Fonts.MEDIUM.getFont(7.0F);
         context.drawText(
            empty, Localizator.translate("Select an item"), cx + 2.0F, cy, this.WHITE_25.withAlpha(255.0F * (this.clickSysStyle ? 0.55F : 0.25F) * alpha)
         );
      } else if (this.editMode) {
         this.renderEditMode(context, module, entry, cx, cy, cw, y + h - 8.0F - cy, alpha);
      } else {
         this.toggleRow(context, cx, cy, cw, "Unit Mode", "(Price per item)", entry.isUnitMode(), alpha);
         this.addHit(cx, cy - 2.0F, cw, 12.0F, () -> {
            if (this.selectedEntry != null && module != null) {
               this.selectedEntry.setUnitMode(!this.selectedEntry.isUnitMode());
               module.itemRegistry.notifyChanged();
            }
         });
         cy += 12.0F;
         this.toggleRow(context, cx, cy, cw, "Buying Mode", null, entry.isBuyEnabled(), alpha);
         this.addHit(cx, cy - 2.0F, cw, 12.0F, () -> {
            if (this.selectedEntry != null && module != null) {
               this.selectedEntry.setBuyEnabled(!this.selectedEntry.isBuyEnabled());
               module.itemRegistry.notifyChanged();
            }
         });
         cy += 12.0F;
         this.toggleRow(context, cx, cy, cw, "Selling Mode", null, entry.isSellEnabled(), alpha);
         this.addHit(cx, cy - 2.0F, cw, 12.0F, () -> {
            if (this.selectedEntry != null && module != null) {
               this.selectedEntry.setSellEnabled(!this.selectedEntry.isSellEnabled());
               module.itemRegistry.notifyChanged();
            }
         });
         cy += 14.0F;
         this.divider(context, cx, cy, cw, alpha);
         cy += 6.0F;
         if (this.clickSysStyle) {
            this.enchantSelectors.render(context, entry, ALL_ENCHANTS, module.itemRegistry::notifyChanged, cx, cy, cw, cy, y + h - 8.0F - cy, alpha, true);
         } else {
            this.sectionLabel(context, cx, cy, cw, "Select Enchantments", entry.getEnchantments().size() + " / 40", alpha);
            cy += 10.0F;
            this.searchField(context, this.enchantSearch, cx, cy, cw, alpha);
            cy += 14.0F;
            this.enchantListX = cx - 2.5F;
            this.enchantListY = cy;
            this.enchantListW = cw + 5.0F;
            this.enchantListH = this.editMode ? 42.0F : 56.0F;
            this.enchantList(
               context,
               module,
               entry,
               this.enchantSearch.getText(),
               false,
               this.enchantScroll,
               this.enchantListX,
               this.enchantListY,
               this.enchantListW,
               this.enchantListH,
               alpha
            );
            cy += this.enchantListH + 7.0F;
            this.sectionLabel(context, cx, cy, cw, "Banned Enchants", entry.getBannedEnchantsList().size() + " / 40", alpha);
            cy += 10.0F;
            this.searchField(context, this.bannedSearch, cx, cy, cw, alpha);
            cy += 14.0F;
            this.bannedListX = cx - 2.5F;
            this.bannedListY = cy;
            this.bannedListW = cw + 5.0F;
            this.bannedListH = Math.max(0.0F, y + h - 8.0F - cy);
            if (this.bannedListH > 8.0F) {
               this.enchantList(
                  context,
                  module,
                  entry,
                  this.bannedSearch.getText(),
                  true,
                  this.bannedScroll,
                  this.bannedListX,
                  this.bannedListY,
                  this.bannedListW,
                  this.bannedListH,
                  alpha
               );
            }
         }
      }
   }

   private void renderEditMode(UIContext context, AutoMarket module, PriceEntry entry, float x, float y, float w, float h, float alpha) {
      this.editPanelX = x;
      this.editPanelY = y;
      this.editPanelW = w;
      this.editPanelH = h;
      this.syncEditorFields(entry);
      float scrollY = (float)this.editScroll.getValue();
      float contentY = y + 3.0F - scrollY;
      ScissorUtility.push(context.getMatrices(), x - 3.0F, y - 3.0F, w + 6.0F, h + 3.0F);
      float cy = this.editorInfo(context, entry, x, contentY, w, alpha);
      cy = this.editorField(context, this.nameField, "Item Name", x, cy, w, alpha);
      cy = this.editorField(context, this.materialField, "Material (ID)", x, cy, w, alpha);
      cy = this.editorField(context, this.loreField, "Required Lore (Regex/Text)", x, cy, w, alpha);
      cy = this.editorField(context, this.bannedLoreField, "Banned lore (buying)", x, cy, w, alpha);
      float colW = (w - 6.0F) / 2.0F;
      cy = this.editorFieldPair(context, this.maxBuyField, "Max Buy Price", this.minBuyField, "Min Buy Count", x, cy, colW, alpha);
      cy = this.editorFieldPair(context, this.sellPriceField, "Sell Price", this.minSellField, "Min Sell Count", x, cy, colW, alpha);
      if (this.isExpiringItem(entry)) {
         this.minDaysSliderEntry = entry;
         if (!this.minDaysSlider.isDragging()) {
            this.minDaysSlider.setValue(entry.getMinDaysLeft() != null ? entry.getMinDaysLeft().intValue() : 0.0);
         }

         cy = this.minDaysSlider.render(context, x + 6.0F, cy + 2.0F, w - 12.0F, alpha) + 5.0F;
      }

      if (entry.getCustomModelData() != null || this.isExpiringItem(entry)) {
         this.toggleRow(context, x, cy, w, "Ignore CMD", null, entry.isIgnoreCustomModelData(), alpha);
         this.addHit(x, cy - 2.0F, w, 12.0F, () -> {
            if (this.selectedEntry != null && module != null) {
               this.selectedEntry.setIgnoreCustomModelData(!this.selectedEntry.isIgnoreCustomModelData());
               module.itemRegistry.notifyChanged();
            }
         });
         cy += 14.0F;
      }

      this.toggleRow(context, x, cy, w, "Unit Mode", "(Price per item)", entry.isUnitMode(), alpha);
      this.addHit(x, cy - 2.0F, w, 12.0F, () -> {
         if (this.selectedEntry != null && module != null) {
            this.selectedEntry.setUnitMode(!this.selectedEntry.isUnitMode());
            module.itemRegistry.notifyChanged();
         }
      });
      cy += 12.0F;
      this.toggleRow(context, x, cy, w, "Buying Mode", null, entry.isBuyEnabled(), alpha);
      this.addHit(x, cy - 2.0F, w, 12.0F, () -> {
         if (this.selectedEntry != null && module != null) {
            this.selectedEntry.setBuyEnabled(!this.selectedEntry.isBuyEnabled());
            module.itemRegistry.notifyChanged();
         }
      });
      cy += 12.0F;
      this.toggleRow(context, x, cy, w, "Selling Mode", null, entry.isSellEnabled(), alpha);
      this.addHit(x, cy - 2.0F, w, 12.0F, () -> {
         if (this.selectedEntry != null && module != null) {
            this.selectedEntry.setSellEnabled(!this.selectedEntry.isSellEnabled());
            module.itemRegistry.notifyChanged();
         }
      });
      cy += 14.0F;
      this.divider(context, x, cy, w, alpha);
      cy += 6.0F;
      if (this.clickSysStyle) {
         cy += this.enchantSelectors.render(context, entry, ALL_ENCHANTS, module.itemRegistry::notifyChanged, x, cy, w, y, h, alpha, false) + 4.0F;
      } else {
         this.sectionLabel(context, x, cy, w, "Select Enchantments", entry.getEnchantments().size() + " / 40", alpha);
         cy += 10.0F;
         this.searchField(context, this.enchantSearch, x, cy, w, alpha);
         cy += 14.0F;
         this.enchantListX = x - 2.5F;
         this.enchantListY = cy;
         this.enchantListW = w + 5.0F;
         this.enchantListH = 50.0F;
         this.enchantList(context, module, entry, this.enchantSearch.getText(), false, this.enchantScroll, x - 2.5F, cy, w + 5.0F, this.enchantListH, alpha);
         cy += this.enchantListH + 7.0F;
         this.sectionLabel(context, x, cy, w, "Banned Enchants", entry.getBannedEnchantsList().size() + " / 40", alpha);
         cy += 10.0F;
         this.searchField(context, this.bannedSearch, x, cy, w, alpha);
         cy += 14.0F;
         this.bannedListX = x - 2.5F;
         this.bannedListY = cy;
         this.bannedListW = w + 5.0F;
         this.bannedListH = 50.0F;
         this.enchantList(context, module, entry, this.bannedSearch.getText(), true, this.bannedScroll, x - 2.5F, cy, w + 5.0F, this.bannedListH, alpha);
         cy += this.bannedListH + 4.0F;
      }

      this.divider(context, x, cy, w, alpha);
      cy += 6.0F;
      cy = this.autoCfgOverrides(context, module, entry, x, cy, w, alpha);
      ScissorUtility.pop();
      this.editScroll.setMax(Math.min(0.0, (double)(h - (cy - contentY))));
      this.editScroll.update();
   }

   private float editorInfo(UIContext context, PriceEntry entry, float x, float y, float w, float alpha) {
      ItemStack icon = this.iconStack(entry);
      if (icon != null && !icon.isEmpty()) {
         context.drawItem(icon, x - 1.5F, y - 2.0F, 0.75F);
      }

      Font nameFont = Fonts.SEMIBOLD.getFont(6.5F);
      context.drawText(
         nameFont,
         this.trim(this.displayName(entry), nameFont, w - 16.0F),
         x + 13.0F,
         y + 1.0F,
         this.WHITE_75.withAlpha(255.0F * (this.clickSysStyle ? 1.0F : 0.75F) * alpha)
      );
      y += 14.0F;
      Font label = Fonts.MEDIUM.getFont(6.0F);
      Font value = Fonts.SEMIBOLD.getFont(6.2F);
      context.drawText(label, Localizator.translate("Material"), x, y, this.WHITE_25.withAlpha(255.0F * (this.clickSysStyle ? 0.55F : 0.25F) * alpha));
      context.drawText(
         value,
         this.trim(entry.getMaterial() != null ? entry.getMaterial() : "air", value, w * 0.44F),
         x,
         y + 7.0F,
         this.WHITE_50.withAlpha(255.0F * (this.clickSysStyle ? 0.7F : 0.5F) * alpha)
      );
      context.drawText(label, Localizator.translate("Lore"), x + w * 0.5F, y, this.WHITE_25.withAlpha(255.0F * (this.clickSysStyle ? 0.55F : 0.25F) * alpha));
      String lore = entry.getLore() != null && !entry.getLore().isBlank() ? ItemStackExtractor.toReadablePlain(entry.getLore()) : "No lore";
      context.drawText(
         value, this.trim(lore, value, w * 0.45F), x + w * 0.5F, y + 7.0F, this.WHITE_50.withAlpha(255.0F * (this.clickSysStyle ? 0.7F : 0.5F) * alpha)
      );
      y += 19.0F;
      this.divider(context, x, y, w, alpha);
      return y + 5.0F;
   }

   private float editorField(UIContext context, TextField field, String label, float x, float y, float w, float alpha) {
      Font labelFont = Fonts.MEDIUM.getFont(6.0F);
      context.drawText(labelFont, Localizator.translate(label), x + 1.0F, y, this.WHITE_50.withAlpha(255.0F * (this.clickSysStyle ? 0.7F : 0.5F) * alpha));
      y += 8.0F;
      this.textInput(context, field, x, y, w, alpha);
      return y + 15.0F;
   }

   private float editorFieldPair(
      UIContext context, TextField left, String leftLabel, TextField right, String rightLabel, float x, float y, float colW, float alpha
   ) {
      Font labelFont = Fonts.MEDIUM.getFont(6.0F);
      context.drawText(labelFont, Localizator.translate(leftLabel), x + 1.0F, y, this.WHITE_50.withAlpha(255.0F * (this.clickSysStyle ? 0.7F : 0.5F) * alpha));
      context.drawText(
         labelFont, Localizator.translate(rightLabel), x + colW + 7.0F, y, this.WHITE_50.withAlpha(255.0F * (this.clickSysStyle ? 0.7F : 0.5F) * alpha)
      );
      y += 8.0F;
      this.textInput(context, left, x, y, colW, alpha);
      this.textInput(context, right, x + colW + 6.0F, y, colW, alpha);
      return y + 15.0F;
   }

   private void textInput(UIContext context, TextField field, float x, float y, float w, float alpha) {
      float h = 12.0F;
      if (this.clickSysStyle) {
         this.controls.field(context, field, x - 2.5F, y, w + 4.0F, h, alpha);
      } else {
         context.drawRoundedRect(x - 2.5F, y, w + 4.0F, h, BorderRadius.all(4.0F), this.SUB_FILL.withAlpha(this.SUB_FILL.getAlpha() * alpha));
         context.drawRoundedBorder(x - 2.5F, y, w + 4.0F, h, 0.05F, BorderRadius.all(4.0F), this.SUB_BORDER.withAlpha(this.SUB_BORDER.getAlpha() * alpha));
      }

      field.setAlpha(alpha);
      field.setTextColor(this.WHITE_75);
      field.setPreview(field == this.bannedLoreField ? "Otrucie; Spowolnienie" : "Enter text");
      field.set(x - 0.5F, y, w - 2.0F, h);
      field.render(context);
   }

   private void enchantList(
      UIContext context,
      AutoMarket module,
      PriceEntry entry,
      String query,
      boolean banned,
      ScrollHandler scroll,
      float x,
      float y,
      float w,
      float h,
      float alpha
   ) {
      context.drawRoundedRect(x, y, w, h, BorderRadius.all(5.0F), this.SUB_FILL.withAlpha(this.SUB_FILL.getAlpha() * alpha));
      context.drawRoundedBorder(x, y, w, h, 0.05F, BorderRadius.all(5.0F), this.SUB_BORDER.withAlpha(this.SUB_BORDER.getAlpha() * alpha));
      List<String> shown = this.filteredEnchants(query);
      float rowH = 7.5F;
      float scrollY = (float)scroll.getValue();
      ScissorUtility.push(context.getMatrices(), x, y, w, h);
      Font ef = Fonts.MEDIUM.getFont(6.5F);
      float ey = y + 5.0F;

      for (int i = 0; i < shown.size(); i++) {
         String enchant = shown.get(i);
         float rowY = ey + i * rowH - scrollY;
         if (!(rowY + rowH < y) && !(rowY > y + h)) {
            boolean selected = banned ? entry.getBannedEnchantsList().contains(enchant) : entry.getEnchantments().containsKey(enchant);
            ColorRGBA color = selected ? this.accent() : this.WHITE_50;
            context.drawText(ef, enchant, x + 5.5F, rowY - 1.5F, color.withAlpha((selected ? 255.0F : 127.5F) * alpha));
            this.addHit(x, rowY - 3.0F, w, rowH, () -> {
               if (banned) {
                  this.toggleBannedEnchant(module, enchant);
               } else {
                  this.toggleRequiredEnchant(module, enchant);
               }
            });
         }
      }

      ScissorUtility.pop();
      float contentH = shown.size() * rowH + 8.0F;
      scroll.setMax(Math.min(0.0, (double)(h - contentH)));
      scroll.update();
      if (contentH > h) {
         float trackH = h - 6.0F;
         float sbW = 1.5F;
         float sbX = x + w - sbW - 4.0F;
         float thumbH = Math.max(12.0F, trackH * h / contentH);
         float maxScroll = Math.max(1.0F, contentH - h);
         float thumbY = y + 3.0F + (trackH - thumbH) * ((float)scroll.getValue() / maxScroll);
         context.drawRoundedRect(
            sbX,
            y + 3.0F,
            sbW,
            trackH,
            BorderRadius.all(sbW / 2.0F),
            (this.clickSysStyle ? this.SUB_BORDER : new ColorRGBA(255.0F, 255.0F, 255.0F, 15.299999F)).withAlpha(15.299999F * alpha)
         );
         context.drawRoundedRect(
            sbX, thumbY, sbW, thumbH, BorderRadius.all(sbW / 2.0F), this.WHITE_25.withAlpha(255.0F * (this.clickSysStyle ? 0.55F : 0.25F) * alpha)
         );
      }
   }

   private void renderSettings(UIContext context, AutoMarket module, float x, float y, float w, float h, float alpha) {
      float cx = x + 8.0F;
      float cw = w - 16.0F;
      float cy = this.header(context, x, y, w, '5', "Settings", alpha, 11.0F, 9.0F);
      this.settingsPanelX = x;
      this.settingsPanelY = y;
      this.settingsPanelW = w;
      this.settingsPanelH = h;
      this.divider(context, cx, cy, cw, alpha);
      float contentTop = cy + 6.0F;
      float contentBottom = y + h - 8.0F;
      float contentH = 0.0F;
      boolean showMineStarSlots = module != null && module.minestarMode.isEnabled();
      boolean showLoginFields = module != null && module.nonPremium.isSelected();
      this.syncSettingsFields(module);
      contentH += this.serverSelector.height(module, cw, this.clickSysStyle);
      contentH += 12.0F;
      contentH += 12.0F;
      contentH += 12.0F;
      contentH += 12.0F;
      contentH += 14.0F;
      contentH += 48.0F;
      contentH += 9.0F;
      contentH += 190.0F;
      if (showMineStarSlots) {
         contentH += 38.0F;
      }

      contentH += 9.0F;
      contentH += 140.0F;
      if (showLoginFields) {
         contentH += 40.0F;
      }

      contentH += 28.0F;
      float viewH = Math.max(0.0F, contentBottom - contentTop);
      this.settingsScroll.setMax(Math.min(0.0, (double)(viewH - contentH)));
      this.settingsScroll.update();
      float scrollY = (float)this.settingsScroll.getValue();
      cy = contentTop - scrollY;
      ScissorUtility.push(context.getMatrices(), x, contentTop - 2.0F, w, viewH + 2.0F);
      cy += this.serverSelector.render(context, module, cx, cy, cw, contentTop, contentBottom, alpha, this.clickSysStyle);
      boolean autoReconnect = module != null && module.autoReconnect.isEnabled();
      this.toggleRow(context, cx, cy, cw, "Auto Reconnect", null, autoReconnect, alpha);
      this.addHit(cx, cy - 2.0F, cw, 12.0F, () -> {
         if (module != null) {
            module.autoReconnect.toggle();
         }
      });
      cy += 12.0F;
      boolean autoJump = module != null && module.autoJump.isEnabled();
      this.toggleRow(context, cx, cy, cw, "Auto Jump", null, autoJump, alpha);
      this.addHit(cx, cy - 2.0F, cw, 12.0F, () -> {
         if (module != null) {
            module.autoJump.toggle();
         }
      });
      cy += 12.0F;
      boolean fastPackets = module != null && module.fastPackets.isEnabled();
      this.toggleRow(context, cx, cy, cw, "Fast reaction", "(packets)", fastPackets, alpha);
      this.addHit(cx, cy - 2.0F, cw, 12.0F, () -> {
         if (module != null) {
            module.fastPackets.toggle();
         }
      });
      cy += 12.0F;
      boolean blankScreen = module != null && module.blankScreen.isEnabled();
      this.toggleRow(context, cx, cy, cw, "modules.settings.auto_market.blank_screen", "(FPS)", blankScreen, alpha);
      this.addHit(cx, cy - 2.0F, cw, 12.0F, () -> {
         if (module != null) {
            module.blankScreen.toggle();
         }
      });
      cy += 12.0F;
      boolean diagnostics = module != null && module.debugScreenInfo.isEnabled();
      this.toggleRow(context, cx, cy, cw, "Diagnostics", "(action bar)", diagnostics, alpha);
      this.addHit(cx, cy - 2.0F, cw, 12.0F, () -> {
         if (module != null) {
            module.debugScreenInfo.toggle();
         }
      });
      cy += 12.0F;
      boolean autoRepair = module != null && module.autoRepair.isEnabled();
      this.toggleRow(context, cx, cy, cw, "Auto Repair", null, autoRepair, alpha);
      this.addHit(cx, cy - 2.0F, cw, 12.0F, () -> {
         if (module != null) {
            module.autoRepair.toggle();
         }
      });
      cy += 14.0F;
      this.divider(context, cx, cy, cw, alpha);
      cy += 8.0F;
      if (this.clickSysStyle) {
         boolean unit = module == null || module.unitModeVal.isSelected();
         float selectorY = this.controls.priceMode(context, cx, cy, cw, unit, alpha);
         this.addHit(cx, selectorY, cw / 2.0F, 16.0F, () -> {
            if (module != null) {
               module.unitModeGlobal.setValue(module.unitModeVal);
            }
         });
         this.addHit(cx + cw / 2.0F, selectorY, cw / 2.0F, 16.0F, () -> {
            if (module != null) {
               module.unitModeGlobal.setValue(module.sumModeVal);
            }
         });
         cy += 39.0F;
      } else {
         Font lbl = Fonts.SEMIBOLD.getFont(7.0F);
         context.drawText(lbl, Localizator.translate("Price Mode"), cx + 2.0F, cy, this.WHITE_50.withAlpha(255.0F * (this.clickSysStyle ? 0.7F : 0.5F) * alpha));
         cy += 9.0F;
         float pmH = 22.0F;
         context.drawRoundedRect(
            cx,
            cy,
            cw,
            pmH,
            BorderRadius.all(5.0F),
            (this.clickSysStyle ? this.SUB_FILL : new ColorRGBA(10.0F, 10.0F, 10.0F, 89.25F)).withAlpha(63.75F * alpha)
         );
         context.drawRoundedBorder(cx, cy, cw, pmH, 0.05F, BorderRadius.all(5.0F), this.SUB_BORDER.withAlpha(this.SUB_BORDER.getAlpha() * alpha));
         Font pmf = Fonts.SEMIBOLD.getFont(6.5F);
         boolean unit = module == null || module.unitModeVal.isSelected();
         context.drawText(
            pmf, Localizator.translate("Unit"), cx + 5.0F, cy + 5.0F, (unit ? this.accent() : this.WHITE_50).withAlpha((unit ? 255.0F : 127.5F) * alpha)
         );
         context.drawText(
            pmf, Localizator.translate("Sum"), cx + 5.0F, cy + 13.0F, (!unit ? this.accent() : this.WHITE_50).withAlpha((!unit ? 255.0F : 127.5F) * alpha)
         );
         this.addHit(cx, cy, cw, pmH / 2.0F, () -> {
            if (module != null) {
               module.unitModeGlobal.setValue(module.unitModeVal);
            }
         });
         this.addHit(cx, cy + pmH / 2.0F, cw, pmH / 2.0F, () -> {
            if (module != null) {
               module.unitModeGlobal.setValue(module.sumModeVal);
            }
         });
         cy += pmH + 8.0F;
      }

      this.divider(context, cx, cy, cw, alpha);
      cy += 8.0F;
      if (module != null) {
         this.syncSlider(this.refreshSlider, module.refreshRate);
         this.refreshSlider.render(context, cx, cy, cw, alpha);
         cy += 19.0F;
         this.syncSlider(this.confirmSlider, module.confirmDelay);
         this.confirmSlider.render(context, cx, cy, cw, alpha);
         cy += 19.0F;
         this.syncSlider(this.restartSlider, module.restartDelay);
         this.restartSlider.render(context, cx, cy, cw, alpha);
         cy += 19.0F;
         this.syncSlider(this.sellIntervalSlider, module.sellInterval);
         this.sellIntervalSlider.render(context, cx, cy, cw, alpha);
         cy += 19.0F;
         this.syncSlider(this.sellTaxSlider, module.sellTax);
         this.sellTaxSlider.render(context, cx, cy, cw, alpha);
         cy += 19.0F;
         this.syncSlider(this.reconnectDelaySlider, module.reconnectDelay);
         this.reconnectDelaySlider.render(context, cx, cy, cw, alpha);
         cy += 19.0F;
         this.syncSlider(this.confirmSlotSlider, module.confirmSlotSetting);
         this.confirmSlotSlider.render(context, cx, cy, cw, alpha);
         cy += 19.0F;
         this.syncSlider(this.sortingSlotSlider, module.sortingSlotSetting);
         this.sortingSlotSlider.render(context, cx, cy, cw, alpha);
         cy += 19.0F;
         this.syncSlider(this.refreshSlotSlider, module.refreshSlotSetting);
         this.refreshSlotSlider.render(context, cx, cy, cw, alpha);
         cy += 19.0F;
         this.syncSlider(this.nextPageSlotSlider, module.nextPageSlotSetting);
         this.nextPageSlotSlider.render(context, cx, cy, cw, alpha);
         cy += 19.0F;
         if (module.minestarMode.isEnabled()) {
            this.syncSlider(this.minestarNextSlotSlider, module.minestarNextSlot);
            this.minestarNextSlotSlider.render(context, cx, cy, cw, alpha);
            cy += 19.0F;
            this.syncSlider(this.minestarPrevSlotSlider, module.minestarPrevSlot);
            this.minestarPrevSlotSlider.render(context, cx, cy, cw, alpha);
            cy += 19.0F;
         }

         this.divider(context, cx, cy, cw, alpha);
         cy += 8.0F;
         cy = this.editorField(context, this.marketCommandField, "Market Command", cx, cy, cw, alpha);
         cy = this.editorField(context, this.customTitleField, "Custom Title", cx, cy, cw, alpha);
         cy = this.editorField(context, this.sellCommandField, "Sell Command", cx, cy, cw, alpha);
         cy = this.editorField(context, this.loreRegexField, "Lore Regex", cx, cy, cw, alpha);
         cy = this.editorField(context, this.sellerRegexField, "Seller Regex", cx, cy, cw, alpha);
         cy = this.editorField(context, this.confirmItemField, "Confirm Item", cx, cy, cw, alpha);
         cy = this.editorField(context, this.sortingKeywordField, "Sorting Keyword", cx, cy, cw, alpha);
         if (module.nonPremium.isSelected()) {
            cy = this.editorField(context, this.passwordField, "Login Password", cx, cy, cw, alpha);
            cy = this.editorField(context, this.loginCommandField, "Login Command", cx, cy, cw, alpha);
         }
      }

      ScissorUtility.pop();
   }

   private void divider(UIContext context, float x, float y, float w, float alpha) {
      context.drawRect(x, y, w, 1.0F, (this.clickSysStyle ? this.SUB_BORDER : new ColorRGBA(255.0F, 255.0F, 255.0F, 15.299999F)).withAlpha(15.299999F * alpha));
   }

   private float header(UIContext context, float x, float y, float w, char icon, String title, float alpha, float iconSize, float fontSize) {
      float hy = y + 8.0F;
      Font font = Fonts.SEMIBOLD.getFont(fontSize);
      float lineH = Math.max(iconSize, font.height());
      if (this.clickSysStyle) {
         CategoryType type = icon == '!' ? CategoryType.RACK : (icon == '5' ? CategoryType.SETTINGS : CategoryType.BOLT);
         AutoMarketControls.icon(context, type, x + 8.0F, hy + (lineH - iconSize) / 2.0F, iconSize, this.accent().getRGB(), alpha);
      } else {
         context.drawIcon(Fonts.ICONS, icon, x + 8.0F, hy + (lineH - iconSize) / 2.0F, iconSize, this.accent().withAlpha(255.0F * alpha));
      }

      context.drawText(
         font,
         Localizator.translate(title),
         x + 8.0F + iconSize + 3.0F,
         hy + (lineH - font.height()) / 2.0F,
         (this.clickSysStyle && ClickGuiV2Theme.active() ? ClickGuiV2Theme.current().text : ColorRGBA.WHITE).withAlpha(255.0F * alpha)
      );
      return hy + lineH + 6.0F;
   }

   private void searchField(UIContext context, TextField field, float x, float y, float w, float alpha) {
      float fh = 12.0F;
      if (this.clickSysStyle) {
         this.controls.field(context, field, x - 2.5F, y, w + 4.0F, fh, alpha);
      } else {
         context.drawRoundedRect(x - 2.5F, y, w + 4.0F, fh, BorderRadius.all(4.0F), this.SUB_FILL.withAlpha(this.SUB_FILL.getAlpha() * alpha));
         context.drawRoundedBorder(x - 2.5F, y, w + 4.0F, fh, 0.05F, BorderRadius.all(4.0F), this.SUB_BORDER.withAlpha(this.SUB_BORDER.getAlpha() * alpha));
      }

      field.setAlpha(alpha);
      field.setTextColor(this.WHITE_75);
      field.setPreview(Localizator.translate("Search..."));
      field.set(x - 0.5F, y, w - 10.0F, fh);
      field.render(context);
      if (this.clickSysStyle) {
         AutoMarketControls.icon(context, CategoryType.SEARCH, x + w - 9.0F, y + 2.5F, 7.0F, this.WHITE_50.mulAlpha(0.7F).getRGB(), alpha);
      } else {
         context.drawIcon(
            Fonts.ICONS,
            'v',
            x + w - 9.0F,
            y + (fh - 5.5F) / 2.0F - 1.25F,
            7.5F,
            this.WHITE_25.withAlpha(255.0F * (this.clickSysStyle ? 0.55F : 0.25F) * alpha)
         );
      }
   }

   private void toggleRow(UIContext context, float x, float y, float w, String name, String hint, boolean on, float alpha) {
      Font font = Fonts.SEMIBOLD.getFont(7.0F);
      float centerY = y + 4.0F;
      if (this.clickSysStyle) {
         AutoMarketControls.icon(context, CategoryType.SETTING_CHECKBOX, x, centerY - 3.5F, 7.0F, this.WHITE_50.mulAlpha(0.7F).getRGB(), alpha);
      }

      context.drawText(
         font,
         Localizator.translate(name),
         x + (this.clickSysStyle ? 10 : 0),
         centerY - font.height() / 2.0F,
         this.WHITE_75.withAlpha(255.0F * (this.clickSysStyle ? 1.0F : 0.75F) * alpha)
      );
      if (hint != null) {
         Font hintFont = Fonts.MEDIUM.getFont(6.5F);
         float hx = x + (this.clickSysStyle ? 10 : 0) + font.width(Localizator.translate(name)) + 3.0F;
         context.drawText(
            hintFont,
            Localizator.translate(hint),
            hx,
            centerY - hintFont.height() / 2.0F,
            this.WHITE_25.withAlpha(255.0F * (this.clickSysStyle ? 0.55F : 0.25F) * alpha)
         );
      }

      this.miniToggle(context, name, x + w - 13.0F, centerY, on, alpha);
   }

   private float autoCfgOverrides(UIContext context, AutoMarket module, PriceEntry entry, float x, float y, float w, float alpha) {
      this.sectionLabel(context, x, y, w, "AutoCFG per item", this.autoCfgSummary(entry), alpha);
      y += 12.0F;
      this.autoCfgSliderEntry = entry;
      this.toggleRow(context, x, y, w, "Override Buy Margin", this.marginText(entry.getAutoCfgBuyMarginOverride()), entry.isAutoCfgBuyMarginEnabled(), alpha);
      this.addHit(x, y - 2.0F, w, 12.0F, () -> {
         entry.setAutoCfgBuyMarginEnabled(!entry.isAutoCfgBuyMarginEnabled());
         this.saveAutoCfgOverrides(module);
      });
      y += 12.0F;
      if (entry.isAutoCfgBuyMarginEnabled()) {
         if (!this.autoCfgBuyMarginSlider.isDragging()) {
            this.autoCfgBuyMarginSlider.setValue(entry.getAutoCfgBuyMarginOverride());
         }

         y = this.autoCfgBuyMarginSlider.render(context, x + 6.0F, y + 2.0F, w - 12.0F, alpha) + 5.0F;
      }

      this.toggleRow(context, x, y, w, "Don't exceed base buy", null, entry.isAutoCfgCapBuy(), alpha);
      this.addHit(x, y - 2.0F, w, 12.0F, () -> {
         entry.setAutoCfgCapBuy(!entry.isAutoCfgCapBuy());
         this.saveAutoCfgOverrides(module);
      });
      y += 12.0F;
      this.toggleRow(context, x, y, w, "Override Sell Margin", this.marginText(entry.getAutoCfgSellMarginOverride()), entry.isAutoCfgSellMarginEnabled(), alpha);
      this.addHit(x, y - 2.0F, w, 12.0F, () -> {
         entry.setAutoCfgSellMarginEnabled(!entry.isAutoCfgSellMarginEnabled());
         this.saveAutoCfgOverrides(module);
      });
      y += 12.0F;
      if (entry.isAutoCfgSellMarginEnabled()) {
         if (!this.autoCfgSellMarginSlider.isDragging()) {
            this.autoCfgSellMarginSlider.setValue(entry.getAutoCfgSellMarginOverride());
         }

         y = this.autoCfgSellMarginSlider.render(context, x + 6.0F, y + 2.0F, w - 12.0F, alpha) + 5.0F;
      }

      this.toggleRow(context, x, y, w, "Don't exceed base sell", null, entry.isAutoCfgCapSell(), alpha);
      this.addHit(x, y - 2.0F, w, 12.0F, () -> {
         entry.setAutoCfgCapSell(!entry.isAutoCfgCapSell());
         this.saveAutoCfgOverrides(module);
      });
      return y + 13.0F;
   }

   private String autoCfgSummary(PriceEntry entry) {
      int count = 0;
      if (entry.isAutoCfgBuyMarginEnabled()) {
         count++;
      }

      if (entry.isAutoCfgCapBuy()) {
         count++;
      }

      if (entry.isAutoCfgSellMarginEnabled()) {
         count++;
      }

      if (entry.isAutoCfgCapSell()) {
         count++;
      }

      return count == 0 ? "Default" : count + " active";
   }

   private String marginText(double value) {
      return String.format(Locale.US, "%.0f%%", value);
   }

   private void miniToggle(UIContext context, Object key, float x, float centerY, boolean on, float alpha) {
      if (this.clickSysStyle) {
         this.controls.checkbox(context, key, x, centerY, on, alpha);
      } else {
         float tw = 12.0F;
         float th = 7.0F;
         float knob = 4.5F;
         float y = centerY - th / 2.0F;
         ColorRGBA bg = on ? this.accent() : (this.clickSysStyle ? this.SUB_BORDER : new ColorRGBA(255.0F, 255.0F, 255.0F, 38.25F));
         context.drawRoundedRect(x, y, tw, th, BorderRadius.all(th / 3.0F), bg.withAlpha(bg.getAlpha() * alpha));
         float t = on ? 1.0F : 0.0F;
         float knobX = x + 1.5F + (tw - knob - 3.0F) * t;
         float knobY = y + (th - knob) / 2.0F;
         ColorRGBA knobColor = on ? ColorRGBA.WHITE : this.WHITE_25;
         context.drawRoundedRect(knobX, knobY, knob, knob, BorderRadius.all(knob / 2.0F), knobColor.withAlpha(knobColor.getAlpha() * alpha));
      }
   }

   private void sectionLabel(UIContext context, float x, float y, float w, String name, String right, float alpha) {
      Font font = Fonts.SEMIBOLD.getFont(7.0F);
      context.drawText(font, Localizator.translate(name), x, y, this.WHITE_50.withAlpha(255.0F * (this.clickSysStyle ? 0.7F : 0.5F) * alpha));
      context.drawRightText(font, right, x + w, y, this.WHITE_25.withAlpha(255.0F * (this.clickSysStyle ? 0.55F : 0.25F) * alpha));
   }

   private void panel(UIContext context, float px, float py, float pw, float ph, float alpha) {
      BorderRadius r = BorderRadius.all(8.0F);
      if (this.clickSysStyle && ClickGuiV2Theme.active()) {
         ClickGuiV2Theme theme = ClickGuiV2Theme.current();
         context.drawRoundedRect(px, py, pw, ph, r, theme.surface.mulAlpha(alpha));
         context.drawRoundedBorder(px, py, pw, ph, 0.5F, r, theme.border.mulAlpha(alpha));
      } else {
         if (Interface.blurGui()) {
            context.drawBlurredRect(px, py, pw, ph, 12.0F, 2.0F, r, PANEL_GLASS.withAlpha(PANEL_GLASS.getAlpha() * alpha));
         }

         context.drawRoundedRect(px, py, pw, ph, r, PANEL_TINT.withAlpha(PANEL_TINT.getAlpha() * alpha));
         context.drawRoundedRect(px, py, pw, ph, r, PANEL_FILL.withAlpha(PANEL_FILL.getAlpha() * alpha));
         context.drawRoundedBorder(px, py, pw, ph, 0.05F, r, PANEL_BORDER.withAlpha(PANEL_BORDER.getAlpha() * alpha));
      }
   }

   public boolean handleClick(double mouseX, double mouseY) {
      if (this.serverSelector.click(mouseX, mouseY)) {
         this.unfocusAllTextFields();
         this.unfocusAllSliders();
         return true;
      } else if (this.clickSysStyle && this.enchantSelectors.click(mouseX, mouseY)) {
         this.unfocusAllTextFields();
         this.unfocusAllSliders();
         return true;
      } else {
         this.unfocusAllTextFields();
         this.unfocusAllSliders();
         this.marketSearch.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
         this.enchantSearch.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
         this.bannedSearch.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
         this.marketCommandField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
         this.customTitleField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
         this.sellCommandField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
         this.loreRegexField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
         this.sellerRegexField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
         this.confirmItemField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
         this.sortingKeywordField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
         this.passwordField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
         this.loginCommandField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
         if (this.editMode) {
            this.nameField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
            this.materialField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
            this.loreField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
            this.bannedLoreField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
            this.maxBuyField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
            this.minBuyField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
            this.sellPriceField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
            this.minSellField.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
         }

         if (this.anySearchFocused()) {
            return true;
         } else if (this.handleSliderClick(mouseX, mouseY)) {
            return true;
         } else {
            for (AutoMarketContent.EntryHit hit : new ArrayList<>(this.entryHits)) {
               if (hit.containsToggle(mouseX, mouseY)) {
                  this.toggleEntry(hit.entry);
                  this.playMarketClick();
                  return true;
               }

               if (hit.containsRemove(mouseX, mouseY)) {
                  this.removeEntry(hit.entry);
                  this.playMarketClick();
                  return true;
               }

               if (hit.containsEdit(mouseX, mouseY)) {
                  this.selectedEntry = hit.entry;
                  this.editMode = true;
                  this.syncedEditorEntry = null;
                  this.playMarketClick();
                  return true;
               }

               if (hit.containsRow(mouseX, mouseY)) {
                  this.reorder.press(hit.entry, (float)mouseX, (float)mouseY, hit.rowY + 1.0F);
                  return true;
               }
            }

            for (AutoMarketContent.ActionHit hit : new ArrayList<>(this.actionHits)) {
               if (hit.contains(mouseX, mouseY)) {
                  hit.action.run();
                  this.playMarketClick();
                  return true;
               }
            }

            return false;
         }
      }
   }

   private void playMarketClick() {
      if (this.clickSysStyle) {
         ClickSysSounds.play(SoundEvent.CATEGORY_SWITCH);
      }
   }

   private void releaseEntry() {
      PriceEntry held = this.reorder.held();
      PriceEntry pressed = this.reorder.pressed();
      if (pressed != null) {
         this.playMarketClick();
         if (held != null) {
            AutoMarket module = this.module();
            if (module == null) {
               this.reorder.cancel();
            } else {
               boolean moved = this.reorder.drop(module.itemRegistry.getValue(), this.filteredEntries(module));
               if (this.reorder.settling()) {
                  this.scrollMarketTo(this.reorder.land(this.detailsAbove(this.filteredEntries(module), held)));
               }

               if (moved) {
                  module.itemRegistry.notifyChanged();
               }
            }
         } else {
            this.reorder.cancel();
            if (this.selectedEntry == pressed && !this.editMode) {
               this.selectedEntry = null;
            } else {
               this.selectedEntry = pressed;
               this.editMode = false;
            }
         }
      }
   }

   private static boolean mouseIsDown() {
      return mc == null || mc.getWindow() == null || GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), 0) == 1;
   }

   public void handleRelease() {
      this.releaseEntry();
      this.enchantSelectors.release();
      this.marketSearch.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.enchantSearch.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.bannedSearch.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.nameField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.materialField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.loreField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.bannedLoreField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.maxBuyField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.minBuyField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.sellPriceField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.minSellField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.marketCommandField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.customTitleField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.sellCommandField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.loreRegexField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.sellerRegexField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.confirmItemField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.sortingKeywordField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.passwordField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      this.loginCommandField.onMouseReleased(0.0, 0.0, MouseButton.LEFT);
      AutoMarket module = this.module();
      releaseSlider(this.refreshSlider, module != null ? module.refreshRate : null);
      releaseSlider(this.confirmSlider, module != null ? module.confirmDelay : null);
      releaseSlider(this.restartSlider, module != null ? module.restartDelay : null);
      releaseSlider(this.sellIntervalSlider, module != null ? module.sellInterval : null);
      releaseSlider(this.sellTaxSlider, module != null ? module.sellTax : null);
      releaseSlider(this.reconnectDelaySlider, module != null ? module.reconnectDelay : null);
      releaseSlider(this.confirmSlotSlider, module != null ? module.confirmSlotSetting : null);
      releaseSlider(this.sortingSlotSlider, module != null ? module.sortingSlotSetting : null);
      releaseSlider(this.refreshSlotSlider, module != null ? module.refreshSlotSetting : null);
      releaseSlider(this.nextPageSlotSlider, module != null ? module.nextPageSlotSetting : null);
      releaseSlider(this.minestarNextSlotSlider, module != null ? module.minestarNextSlot : null);
      releaseSlider(this.minestarPrevSlotSlider, module != null ? module.minestarPrevSlot : null);
      boolean minDaysWasDragging = this.minDaysSlider.isDragging();
      this.minDaysSlider.onRelease();
      if (minDaysWasDragging && this.minDaysSliderEntry != null) {
         int v = Math.round((float)this.minDaysSlider.getValue());
         this.minDaysSlider.setValue(v);
         this.minDaysSliderEntry.setMinDaysLeft(v <= 0 ? null : v);
         if (module != null) {
            module.itemRegistry.notifyChanged();
         }
      }

      boolean marginWasDragging = this.autoCfgBuyMarginSlider.isDragging() || this.autoCfgSellMarginSlider.isDragging();
      this.autoCfgBuyMarginSlider.onRelease();
      this.autoCfgSellMarginSlider.onRelease();
      if (marginWasDragging && this.autoCfgSliderEntry != null) {
         float buy = Math.round((float)this.autoCfgBuyMarginSlider.getValue());
         float sell = Math.round((float)this.autoCfgSellMarginSlider.getValue());
         this.autoCfgBuyMarginSlider.setValue(buy);
         this.autoCfgSellMarginSlider.setValue(sell);
         this.autoCfgSliderEntry.setAutoCfgBuyMarginOverride(buy);
         this.autoCfgSliderEntry.setAutoCfgSellMarginOverride(sell);
         AutoCFGOverridesManager.saveEntry(this.autoCfgSliderEntry);
         if (module != null) {
            module.itemRegistry.notifyChanged();
         }
      }
   }

   public boolean handleDrag(double mouseX, double mouseY) {
      if (this.reorder.pressed() != null) {
         this.reorder.drag((float)mouseX, (float)mouseY);
         return true;
      } else {
         return this.clickSysStyle && this.enchantSelectors.drag(mouseX, mouseY) ? true : this.handleSliderDrag(mouseX);
      }
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode == 256 && this.reorder.held() != null) {
         this.reorder.cancel();
         return true;
      } else if (this.clickSysStyle && this.enchantSelectors.keyPressed(keyCode, scanCode, modifiers)) {
         return true;
      } else if (this.handleSliderKey(keyCode)) {
         return true;
      } else if (!this.anySearchFocused()) {
         return false;
      } else if (keyCode == 256) {
         this.unfocusAllTextFields();
         return true;
      } else {
         this.marketSearch.onKeyPressed(keyCode, scanCode, modifiers);
         this.enchantSearch.onKeyPressed(keyCode, scanCode, modifiers);
         this.bannedSearch.onKeyPressed(keyCode, scanCode, modifiers);
         this.nameField.onKeyPressed(keyCode, scanCode, modifiers);
         this.materialField.onKeyPressed(keyCode, scanCode, modifiers);
         this.loreField.onKeyPressed(keyCode, scanCode, modifiers);
         this.bannedLoreField.onKeyPressed(keyCode, scanCode, modifiers);
         this.maxBuyField.onKeyPressed(keyCode, scanCode, modifiers);
         this.minBuyField.onKeyPressed(keyCode, scanCode, modifiers);
         this.sellPriceField.onKeyPressed(keyCode, scanCode, modifiers);
         this.minSellField.onKeyPressed(keyCode, scanCode, modifiers);
         this.marketCommandField.onKeyPressed(keyCode, scanCode, modifiers);
         this.customTitleField.onKeyPressed(keyCode, scanCode, modifiers);
         this.sellCommandField.onKeyPressed(keyCode, scanCode, modifiers);
         this.loreRegexField.onKeyPressed(keyCode, scanCode, modifiers);
         this.sellerRegexField.onKeyPressed(keyCode, scanCode, modifiers);
         this.confirmItemField.onKeyPressed(keyCode, scanCode, modifiers);
         this.sortingKeywordField.onKeyPressed(keyCode, scanCode, modifiers);
         this.passwordField.onKeyPressed(keyCode, scanCode, modifiers);
         this.loginCommandField.onKeyPressed(keyCode, scanCode, modifiers);
         this.commitEditorFields(this.module(), this.selectedEntry);
         this.commitSettingsFields(this.module());
         if (!this.anySearchFocused()) {
            GuiSaveBatch.textEditingFinished();
         }

         return true;
      }
   }

   public boolean charTyped(char chr, int modifiers) {
      if (this.clickSysStyle && this.enchantSelectors.charTyped(chr, modifiers)) {
         return true;
      } else {
         boolean handled = false;
         handled |= this.marketSearch.charTyped(chr, modifiers);
         handled |= this.enchantSearch.charTyped(chr, modifiers);
         handled |= this.bannedSearch.charTyped(chr, modifiers);
         handled |= this.nameField.charTyped(chr, modifiers);
         handled |= this.materialField.charTyped(chr, modifiers);
         handled |= this.loreField.charTyped(chr, modifiers);
         handled |= this.bannedLoreField.charTyped(chr, modifiers);
         handled |= this.maxBuyField.charTyped(chr, modifiers);
         handled |= this.minBuyField.charTyped(chr, modifiers);
         handled |= this.sellPriceField.charTyped(chr, modifiers);
         handled |= this.minSellField.charTyped(chr, modifiers);
         handled |= this.marketCommandField.charTyped(chr, modifiers);
         handled |= this.customTitleField.charTyped(chr, modifiers);
         handled |= this.sellCommandField.charTyped(chr, modifiers);
         handled |= this.loreRegexField.charTyped(chr, modifiers);
         handled |= this.sellerRegexField.charTyped(chr, modifiers);
         handled |= this.confirmItemField.charTyped(chr, modifiers);
         handled |= this.sortingKeywordField.charTyped(chr, modifiers);
         handled |= this.passwordField.charTyped(chr, modifiers);
         handled |= this.loginCommandField.charTyped(chr, modifiers);
         if (handled) {
            this.commitEditorFields(this.module(), this.selectedEntry);
            this.commitSettingsFields(this.module());
         }

         return handled;
      }
   }

   public boolean onScroll(double mouseX, double mouseY, double verticalAmount) {
      boolean handled = this.scrollContent(mouseX, mouseY, verticalAmount);
      if (handled && verticalAmount != 0.0 && this.clickSysStyle && !this.isAnySliderDragging()) {
         ClickSysSounds.scroll();
      }

      return handled;
   }

   private boolean scrollContent(double mouseX, double mouseY, double verticalAmount) {
      if (this.reorder.held() != null) {
         this.reorder.wheel((float)verticalAmount * -2.0F * 14.0F);
         return true;
      } else if (this.clickSysStyle && this.enchantSelectors.scroll(mouseX, mouseY, verticalAmount, !this.editMode)) {
         return true;
      } else if (this.isAnySliderDragging()) {
         return true;
      } else if (this.editMode && this.hover(mouseX, mouseY, this.editPanelX - 3.0F, this.editPanelY, this.editPanelW + 6.0F, this.editPanelH)) {
         if (this.hover(mouseX, mouseY, this.enchantListX, this.enchantListY, this.enchantListW, this.enchantListH)) {
            this.enchantScroll.scroll(verticalAmount);
         } else if (this.hover(mouseX, mouseY, this.bannedListX, this.bannedListY, this.bannedListW, this.bannedListH)) {
            this.bannedScroll.scroll(verticalAmount);
         } else {
            this.editScroll.scroll(verticalAmount);
         }

         return true;
      } else if (this.hover(mouseX, mouseY, this.enchantListX, this.enchantListY, this.enchantListW, this.enchantListH)) {
         this.enchantScroll.scroll(verticalAmount);
         return true;
      } else if (this.hover(mouseX, mouseY, this.bannedListX, this.bannedListY, this.bannedListW, this.bannedListH)) {
         this.bannedScroll.scroll(verticalAmount);
         return true;
      } else if (this.hover(mouseX, mouseY, this.marketListX, this.marketListY, this.marketListW, this.marketListH)) {
         this.marketScroll.scroll(verticalAmount);
         return true;
      } else if (this.hover(mouseX, mouseY, this.settingsPanelX, this.settingsPanelY, this.settingsPanelW, this.settingsPanelH)) {
         this.settingsScroll.scroll(verticalAmount);
         return true;
      } else {
         return false;
      }
   }

   private boolean anySearchFocused() {
      return this.marketSearch.isFocused()
         || this.enchantSearch.isFocused()
         || this.bannedSearch.isFocused()
         || this.editMode
            && (
               this.nameField.isFocused()
                  || this.materialField.isFocused()
                  || this.loreField.isFocused()
                  || this.bannedLoreField.isFocused()
                  || this.maxBuyField.isFocused()
                  || this.minBuyField.isFocused()
                  || this.sellPriceField.isFocused()
                  || this.minSellField.isFocused()
            )
         || this.marketCommandField.isFocused()
         || this.customTitleField.isFocused()
         || this.sellCommandField.isFocused()
         || this.loreRegexField.isFocused()
         || this.sellerRegexField.isFocused()
         || this.confirmItemField.isFocused()
         || this.sortingKeywordField.isFocused()
         || this.passwordField.isFocused()
         || this.loginCommandField.isFocused();
   }

   private AutoMarket module() {
      try {
         return BKClientInit.getInstance().getModuleManager().getModule(AutoMarket.class);
      } catch (Exception var2) {
         return null;
      }
   }

   private void ensureSelected(AutoMarket module) {
      if (module == null) {
         this.selectedEntry = null;
      } else {
         List<PriceEntry> entries = module.itemRegistry.getValue();
         if (this.selectedEntry == null || !entries.contains(this.selectedEntry)) {
            this.selectedEntry = null;
            this.editMode = false;
         }
      }
   }

   private void syncEditorFields(PriceEntry entry) {
      if (entry != null && this.syncedEditorEntry != entry) {
         this.syncedEditorEntry = entry;
         this.editScroll.reset();
         this.enchantScroll.reset();
         this.bannedScroll.reset();
         this.syncedEditorNameText = entry.getName() != null ? ItemStackExtractor.toEditableLegacy(entry.getName()) : "";
         this.nameField.setText(this.syncedEditorNameText);
         this.materialField.setText(entry.getMaterial() != null ? entry.getMaterial() : "");
         this.syncedEditorLoreText = entry.getLore() != null ? ItemStackExtractor.toEditableLore(entry.getLore()) : "";
         this.loreField.setText(this.syncedEditorLoreText);
         this.loreField.scrollToEndAnimated();
         this.bannedLoreField.setText(entry.getBannedLore());
         this.maxBuyField.setText(this.numberText(entry.getMaxPrice()));
         this.minBuyField.setText(String.valueOf(entry.getMinBuyCount()));
         this.sellPriceField.setText(this.numberText(entry.getSellPrice()));
         this.minSellField.setText(String.valueOf(entry.getMinSellCount()));
         this.unfocusEditorFields();
      }
   }

   private void commitEditorFields(AutoMarket module, PriceEntry entry) {
      if (module != null && entry != null && entry == this.syncedEditorEntry && this.editMode) {
         boolean changed = false;
         String nameText = this.nameField.getText();
         if (this.nameField.isFocused() && !Objects.equals(this.syncedEditorNameText, nameText)) {
            String name = ItemStackExtractor.fromEditableLegacy(nameText);
            if (!Objects.equals(entry.getName(), name)) {
               entry.setName(name);
               changed = true;
            }

            this.syncedEditorNameText = nameText;
         }

         String material = this.materialField.getText();
         if (this.materialField.isFocused() && !Objects.equals(entry.getMaterial(), material)) {
            entry.setMaterial(material);
            entry.setCachedIconStack(null);
            changed = true;
         }

         String loreText = this.loreField.getText();
         if (this.loreField.isFocused() && !Objects.equals(this.syncedEditorLoreText, loreText)) {
            String lore = this.normalizeLore(ItemStackExtractor.fromEditableLore(loreText));
            if (!Objects.equals(entry.getLore(), lore)) {
               entry.setLore(lore);
               changed = true;
            }

            this.syncedEditorLoreText = loreText;
         }

         String bannedLore = this.bannedLoreField.getText();
         if (this.bannedLoreField.isFocused() && !Objects.equals(entry.getBannedLore(), bannedLore)) {
            entry.setBannedLore(bannedLore);
            changed = true;
         }

         Double maxBuy = this.parseDouble(this.maxBuyField.getText());
         if (this.maxBuyField.isFocused() && maxBuy != null && entry.getMaxPrice() != maxBuy) {
            entry.setMaxPrice(maxBuy);
            changed = true;
         }

         Integer minBuy = this.parseInt(this.minBuyField.getText());
         if (this.minBuyField.isFocused() && minBuy != null && entry.getMinBuyCount() != minBuy) {
            entry.setMinBuyCount(minBuy);
            changed = true;
         }

         Double sellPrice = this.parseDouble(this.sellPriceField.getText());
         if (this.sellPriceField.isFocused() && sellPrice != null && entry.getSellPrice() != sellPrice) {
            entry.setSellPrice(sellPrice);
            changed = true;
         }

         Integer minSell = this.parseInt(this.minSellField.getText());
         if (this.minSellField.isFocused() && minSell != null && entry.getMinSellCount() != minSell) {
            entry.setMinSellCount(minSell);
            changed = true;
         }

         if (changed) {
            GuiSaveBatch.textEdited();
            module.itemRegistry.notifyChanged();
         }
      }
   }

   private void saveAutoCfgOverrides(AutoMarket module) {
      if (module != null) {
         AutoCFGOverridesManager.save(module.itemRegistry.getValue());
         module.itemRegistry.notifyChanged();
      }
   }

   private void syncSettingsFields(AutoMarket module) {
      if (module == null) {
         this.syncedSettingsModule = null;
      } else {
         String profile = module.getActiveProfile();
         boolean force = this.syncedSettingsModule != module || !Objects.equals(this.syncedSettingsProfile, profile);
         if (force) {
            this.unfocusSettingsFields();
         }

         this.syncedSettingsProfile = profile;
         this.syncSettingField(this.marketCommandField, module.marketCommand, force);
         this.syncSettingField(this.customTitleField, module.customMarketTitle, force);
         this.syncSettingField(this.sellCommandField, module.sellCommand, force);
         this.syncSettingField(this.loreRegexField, module.loreRegex, force);
         this.syncSettingField(this.sellerRegexField, module.loreSellerRegex, force);
         this.syncSettingField(this.confirmItemField, module.confirmItemName, force);
         this.syncSettingField(this.sortingKeywordField, module.sortingKeyword, force);
         this.syncSettingField(this.passwordField, module.password, force);
         this.syncSettingField(this.loginCommandField, module.loginCommand, force);
         this.syncedSettingsModule = module;
      }
   }

   private void syncSettingField(TextField field, StringSetting setting, boolean force) {
      String value = setting.getText() == null ? "" : setting.getText();
      if ((force || !field.isFocused()) && !Objects.equals(field.getText(), value)) {
         field.setText(value);
      }
   }

   private void commitSettingsFields(AutoMarket module) {
      if (module != null && this.syncedSettingsModule == module && Objects.equals(this.syncedSettingsProfile, module.getActiveProfile())) {
         this.commitSettingField(this.marketCommandField, module.marketCommand);
         this.commitSettingField(this.customTitleField, module.customMarketTitle);
         this.commitSettingField(this.sellCommandField, module.sellCommand);
         this.commitSettingField(this.loreRegexField, module.loreRegex);
         this.commitSettingField(this.sellerRegexField, module.loreSellerRegex);
         this.commitSettingField(this.confirmItemField, module.confirmItemName);
         this.commitSettingField(this.sortingKeywordField, module.sortingKeyword);
         this.commitSettingField(this.passwordField, module.password);
         this.commitSettingField(this.loginCommandField, module.loginCommand);
      }
   }

   private void commitSettingField(TextField field, StringSetting setting) {
      if (field.isFocused() && !Objects.equals(setting.getText(), field.getText())) {
         GuiSaveBatch.textEdited();
         setting.setText(field.getText());
      }
   }

   private String normalizeLore(String text) {
      if (text != null && !text.isBlank()) {
         List<String> parts = new ArrayList<>();

         for (String part : text.split(";")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
               parts.add(trimmed);
            }
         }

         return String.join(";", parts);
      } else {
         return "";
      }
   }

   private Double parseDouble(String text) {
      if (text != null && !text.isBlank() && !text.equals("-") && !text.equals(".")) {
         try {
            return Double.parseDouble(text.replace(",", "."));
         } catch (NumberFormatException var3) {
            return null;
         }
      } else {
         return null;
      }
   }

   private Integer parseInt(String text) {
      Double value = this.parseDouble(text);
      return value == null ? null : Math.max(0, value.intValue());
   }

   private String numberText(double value) {
      return Math.floor(value) == value ? String.valueOf((long)value) : String.format(Locale.US, "%.2f", value);
   }

   private void unfocusEditorFields() {
      this.nameField.setFocused(false);
      this.materialField.setFocused(false);
      this.loreField.setFocused(false);
      this.bannedLoreField.setFocused(false);
      this.maxBuyField.setFocused(false);
      this.minBuyField.setFocused(false);
      this.sellPriceField.setFocused(false);
      this.minSellField.setFocused(false);
   }

   private void unfocusSettingsFields() {
      this.marketCommandField.setFocused(false);
      this.customTitleField.setFocused(false);
      this.sellCommandField.setFocused(false);
      this.loreRegexField.setFocused(false);
      this.sellerRegexField.setFocused(false);
      this.confirmItemField.setFocused(false);
      this.sortingKeywordField.setFocused(false);
      this.passwordField.setFocused(false);
      this.loginCommandField.setFocused(false);
   }

   private void unfocusAllTextFields() {
      if (this.anySearchFocused()) {
         GuiSaveBatch.textEditingFinished();
      }

      this.marketSearch.setFocused(false);
      this.enchantSearch.setFocused(false);
      this.bannedSearch.setFocused(false);
      this.unfocusEditorFields();
      this.unfocusSettingsFields();
   }

   private List<PriceEntry> filteredEntries(AutoMarket module) {
      if (module == null) {
         return List.of();
      } else {
         String query = this.marketSearch.getText();
         List<PriceEntry> out = new ArrayList<>();

         for (PriceEntry entry : new ArrayList<>(module.itemRegistry.getValue())) {
            if (MarketSearch.matches(this.displayName(entry), entry.getMaterial(), query)) {
               out.add(entry);
            }
         }

         return out;
      }
   }

   private List<String> filteredEnchants(String query) {
      String q = query == null ? "" : query.toLowerCase(Locale.ROOT);
      List<String> out = new ArrayList<>();

      for (String enchant : ALL_ENCHANTS) {
         if (q.isBlank() || enchant.contains(q)) {
            out.add(enchant);
         }
      }

      return out;
   }

   private void toggleEntry(PriceEntry entry) {
      AutoMarket module = this.module();
      if (entry != null && module != null) {
         if (entry.isEnabled()) {
            entry.setBuyEnabled(false);
            entry.setSellEnabled(false);
         } else {
            entry.setBuyEnabled(true);
         }

         module.itemRegistry.notifyChanged();
      }
   }

   private void removeEntry(PriceEntry entry) {
      AutoMarket module = this.module();
      if (entry != null && module != null) {
         module.itemRegistry.getValue().remove(entry);
         if (this.selectedEntry == entry) {
            this.selectedEntry = null;
            this.editMode = false;
            this.ensureSelected(module);
         }

         module.itemRegistry.notifyChanged();
      }
   }

   private void toggleRequiredEnchant(AutoMarket module, String id) {
      if (module != null && this.selectedEntry != null) {
         Map<String, Integer> enchants = this.selectedEntry.getEnchantments();
         if (enchants.containsKey(id)) {
            enchants.remove(id);
         } else {
            enchants.put(id, 1);
         }

         module.itemRegistry.notifyChanged();
      }
   }

   private void toggleBannedEnchant(AutoMarket module, String id) {
      if (module != null && this.selectedEntry != null) {
         List<String> banned = this.selectedEntry.getBannedEnchantsList();
         if (banned.contains(id)) {
            banned.remove(id);
         } else {
            banned.add(id);
         }

         module.itemRegistry.notifyChanged();
      }
   }

   private void syncSlider(CsSlider slider, SliderSetting setting) {
      slider.setValue(setting.getCurrentValue());
   }

   static void releaseSlider(CsSlider slider, SliderSetting setting) {
      boolean wasDragging = slider.isDragging();
      slider.onRelease();
      if (wasDragging && setting != null) {
         setting.setCurrentValueAndSave((float)slider.getValue());
      }
   }

   private boolean handleSliderClick(double mouseX, double mouseY) {
      AutoMarket module = this.module();
      return module != null
         && (
            this.refreshSlider.onClick(mouseX, mouseY)
               || this.confirmSlider.onClick(mouseX, mouseY)
               || this.restartSlider.onClick(mouseX, mouseY)
               || this.sellIntervalSlider.onClick(mouseX, mouseY)
               || this.sellTaxSlider.onClick(mouseX, mouseY)
               || this.reconnectDelaySlider.onClick(mouseX, mouseY)
               || this.confirmSlotSlider.onClick(mouseX, mouseY)
               || this.sortingSlotSlider.onClick(mouseX, mouseY)
               || this.refreshSlotSlider.onClick(mouseX, mouseY)
               || this.nextPageSlotSlider.onClick(mouseX, mouseY)
               || module.minestarMode.isEnabled() && this.minestarNextSlotSlider.onClick(mouseX, mouseY)
               || module.minestarMode.isEnabled() && this.minestarPrevSlotSlider.onClick(mouseX, mouseY)
               || this.buyMarginActive() && this.autoCfgBuyMarginSlider.onClick(mouseX, mouseY)
               || this.sellMarginActive() && this.autoCfgSellMarginSlider.onClick(mouseX, mouseY)
               || this.minDaysSlider.onClick(mouseX, mouseY)
         );
   }

   private boolean buyMarginActive() {
      return this.autoCfgSliderEntry != null && this.autoCfgSliderEntry.isAutoCfgBuyMarginEnabled();
   }

   private boolean sellMarginActive() {
      return this.autoCfgSliderEntry != null && this.autoCfgSliderEntry.isAutoCfgSellMarginEnabled();
   }

   private boolean handleSliderDrag(double mouseX) {
      AutoMarket module = this.module();
      if (module == null) {
         return false;
      } else {
         boolean handled = false;
         handled |= dragSlider(this.refreshSlider, module.refreshRate, mouseX);
         handled |= dragSlider(this.confirmSlider, module.confirmDelay, mouseX);
         handled |= dragSlider(this.restartSlider, module.restartDelay, mouseX);
         handled |= dragSlider(this.sellIntervalSlider, module.sellInterval, mouseX);
         handled |= dragSlider(this.sellTaxSlider, module.sellTax, mouseX);
         handled |= dragSlider(this.reconnectDelaySlider, module.reconnectDelay, mouseX);
         handled |= dragSlider(this.confirmSlotSlider, module.confirmSlotSetting, mouseX);
         handled |= dragSlider(this.sortingSlotSlider, module.sortingSlotSetting, mouseX);
         handled |= dragSlider(this.refreshSlotSlider, module.refreshSlotSetting, mouseX);
         handled |= dragSlider(this.nextPageSlotSlider, module.nextPageSlotSetting, mouseX);
         if (module.minestarMode.isEnabled()) {
            handled |= dragSlider(this.minestarNextSlotSlider, module.minestarNextSlot, mouseX);
            handled |= dragSlider(this.minestarPrevSlotSlider, module.minestarPrevSlot, mouseX);
         }

         if (this.autoCfgSliderEntry != null) {
            if (this.buyMarginActive() && this.autoCfgBuyMarginSlider.onDrag(mouseX)) {
               float v = Math.round((float)this.autoCfgBuyMarginSlider.getValue());
               this.autoCfgBuyMarginSlider.setValue(v);
               this.autoCfgSliderEntry.setAutoCfgBuyMarginOverride(v);
               handled = true;
            }

            if (this.sellMarginActive() && this.autoCfgSellMarginSlider.onDrag(mouseX)) {
               float v = Math.round((float)this.autoCfgSellMarginSlider.getValue());
               this.autoCfgSellMarginSlider.setValue(v);
               this.autoCfgSliderEntry.setAutoCfgSellMarginOverride(v);
               handled = true;
            }
         }

         if (this.minDaysSliderEntry != null && this.minDaysSlider.onDrag(mouseX)) {
            int v = Math.round((float)this.minDaysSlider.getValue());
            this.minDaysSlider.setValue(v);
            this.minDaysSliderEntry.setMinDaysLeft(v <= 0 ? null : v);
            handled = true;
         }

         return handled;
      }
   }

   static boolean dragSlider(CsSlider slider, SliderSetting setting, double mouseX) {
      return slider.onDrag(mouseX);
   }

   private boolean handleSliderKey(int keyCode) {
      AutoMarket module = this.module();
      if (module == null) {
         return false;
      } else if (keyCode == 256 && this.isAnySliderFocused()) {
         this.unfocusAllSliders();
         return true;
      } else if (keyCode != 262 && keyCode != 263) {
         return false;
      } else {
         float dir = keyCode == 262 ? 1.0F : -1.0F;
         return this.nudgeSlider(this.refreshSlider, module.refreshRate, dir)
            || this.nudgeSlider(this.confirmSlider, module.confirmDelay, dir)
            || this.nudgeSlider(this.restartSlider, module.restartDelay, dir)
            || this.nudgeSlider(this.sellIntervalSlider, module.sellInterval, dir)
            || this.nudgeSlider(this.sellTaxSlider, module.sellTax, dir)
            || this.nudgeSlider(this.reconnectDelaySlider, module.reconnectDelay, dir)
            || this.nudgeSlider(this.confirmSlotSlider, module.confirmSlotSetting, dir)
            || this.nudgeSlider(this.sortingSlotSlider, module.sortingSlotSetting, dir)
            || this.nudgeSlider(this.refreshSlotSlider, module.refreshSlotSetting, dir)
            || this.nudgeSlider(this.nextPageSlotSlider, module.nextPageSlotSetting, dir)
            || module.minestarMode.isEnabled() && this.nudgeSlider(this.minestarNextSlotSlider, module.minestarNextSlot, dir)
            || module.minestarMode.isEnabled() && this.nudgeSlider(this.minestarPrevSlotSlider, module.minestarPrevSlot, dir)
            || this.buyMarginActive() && this.nudgeMarginSlider(this.autoCfgBuyMarginSlider, dir, 0.0F, 90.0F, true)
            || this.sellMarginActive() && this.nudgeMarginSlider(this.autoCfgSellMarginSlider, dir, -50.0F, 90.0F, false)
            || this.nudgeMinDaysSlider(dir);
      }
   }

   private boolean nudgeMinDaysSlider(float dir) {
      if (this.minDaysSlider.isFocused() && this.minDaysSliderEntry != null) {
         int next = Math.round((float)this.minDaysSlider.getValue()) + (int)dir;
         next = Math.max(0, Math.min(60, next));
         this.minDaysSlider.setValue(next);
         this.minDaysSliderEntry.setMinDaysLeft(next <= 0 ? null : next);
         AutoMarket module = this.module();
         if (module != null) {
            module.itemRegistry.notifyChanged();
         }

         return true;
      } else {
         return false;
      }
   }

   private boolean nudgeMarginSlider(CsSlider slider, float dir, float min, float max, boolean buyMargin) {
      if (slider.isFocused() && this.autoCfgSliderEntry != null) {
         float next = Math.round((float)slider.getValue()) + dir;
         next = Math.max(min, Math.min(max, next));
         slider.setValue(next);
         if (buyMargin) {
            this.autoCfgSliderEntry.setAutoCfgBuyMarginOverride(next);
         } else {
            this.autoCfgSliderEntry.setAutoCfgSellMarginOverride(next);
         }

         AutoCFGOverridesManager.saveEntry(this.autoCfgSliderEntry);
         AutoMarket module = this.module();
         if (module != null) {
            module.itemRegistry.notifyChanged();
         }

         return true;
      } else {
         return false;
      }
   }

   private boolean nudgeSlider(CsSlider slider, SliderSetting setting, float dir) {
      if (slider.isFocused() && setting != null) {
         float step = setting.getStep() > 0.0F ? setting.getStep() : 1.0F;
         float next = setting.getCurrentValue() + step * dir;
         setting.setCurrentValueAndSave(next);
         slider.setValue(setting.getCurrentValue());
         return true;
      } else {
         return false;
      }
   }

   private boolean isAnySliderDragging() {
      return this.refreshSlider.isDragging()
         || this.confirmSlider.isDragging()
         || this.restartSlider.isDragging()
         || this.sellIntervalSlider.isDragging()
         || this.sellTaxSlider.isDragging()
         || this.reconnectDelaySlider.isDragging()
         || this.confirmSlotSlider.isDragging()
         || this.sortingSlotSlider.isDragging()
         || this.refreshSlotSlider.isDragging()
         || this.nextPageSlotSlider.isDragging()
         || this.minestarNextSlotSlider.isDragging()
         || this.minestarPrevSlotSlider.isDragging()
         || this.autoCfgBuyMarginSlider.isDragging()
         || this.autoCfgSellMarginSlider.isDragging()
         || this.minDaysSlider.isDragging();
   }

   private void releaseSlidersWhenMouseIsUp() {
      if (this.isAnySliderDragging() && mc != null && mc.getWindow() != null) {
         long window = mc.getWindow().getHandle();
         if (GLFW.glfwGetMouseButton(window, 0) != 1) {
            this.handleRelease();
         }
      }
   }

   private boolean isAnySliderFocused() {
      return this.refreshSlider.isFocused()
         || this.confirmSlider.isFocused()
         || this.restartSlider.isFocused()
         || this.sellIntervalSlider.isFocused()
         || this.sellTaxSlider.isFocused()
         || this.reconnectDelaySlider.isFocused()
         || this.confirmSlotSlider.isFocused()
         || this.sortingSlotSlider.isFocused()
         || this.refreshSlotSlider.isFocused()
         || this.nextPageSlotSlider.isFocused()
         || this.minestarNextSlotSlider.isFocused()
         || this.minestarPrevSlotSlider.isFocused()
         || this.autoCfgBuyMarginSlider.isFocused()
         || this.autoCfgSellMarginSlider.isFocused()
         || this.minDaysSlider.isFocused();
   }

   private void unfocusAllSliders() {
      this.refreshSlider.unfocus();
      this.confirmSlider.unfocus();
      this.restartSlider.unfocus();
      this.sellIntervalSlider.unfocus();
      this.sellTaxSlider.unfocus();
      this.reconnectDelaySlider.unfocus();
      this.confirmSlotSlider.unfocus();
      this.sortingSlotSlider.unfocus();
      this.refreshSlotSlider.unfocus();
      this.nextPageSlotSlider.unfocus();
      this.minestarNextSlotSlider.unfocus();
      this.minestarPrevSlotSlider.unfocus();
      this.autoCfgBuyMarginSlider.unfocus();
      this.autoCfgSellMarginSlider.unfocus();
      this.minDaysSlider.unfocus();
   }

   private void addHit(float x, float y, float w, float h, Runnable action) {
      this.actionHits.add(new AutoMarketContent.ActionHit(x, y, w, h, action));
   }

   private boolean hover(double mouseX, double mouseY, float x, float y, float w, float h) {
      return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
   }

   private String displayName(PriceEntry entry) {
      if (entry == null) {
         return "Unknown";
      } else if (entry.getName() != null && !entry.getName().isEmpty()) {
         return entry.getName();
      } else {
         return entry.getMaterial() != null && !entry.getMaterial().isEmpty() ? entry.getMaterial() : "Unknown";
      }
   }

   private boolean isExpiringItem(PriceEntry entry) {
      if (entry != null && entry.getName() != null) {
         String n = this.cleanName(entry.getName()).toLowerCase().trim();
         return n.startsWith("pet ") || n.startsWith("kostium ") || n.contains("zwierzątko") || n.contains("zwierzatko") || n.contains("kostium");
      } else {
         return false;
      }
   }

   private String cleanName(String s) {
      return ItemStackExtractor.toReadablePlain(s);
   }

   private String trim(String value, Font font, float maxW) {
      if (value == null) {
         return "";
      } else {
         String clean = this.cleanName(value);
         if (font.width(clean) <= maxW) {
            return clean;
         } else {
            while (clean.length() > 1 && font.width(clean + "...") > maxW) {
               clean = clean.substring(0, clean.length() - 1);
            }

            return clean + "...";
         }
      }
   }

   private String price(double value) {
      return value <= 0.0 ? "$0" : "$" + Math.round(value);
   }

   private String limitText(PriceEntry entry) {
      if (entry == null) {
         return Localizator.translate("No Limits Set");
      } else {
         String buy = entry.isBuyEnabled() ? Localizator.translate("Buy") + ": " + entry.getMinBuyCount() : "";
         String sell = entry.isSellEnabled() ? Localizator.translate("Sell") + ": " + entry.getMinSellCount() : "";
         if (!buy.isEmpty() && !sell.isEmpty()) {
            return buy + " | " + sell;
         } else if (!buy.isEmpty()) {
            return buy;
         } else {
            return !sell.isEmpty() ? sell : Localizator.translate("No Limits Set");
         }
      }
   }

   private String enchantText(PriceEntry entry) {
      if (entry != null && !entry.getEnchantments().isEmpty()) {
         StringBuilder builder = new StringBuilder();
         int i = 0;

         for (Entry<String, Integer> e : entry.getEnchantments().entrySet()) {
            if (i++ > 0) {
               builder.append(", ");
            }

            builder.append(e.getKey()).append(" ").append(e.getValue());
            if (i == 2 && entry.getEnchantments().size() > 2) {
               builder.append(" +").append(entry.getEnchantments().size() - 2);
               break;
            }
         }

         return builder.toString();
      } else {
         return Localizator.translate("No Enchantments required");
      }
   }

   private ItemStack iconStack(PriceEntry entry) {
      if (entry == null) {
         return Items.BARRIER.getDefaultStack();
      } else {
         try {
            ItemStack iconStack = entry.getCachedIconStack();
            if (iconStack != null && !iconStack.isEmpty()) {
               return iconStack;
            } else {
               String mat = entry.getMaterial();
               if (mat != null && !mat.isEmpty()) {
                  if (!mat.contains(":")) {
                     mat = "minecraft:" + mat;
                  }

                  iconStack = ((Item)Registries.ITEM.get(Identifier.of(mat))).getDefaultStack().copy();
                  if (iconStack.isEmpty()) {
                     iconStack = Items.BARRIER.getDefaultStack();
                  }

                  if (entry.getCustomModelData() != null && !iconStack.isEmpty()) {
                     iconStack.set(
                        DataComponentTypes.field_49637,
                        new CustomModelDataComponent(List.of((float)entry.getCustomModelData().intValue()), List.of(), List.of(), List.of())
                     );
                  }

                  if (entry.getDyeColor() != null && !iconStack.isEmpty()) {
                     iconStack.set(DataComponentTypes.field_49644, new DyedColorComponent(entry.getDyeColor(), false));
                  }

                  if (entry.getHeadTextureValue() != null && !iconStack.isEmpty()) {
                     GameProfile gp = new GameProfile(UUID.randomUUID(), "");
                     gp.getProperties().put("textures", new Property("textures", entry.getHeadTextureValue()));
                     iconStack.set(DataComponentTypes.field_49617, new ProfileComponent(gp));
                  }

                  entry.setCachedIconStack(iconStack);
                  return iconStack;
               } else {
                  return Items.BARRIER.getDefaultStack();
               }
            }
         } catch (Exception var5) {
            return Items.BARRIER.getDefaultStack();
         }
      }
   }

   private record ActionHit(float x, float y, float w, float h, Runnable action) {
      boolean contains(double mouseX, double mouseY) {
         return mouseX >= this.x && mouseX <= this.x + this.w && mouseY >= this.y && mouseY <= this.y + this.h;
      }
   }

   private record EntryHit(
      PriceEntry entry,
      float rowX,
      float rowY,
      float rowW,
      float rowH,
      float toggleX,
      float toggleY,
      float toggleW,
      float toggleH,
      float removeX,
      float removeY,
      float removeW,
      float removeH,
      float editX,
      float editY,
      float editW,
      float editH
   ) {
      boolean containsRow(double mouseX, double mouseY) {
         return this.contains(mouseX, mouseY, this.rowX, this.rowY, this.rowW, this.rowH);
      }

      boolean containsToggle(double mouseX, double mouseY) {
         return this.contains(mouseX, mouseY, this.toggleX, this.toggleY, this.toggleW, this.toggleH);
      }

      boolean containsRemove(double mouseX, double mouseY) {
         return this.contains(mouseX, mouseY, this.removeX, this.removeY, this.removeW, this.removeH);
      }

      boolean containsEdit(double mouseX, double mouseY) {
         return this.contains(mouseX, mouseY, this.editX, this.editY, this.editW, this.editH);
      }

      private boolean contains(double mouseX, double mouseY, float x, float y, float w, float h) {
         return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
      }
   }
}
