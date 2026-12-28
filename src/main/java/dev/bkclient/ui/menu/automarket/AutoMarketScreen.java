package dev.bkclient.ui.menu.automarket;

import dev.bkclient.BKClientInit;
import dev.bkclient.framework.base.UIContext;
import dev.bkclient.framework.msdf.Font;
import dev.bkclient.framework.msdf.Fonts;
import dev.bkclient.framework.objects.BorderRadius;
import dev.bkclient.framework.objects.MouseButton;
import dev.bkclient.systems.localization.Localizator;
import dev.bkclient.systems.modules.modules.bkmods.AutoMarket;
import dev.bkclient.systems.modules.modules.bkmods.config.AutoMarketConfigManager;
import dev.bkclient.systems.modules.modules.bkmods.config.AutoMarketConfigManager.ConfigInfo;
import dev.bkclient.systems.modules.modules.visuals.Interface;
import dev.bkclient.systems.setting.impl.AbstractSetting;
import dev.bkclient.systems.setting.settings.rynek.PriceEntry;
import dev.bkclient.ui.components.LucideIcons;
import dev.bkclient.ui.components.SettingControls;
import dev.bkclient.ui.components.textfield.TextField;
import dev.bkclient.ui.menu.MenuScreen;
import dev.bkclient.ui.menu.clickgui.ClickGuiV2Theme;
import dev.bkclient.ui.menu.clickgui.content.AutoMarketContent;
import dev.bkclient.ui.menu.clickgui.widget.CsSlider;
import dev.bkclient.utility.colors.Colors;
import dev.bkclient.utility.inventory.ItemStackExtractor;
import dev.bkclient.utility.render.ScissorUtility;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

public final class AutoMarketScreen extends MenuScreen {
   private static final float W = 620.0F;
   private static final float H = 350.0F;
   private static final float SIDE = 184.0F;
   private static final float MAIN = 426.0F;
   private final Screen parent;
   private final AutoMarket module;
   private AutoMarketContent editor = new AutoMarketContent();
   private final AutoMarketContent cards = new AutoMarketContent();
   private final TextField search = new TextField(Fonts.MEDIUM.getFont(7.0F));
   private final TextField profileName = new TextField(Fonts.MEDIUM.getFont(7.0F));
   private final TextField command = new TextField(Fonts.MEDIUM.getFont(7.0F));
   private final TextField webhook = new TextField(Fonts.MEDIUM.getFont(7.0F));
   private final CsSlider openDelay = new CsSlider("Confirm delay", 0.0, 1000.0, 173.0, v -> Math.round(v) + " ms");
   private final CsSlider retryDelay = new CsSlider("Retry delay", 0.0, 5000.0, 1500.0, v -> Math.round(v) + " ms");
   private final List<AutoMarketScreen.Hit> hits = new ArrayList<>();
   private final Set<PriceEntry> expandedItems = Collections.newSetFromMap(new IdentityHashMap<>());
   private List<ConfigInfo> profiles = List.of();
   private PriceEntry selected;
   private boolean settings;
   private boolean creating;
   private float scale = 1.0F;
   private float ox;
   private float oy;
   private float scroll;
   private float maxScroll;
   private String message = "";
   private String activeProfile;

   public AutoMarketScreen(Screen parent) {
      this.parent = parent;
      this.module = BKClientInit.getInstance().getModuleManager().getModule(AutoMarket.class);
      this.closing = false;
      this.activeProfile = this.module.getActiveProfile();
      this.refreshProfiles();
   }

   public static void open() {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (!(mc.currentScreen instanceof AutoMarketScreen)) {
         mc.setScreen(new AutoMarketScreen(mc.currentScreen));
      }
   }

   private void refreshProfiles() {
      this.module.configManager.refresh();
      this.profiles = new ArrayList<>(this.module.configManager.getConfigs());
   }

   private void resetEditor() {
      this.editor.finishEditing();
      this.editor = new AutoMarketContent();
   }

   private void select(PriceEntry entry) {
      this.resetEditor();
      this.selected = entry;
      this.creating = this.settings = false;
      this.message = "";
   }

   private void save() {
      this.editor.finishEditing();
      this.module.syncControllersConfig();
      this.module.configManager.save(this.module.getActiveProfile());
   }

   private void switchProfile(String name) {
      this.save();
      this.module.configName.setText(name);
      this.selected = null;
      this.settings = this.creating = false;
      this.editor = new AutoMarketContent();
      this.activeProfile = this.module.getActiveProfile();
      this.scroll = 0.0F;
      AbstractSetting.saveConfig();
   }

   private void beginCreate() {
      this.resetEditor();
      this.selected = null;
      this.creating = true;
      this.settings = false;
      this.message = "";
      this.profileName.setText("");
      this.command.setText(this.module.marketCommand.getText());
      this.webhook.setText(this.module.discordWebhookUrl.getText());
      this.openDelay.setValue(this.module.confirmDelay.getCurrentValue());
      this.retryDelay.setValue(this.module.restartDelay.getCurrentValue());
   }

   private void createProfile() {
      if (this.profileName.getText().isBlank()) {
         this.message = "Enter a profile name";
      } else {
         String name = AutoMarketConfigManager.sanitizeProfileName(this.profileName.getText());
         if (this.module.configManager.profileExists(name) || name.equals(this.module.getActiveProfile())) {
            this.message = "This profile already exists";
         } else if (this.command.getText().isBlank()) {
            this.message = "Enter a market command";
         } else {
            this.save();
            this.module.configManager.save(name);
            if (!this.module.configManager.profileExists(name)) {
               this.message = "Could not save profile";
            } else {
               this.module.configName.setText(name);
               this.module.itemRegistry.getValue().clear();
               this.module.itemRegistry.notifyChanged();
               this.module.marketCommand.setText(this.command.getText());
               this.module.discordWebhookUrl.setText(this.webhook.getText());
               this.module.confirmDelay.setCurrentValue((float)this.openDelay.getValue());
               this.module.restartDelay.setCurrentValue((float)this.retryDelay.getValue());
               this.module.syncControllersConfig();
               this.module.configManager.save(name);
               this.activeProfile = name;
               this.creating = false;
               this.message = "";
               this.scroll = 0.0F;
               this.profileName.setFocused(false);
               this.command.setFocused(false);
               this.webhook.setFocused(false);
               this.refreshProfiles();
               AbstractSetting.saveConfig();
            }
         }
      }
   }

   private void addHeldItem() {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player != null && !mc.player.getMainHandStack().isEmpty()) {
         PriceEntry entry = ItemStackExtractor.extract(mc.player.getMainHandStack());
         if (entry != null) {
            this.module.itemRegistry.getValue().add(entry);
            this.module.itemRegistry.notifyChanged();
            this.select(entry);
            this.save();
         }
      } else {
         this.message = "Hold the item you want to add";
      }
   }

   @Override
   public void render(UIContext context) {
      if (!Objects.equals(this.activeProfile, this.module.getActiveProfile())) {
         this.editor = new AutoMarketContent();
         this.selected = null;
         this.scroll = 0.0F;
         this.activeProfile = this.module.getActiveProfile();
         this.refreshProfiles();
      }

      if (this.selected != null && !this.module.itemRegistry.getValue().contains(this.selected)) {
         this.selected = null;
         this.editor = new AutoMarketContent();
      }

      this.scale = 0.8625F * Math.max(0.1F, Math.min(Interface.menuScale(), Math.min((this.width - 16.0F) / 620.0F, (this.height - 16.0F) / 350.0F)));
      this.ox = (this.width - 620.0F * this.scale) / 2.0F;
      this.oy = (this.height - 350.0F * this.scale) / 2.0F;
      int mx = context.getMouseX();
      int my = context.getMouseY();
      context.setMouse((int)((mx - this.ox) / this.scale), (int)((my - this.oy) / this.scale));
      context.getMatrices().push();
      context.getMatrices().translate(this.ox, this.oy, 0.0F);
      context.getMatrices().scale(this.scale, this.scale, 1.0F);

      try (ClickGuiV2Theme theme = ClickGuiV2Theme.openLiquid()) {
         this.draw(context);
      } finally {
         context.getMatrices().pop();
         context.setMouse(mx, my);
      }
   }

   private void draw(UIContext c) {
      this.hits.clear();
      this.panel(c, 0.0F, 0.0F, 426.0F, 350.0F);
      this.panel(c, 436.0F, 0.0F, 184.0F, 350.0F);
      LucideIcons.CART.draw(c, 12.0F, 12.0F, 13.0F, Colors.getAccent());
      this.text(c, Localizator.translate("AutoMarket"), 32.0F, 13.0F, 10.0F, 1.0F);
      this.button(c, "Add held item", 334.0F, 9.0F, 82.0F, 19.0F, this::addHeldItem);
      this.field(c, this.search, "Search items", 12.0F, 40.0F, 402.0F);
      String query = this.search.getText().trim().toLowerCase(Locale.ROOT);
      List<PriceEntry> entries = this.module.itemRegistry.getValue().stream().filter(ex -> matchesSearch(ex, query)).toList();
      float top = 68.0F;
      float bottom = 326.0F;
      float cw = 196.0F;
      float gap = 10.0F;
      float cy = top - this.scroll;
      ScissorUtility.push(c.getMatrices(), 8.0F, top, 410.0F, bottom - top);

      for (int i = 0; i < entries.size(); i += 2) {
         float rowH = 0.0F;

         for (int j = 0; j < 2 && i + j < entries.size(); j++) {
            PriceEntry e = entries.get(i + j);
            boolean expanded = this.expandedItems.contains(e);
            float ch = expanded ? 106.0F : 38.0F;
            float x = 12.0F + j * (cw + gap);
            rowH = Math.max(rowH, ch);
            if (!(cy + ch < top) && !(cy > bottom)) {
               c.drawClientRect(x, cy, cw, ch, 1.0F, 0.0F, 2.0F);
               if (this.selected == e) {
                  c.drawRoundedRect(x + 2.0F, cy + 9.0F, 2.0F, ch - 18.0F, BorderRadius.all(1.0F), Colors.getAccent());
               }

               this.cards.renderItemCard(c, e, x, cy, cw, expanded);
               this.hitClipped(x + cw - 62.0F, cy + 8.0F, 28.0F, 20.0F, top, bottom, () -> {
                  this.cards.toggleItem(e);
                  this.save();
               });
               this.hitClipped(x + cw - 25.0F, cy + 5.0F, 24.0F, 26.0F, top, bottom, () -> this.select(e));
               this.hitClipped(x, cy, cw - 66.0F, 35.0F, top, bottom, () -> {
                  if (!this.expandedItems.add(e)) {
                     this.expandedItems.remove(e);
                  }
               });
               if (expanded) {
                  this.hitClipped(x, cy + 36.0F, cw, ch - 36.0F, top, bottom, () -> this.select(e));
               }
            }
         }

         cy += rowH + gap;
      }

      ScissorUtility.pop();
      this.maxScroll = Math.max(0.0F, cy + this.scroll - bottom);
      this.scroll = Math.min(this.scroll, this.maxScroll);
      if (entries.isEmpty()) {
         this.text(c, Localizator.translate("No items in this view"), 60.0F, 145.0F, 11.0F, 0.85F);
         this.text(c, Localizator.translate("Hold an item and click Add held item"), 60.0F, 163.0F, 7.0F, 0.45F);
      }

      if (!this.message.isEmpty()) {
         this.text(c, Localizator.translate(this.message), 12.0F, 336.0F, 6.5F, 0.85F);
      }

      float sx = 436.0F;
      this.text(
         c,
         this.creating
            ? Localizator.translate("Create profile")
            : (
               this.settings
                  ? Localizator.translate("Market settings")
                  : (this.selected != null ? Localizator.translate("Edit rule") : Localizator.translate("AutoMarket"))
            ),
         sx + 12.0F,
         14.0F,
         10.0F,
         1.0F
      );
      LucideIcons.CROSS.draw(c, sx + 184.0F - 23.0F, 12.0F, 11.0F, Colors.getTextColor().mulAlpha(0.7F));
      this.hits.add(new AutoMarketScreen.Hit(sx + 184.0F - 28.0F, 6.0F, 25.0F, 25.0F, () -> {
         if (!this.creating && !this.settings && this.selected == null) {
            this.close();
         } else {
            this.resetEditor();
            this.creating = this.settings = false;
            this.selected = null;
         }
      }));
      if (this.creating) {
         this.text(c, Localizator.translate("Name"), sx + 12.0F, 45.0F, 7.0F, 0.6F);
         this.field(c, this.profileName, "Profile name", sx + 12.0F, 58.0F, 160.0F);
         this.text(c, Localizator.translate("Open command"), sx + 12.0F, 89.0F, 7.0F, 0.6F);
         this.field(c, this.command, "/ah", sx + 12.0F, 102.0F, 160.0F);
         this.openDelay.render(c, sx + 12.0F, 137.0F, 160.0F, 1.0F);
         this.retryDelay.render(c, sx + 12.0F, 178.0F, 160.0F, 1.0F);
         this.text(c, Localizator.translate("Webhook URL"), sx + 12.0F, 226.0F, 7.0F, 0.6F);
         this.field(c, this.webhook, "Optional", sx + 12.0F, 239.0F, 160.0F);
         this.button(c, "Create profile", sx + 12.0F, 320.0F, 160.0F, 20.0F, this::createProfile);
      } else {
         this.button(c, "Settings", sx + 12.0F, 34.0F, 77.0F, 18.0F, () -> {
            this.resetEditor();
            this.selected = null;
            this.settings = true;
         });
         if (this.selected != null) {
            this.button(c, "Remove item", sx + 18.0F + 77.0F, 34.0F, 77.0F, 18.0F, () -> {
               PriceEntry old = this.selected;
               this.resetEditor();
               this.selected = null;
               this.module.itemRegistry.getValue().remove(old);
               this.module.itemRegistry.notifyChanged();
               this.save();
            });
         }

         if (!this.settings && this.selected == null) {
            this.text(c, Localizator.translate("Select an item to edit its rule."), sx + 12.0F, 83.0F, 7.0F, 0.55F);
            this.text(c, Localizator.translate("Changes use the active profile."), sx + 12.0F, 98.0F, 7.0F, 0.4F);
            this.button(c, "Create profile", sx + 12.0F, 127.0F, 160.0F, 20.0F, this::beginCreate);
         } else {
            this.editor.renderSidebar(c, this.selected, this.settings, sx + 2.0F, 60.0F, 180.0F, 252.0F);
            this.button(c, "Save", sx + 12.0F, 320.0F, 160.0F, 20.0F, () -> {
               this.save();
               this.message = "Saved";
            });
         }
      }
   }

   private static boolean matchesSearch(PriceEntry entry, String query) {
      if (query.isBlank()) {
         return true;
      } else {
         StringBuilder haystack = new StringBuilder(160);
         appendSearchText(haystack, entry.getName());
         appendSearchText(haystack, entry.getMaterial());
         appendSearchText(haystack, entry.getLore());
         appendSearchText(haystack, entry.getEnchants());
         appendSearchText(haystack, entry.getExcludedEnchants());
         if (entry.getEnchantments() != null) {
            entry.getEnchantments().forEach((id, level) -> {
               appendSearchText(haystack, id);
               haystack.append(' ').append(level);
            });
         }

         if (entry.getBannedEnchantsList() != null) {
            entry.getBannedEnchantsList().forEach(value -> appendSearchText(haystack, value));
         }

         String searchable = haystack.toString();

         for (String token : query.split("\\s+")) {
            if (!token.isBlank() && !searchable.contains(token)) {
               return false;
            }
         }

         return true;
      }
   }

   private static void appendSearchText(StringBuilder target, String value) {
      if (value != null && !value.isBlank()) {
         target.append(' ').append(value.toLowerCase(Locale.ROOT));
      }
   }

   private static String trim(String s, float w) {
      Font f = Fonts.MEDIUM.getFont(7.0F);

      while (s.length() > 1 && f.width(s) > w) {
         s = s.substring(0, s.length() - 1);
      }

      return s;
   }

   private void hitClipped(float x, float y, float w, float h, float top, float bottom, Runnable action) {
      float a = Math.max(y, top);
      float b = Math.min(y + h, bottom);
      if (b > a) {
         this.hits.add(new AutoMarketScreen.Hit(x, a, w, b - a, action));
      }
   }

   private void text(UIContext c, String s, float x, float y, float size, float alpha) {
      c.drawText(Fonts.MEDIUM.getFont(size), s, x, y, Colors.getTextColor().mulAlpha(alpha));
   }

   private void panel(UIContext c, float x, float y, float w, float h) {
      c.drawClientRect(x, y, w, h, 1.0F, 0.0F, 2.0F);
   }

   private void button(UIContext c, String label, float x, float y, float w, float h, Runnable action) {
      boolean hovered = c.getMouseX() >= x && c.getMouseX() <= x + w && c.getMouseY() >= y && c.getMouseY() <= y + h;
      SettingControls.buttonBackground(c, x, y, w, h, hovered ? 1.0F : 0.0F, 1.0F);
      String displayLabel = Localizator.translate(label);
      float textWidth = Fonts.MEDIUM.getFont(7.0F).width(displayLabel);
      float labelX = x + (w - textWidth) / 2.0F;
      if ("Save".equals(label)) {
         labelX += 7.0F;
         LucideIcons.SAVE.draw(c, labelX - 15.0F, y + (h - 10.0F) / 2.0F, 10.0F, Colors.getTextColor().mulAlpha(0.95F));
      }

      this.text(c, displayLabel, labelX, y + 6.0F, 7.0F, 0.95F);
      this.hits.add(new AutoMarketScreen.Hit(x, y, w, h, action));
   }

   private void field(UIContext c, TextField f, String placeholder, float x, float y, float w) {
      c.drawClientRect(x, y, w, 20.0F, 1.0F, 0.0F, 2.0F);
      f.set(x + 6.0F, y, w - 12.0F, 20.0F);
      f.setPreview(Localizator.translate(placeholder));
      f.setTextColor(Colors.getTextColor());
      f.render(c);
   }

   private double lx(double x) {
      return (x - this.ox) / this.scale;
   }

   private double ly(double y) {
      return (y - this.oy) / this.scale;
   }

   @Override
   public void onMouseClicked(double x, double y, MouseButton b) {
      if (b == MouseButton.LEFT) {
         x = this.lx(x);
         y = this.ly(y);

         for (AutoMarketScreen.Hit hit : new ArrayList<>(this.hits)) {
            if (hit.contains(x, y)) {
               this.search.setFocused(false);
               this.profileName.setFocused(false);
               this.command.setFocused(false);
               this.webhook.setFocused(false);
               hit.action.run();
               return;
            }
         }

         this.search.onMouseClicked(x, y, b);
         if (this.creating) {
            this.profileName.onMouseClicked(x, y, b);
            this.command.onMouseClicked(x, y, b);
            this.webhook.onMouseClicked(x, y, b);
            this.openDelay.onClick(x, y);
            this.retryDelay.onClick(x, y);
         } else if (x > 436.0 && y >= 60.0 && y < 312.0 && (this.settings || this.selected != null)) {
            this.editor.handleClick(x, y);
         }
      }
   }

   @Override
   public void onMouseDragged(double x, double y, MouseButton b, double dx, double dy) {
      if (!this.creating) {
         this.editor.handleDrag(this.lx(x), this.ly(y));
      }
   }

   @Override
   public void onMouseReleased(double x, double y, MouseButton b) {
      this.editor.handleRelease();
      this.openDelay.onRelease();
      this.retryDelay.onRelease();
   }

   public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
      x = this.lx(x);
      y = this.ly(y);
      if (x >= 0.0 && x < 426.0 && y >= 68.0 && y < 326.0) {
         this.scroll = Math.clamp(this.scroll - (float)vertical * 22.0F, 0.0F, this.maxScroll);
      } else if (!this.creating && x > 436.0 && y >= 60.0 && y < 312.0) {
         this.editor.onScroll(x, y, vertical);
      }

      return true;
   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (key == 256) {
         this.close();
         return true;
      } else if (this.search.isFocused()) {
         this.search.onKeyPressed(key, scan, mods);
         this.scroll = 0.0F;
         return true;
      } else if (this.creating) {
         for (TextField f : List.of(this.profileName, this.command, this.webhook)) {
            if (f.isFocused()) {
               f.onKeyPressed(key, scan, mods);
            }
         }

         return true;
      } else {
         return this.editor.keyPressed(key, scan, mods) || super.keyPressed(key, scan, mods);
      }
   }

   public boolean charTyped(char chr, int mods) {
      if (this.search.isFocused()) {
         this.scroll = 0.0F;
         return this.search.charTyped(chr, mods);
      } else if (!this.creating) {
         return this.editor.charTyped(chr, mods);
      } else {
         boolean handled = false;

         for (TextField f : List.of(this.profileName, this.command, this.webhook)) {
            handled |= f.charTyped(chr, mods);
         }

         return handled;
      }
   }

   public void close() {
      this.save();
      this.closing = true;
      if (this.parent instanceof MenuScreen menu) {
         menu.setClosing(false);
      }

      MinecraftClient.getInstance().setScreen(this.parent);
   }

   public void removed() {
      this.save();
      this.search.setFocused(false);
      this.profileName.setFocused(false);
      this.command.setFocused(false);
      this.webhook.setFocused(false);
      super.removed();
   }

   public boolean shouldPause() {
      return false;
   }

   public void renderBackground(DrawContext c, int x, int y, float delta) {
   }

   private record Hit(float x, float y, float w, float h, Runnable action) {
      boolean contains(double mx, double my) {
         return mx >= this.x && mx <= this.x + this.w && my >= this.y && my <= this.y + this.h;
      }
   }
}
