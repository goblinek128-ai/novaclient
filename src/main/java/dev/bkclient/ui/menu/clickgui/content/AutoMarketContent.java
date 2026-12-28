package dev.bkclient.ui.menu.clickgui.content;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import dev.bkclient.BKClientInit;
import dev.bkclient.framework.base.CustomComponent;
import dev.bkclient.framework.base.UIContext;
import dev.bkclient.framework.msdf.Font;
import dev.bkclient.framework.msdf.Fonts;
import dev.bkclient.framework.objects.BorderRadius;
import dev.bkclient.framework.objects.MouseButton;
import dev.bkclient.systems.localization.Localizator;
import dev.bkclient.systems.modules.modules.bkmods.AutoMarket;
import dev.bkclient.systems.modules.modules.bkmods.automarket.MarketSearch;
import dev.bkclient.systems.modules.modules.bkmods.config.AutoCFGOverridesManager;
import dev.bkclient.systems.modules.modules.other.Sounds;
import dev.bkclient.systems.setting.GuiSaveBatch;
import dev.bkclient.systems.setting.Setting;
import dev.bkclient.systems.setting.settings.SelectSetting;
import dev.bkclient.systems.setting.settings.SliderSetting;
import dev.bkclient.systems.setting.settings.StringSetting;
import dev.bkclient.systems.setting.settings.SelectSetting.Value;
import dev.bkclient.systems.setting.settings.rynek.PriceEntry;
import dev.bkclient.ui.clicksys.AutoMarketServerSelector;
import dev.bkclient.ui.components.LucideIcons;
import dev.bkclient.ui.components.SettingControls;
import dev.bkclient.ui.components.textfield.FieldAction;
import dev.bkclient.ui.components.textfield.TextField;
import dev.bkclient.ui.menu.clickgui.ClickGuiV2Theme;
import dev.bkclient.ui.menu.clickgui.widget.CsSlider;
import dev.bkclient.ui.menu.clickgui.widget.MarketSettingRow;
import dev.bkclient.ui.menu.dropdown.components.settings.impl.SelectSettingComponent;
import dev.bkclient.utility.animation.base.Animation;
import dev.bkclient.utility.animation.base.Easing;
import dev.bkclient.utility.colors.ColorRGBA;
import dev.bkclient.utility.colors.Colors;
import dev.bkclient.utility.gui.ScrollHandler;
import dev.bkclient.utility.interfaces.IMinecraft;
import dev.bkclient.utility.inventory.ItemStackExtractor;
import dev.bkclient.utility.render.ScissorUtility;
import dev.bkclient.utility.sounds.ClientSounds;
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
   private static final float TOGGLE_WIDTH = 26.0F;
   private static final float TOGGLE_TRAVEL = 10.0F;
   private final Map<String, Animation> toggleAnimations = new HashMap<>();
   private final Map<String, Animation> togglePressAnimations = new HashMap<>();
   private final List<AutoMarketContent.ToggleHit> toggleHits = new ArrayList<>();
   private AutoMarketContent.ToggleHit pressedToggle;
   private Runnable pressedToggleAction;
   private double toggleStartX;
   private float toggleProgress;
   private boolean toggleMoved;
   private static final float PANEL_RADIUS = 8.0F;
   private static final float PANEL_GAP = 8.0F;
   private static final float PAD = 8.0F;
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
   private boolean detachedEditor;
   private boolean nameRulesOpen;
   private boolean enchantRulesOpen;
   private boolean sellingRulesOpen;
   private boolean advancedOpen;
   private SelectSettingComponent requiredSelector;
   private SelectSettingComponent forbiddenSelector;
   private PriceEntry selectorEntry;
   private final CustomComponent selectorParent = new CustomComponent() {
      @Override
      protected void renderComponent(UIContext context) {
      }
   };
   private String enchantQuery = "";
   private String bannedQuery = "";
   private float marketListX;
   private float marketListY;
   private float marketListW;
   private float marketListH;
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

   private SelectSettingComponent makeSelector(PriceEntry entry, boolean banned) {
      ArrayList<Setting> localSettings = new ArrayList<>();
      SelectSetting setting = new SelectSetting(() -> localSettings, banned ? "Banned Enchants" : "Select Enchantments");

      for (final String id : ALL_ENCHANTS) {
         var value = new Value(setting, id) {
            @Override
            public Value toggle() {
               super.toggle();
               if (banned) {
                  if (this.isSelected()) {
                     if (!entry.getBannedEnchantsList().contains(id)) {
                        entry.getBannedEnchantsList().add(id);
                     }
                  } else {
                     entry.getBannedEnchantsList().remove(id);
                  }
               } else if (this.isSelected()) {
                  entry.getEnchantments().putIfAbsent(id, 1);
               } else {
                  entry.getEnchantments().remove(id);
               }

               if (AutoMarketContent.this.module() != null) {
                  AutoMarketContent.this.module().itemRegistry.notifyChanged();
               }

               return this;
            }
         };
         if (banned ? entry.getBannedEnchantsList().contains(id) : entry.getEnchantments().containsKey(id)) {
            value.select();
         }
      }

      return new SelectSettingComponent(setting, this.selectorParent).maxVisibleRows(3).prefixCompletion();
   }

   private float renderSelectors(UIContext context, PriceEntry entry, float x, float y, float w) {
      if (this.selectorEntry != entry) {
         this.selectorEntry = entry;
         this.requiredSelector = this.makeSelector(entry, false);
         this.forbiddenSelector = this.makeSelector(entry, true);
      }

      for (SelectSettingComponent selector : List.of(this.requiredSelector, this.forbiddenSelector)) {
         selector.set(x - 9.0F, y, w + 18.0F, selector.getHeight());
         selector.render(context);
         y += selector.getHeight() + 8.0F;
      }

      return y;
   }

   public void renderSidebar(UIContext context, PriceEntry entry, boolean settings, float x, float y, float w, float h) {
      this.serverSelector.beginFrame();
      this.detachedEditor = true;
      this.releaseSlidersWhenMouseIsUp();
      this.entryHits.clear();
      this.actionHits.clear();
      this.toggleHits.clear();
      this.selectedEntry = entry;
      this.editMode = !settings && entry != null;
      if (settings) {
         this.renderSettings(context, this.module(), x, y, w, h, 1.0F);
      } else if (entry != null) {
         this.renderEditMode(context, this.module(), entry, x + 10.0F, y + 6.0F, w - 20.0F, h - 12.0F, 1.0F);
      }
   }

   public void finishEditing() {
      this.handleRelease();
      this.unfocusAllTextFields();
      this.unfocusAllSliders();
      if (this.requiredSelector != null) {
         this.requiredSelector.clearFocus();
         this.forbiddenSelector.clearFocus();
      }
   }

   public void toggleItem(PriceEntry entry) {
      this.toggleEntry(entry);
   }

   public void renderItemCard(UIContext context, PriceEntry entry, float x, float y, float w, boolean expanded) {
      ItemStack icon = this.iconStack(entry);
      if (icon != null && !icon.isEmpty()) {
         context.drawItem(icon, x + 10.0F, y + 10.0F, 1.0F);
      }

      Font font = Fonts.SEMIBOLD.getFont(8.0F);
      context.drawText(font, this.trim(this.displayName(entry), font, w - 100.0F), x + 32.0F, y + 11.0F, Colors.getTextColor());
      context.drawText(Fonts.REGULAR.getFont(6.0F), Localizator.translate("Item rule"), x + 32.0F, y + 23.0F, Colors.getTextColor().mulAlpha(0.45F));
      this.miniToggle(context, x + w - 60.0F, y + 18.0F, entry.isEnabled(), 1.0F);
      LucideIcons.MORE.draw(context, x + w - 20.0F, y + 12.0F, 12.0F, Colors.getTextColor().mulAlpha(0.65F));
      if (expanded) {
         this.infoBlock(context, x + 12.0F, y + 40.0F, w - 24.0F, "NAME RULE", entry.getName(), 1.0F);
         this.pricesBlock(context, entry, x + 12.0F, y + 65.0F, w - 24.0F, 1.0F);
      }
   }

   public void render(UIContext context, float x, float y, float w, float h, float alpha) {
      this.serverSelector.beginFrame();
      this.releaseSlidersWhenMouseIsUp();
      AutoMarket module = this.module();
      this.entryHits.clear();
      this.actionHits.clear();
      this.toggleHits.clear();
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
      this.renderMarketList(context, entries, cx, cy, cw, this.marketListH, alpha);
   }

   private void renderMarketList(UIContext context, List<PriceEntry> entries, float x, float y, float w, float h, float alpha) {
      float rowH = 14.0F;
      float detailsH = 92.0F;
      float scrollY = (float)this.marketScroll.getValue();
      ScissorUtility.push(context.getMatrices(), this.marketListX, this.marketListY, this.marketListW, h + 3.0F);
      if (entries.isEmpty()) {
         Font empty = Fonts.MEDIUM.getFont(6.5F);
         context.drawText(empty, Localizator.translate("No items configured"), x + 2.0F, y + 1.0F, Colors.getTextColor().withAlpha(63.75F * alpha));
      }

      float contentH = 0.0F;

      for (PriceEntry entry : entries) {
         float rowY = y + contentH - scrollY;
         if (rowY + rowH >= y && rowY <= y + h) {
            this.marketRow(context, x, rowY, w, entry, alpha);
         }

         contentH += rowH;
         if (entry == this.selectedEntry) {
            float detailsY = y + contentH - scrollY;
            if (detailsY + detailsH >= y && detailsY <= y + h) {
               this.marketDetails(context, entry, x, detailsY, w, detailsH, alpha);
            }

            contentH += detailsH + 5.0F;
         }
      }

      ScissorUtility.pop();
      this.marketScroll.setMax(Math.min(0.0, (double)(h - contentH)));
      this.marketScroll.update();
   }

   private void marketDetails(UIContext context, PriceEntry entry, float x, float y, float w, float h, float alpha) {
      BorderRadius cr = BorderRadius.all(5.0F);
      context.drawRoundedRect(x - 2.5F, y, w + 5.0F, h, cr, Colors.getBackgroundColor().withAlpha(155.0F * alpha));
      float py = y + 6.0F;
      this.pricesBlock(context, entry, x + 2.0F, py, w, alpha);
      this.divider(context, x, py + 31.0F, w, alpha);
      this.infoBlock(context, x + 2.0F, py + 41.0F, w, "LIMIT", this.limitText(entry), alpha);
      this.divider(context, x, py + 63.0F, w, alpha);
      this.infoBlock(context, x + 2.0F, py + 73.0F, w, "ENCHANTMENTS", this.enchantText(entry), alpha);
   }

   private void marketRow(UIContext context, float x, float y, float w, PriceEntry entry, float alpha) {
      Font font = Fonts.SEMIBOLD.getFont(6.5F);
      float centerY = y + 5.0F;
      boolean selected = entry == this.selectedEntry;
      if (selected) {
         context.drawRoundedRect(x - 3.0F, y - 1.0F, w + 6.0F, 12.0F, BorderRadius.all(4.0F), Colors.getAccent().withAlpha(20.4F * alpha));
      }

      ItemStack icon = this.iconStack(entry);
      if (icon != null && !icon.isEmpty()) {
         context.drawItem(icon, x - 1.5F, centerY - 7.0F, 0.75F);
      }

      String name = this.trim(this.displayName(entry), font, w - 72.0F);
      context.drawText(font, name, x + 13.0F, centerY - font.height() / 2.0F, Colors.getTextColor().withAlpha(191.25F * alpha));
      float tx = x + w - 56.0F;
      this.miniToggle(context, tx, centerY, entry != null && entry.isEnabled(), alpha);
      context.drawIcon(Fonts.ICONS, 'L', x + w - 22.0F, centerY - 5.0F, 9.5F, Colors.getTextColor().withAlpha(63.75F * alpha));
      context.drawIcon(Fonts.ICONS, '5', x + w - 10.0F, centerY - 5.7F, 10.5F, Colors.getTextColor().withAlpha(63.75F * alpha));
      this.entryHits
         .add(
            new AutoMarketContent.EntryHit(
               entry,
               x - 3.0F,
               y - 1.0F,
               w + 6.0F,
               12.0F,
               tx - 2.0F,
               centerY - 6.0F,
               30.0F,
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
      Font small = Fonts.SEMIBOLD.getFont(6.5F);
      Font lbl = Fonts.MEDIUM.getFont(7.0F);
      Font amt = Fonts.SEMIBOLD.getFont(6.5F);
      context.drawText(small, Localizator.translate("PRICES"), x, y, Colors.getTextColor().withAlpha(63.75F * alpha));
      float rowY = y + 11.0F;
      float iconSz = 10.0F;
      float iconY = rowY + 1.0F;
      LucideIcons.BUY.draw(context, x - 1.0F, iconY - 1.5F, iconSz + 3.0F, ColorRGBA.GREEN.withAlpha(255.0F * alpha));
      float bx = x + iconSz + 4.0F;
      context.drawText(lbl, Localizator.translate("Buy"), bx, rowY, Colors.getTextColor().withAlpha(191.25F * alpha));
      context.drawText(amt, this.price(entry != null ? entry.getMaxPrice() : 0.0), bx, rowY + 7.0F, GREEN.withAlpha(255.0F * alpha));
      float sx = x + w * 0.52F;
      LucideIcons.SELL.draw(context, sx - 1.5F, iconY - 1.5F, iconSz + 4.0F, Colors.getAccent().withAlpha(255.0F * alpha));
      float sbx = sx + iconSz + 4.0F;
      context.drawText(lbl, Localizator.translate("Sell"), sbx, rowY, Colors.getTextColor().withAlpha(191.25F * alpha));
      context.drawText(amt, this.price(entry != null ? entry.getSellPrice() : 0.0), sbx, rowY + 7.0F, Colors.getAccent().withAlpha(255.0F * alpha));
   }

   private void infoBlock(UIContext context, float x, float y, float w, String title, String value, float alpha) {
      Font small = Fonts.SEMIBOLD.getFont(6.0F);
      Font val = Fonts.SEMIBOLD.getFont(6.5F);
      context.drawText(small, Localizator.translate(title), x, y, Colors.getTextColor().withAlpha(63.75F * alpha));
      context.drawText(val, this.trim(value, val, w - 4.0F), x, y + 8.0F, Colors.getTextColor().withAlpha(127.5F * alpha));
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
         context.drawText(empty, Localizator.translate("Select an item"), cx + 2.0F, cy, Colors.getTextColor().withAlpha(63.75F * alpha));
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
         this.sectionLabel(context, cx, cy, cw, "Select Enchantments", entry.getEnchantments().size() + " / 40", alpha);
         cy += 10.0F;
         this.searchField(context, this.enchantSearch, cx, cy, cw, alpha);
         cy += 14.0F;
         this.enchantListX = cx - 2.5F;
         this.enchantListY = cy;
         this.enchantListW = cw + 5.0F;
         this.enchantListH = 44.0F;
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
         this.bannedListH = Math.min(44.0F, Math.max(0.0F, y + h - 8.0F - cy));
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

   private void renderEditMode(UIContext context, AutoMarket module, PriceEntry entry, float x, float y, float w, float h, float alpha) {
      this.editPanelX = x;
      this.editPanelY = y;
      this.editPanelW = w;
      this.editPanelH = h;
      this.syncEditorFields(entry);
      if (this.detachedEditor) {
         this.renderCompactEditor(context, module, entry, x, y, w, h, alpha);
      } else {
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
         if (this.detachedEditor) {
            cy = this.renderSelectors(context, entry, x, cy, w);
         } else {
            this.sectionLabel(context, x, cy, w, "Select Enchantments", entry.getEnchantments().size() + " / 40", alpha);
            cy += 10.0F;
            this.searchField(context, this.enchantSearch, x, cy, w, alpha);
            cy += this.detachedEditor ? 20.0F : 14.0F;
            this.enchantListX = x - 2.5F;
            this.enchantListY = cy;
            this.enchantListW = w + 5.0F;
            this.enchantListH = 44.0F;
            this.enchantList(context, module, entry, this.enchantSearch.getText(), false, this.enchantScroll, x - 2.5F, cy, w + 5.0F, this.enchantListH, alpha);
            cy += this.enchantListH + 7.0F;
            this.sectionLabel(context, x, cy, w, "Banned Enchants", entry.getBannedEnchantsList().size() + " / 40", alpha);
            cy += 10.0F;
            this.searchField(context, this.bannedSearch, x, cy, w, alpha);
            cy += this.detachedEditor ? 20.0F : 14.0F;
            this.bannedListX = x - 2.5F;
            this.bannedListY = cy;
            this.bannedListW = w + 5.0F;
            this.bannedListH = 44.0F;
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
   }

   private float ruleSection(UIContext context, String label, String summary, boolean open, float x, float y, float w, float alpha, Runnable toggle) {
      boolean hovered = this.hover(context.getMouseX(), context.getMouseY(), x, y, w, 22.0F);
      context.drawRoundedRect(
         x,
         y,
         w,
         22.0F,
         BorderRadius.all(5.0F),
         (ClickGuiV2Theme.current().dark ? ColorRGBA.BLACK : ColorRGBA.WHITE).mulAlpha((!open && !hovered ? 0.32F : 0.48F) * alpha)
      );

      LucideIcons icon = switch (label) {
         case "Name & lore" -> LucideIcons.INFO;
         case "Enchantments" -> LucideIcons.SPARKLES;
         case "Selling" -> LucideIcons.SELL;
         default -> LucideIcons.GAUGE;
      };
      icon.draw(context, x + 5.0F, y + 6.0F, 10.0F, Colors.getTextColor().mulAlpha(0.7F * alpha));
      context.drawText(Fonts.MEDIUM.getFont(7.0F), Localizator.translate(label), x + 20.0F, y + 7.0F, Colors.getTextColor().mulAlpha(alpha));
      context.drawRightText(Fonts.MEDIUM.getFont(6.0F), Localizator.translate(summary), x + w - 18.0F, y + 8.0F, Colors.getTextColor().mulAlpha(0.55F * alpha));
      context.drawRightText(Fonts.MEDIUM.getFont(8.0F), open ? "−" : "+", x + w - 6.0F, y + 6.0F, Colors.getTextColor().mulAlpha(0.65F * alpha));
      this.addHit(x, y, w, 22.0F, () -> {
         this.finishEditing();
         toggle.run();
      });
      return y + 28.0F;
   }

   private void renderCompactEditor(UIContext context, AutoMarket module, PriceEntry entry, float x, float y, float w, float h, float alpha) {
      for (TextField field : List.of(this.nameField, this.materialField, this.loreField, this.bannedLoreField, this.minBuyField, this.minSellField)) {
         field.set(-10000.0F, -10000.0F, 0.0F, 0.0F);
      }

      this.autoCfgSliderEntry = null;
      this.minDaysSliderEntry = null;
      float origin = y + 3.0F - (float)this.editScroll.getValue();
      ScissorUtility.push(context.getMatrices(), x - 3.0F, y - 3.0F, w + 6.0F, h + 3.0F);
      float var12 = this.editorInfo(context, entry, x, origin, w, alpha);
      var12 = this.editorFieldPair(context, this.maxBuyField, "Max buy price", this.sellPriceField, "Sell price", x, var12, (w - 6.0F) / 2.0F, alpha);
      this.settingsToggleRow(context, x, var12, w, "Buying", null, entry.isBuyEnabled(), alpha);
      this.addHit(x, var12, w, 17.0F, () -> {
         if (this.selectedEntry != null && module != null) {
            this.selectedEntry.setBuyEnabled(!this.selectedEntry.isBuyEnabled());
            module.itemRegistry.notifyChanged();
         }
      });
      var12 += 20.0F;
      this.settingsToggleRow(context, x, var12, w, "Selling", null, entry.isSellEnabled(), alpha);
      this.addHit(x, var12, w, 17.0F, () -> {
         if (this.selectedEntry != null && module != null) {
            this.selectedEntry.setSellEnabled(!this.selectedEntry.isSellEnabled());
            module.itemRegistry.notifyChanged();
         }
      });
      var12 += 23.0F;
      var12 = this.ruleSection(
         context,
         "Name & lore",
         (entry.getLore() == null || entry.getLore().isBlank()) && entry.getBannedLore().isBlank() ? "Name only" : "Lore set",
         this.nameRulesOpen,
         x,
         var12,
         w,
         alpha,
         () -> this.nameRulesOpen = !this.nameRulesOpen
      );
      if (this.nameRulesOpen) {
         var12 = this.editorField(context, this.nameField, "Name rule", x, var12, w, alpha);
         var12 = this.editorField(context, this.loreField, "Required lore", x, var12, w, alpha);
         var12 = this.editorField(context, this.bannedLoreField, "Banned lore (buying)", x, var12, w, alpha);
      }

      var12 = this.ruleSection(
         context,
         "Enchantments",
         entry.getEnchantments().size() + entry.getBannedEnchantsList().size() + " " + Localizator.translate("rules"),
         this.enchantRulesOpen,
         x,
         var12,
         w,
         alpha,
         () -> this.enchantRulesOpen = !this.enchantRulesOpen
      );
      if (this.enchantRulesOpen) {
         var12 = this.renderSelectors(context, entry, x, var12, w);
      }

      var12 = this.ruleSection(
         context,
         "Selling",
         entry.isSellEnabled() ? "Enabled" : "Disabled",
         this.sellingRulesOpen,
         x,
         var12,
         w,
         alpha,
         () -> this.sellingRulesOpen = !this.sellingRulesOpen
      );
      if (this.sellingRulesOpen) {
         var12 = this.editorFieldPair(context, this.minBuyField, "Min buy count", this.minSellField, "Min sell count", x, var12, (w - 6.0F) / 2.0F, alpha);
         this.settingsToggleRow(context, x, var12, w, "Price per item", null, entry.isUnitMode(), alpha);
         this.addHit(x, var12, w, 17.0F, () -> {
            if (this.selectedEntry != null && module != null) {
               this.selectedEntry.setUnitMode(!this.selectedEntry.isUnitMode());
               module.itemRegistry.notifyChanged();
            }
         });
         var12 += 20.0F;
      }

      var12 = this.ruleSection(context, "Advanced", "ID / AutoCFG", this.advancedOpen, x, var12, w, alpha, () -> this.advancedOpen = !this.advancedOpen);
      if (this.advancedOpen) {
         var12 = this.editorField(context, this.materialField, "Material ID", x, var12, w, alpha);
         if (this.isExpiringItem(entry)) {
            this.minDaysSliderEntry = entry;
            if (!this.minDaysSlider.isDragging()) {
               this.minDaysSlider.setValue(entry.getMinDaysLeft() != null ? entry.getMinDaysLeft().intValue() : 0.0);
            }

            var12 = this.minDaysSlider.render(context, x + 6.0F, var12 + 2.0F, w - 12.0F, alpha) + 5.0F;
         }

         if (entry.getCustomModelData() != null || this.isExpiringItem(entry)) {
            this.settingsToggleRow(context, x, var12, w, "Ignore CMD", null, entry.isIgnoreCustomModelData(), alpha);
            this.addHit(x, var12, w, 17.0F, () -> {
               if (this.selectedEntry != null && module != null) {
                  this.selectedEntry.setIgnoreCustomModelData(!this.selectedEntry.isIgnoreCustomModelData());
                  module.itemRegistry.notifyChanged();
               }
            });
            var12 += 23.0F;
         }

         var12 = this.autoCfgOverrides(context, module, entry, x, var12, w, alpha);
      }

      ScissorUtility.pop();
      this.editScroll.setMax(Math.min(0.0F, h - (var12 - origin) - 6.0F));
      this.editScroll.update();
   }

   private float editorInfo(UIContext context, PriceEntry entry, float x, float y, float w, float alpha) {
      if (this.detachedEditor) {
         context.drawRoundedRect(x, y, w, 26.0F, BorderRadius.all(5.0F), Colors.getTextColor().mulAlpha(0.035F * alpha));
         ItemStack item = this.iconStack(entry);
         if (item != null && !item.isEmpty()) {
            context.drawItem(item, x + 5.0F, y + 6.0F, 0.85F);
         }

         Font titleFont = Fonts.SEMIBOLD.getFont(7.0F);
         context.drawText(titleFont, this.trim(this.displayName(entry), titleFont, w - 30.0F), x + 24.0F, y + 9.0F, Colors.getTextColor().mulAlpha(alpha));
         return y + 34.0F;
      } else {
         ItemStack icon = this.iconStack(entry);
         if (icon != null && !icon.isEmpty()) {
            context.drawItem(icon, x - 1.5F, y - 2.0F, 0.75F);
         }

         Font nameFont = Fonts.SEMIBOLD.getFont(6.5F);
         context.drawText(
            nameFont, this.trim(this.displayName(entry), nameFont, w - 16.0F), x + 13.0F, y + 1.0F, Colors.getTextColor().withAlpha(191.25F * alpha)
         );
         y += 14.0F;
         if (this.detachedEditor) {
            return y + 8.0F;
         } else {
            Font label = Fonts.MEDIUM.getFont(6.0F);
            Font value = Fonts.SEMIBOLD.getFont(6.2F);
            context.drawText(label, Localizator.translate("Material"), x, y, Colors.getTextColor().withAlpha(63.75F * alpha));
            context.drawText(
               value,
               this.trim(entry.getMaterial() != null ? entry.getMaterial() : "air", value, w * 0.44F),
               x,
               y + 7.0F,
               Colors.getTextColor().withAlpha(127.5F * alpha)
            );
            context.drawText(label, Localizator.translate("Lore"), x + w * 0.5F, y, Colors.getTextColor().withAlpha(63.75F * alpha));
            String lore = entry.getLore() != null && !entry.getLore().isBlank() ? ItemStackExtractor.toReadablePlain(entry.getLore()) : "No lore";
            context.drawText(value, this.trim(lore, value, w * 0.45F), x + w * 0.5F, y + 7.0F, Colors.getTextColor().withAlpha(127.5F * alpha));
            y += 19.0F;
            this.divider(context, x, y, w, alpha);
            return y + 5.0F;
         }
      }
   }

   private float editorField(UIContext context, TextField field, String label, float x, float y, float w, float alpha) {
      Font labelFont = Fonts.MEDIUM.getFont(this.detachedEditor ? 7.0F : 6.0F);
      context.drawText(labelFont, Localizator.translate(label), x + 1.0F, y, Colors.getTextColor().withAlpha(127.5F * alpha));
      y += this.detachedEditor ? 11.0F : 8.0F;
      this.textInput(context, field, x, y, w, alpha);
      return y + (this.detachedEditor ? 25.0F : 15.0F);
   }

   private float editorFieldPair(
      UIContext context, TextField left, String leftLabel, TextField right, String rightLabel, float x, float y, float colW, float alpha
   ) {
      Font labelFont = Fonts.MEDIUM.getFont(this.detachedEditor ? 7.0F : 6.0F);
      context.drawText(labelFont, Localizator.translate(leftLabel), x + 1.0F, y, Colors.getTextColor().withAlpha(127.5F * alpha));
      context.drawText(labelFont, Localizator.translate(rightLabel), x + colW + 7.0F, y, Colors.getTextColor().withAlpha(127.5F * alpha));
      y += this.detachedEditor ? 11.0F : 8.0F;
      this.textInput(context, left, x, y, colW, alpha);
      this.textInput(context, right, x + colW + 6.0F, y, colW, alpha);
      return y + (this.detachedEditor ? 25.0F : 15.0F);
   }

   private void textInput(UIContext context, TextField field, float x, float y, float w, float alpha) {
      if (this.detachedEditor) {
         context.drawRoundedRect(x, y, w, 18.0F, BorderRadius.all(4.0F), Colors.getTextColor().mulAlpha((field.isFocused() ? 0.075F : 0.035F) * alpha));
         context.drawRoundedBorder(x, y, w, 18.0F, 0.5F, BorderRadius.all(4.0F), Colors.getTextColor().mulAlpha((field.isFocused() ? 0.28F : 0.1F) * alpha));
         field.setAlpha(alpha);
         field.setTextColor(Colors.getTextColor());
         field.setPreview(
            field == this.bannedLoreField
               ? "Otrucie; Spowolnienie"
               : (
                  field == this.loreField
                     ? "Optional lore"
                     : (
                        field == this.nameField
                           ? "Item name"
                           : (
                              field == this.materialField
                                 ? "minecraft:item"
                                 : (
                                    field != this.maxBuyField && field != this.minBuyField && field != this.sellPriceField && field != this.minSellField
                                       ? "Enter text"
                                       : "0"
                                 )
                           )
                     )
               )
         );
         field.set(x + 6.0F, y, w - 12.0F, 18.0F);
         field.render(context);
      } else {
         float h = 12.0F;
         context.drawRoundedRect(x - 2.5F, y, w + 4.0F, h, BorderRadius.all(4.0F), Colors.getBackgroundColor().withAlpha(155.0F * alpha));
         context.drawRoundedBorder(x - 2.5F, y, w + 4.0F, h, 0.05F, BorderRadius.all(4.0F), Colors.getTextColor().withAlpha(14.0F * alpha));
         field.setAlpha(alpha);
         field.setTextColor(Colors.getTextColor());
         field.setPreview("Enter text");
         field.set(x - 0.5F, y, w - 2.0F, h);
         field.render(context);
      }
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
      context.drawRoundedRect(x, y, w, h, BorderRadius.all(6.0F), Colors.getBackgroundColor().withAlpha(76.5F * alpha));
      List<String> shown = this.filteredEnchants(query);
      float rowH = 12.0F;
      float scrollY = (float)scroll.getValue();
      ScissorUtility.push(context.getMatrices(), x, y, w, h);
      Font ef = Fonts.REGULAR.getFont(7.0F);
      float ey = y + 4.0F;
      if (shown.isEmpty()) {
         context.drawText(ef, Localizator.translate("No matching entries"), x + 7.0F, y + 12.0F, Colors.getTextColor().mulAlpha(0.4F * alpha));
      }

      int first = Math.clamp((long)((int)(scrollY / rowH)), 0, Math.max(0, shown.size() - 3));

      for (int i = first; i < Math.min(shown.size(), first + 3); i++) {
         String enchant = shown.get(i);
         float rowY = ey + (i - first) * rowH;
         if (!(rowY + rowH < y) && !(rowY > y + h)) {
            boolean selected = banned ? entry.getBannedEnchantsList().contains(enchant) : entry.getEnchantments().containsKey(enchant);
            boolean hovered = this.hover(context.getMouseX(), context.getMouseY(), x, rowY - 2.0F, w, rowH);
            context.drawFadeoutText(
               ef, enchant, x + 7.0F, rowY, Colors.getTextColor().mulAlpha((!selected && !hovered ? 0.75F : 1.0F) * alpha), 0.8F, 1.0F, w - 28.0F
            );
            if (selected) {
               LucideIcons.CHECK.draw(context, x + w - 15.0F, rowY - 0.5F, 9.0F, Colors.getTextColor().mulAlpha(alpha));
            }

            float hitTop = Math.max(y, rowY - 3.0F);
            float hitBottom = Math.min(y + h, rowY - 3.0F + rowH);
            this.addHit(x, hitTop, w, Math.max(0.0F, hitBottom - hitTop), () -> {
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
         context.drawRoundedRect(sbX, y + 3.0F, sbW, trackH, BorderRadius.all(sbW / 2.0F), Colors.getTextColor().withAlpha(15.299999F * alpha));
         context.drawRoundedRect(sbX, thumbY, sbW, thumbH, BorderRadius.all(sbW / 2.0F), Colors.getTextColor().withAlpha(63.75F * alpha));
      }
   }

   private float settingsEditorField(UIContext context, TextField field, String label, float x, float y, float w, float alpha, float top, float bottom) {
      float fieldWidth = Math.max(35.0F, w * 0.48F);
      float fieldX = x + w - fieldWidth - 5.0F;
      field.set(fieldX + 4.0F, y + 2.0F, fieldWidth - 8.0F, 13.0F);
      field.setPreview(Localizator.translate("Type..."));
      field.setAlpha(alpha);
      field.setTextColor(Colors.getTextColor());
      if (y + 17.0F >= top && y <= bottom || field.isFocused()) {
         MarketSettingRow.draw(context, label, x, y, w, fieldX - x - 21.0F, alpha);
         context.drawRoundedRect(
            fieldX, y + 2.0F, fieldWidth, 13.0F, BorderRadius.all(3.0F), Colors.getTextColor().mulAlpha((field.isFocused() ? 0.075F : 0.035F) * alpha)
         );
         context.drawRoundedBorder(
            fieldX, y + 2.0F, fieldWidth, 13.0F, 0.5F, BorderRadius.all(3.0F), Colors.getTextColor().mulAlpha((field.isFocused() ? 0.28F : 0.1F) * alpha)
         );
         field.render(context);
      }

      return y + 19.0F;
   }

   private void settingsToggleRow(UIContext context, float x, float y, float w, String name, String hint, boolean on, float alpha) {
      MarketSettingRow.draw(context, name, x, y, w, w - 38.0F, alpha);
      ColorRGBA ink = Colors.getTextColor();
      Animation animation = this.toggleAnimations.computeIfAbsent("settings:" + name, key -> new Animation(180L, on ? 1.0F : 0.0F, Easing.FIGMA_EASE_IN_OUT));
      float progress = animation.update(on ? 1.0F : 0.0F);
      context.drawRoundedRect(x + w - 15.0F, y + 4.0F, 9.0F, 9.0F, BorderRadius.all(2.5F), ink.mulAlpha((0.12F + 0.88F * progress) * alpha));
      if (progress > 0.01F) {
         LucideIcons.CHECK
            .draw(context, x + w - 14.0F, y + 5.0F, 7.0F, (ClickGuiV2Theme.current().dark ? ColorRGBA.BLACK : ColorRGBA.WHITE).mulAlpha(progress * alpha));
      }

      if (progress < 0.99F) {
         LucideIcons.CROSS.draw(context, x + w - 14.0F, y + 5.0F, 7.0F, ink.mulAlpha(0.45F * (1.0F - progress) * alpha));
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
      if (module != null && module.minestarMode.isEnabled()) {
         boolean var59 = true;
      } else {
         boolean var10000 = false;
      }

      this.syncSettingsFields(module);
      float viewH = Math.max(0.0F, contentBottom - contentTop);
      this.settingsScroll.update();
      float scrollY = (float)this.settingsScroll.getValue();
      cy = contentTop - scrollY;
      ScissorUtility.push(context.getMatrices(), x, contentTop - 2.0F, w, viewH + 2.0F);
      cy += this.serverSelector.render(context, module, cx, cy, cw, contentTop, contentBottom, alpha, false);
      boolean autoReconnect = module != null && module.autoReconnect.isEnabled();
      this.settingsToggleRow(context, cx, cy, cw, "Auto Reconnect", null, autoReconnect, alpha);
      this.addHit(cx, cy, cw, 17.0F, () -> {
         if (module != null) {
            module.autoReconnect.toggle();
         }
      });
      cy += 19.0F;
      boolean autoJump = module != null && module.autoJump.isEnabled();
      this.settingsToggleRow(context, cx, cy, cw, "Auto Jump", null, autoJump, alpha);
      this.addHit(cx, cy, cw, 17.0F, () -> {
         if (module != null) {
            module.autoJump.toggle();
         }
      });
      cy += 19.0F;
      boolean fastPackets = module != null && module.fastPackets.isEnabled();
      this.settingsToggleRow(context, cx, cy, cw, "Fast reaction", "(packets)", fastPackets, alpha);
      this.addHit(cx, cy, cw, 17.0F, () -> {
         if (module != null) {
            module.fastPackets.toggle();
         }
      });
      cy += 19.0F;
      boolean blankScreen = module != null && module.blankScreen.isEnabled();
      this.settingsToggleRow(context, cx, cy, cw, "modules.settings.auto_market.blank_screen", "(FPS)", blankScreen, alpha);
      this.addHit(cx, cy, cw, 17.0F, () -> {
         if (module != null) {
            module.blankScreen.toggle();
         }
      });
      cy += 19.0F;
      boolean diagnostics = module != null && module.debugScreenInfo.isEnabled();
      this.settingsToggleRow(context, cx, cy, cw, "Diagnostics", "(action bar)", diagnostics, alpha);
      this.addHit(cx, cy, cw, 17.0F, () -> {
         if (module != null) {
            module.debugScreenInfo.toggle();
         }
      });
      cy += 19.0F;
      boolean autoRepair = module != null && module.autoRepair.isEnabled();
      this.settingsToggleRow(context, cx, cy, cw, "Auto Repair", null, autoRepair, alpha);
      this.addHit(cx, cy, cw, 17.0F, () -> {
         if (module != null) {
            module.autoRepair.toggle();
         }
      });
      cy += 19.0F;
      this.divider(context, cx, cy, cw, alpha);
      cy += 8.0F;
      Font lbl = Fonts.SEMIBOLD.getFont(7.0F);
      LucideIcons.BUY.draw(context, cx + 3.0F, cy - 1.0F, 8.0F, Colors.getTextColor().mulAlpha(0.7F * alpha));
      context.drawText(lbl, Localizator.translate("Price Mode"), cx + 16.0F, cy, Colors.getTextColor().mulAlpha(0.75F * alpha));
      cy += 9.0F;
      float pmH = 14.0F;
      float pmGap = 4.0F;
      float pmW = (cw - pmGap) / 2.0F;
      boolean unit = module == null || module.unitModeVal.isSelected();
      this.modeButton(context, cx, cy, pmW, pmH, "Unit", unit, alpha);
      this.modeButton(context, cx + pmW + pmGap, cy, pmW, pmH, "Sum", !unit, alpha);
      this.addHit(cx, cy, pmW, pmH, () -> {
         if (module != null) {
            module.unitModeGlobal.setValue(module.unitModeVal);
         }
      });
      this.addHit(cx + pmW + pmGap, cy, pmW, pmH, () -> {
         if (module != null) {
            module.unitModeGlobal.setValue(module.sumModeVal);
         }
      });
      cy += pmH + 8.0F;
      this.divider(context, cx, cy, cw, alpha);
      cy += 8.0F;
      if (module != null) {
         this.syncSlider(this.refreshSlider, module.refreshRate);
         this.refreshSlider.renderRow(context, cx, cy, cw, alpha, cy + 19.0F >= contentTop - 2.0F && cy <= contentBottom);
         cy += 19.0F;
         this.syncSlider(this.confirmSlider, module.confirmDelay);
         this.confirmSlider.renderRow(context, cx, cy, cw, alpha, cy + 19.0F >= contentTop - 2.0F && cy <= contentBottom);
         cy += 19.0F;
         this.syncSlider(this.restartSlider, module.restartDelay);
         this.restartSlider.renderRow(context, cx, cy, cw, alpha, cy + 19.0F >= contentTop - 2.0F && cy <= contentBottom);
         cy += 19.0F;
         this.syncSlider(this.sellIntervalSlider, module.sellInterval);
         this.sellIntervalSlider.renderRow(context, cx, cy, cw, alpha, cy + 19.0F >= contentTop - 2.0F && cy <= contentBottom);
         cy += 19.0F;
         this.syncSlider(this.sellTaxSlider, module.sellTax);
         this.sellTaxSlider.renderRow(context, cx, cy, cw, alpha, cy + 19.0F >= contentTop - 2.0F && cy <= contentBottom);
         cy += 19.0F;
         this.syncSlider(this.reconnectDelaySlider, module.reconnectDelay);
         this.reconnectDelaySlider.renderRow(context, cx, cy, cw, alpha, cy + 19.0F >= contentTop - 2.0F && cy <= contentBottom);
         cy += 19.0F;
         this.syncSlider(this.confirmSlotSlider, module.confirmSlotSetting);
         this.confirmSlotSlider.renderRow(context, cx, cy, cw, alpha, cy + 19.0F >= contentTop - 2.0F && cy <= contentBottom);
         cy += 19.0F;
         this.syncSlider(this.sortingSlotSlider, module.sortingSlotSetting);
         this.sortingSlotSlider.renderRow(context, cx, cy, cw, alpha, cy + 19.0F >= contentTop - 2.0F && cy <= contentBottom);
         cy += 19.0F;
         this.syncSlider(this.refreshSlotSlider, module.refreshSlotSetting);
         this.refreshSlotSlider.renderRow(context, cx, cy, cw, alpha, cy + 19.0F >= contentTop - 2.0F && cy <= contentBottom);
         cy += 19.0F;
         this.syncSlider(this.nextPageSlotSlider, module.nextPageSlotSetting);
         this.nextPageSlotSlider.renderRow(context, cx, cy, cw, alpha, cy + 19.0F >= contentTop - 2.0F && cy <= contentBottom);
         cy += 19.0F;
         if (module.minestarMode.isEnabled()) {
            this.syncSlider(this.minestarNextSlotSlider, module.minestarNextSlot);
            this.minestarNextSlotSlider.renderRow(context, cx, cy, cw, alpha, cy + 19.0F >= contentTop - 2.0F && cy <= contentBottom);
            cy += 19.0F;
            this.syncSlider(this.minestarPrevSlotSlider, module.minestarPrevSlot);
            this.minestarPrevSlotSlider.renderRow(context, cx, cy, cw, alpha, cy + 19.0F >= contentTop - 2.0F && cy <= contentBottom);
            cy += 19.0F;
         }

         this.divider(context, cx, cy, cw, alpha);
         cy += 8.0F;
         cy = this.settingsEditorField(context, this.marketCommandField, "Market Command", cx, cy, cw, alpha, contentTop - 2.0F, contentBottom);
         cy = this.settingsEditorField(context, this.customTitleField, "Custom Title", cx, cy, cw, alpha, contentTop - 2.0F, contentBottom);
         cy = this.settingsEditorField(context, this.sellCommandField, "Sell Command", cx, cy, cw, alpha, contentTop - 2.0F, contentBottom);
         cy = this.settingsEditorField(context, this.loreRegexField, "Lore Regex", cx, cy, cw, alpha, contentTop - 2.0F, contentBottom);
         cy = this.settingsEditorField(context, this.sellerRegexField, "Seller Regex", cx, cy, cw, alpha, contentTop - 2.0F, contentBottom);
         cy = this.settingsEditorField(context, this.confirmItemField, "Confirm Item", cx, cy, cw, alpha, contentTop - 2.0F, contentBottom);
         cy = this.settingsEditorField(context, this.sortingKeywordField, "Sorting Keyword", cx, cy, cw, alpha, contentTop - 2.0F, contentBottom);
         if (module.nonPremium.isSelected()) {
            cy = this.settingsEditorField(context, this.passwordField, "Login Password", cx, cy, cw, alpha, contentTop - 2.0F, contentBottom);
            cy = this.settingsEditorField(context, this.loginCommandField, "Login Command", cx, cy, cw, alpha, contentTop - 2.0F, contentBottom);
         }
      }

      ScissorUtility.pop();
      this.settingsScroll.setMax(Math.min(0.0, (double)(viewH - (cy + scrollY - contentTop + 8.0F))));
   }

   private void divider(UIContext context, float x, float y, float w, float alpha) {
      context.drawRect(x, y, w, 1.0F, Colors.getSeparatorColor().mulAlpha(alpha));
   }

   private void modeButton(UIContext context, float x, float y, float w, float h, String text, boolean selected, float alpha) {
      ColorRGBA fill = selected ? Colors.getAccent().withAlpha(115.0F * alpha) : Colors.getBackgroundColor().withAlpha(85.0F * alpha);
      boolean v2 = ClickGuiV2Theme.active();
      if (v2) {
         ClickGuiV2Theme palette = ClickGuiV2Theme.current();
         context.drawRoundedRect(x, y, w, h, BorderRadius.all(5.0F), (selected ? palette.selection : palette.field).mulAlpha(alpha));
      } else {
         context.drawLiquidGlass(x, y, w, h, 2.0F, 0.05F, BorderRadius.all(6.0F), fill);
      }

      Font font = Fonts.MEDIUM.getFont(6.0F);
      context.drawCenteredText(
         font,
         Localizator.translate(text),
         x + w / 2.0F,
         y + (h - font.height()) / 2.0F,
         (selected && !v2 ? ColorRGBA.WHITE : Colors.getTextColor()).mulAlpha((selected ? 0.95F : 0.65F) * alpha)
      );
   }

   private float header(UIContext context, float x, float y, float w, char icon, String title, float alpha, float iconSize, float fontSize) {
      float hy = y + 8.0F;
      Font font = Fonts.SEMIBOLD.getFont(fontSize);
      float lineH = Math.max(iconSize, font.height());
      context.drawIcon(Fonts.ICONS, icon, x + 8.0F, hy + (lineH - iconSize) / 2.0F, iconSize, Colors.getAccent().withAlpha(255.0F * alpha));
      context.drawText(
         font, Localizator.translate(title), x + 8.0F + iconSize + 3.0F, hy + (lineH - font.height()) / 2.0F, Colors.getTextColor().withAlpha(255.0F * alpha)
      );
      return hy + lineH + 6.0F;
   }

   private void searchField(UIContext context, TextField field, float x, float y, float w, float alpha) {
      if (field == this.enchantSearch || field == this.bannedSearch) {
         String query = field.getText();
         boolean banned = field == this.bannedSearch;
         if (!query.equals(banned ? this.bannedQuery : this.enchantQuery)) {
            (banned ? this.bannedScroll : this.enchantScroll).reset();
            if (banned) {
               this.bannedQuery = query;
            } else {
               this.enchantQuery = query;
            }
         }

         String suggestion = this.enchantSuggestion(query);
         field.setAppend(
            suggestion.isEmpty() ? Map.of() : Map.of(suggestion, new FieldAction(() -> field.setText(suggestion), () -> field.setText(suggestion)))
         );
      }

      if (field != this.enchantSearch && field != this.bannedSearch) {
         float fh = this.detachedEditor ? 16.0F : 12.0F;
         context.drawRoundedRect(x - 2.5F, y, w + 4.0F, fh, BorderRadius.all(4.0F), Colors.getBackgroundColor().withAlpha(155.0F * alpha));
         context.drawRoundedBorder(x - 2.5F, y, w + 4.0F, fh, 0.05F, BorderRadius.all(4.0F), Colors.getTextColor().withAlpha(14.0F * alpha));
         field.setAlpha(alpha);
         field.setTextColor(Colors.getTextColor());
         field.setPreview(Localizator.translate("Search..."));
         field.set(x - 0.5F, y, w - 10.0F, fh);
         field.render(context);
         context.drawIcon(Fonts.ICONS, 'v', x + w - 9.0F, y + (fh - 5.5F) / 2.0F - 1.25F, 7.5F, Colors.getTextColor().withAlpha(63.75F * alpha));
      } else {
         field.setAlpha(alpha);
         field.setPreview(Localizator.translate("Search..."));
         SelectSettingComponent.renderSearchControl(context, field, x, y, w);
      }
   }

   private void toggleRow(UIContext context, float x, float y, float w, String name, String hint, boolean on, float alpha) {
      Font font = Fonts.SEMIBOLD.getFont(7.0F);
      float centerY = y + 5.0F;
      context.drawText(font, Localizator.translate(name), x, centerY - font.height() / 2.0F, Colors.getTextColor().withAlpha(191.25F * alpha));
      if (hint != null) {
         Font hintFont = Fonts.MEDIUM.getFont(6.5F);
         float hx = x + font.width(Localizator.translate(name)) + 3.0F;
         context.drawText(hintFont, Localizator.translate(hint), hx, centerY - hintFont.height() / 2.0F, Colors.getTextColor().withAlpha(63.75F * alpha));
      }

      Animation animation = this.toggleAnimations.computeIfAbsent(name, key -> new Animation(300L, on ? 1.0F : 0.0F, Easing.BAKEK));
      animation.update(on ? 1.0F : 0.0F);
      boolean pressed = this.pressedToggle != null && this.pressedToggle.name.equals(name);
      Animation press = this.togglePressAnimations.computeIfAbsent(name, key -> new Animation(200L, 0.0F, Easing.FIGMA_EASE_IN_OUT));
      press.update(pressed);
      if (!SettingControls.cleanOptions()) {
         this.toggleHits.add(new AutoMarketContent.ToggleHit(name, x, y - 2.0F, w, on));
      }

      SettingControls.option(context, x + w - 26.0F, centerY - 5.0F, pressed ? this.toggleProgress : animation.getValue(), press.getValue(), alpha);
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

   private void miniToggle(UIContext context, float x, float centerY, boolean on, float alpha) {
      SettingControls.option(context, x, centerY - 5.0F, on ? 1.0F : 0.0F, 0.0F, alpha);
   }

   private void sectionLabel(UIContext context, float x, float y, float w, String name, String right, float alpha) {
      Font font = Fonts.SEMIBOLD.getFont(7.0F);
      context.drawText(font, Localizator.translate(name), x, y, Colors.getTextColor().withAlpha(127.5F * alpha));
      context.drawRightText(font, right, x + w, y, Colors.getTextColor().withAlpha(63.75F * alpha));
   }

   private void panel(UIContext context, float px, float py, float pw, float ph, float alpha) {
      context.drawClientRect(px, py, pw, ph, alpha, 0.0F, 8.0F);
   }

   public boolean handleClick(double mouseX, double mouseY) {
      if (this.serverSelector.click(mouseX, mouseY)) {
         this.unfocusAllTextFields();
         this.unfocusAllSliders();
         return true;
      } else {
         if (this.detachedEditor && this.enchantRulesOpen && this.requiredSelector != null) {
            boolean hit = this.requiredSelector.isHovered(mouseX, mouseY) || this.forbiddenSelector.isHovered(mouseX, mouseY);
            this.requiredSelector.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
            this.forbiddenSelector.onMouseClicked(mouseX, mouseY, MouseButton.LEFT);
            if (hit) {
               this.unfocusAllTextFields();
               this.unfocusAllSliders();
               return true;
            }
         }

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
                  return true;
               }

               if (hit.containsRemove(mouseX, mouseY)) {
                  this.removeEntry(hit.entry);
                  return true;
               }

               if (hit.containsEdit(mouseX, mouseY)) {
                  this.selectedEntry = hit.entry;
                  this.editMode = true;
                  this.syncedEditorEntry = null;
                  return true;
               }

               if (hit.containsRow(mouseX, mouseY)) {
                  if (this.selectedEntry == hit.entry && !this.editMode) {
                     this.selectedEntry = null;
                  } else {
                     this.selectedEntry = hit.entry;
                     this.editMode = false;
                  }

                  return true;
               }
            }

            for (AutoMarketContent.ActionHit hit : new ArrayList<>(this.actionHits)) {
               if (hit.contains(mouseX, mouseY)) {
                  for (AutoMarketContent.ToggleHit toggle : this.toggleHits) {
                     if (Math.abs(toggle.x - hit.x) < 0.01F && Math.abs(toggle.y - hit.y) < 0.01F && Math.abs(toggle.width - hit.w) < 0.01F) {
                        this.pressedToggle = toggle;
                        this.pressedToggleAction = hit.action;
                        this.toggleStartX = mouseX;
                        this.toggleProgress = toggle.on ? 1.0F : 0.0F;
                        this.toggleMoved = false;
                        return true;
                     }
                  }

                  hit.action.run();
                  return true;
               }
            }

            return false;
         }
      }
   }

   public void handleRelease() {
      if (this.requiredSelector != null) {
         this.requiredSelector.onMouseReleased(-1.0, -1.0, MouseButton.LEFT);
         this.forbiddenSelector.onMouseReleased(-1.0, -1.0, MouseButton.LEFT);
      }

      if (this.pressedToggle != null) {
         boolean target = this.toggleMoved ? this.toggleProgress > 0.5F : !this.pressedToggle.on;
         Animation animation = this.toggleAnimations.get(this.pressedToggle.name);
         if (animation != null) {
            animation.setValue(this.toggleProgress);
         }

         Runnable action = this.pressedToggleAction;
         boolean changed = target != this.pressedToggle.on;
         this.pressedToggle = null;
         this.pressedToggleAction = null;
         if (changed && action != null) {
            action.run();
            if (this.module() != null) {
               this.playToggleSound(target);
            }
         }
      }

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
      this.releaseSlider(this.refreshSlider, module != null ? module.refreshRate : null);
      this.releaseSlider(this.confirmSlider, module != null ? module.confirmDelay : null);
      this.releaseSlider(this.restartSlider, module != null ? module.restartDelay : null);
      this.releaseSlider(this.sellIntervalSlider, module != null ? module.sellInterval : null);
      this.releaseSlider(this.sellTaxSlider, module != null ? module.sellTax : null);
      this.releaseSlider(this.reconnectDelaySlider, module != null ? module.reconnectDelay : null);
      this.releaseSlider(this.confirmSlotSlider, module != null ? module.confirmSlotSetting : null);
      this.releaseSlider(this.sortingSlotSlider, module != null ? module.sortingSlotSetting : null);
      this.releaseSlider(this.refreshSlotSlider, module != null ? module.refreshSlotSetting : null);
      this.releaseSlider(this.nextPageSlotSlider, module != null ? module.nextPageSlotSetting : null);
      this.releaseSlider(this.minestarNextSlotSlider, module != null ? module.minestarNextSlot : null);
      this.releaseSlider(this.minestarPrevSlotSlider, module != null ? module.minestarPrevSlot : null);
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
      if (this.pressedToggle == null) {
         return this.handleSliderDrag(mouseX);
      } else {
         double distance = mouseX - this.toggleStartX;
         if (this.toggleMoved || Math.abs(distance) > 3.0) {
            this.toggleMoved = true;
            this.toggleProgress = (float)Math.clamp((this.pressedToggle.on ? 1.0 : 0.0) + distance / 10.0, 0.0, 1.0);
         }

         return true;
      }
   }

   private String enchantSuggestion(String query) {
      if (query != null && !query.isBlank()) {
         String prefix = query.toLowerCase(Locale.ROOT);

         for (String enchant : ALL_ENCHANTS) {
            if (enchant.startsWith(prefix)) {
               return enchant;
            }
         }

         return "";
      } else {
         return "";
      }
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (this.enchantRulesOpen && this.requiredSelector != null) {
         for (SelectSettingComponent selector : List.of(this.requiredSelector, this.forbiddenSelector)) {
            if (selector.isSearchFocused()) {
               selector.onKeyPressed(keyCode, scanCode, modifiers);
               return true;
            }
         }
      }

      TextField completionField = this.enchantSearch.isFocused() ? this.enchantSearch : (this.bannedSearch.isFocused() ? this.bannedSearch : null);
      if (completionField != null && (keyCode == 258 || keyCode == 257)) {
         String suggestion = this.enchantSuggestion(completionField.getText());
         if (!suggestion.isEmpty()) {
            completionField.setText(suggestion);
            if (keyCode == 257 && this.selectedEntry != null && this.module() != null) {
               if (completionField == this.bannedSearch) {
                  if (!this.selectedEntry.getBannedEnchantsList().contains(suggestion)) {
                     this.toggleBannedEnchant(this.module(), suggestion);
                  }
               } else if (!this.selectedEntry.getEnchantments().containsKey(suggestion)) {
                  this.toggleRequiredEnchant(this.module(), suggestion);
               }

               completionField.setText("");
            }

            completionField.setFocused(true);
            (completionField == this.bannedSearch ? this.bannedScroll : this.enchantScroll).reset();
            return true;
         }
      }

      if (this.handleSliderKey(keyCode)) {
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
      if (this.enchantRulesOpen && this.requiredSelector != null) {
         for (SelectSettingComponent selector : List.of(this.requiredSelector, this.forbiddenSelector)) {
            if (selector.isSearchFocused()) {
               return selector.charTyped(chr, modifiers);
            }
         }
      }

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

   public boolean onScroll(double mouseX, double mouseY, double verticalAmount) {
      if (this.detachedEditor && this.enchantRulesOpen && this.requiredSelector != null && !this.isAnySliderDragging()) {
         for (SelectSettingComponent selector : List.of(this.requiredSelector, this.forbiddenSelector)) {
            if (selector.isScrollAreaHovered(mouseX, mouseY) && selector.canScroll(verticalAmount)) {
               selector.onScroll(mouseX, mouseY, 0.0, verticalAmount);
               return true;
            }
         }
      }

      if (this.isAnySliderDragging()) {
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
         this.playToggleSound(entry.isEnabled());
      }
   }

   private void playToggleSound(boolean enabled) {
      Sounds sounds = BKClientInit.getInstance().getModuleManager().getModule(Sounds.class);
      if (sounds != null && sounds.isEnabled()) {
         ClientSounds.MODULE.play(sounds.getVolume().getCurrentValue(), enabled ? 1.1F : 1.0F);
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

   private void releaseSlider(CsSlider slider, SliderSetting setting) {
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
               || (!this.detachedEditor || this.advancedOpen) && this.minDaysSliderEntry != null && this.minDaysSlider.onClick(mouseX, mouseY)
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
         handled |= this.dragSlider(this.refreshSlider, module.refreshRate, mouseX);
         handled |= this.dragSlider(this.confirmSlider, module.confirmDelay, mouseX);
         handled |= this.dragSlider(this.restartSlider, module.restartDelay, mouseX);
         handled |= this.dragSlider(this.sellIntervalSlider, module.sellInterval, mouseX);
         handled |= this.dragSlider(this.sellTaxSlider, module.sellTax, mouseX);
         handled |= this.dragSlider(this.reconnectDelaySlider, module.reconnectDelay, mouseX);
         handled |= this.dragSlider(this.confirmSlotSlider, module.confirmSlotSetting, mouseX);
         handled |= this.dragSlider(this.sortingSlotSlider, module.sortingSlotSetting, mouseX);
         handled |= this.dragSlider(this.refreshSlotSlider, module.refreshSlotSetting, mouseX);
         handled |= this.dragSlider(this.nextPageSlotSlider, module.nextPageSlotSetting, mouseX);
         if (module.minestarMode.isEnabled()) {
            handled |= this.dragSlider(this.minestarNextSlotSlider, module.minestarNextSlot, mouseX);
            handled |= this.dragSlider(this.minestarPrevSlotSlider, module.minestarPrevSlot, mouseX);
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

   private boolean dragSlider(CsSlider slider, SliderSetting setting, double mouseX) {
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

   private record ToggleHit(String name, float x, float y, float width, boolean on) {
   }
}
