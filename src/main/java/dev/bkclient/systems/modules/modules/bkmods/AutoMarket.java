package dev.bkclient.systems.modules.modules.bkmods;

import dev.bkclient.BKClientInit;
import dev.bkclient.mixin.accessors.HandledScreenAccessor;
import dev.bkclient.systems.config.WebhookConfig;
import dev.bkclient.systems.event.EventListener;
import dev.bkclient.systems.event.impl.network.ReceivePacketEvent;
import dev.bkclient.systems.event.impl.player.InputEvent;
import dev.bkclient.systems.event.impl.render.HudRenderEvent;
import dev.bkclient.systems.event.impl.window.ContainerClickEvent;
import dev.bkclient.systems.event.impl.window.ContainerReleaseEvent;
import dev.bkclient.systems.event.impl.window.KeyPressEvent;
import dev.bkclient.systems.localization.Localizator;
import dev.bkclient.systems.modules.api.ModuleCategory;
import dev.bkclient.systems.modules.api.ModuleInfo;
import dev.bkclient.systems.modules.impl.BaseModule;
import dev.bkclient.systems.modules.modules.bkmods.automarket.AntiAfkJumper;
import dev.bkclient.systems.modules.modules.bkmods.automarket.AutoMarketController;
import dev.bkclient.systems.modules.modules.bkmods.automarket.AutoSellController;
import dev.bkclient.systems.modules.modules.bkmods.automarket.LobbyController;
import dev.bkclient.systems.modules.modules.bkmods.automarket.MinestarPacketRouter;
import dev.bkclient.systems.modules.modules.bkmods.automarket.ReconnectController;
import dev.bkclient.systems.modules.modules.bkmods.config.AutoMarketConfigManager;
import dev.bkclient.systems.modules.modules.player.AutoLeave;
import dev.bkclient.systems.notifications.NotificationType;
import dev.bkclient.systems.setting.GuiSaveBatch;
import dev.bkclient.systems.setting.Setting;
import dev.bkclient.systems.setting.settings.BindSetting;
import dev.bkclient.systems.setting.settings.BooleanSetting;
import dev.bkclient.systems.setting.settings.ButtonSetting;
import dev.bkclient.systems.setting.settings.ColorSetting;
import dev.bkclient.systems.setting.settings.ItemListSetting;
import dev.bkclient.systems.setting.settings.ModeSetting;
import dev.bkclient.systems.setting.settings.SliderSetting;
import dev.bkclient.systems.setting.settings.StringSetting;
import dev.bkclient.systems.setting.settings.ModeSetting.Value;
import dev.bkclient.systems.setting.settings.rynek.PriceEntry;
import dev.bkclient.ui.clicksys.ClickSysScreen;
import dev.bkclient.ui.hud.Hud;
import dev.bkclient.ui.hud.impl.AutoMarketHud;
import dev.bkclient.ui.menu.MenuScreen;
import dev.bkclient.ui.menu.automarket.AutoMarketScreen;
import dev.bkclient.ui.menu.rynek.QuickAddScreen;
import dev.bkclient.utility.colors.ColorRGBA;
import dev.bkclient.utility.game.XSK;
import dev.bkclient.utility.inventory.ItemStackExtractor;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.regex.Pattern;
import lombok.Generated;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BundleS2CPacket;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

@ModuleInfo(name = "Auto-Market", category = ModuleCategory.OTHER)
public class AutoMarket extends BaseModule {
   private static final Pattern BK_RE_0 = Pattern.compile("§[0-9a-fk-or]");
   private final AutoSellController autoSellController = new AutoSellController();
   public final AutoMarketController autoMarketController = new AutoMarketController(this, this.autoSellController);
   private final LobbyController lobbyController = new LobbyController();
   private final ReconnectController reconnectController = new ReconnectController();
   public final AutoMarketConfigManager configManager = new AutoMarketConfigManager(this);
   public final StringSetting configName = (new StringSetting(this, "modules.settings.auto_market.config_name", () -> true) {
      @Override
      public void setText(String text) {
         text = AutoMarketConfigManager.sanitizeProfileName(text);
         String old = this.getText();
         if (text != null && !text.equals(old) && !AutoMarket.this.loadingProfile) {
            AutoMarket.this.saveBeforeProfileSwitch();
            super.setText(text);
            AutoMarket.this.activeProfile = text;
            AutoMarket.this.loadingProfile = true;

            try {
               AutoMarket.this.configManager.load(text);
            } finally {
               AutoMarket.this.loadingProfile = false;
            }
         } else {
            super.setText(text);
            AutoMarket.this.activeProfile = text != null ? text : "default";
         }
      }
   }).text("default");
   private boolean loading = true;
   private boolean loadingProfile = false;
   private long lastSyncMs = 0L;
   private final Random random = new Random();
   private final AntiAfkJumper jumper = new AntiAfkJumper("Auto-Market");
   private long reopenTime = 0L;
   private int lastRegistrySize = -1;
   private int lastPriceVersion = -1;
   private long lastAutoSaveTime = 0L;
   private int lastRegistryFingerprint = 0;
   private boolean profileDirty = false;
   private long lastProfileChangeTime = 0L;
   private String title = "";
   public String activeProfile = "default";
   public final ItemListSetting itemRegistry = new ItemListSetting(this, "modules.settings.auto_market.item_registry").onChanged(() -> {
      if (this.autoMarketController != null) {
         this.autoMarketController.notifyRegistryChanged();
      }

      this.markProfileDirty();
   });
   public final BooleanSetting autoRepair = (new BooleanSetting(this, "modules.settings.auto_market.auto_repair") {
      @Override
      public void setEnabled(boolean enabled) {
         super.setEnabled(enabled);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   }).enabled(true);
   public final ModeSetting unitModeGlobal = new ModeSetting(this, "modules.settings.auto_market.unit_mode_global") {
      @Override
      public void setValue(Value value) {
         super.setValue(value);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
         if (!AutoMarket.this.loading && !AutoMarket.this.loadingProfile) {
            AutoMarket.this.configManager.save(AutoMarket.this.activeProfile);
         }
      }
   };
   public final Value unitModeVal = new Value(this.unitModeGlobal, "Unit").select();
   public final Value sumModeVal = new Value(this.unitModeGlobal, "Sum");
   public static PriceEntry editingEntry;
   public final ColorSetting cheapColor = (new ColorSetting(this, "modules.settings.auto_market.cheap_color") {
      @Override
      public void setColor(ColorRGBA color) {
         super.setColor(color);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   }).color(new ColorRGBA(128.0F, 255.0F, 0.0F, 204.0F)).alpha(true);
   public final ColorSetting expensiveColor = (new ColorSetting(this, "modules.settings.auto_market.expensive_color") {
      @Override
      public void setColor(ColorRGBA color) {
         super.setColor(color);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   }).color(new ColorRGBA(255.0F, 0.0F, 0.0F, 200.0F)).alpha(true);
   public final SliderSetting refreshRate = (new SliderSetting(this, "modules.settings.auto_market.refresh_rate") {
      @Override
      public void setCurrentValue(float val) {
         float previous = this.getCurrentValue();
         super.setCurrentValue(val);
         if (Float.compare(previous, this.getCurrentValue()) != 0) {
            AutoMarket.this.autoMarketController.notifyRegistryChanged();
            AutoMarket.this.markProfileDirty();
         }
      }
   }).min(10.0F).max(1000.0F).step(1.0F).currentValue(77.0F).suffix("ms");
   public final SliderSetting confirmDelay = (new SliderSetting(this, "modules.settings.auto_market.confirm_delay") {
      @Override
      public void setCurrentValue(float val) {
         float previous = this.getCurrentValue();
         super.setCurrentValue(val);
         if (Float.compare(previous, this.getCurrentValue()) != 0) {
            AutoMarket.this.autoMarketController.notifyRegistryChanged();
            AutoMarket.this.markProfileDirty();
         }
      }
   }).min(0.0F).max(1000.0F).step(1.0F).currentValue(173.0F).suffix("ms").maxMultiplier(5);
   public final SliderSetting restartDelay = (new SliderSetting(this, "modules.settings.auto_market.restart_delay") {
      @Override
      public void setCurrentValue(float val) {
         float previous = this.getCurrentValue();
         super.setCurrentValue(val);
         if (Float.compare(previous, this.getCurrentValue()) != 0) {
            AutoMarket.this.autoMarketController.notifyRegistryChanged();
            AutoMarket.this.markProfileDirty();
         }
      }
   }).min(0.0F).max(5000.0F).step(10.0F).currentValue(1500.0F).suffix("ms").maxMultiplier(5);
   public final SliderSetting sellInterval = (new SliderSetting(this, "modules.settings.auto_market.sell_interval") {
      @Override
      public void setCurrentValue(float val) {
         float previous = this.getCurrentValue();
         super.setCurrentValue(val);
         if (Float.compare(previous, this.getCurrentValue()) != 0) {
            AutoMarket.this.autoMarketController.notifyRegistryChanged();
            AutoMarket.this.markProfileDirty();
         }
      }
   }).min(0.1F).max(5.0F).step(0.1F).currentValue(1.0F).suffix("s");
   public final SliderSetting sellTax = (new SliderSetting(this, "modules.settings.auto_market.sell_tax") {
      @Override
      public void setCurrentValue(float val) {
         float previous = this.getCurrentValue();
         super.setCurrentValue(val);
         if (Float.compare(previous, this.getCurrentValue()) != 0) {
            AutoMarket.this.autoSellController.setSellTaxPercent(this.getCurrentValue());
            AutoMarket.this.markProfileDirty();
         }
      }
   }).min(0.0F).max(25.0F).step(0.1F).currentValue(2.0F).suffix("%");
   public final StringSetting sellCommand = (new StringSetting(this, "modules.settings.auto_market.sell_command") {
      @Override
      public void setText(String text) {
         super.setText(text);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   }).text("/wystaw {quantity} {price}");
   public final BooleanSetting showHistory = (new BooleanSetting(this, "modules.settings.auto_market.show_history") {
      @Override
      public void setEnabled(boolean enabled) {
         super.setEnabled(enabled);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   }).enabled(true);
   public final SliderSetting reconnectDelay = (new SliderSetting(this, "modules.settings.auto_market.reconnect_delay") {
      @Override
      public void setCurrentValue(float val) {
         float previous = this.getCurrentValue();
         super.setCurrentValue(val);
         if (Float.compare(previous, this.getCurrentValue()) != 0) {
            AutoMarket.this.autoMarketController.notifyRegistryChanged();
            AutoMarket.this.markProfileDirty();
         }
      }
   }).min(0.0F).max(30.0F).step(1.0F).currentValue(5.0F).suffix("s");
   public final StringSetting discordWebhookUrl = (new StringSetting(this, "modules.settings.auto_market.webhook_url", "") {
      @Override
      public void setText(String text) {
         String url = text == null ? "" : text;
         if (!url.equals(this.getText())) {
            super.setText(url);
            if (!AutoMarket.this.isLoading()) {
               WebhookConfig.save(url);
               if (!AutoMarket.this.loadingProfile) {
                  String profile = AutoMarket.this.getActiveProfile();
                  Runnable save = () -> {
                     if (profile.equals(AutoMarket.this.getActiveProfile())) {
                        AutoMarket.this.configManager.save(profile);
                     }
                  };
                  if (!GuiSaveBatch.defer(AutoMarket.this.configManager, save)) {
                     save.run();
                  }
               }
            }
         }
      }
   }).text("");
   public final BooleanSetting autoJump = (new BooleanSetting(this, "modules.settings.auto_market.auto_jump") {
      @Override
      public void setEnabled(boolean enabled) {
         super.setEnabled(enabled);
         AutoMarket.this.resetAntiAfkState();
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   }).enabled(false);
   public final BooleanSetting autoReconnect = (new BooleanSetting(this, "modules.settings.auto_market.auto_reconnect") {
      @Override
      public void setEnabled(boolean enabled) {
         super.setEnabled(enabled);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   }).enabled(true);
   public final ModeSetting highlightMode = new ModeSetting(this, "modules.settings.auto_market.highlight_mode") {
      @Override
      public void setValue(Value value) {
         super.setValue(value);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   };
   public final Value highlightNone = new Value(this.highlightMode, "None");
   public final Value highlightBorder = new Value(this.highlightMode, "Border").select();
   public final Value highlightFill = new Value(this.highlightMode, "Fill");
   public final BooleanSetting aggressiveMode = new BooleanSetting(this, "modules.settings.auto_market.aggressive_mode") {
      @Override
      public void toggle() {
         this.setEnabled(!this.isEnabled());
         AutoMarket.this.configManager.save(AutoMarket.this.activeProfile);
      }

      @Override
      public void setEnabled(boolean enabled) {
         super.setEnabled(enabled);
         if (enabled) {
            AutoMarket.this.refreshSlotSetting.setCurrentValue(0.0F);
            AutoMarket.this.autoMarketController.setRefreshSlot(0);
            AutoMarket.this.rapyMode.setEnabled(false);
            AutoMarket.this.minestarMode.setEnabled(false);
         }

         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   };
   public final BooleanSetting fastPackets = (new BooleanSetting(this, "modules.settings.auto_market.fast_packets") {
      @Override
      public void setEnabled(boolean enabled) {
         super.setEnabled(enabled);
         AutoMarket.this.autoMarketController.setFastPackets(enabled);
         AutoMarket.this.markProfileDirty();
      }
   }).enabled(true);
   public final BooleanSetting blankScreen = new BooleanSetting(this, "modules.settings.auto_market.blank_screen") {
      @Override
      public void toggle() {
         this.setEnabled(!this.isEnabled());
      }

      @Override
      public void setEnabled(boolean enabled) {
         super.setEnabled(enabled);
         AutoMarket.this.markProfileDirty();
      }
   };
   public final BooleanSetting debugScreenInfo = new BooleanSetting(this, "modules.settings.auto_market.debug_screen_info") {
      @Override
      public void setEnabled(boolean enabled) {
         super.setEnabled(enabled);
         AutoMarket.this.autoMarketController.debugMode = enabled;
         AutoMarket.this.autoMarketController.setScannerDebug(enabled);
         AutoMarket.this.markProfileDirty();
      }
   };
   public final StringSetting marketCommand = (new StringSetting(this, "modules.settings.auto_market.market_command") {
      @Override
      public void setText(String text) {
         super.setText(text);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   }).text("/ah");
   public final StringSetting customMarketTitle = (new StringSetting(this, "modules.settings.auto_market.custom_title") {
      @Override
      public void setText(String text) {
         super.setText(text);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   }).text("");
   public final BooleanSetting ignoreMarketTitle = new BooleanSetting(this, "modules.settings.auto_market.ignore_market_title") {
      @Override
      public void setEnabled(boolean enabled) {
         super.setEnabled(enabled);
         AutoMarket.this.autoMarketController.setIgnoreMarketTitle(enabled);
         AutoMarket.this.markProfileDirty();
      }
   };
   private static final String MINESTAR_LORE_REGEX = "(?i).*(?:Cena|Koszt|Price).*?(?:\\$\\s*)?([\\d\\s.,]+(?:mld|[kmbt])?)\\s*\\$?.*";
   public final BooleanSetting rapyMode = new BooleanSetting(this, "modules.settings.auto_market.rapy_mode") {
      @Override
      public void toggle() {
         this.setEnabled(!this.isEnabled());
         AutoMarket.this.configManager.save(AutoMarket.this.activeProfile);
      }

      @Override
      public void setEnabled(boolean enabled) {
         super.setEnabled(enabled);
         AutoMarket.this.autoMarketController.setRapyMode(enabled);
         if (enabled) {
            AutoMarket.this.confirmSlotSetting.setCurrentValue(11.0F);
            AutoMarket.this.refreshSlotSetting.setCurrentValue(1.0F);
            AutoMarket.this.autoMarketController.setConfirmSlot(11);
            AutoMarket.this.autoMarketController.setRefreshSlot(1);
            AutoMarket.this.aggressiveMode.setEnabled(false);
            AutoMarket.this.minestarMode.setEnabled(false);
            AutoMarket.this.ignoreMarketTitle.setEnabled(true);
         }

         AutoMarket.this.markProfileDirty();
      }
   };
   public final BooleanSetting minestarMode = new BooleanSetting(this, "modules.settings.auto_market.minestar_mode") {
      @Override
      public void toggle() {
         this.setEnabled(!this.isEnabled());
         AutoMarket.this.configManager.save(AutoMarket.this.activeProfile);
      }

      @Override
      public void setEnabled(boolean enabled) {
         super.setEnabled(enabled);
         AutoMarket.this.autoMarketController.setMinestarMode(enabled);
         AutoMarket.this.autoSellController.setMinestarConfirmationMode(enabled);
         if (enabled) {
            AutoMarket.this.rapyMode.setEnabled(false);
            AutoMarket.this.aggressiveMode.setEnabled(false);
            AutoMarket.this.ignoreMarketTitle.setEnabled(true);
            AutoMarket.this.loreRegex.setText("(?i).*(?:Cena|Koszt|Price).*?(?:\\$\\s*)?([\\d\\s.,]+(?:mld|[kmbt])?)\\s*\\$?.*");
         } else if (!AutoMarket.this.rapyMode.isEnabled()) {
            AutoMarket.this.ignoreMarketTitle.setEnabled(false);
         }

         AutoMarket.this.markProfileDirty();
      }
   };
   public final SliderSetting minestarNextSlot = (new SliderSetting(
         this, "modules.settings.auto_market.minestar_next_slot", () -> !this.minestarMode.isEnabled()
      ) {
         @Override
         public void setCurrentValue(float val) {
            float previous = this.getCurrentValue();
            super.setCurrentValue(val);
            if (Float.compare(previous, this.getCurrentValue()) != 0) {
               AutoMarket.this.markProfileDirty();
            }
         }
      })
      .min(0.0F)
      .max(53.0F)
      .step(1.0F)
      .currentValue(53.0F);
   public final SliderSetting minestarPrevSlot = (new SliderSetting(
         this, "modules.settings.auto_market.minestar_prev_slot", () -> !this.minestarMode.isEnabled()
      ) {
         @Override
         public void setCurrentValue(float val) {
            float previous = this.getCurrentValue();
            super.setCurrentValue(val);
            if (Float.compare(previous, this.getCurrentValue()) != 0) {
               AutoMarket.this.markProfileDirty();
            }
         }
      })
      .min(0.0F)
      .max(53.0F)
      .step(1.0F)
      .currentValue(52.0F);
   public final SliderSetting confirmSlotSetting = (new SliderSetting(this, "modules.settings.auto_market.confirm_slot") {
      @Override
      public void setCurrentValue(float val) {
         float previous = this.getCurrentValue();
         super.setCurrentValue(val);
         if (Float.compare(previous, this.getCurrentValue()) != 0) {
            AutoMarket.this.autoMarketController.notifyRegistryChanged();
            AutoMarket.this.markProfileDirty();
         }
      }
   }).min(0.0F).max(53.0F).step(1.0F).currentValue(10.0F);
   public final SliderSetting sortingSlotSetting = (new SliderSetting(this, "modules.settings.auto_market.sorting_slot") {
      @Override
      public void setCurrentValue(float val) {
         float previous = this.getCurrentValue();
         super.setCurrentValue(val);
         if (Float.compare(previous, this.getCurrentValue()) != 0) {
            AutoMarket.this.autoMarketController.notifyRegistryChanged();
            AutoMarket.this.markProfileDirty();
         }
      }
   }).min(0.0F).max(53.0F).step(1.0F).currentValue(53.0F);
   public final SliderSetting refreshSlotSetting = (new SliderSetting(this, "modules.settings.auto_market.refresh_slot") {
      @Override
      public void setCurrentValue(float val) {
         float previous = this.getCurrentValue();
         super.setCurrentValue(val);
         if (Float.compare(previous, this.getCurrentValue()) != 0) {
            AutoMarket.this.autoMarketController.notifyRegistryChanged();
            AutoMarket.this.markProfileDirty();
         }
      }
   }).min(0.0F).max(53.0F).step(1.0F).currentValue(51.0F);
   public final SliderSetting nextPageSlotSetting = (new SliderSetting(this, "modules.settings.auto_market.next_page_slot") {
      @Override
      public void setCurrentValue(float val) {
         float previous = this.getCurrentValue();
         super.setCurrentValue(val);
         if (Float.compare(previous, this.getCurrentValue()) != 0) {
            AutoMarket.this.autoMarketController.notifyRegistryChanged();
            AutoMarket.this.markProfileDirty();
         }
      }
   }).min(0.0F).max(53.0F).step(1.0F).currentValue(53.0F);
   public final BooleanSetting autoSellEnabled = new BooleanSetting(this, "modules.settings.auto_market.auto_sell") {
      @Override
      public void setEnabled(boolean enabled) {
         super.setEnabled(enabled);
         if (AutoMarket.this.autoSellController != null) {
            AutoMarket.this.autoSellController.setAutoSellEnabled(enabled);
         }

         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   };
   public final BooleanSetting webhookScreenshot = new BooleanSetting(this, "modules.settings.auto_market.webhook_screenshot") {
      @Override
      public void setEnabled(boolean enabled) {
         super.setEnabled(enabled);
         if (AutoMarket.this.autoMarketController != null) {
            AutoMarket.this.autoMarketController.setWebhookScreenshot(enabled);
         }

         AutoMarket.this.markProfileDirty();
      }
   };
   public final StringSetting loreRegex = (new StringSetting(this, "modules.settings.auto_market.lore_regex") {
      @Override
      public void setText(String text) {
         super.setText(text);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   }).text("(?i).*(?:Koszt|Cena|Price).*?(?:\\$\\s*)?([\\d\\s.,]+(?:mld|[kmbt])?)\\s*\\$?.*");
   public final StringSetting loreSellerRegex = (new StringSetting(this, "modules.settings.auto_market.lore_seller_regex") {
      @Override
      public void setText(String text) {
         super.setText(text);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   }).text("");
   public final StringSetting confirmItemName = (new StringSetting(this, "modules.settings.auto_market.confirm_item_name") {
      @Override
      public void setText(String text) {
         super.setText(text);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   }).text("");
   public final StringSetting sortingKeyword = (new StringSetting(this, "modules.settings.auto_market.sorting_keyword") {
      @Override
      public void setText(String text) {
         super.setText(text);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   }).text("najnowsz");
   public final ModeSetting accountType = new ModeSetting(this, "modules.settings.auto_market.account_type") {
      @Override
      public void setValue(Value value) {
         super.setValue(value);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   };
   public final Value premium = new Value(this.accountType, "modules.settings.auto_market.account_type.premium");
   public final Value nonPremium = new Value(this.accountType, "modules.settings.auto_market.account_type.non_premium").select();
   public final StringSetting password = (new StringSetting(this, "modules.settings.auto_market.login_password", this.premium::isSelected) {
      @Override
      public void setText(String text) {
         super.setText(text);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   }).text("123123");
   public final StringSetting loginCommand = (new StringSetting(this, "modules.settings.auto_market.login_command", this.premium::isSelected) {
      @Override
      public void setText(String text) {
         super.setText(text);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
         AutoMarket.this.markProfileDirty();
      }
   }).text("/login {password}");
   public final BindSetting openBind = new BindSetting(this, "modules.settings.auto_market.open_bind") {
      @Override
      public void setKey(int key) {
         super.setKey(key);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
      }
   };
   public final BindSetting quickAddBind = new BindSetting(this, "modules.settings.auto_market.quick_add_bind") {
      @Override
      public void setKey(int key) {
         super.setKey(key);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
      }
   };
   public final BindSetting scanKey = new BindSetting(this, "modules.settings.auto_market.scan_key") {
      @Override
      public void setKey(int key) {
         super.setKey(key);
         AutoMarket.this.autoMarketController.notifyRegistryChanged();
      }
   };
   private final ButtonSetting toggleMarket = new ButtonSetting(this, "modules.settings.auto_market.toggle_market").action(() -> openCsGuiTab(4));
   private final ButtonSetting openConfig = new ButtonSetting(this, "modules.settings.auto_market.open_config").action(() -> openCsGuiTab(5));
   private final EventListener<ReceivePacketEvent> onPacket = event -> {
      if (!AutoLeave.isStashing()) {
         Packet<?> p = event.getPacket();
         if (!(p instanceof BundleS2CPacket bundle)) {
            if (p instanceof GameMessageS2CPacket packet) {
               Text msg = packet.comp_763();
               boolean overlay = packet.comp_906();
               if (!this.minestarMode.isEnabled()) {
                  this.autoMarketController.onChatMessage(msg, overlay);
               }

               this.lobbyController.onChatMessage(msg, overlay);
            } else if (p instanceof TitleS2CPacket titlePacket) {
               if (!this.minestarMode.isEnabled()) {
                  this.handleTitleText(titlePacket.comp_2281());
               }
            } else if (p instanceof SubtitleS2CPacket subtitlePacket && !this.minestarMode.isEnabled()) {
               this.handleTitleText(subtitlePacket.comp_2280());
            }
         } else {
            if (!this.minestarMode.isEnabled()) {
               for (Packet<?> sub : bundle.getPackets()) {
                  if (sub instanceof TitleS2CPacket title) {
                     this.handleTitleText(title.comp_2281());
                  } else if (sub instanceof SubtitleS2CPacket subtitle) {
                     this.handleTitleText(subtitle.comp_2280());
                  }
               }
            }
         }
      }
   };
   private final EventListener<KeyPressEvent> onKey = event -> {
      if (!AutoLeave.isStashing()) {
         if (this.openBind.isKey(event.getKey()) && mc.currentScreen == null) {
            openCsGuiTab(4);
         }

         if (event.getAction() == 1 && this.quickAddBind.isKey(event.getKey()) && mc.currentScreen instanceof HandledScreen<?> handledScreen) {
            double mouseX = mc.mouse.getX() * mc.getWindow().getScaledWidth() / mc.getWindow().getWidth();
            double mouseY = mc.mouse.getY() * mc.getWindow().getScaledHeight() / mc.getWindow().getHeight();
            int guiX = ((HandledScreenAccessor)handledScreen).getX();
            int guiY = ((HandledScreenAccessor)handledScreen).getY();
            Slot foundSlot = null;

            for (Slot slot : handledScreen.getScreenHandler().slots) {
               int slotX = guiX + slot.x;
               int slotY = guiY + slot.y;
               if (mouseX >= slotX && mouseX < slotX + 16 && mouseY >= slotY && mouseY < slotY + 16) {
                  foundSlot = slot;
                  break;
               }
            }

            if (foundSlot != null && foundSlot.hasStack()) {
               PriceEntry entry = ItemStackExtractor.extract(foundSlot.getStack());
               if (entry != null) {
                  mc.setScreen(new QuickAddScreen(handledScreen, entry, foundSlot.getStack()));
               }
            }
         }

         if (event.getAction() == 1 && this.scanKey.isKey(event.getKey())) {
            if (this.autoMarketController.isActive()) {
               this.autoMarketController.cancel();
               BKClientInit.getInstance()
                  .getNotificationManager()
                  .addNotification(NotificationType.ERROR, Localizator.translate("modules.notifications.auto_market.scanner_off"));
            } else {
               this.syncControllersConfig();
               this.autoMarketController.start();
               if (mc.currentScreen == null && mc.player != null && this.shouldOpenMarketFromScanKey()) {
                  this.autoMarketController.forceMarketOpen();
               }

               BKClientInit.getInstance()
                  .getNotificationManager()
                  .addNotification(NotificationType.SUCCESS, Localizator.translate("modules.notifications.auto_market.scanner_on"));
            }
         }
      }
   };
   private final EventListener<HudRenderEvent> onHud = event -> {
      if (mc.currentScreen == null) {
         this.title = "";
      }
   };
   private final EventListener<ContainerClickEvent> onClick = event -> {};
   private final EventListener<ContainerReleaseEvent> onRelease = event -> {};
   private final EventListener<InputEvent> onJumpInput = event -> {
      if (!AutoLeave.isStashing()) {
         if (this.isEnabled() && this.autoJump.isEnabled() && this.jumper.wantsJump() && mc.player != null) {
            event.setJump(true);
         }
      }
   };

   public boolean isLoading() {
      return this.loading;
   }

   public void setLoading(boolean loading) {
      this.loading = loading;
   }

   public void setLoadingProfile(boolean loadingProfile) {
      this.loadingProfile = loadingProfile;
   }

   public boolean isLoadingProfile() {
      return this.loadingProfile;
   }

   public String getActiveProfile() {
      return this.activeProfile;
   }

   public void saveBeforeProfileSwitch() {
      if (!this.loading && !this.loadingProfile && this.configManager != null) {
         GuiSaveBatch.flush();
         this.configManager.save(this.getActiveProfile());
      }
   }

   public void setActiveProfile(String profile) {
      this.activeProfile = profile;
   }

   public void markProfileDirty() {
      if (!this.loading && !this.loadingProfile) {
         this.profileDirty = true;
         this.lastProfileChangeTime = System.currentTimeMillis();
      }
   }

   public void addEntry(PriceEntry entry) {
      if (!this.itemRegistry.getValue().contains(entry)) {
         this.itemRegistry.getValue().add(entry);
         this.itemRegistry.notifyChanged();
      }
   }

   private static void openCsGuiTab(int category) {
      if (category == 4) {
         if (mc.currentScreen instanceof ClickSysScreen screen) {
            screen.openAutoMarket();
         } else {
            AutoMarketScreen.open();
         }
      } else if (category == 5 && mc.currentScreen instanceof ClickSysScreen screen) {
         screen.openConfigs();
      } else if (category == 5 && BKClientInit.getInstance().getMenuScreen() instanceof ClickSysScreen menu) {
         mc.setScreen(menu);
         menu.openConfigs();
      } else if (category == 5) {
         ClickSysScreen clickGui = new ClickSysScreen();
         mc.setScreen(clickGui);
         clickGui.openConfigs();
      } else {
         MenuScreen screen = BKClientInit.getInstance().getMenuScreen();
         if (screen != null) {
            mc.setScreen(screen);
         }
      }
   }

   public void onMinestarMessage(MinestarPacketRouter.Message message) {
      if (!AutoLeave.isStashing()) {
         if (this.minestarMode.isEnabled()) {
            if (message.event() != null) {
               this.autoSellController.onMinestarEvent(message.event());
            }

            if (message.chat()) {
               this.autoMarketController.onMinestarChatMessage(message.text(), message.event());
            }
         }
      }
   }

   private void handleTitleText(Text text) {
      if (text != null) {
         String clean = BK_RE_0.matcher(ItemStackExtractor.toLegacy(text)).replaceAll("").trim().toLowerCase();
         clean = ItemStackExtractor.toReadablePlain(text).trim().toLowerCase();
         if (!clean.isEmpty()) {
            this.autoSellController.onTitleMessage(clean);
            this.autoMarketController.onTitleMessage(clean);
         }
      }
   }

   private boolean shouldOpenMarketFromScanKey() {
      return !this.rapyMode.isEnabled() && !this.minestarMode.isEnabled();
   }

   @Generated
   public EventListener<HudRenderEvent> getOnHud() {
      return this.onHud;
   }

   @Generated
   public EventListener<ContainerClickEvent> getOnClick() {
      return this.onClick;
   }

   @Generated
   public EventListener<ContainerReleaseEvent> getOnRelease() {
      return this.onRelease;
   }

   public AutoMarket() {
      this.getSettings().clear();
      this.getSettings()
         .addAll(
            List.of(
               this.configName,
               this.openBind,
               this.quickAddBind,
               this.scanKey,
               this.autoJump,
               this.autoRepair,
               this.discordWebhookUrl,
               this.webhookScreenshot,
               this.cheapColor,
               this.expensiveColor,
               this.aggressiveMode,
               this.rapyMode,
               this.minestarMode,
               this.blankScreen,
               this.toggleMarket,
               this.openConfig
            )
         );
      this.lobbyController.setOnFlowComplete(() -> {
         this.syncControllersConfig();
         this.autoMarketController.start();
         this.autoMarketController.forceMarketOpen();
      });
      WebhookConfig.load();
      this.discordWebhookUrl.setText(WebhookConfig.getUrl());
   }

   public void finishInitialization() {
      if (this.loading) {
         try {
            String profileToLoad = this.configName.getText();
            if (profileToLoad != null && !profileToLoad.isEmpty()) {
               this.activeProfile = profileToLoad;
               this.configManager.load(profileToLoad);
               this.lastRegistrySize = this.itemRegistry.getValue().size();
               this.lastPriceVersion = (int)this.autoMarketController.getPriceVersion();
               this.lastRegistryFingerprint = this.registryFingerprint();
            }
         } finally {
            this.loading = false;
            String webhookValue = this.discordWebhookUrl.getText();
            if (webhookValue != null && !webhookValue.isEmpty()) {
               WebhookConfig.save(webhookValue);
            }
         }
      }
   }

   @Override
   public List<Setting> getDisplaySettings() {
      return this.getSettings().stream().filter(s -> s != this.aggressiveMode && s != this.rapyMode && s != this.minestarMode).toList();
   }

   public void syncControllersConfig() {
      this.autoMarketController.setPauseGate(this::isAutoJumping);
      this.autoMarketController.setEntries(this.itemRegistry.getValue());
      this.autoMarketController.setMarketCommand(this.marketCommand.getText());
      this.autoMarketController.setConfirmSlot((int)this.confirmSlotSetting.getCurrentValue());
      this.autoMarketController.setScannerDebug(this.debugScreenInfo.isEnabled());
      this.autoMarketController.setLoreRegex(this.loreRegex.getText());
      this.autoMarketController.setLoreSellerRegex(this.loreSellerRegex.getText());
      boolean rapy = this.rapyMode.isEnabled();
      boolean mineStar = this.minestarMode.isEnabled();
      this.autoMarketController.setRapyMode(rapy);
      this.autoMarketController.setMinestarMode(mineStar);
      this.autoMarketController.setIgnoreMarketTitle(mineStar || rapy);
      String address = mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address.toLowerCase() : "";
      boolean isAn = address.contains(XSK.ANARCHIA_GG) || address.contains(XSK.ANARCHIA_PL);
      if (isAn && !rapy && !mineStar) {
         this.autoMarketController.setIsAnarchia(true);
         this.autoMarketController.setSortingSlot(53);
         this.autoMarketController.setNextPageSlot(51);
         this.autoMarketController.setSortingKeyword(XSK.SORT_KW_NOWSZE);
         this.autoMarketController.setAggressiveMode(true);
      } else {
         this.autoMarketController.setIsAnarchia(false);
         this.autoMarketController.setSortingSlot((int)this.sortingSlotSetting.getCurrentValue());
         this.autoMarketController.setNextPageSlot((int)this.nextPageSlotSetting.getCurrentValue());
         this.autoMarketController.setSortingKeyword(this.sortingKeyword.getText());
         this.autoMarketController.setAggressiveMode(this.aggressiveMode.isEnabled());
      }

      this.autoMarketController.setRefreshSlot((int)this.refreshSlotSetting.getCurrentValue());
      this.autoMarketController.setFastPackets(this.fastPackets.isEnabled());
      this.autoMarketController.setConfirmDelayMs((int)this.confirmDelay.getCurrentValue());
      this.autoMarketController.setConfirmAttempts(this.confirmDelay.getMultiplier());
      this.autoMarketController.setRefreshDelayMs((int)this.refreshRate.getCurrentValue());
      this.autoMarketController.setRestartDelayMs((int)this.restartDelay.getCurrentValue());
      this.reconnectController.setDelaySeconds((int)this.reconnectDelay.getCurrentValue());
      this.autoSellController.setSellCommandTemplate(this.sellCommand.getText());
      this.autoSellController.setSellIntervalMs((long)(this.sellInterval.getCurrentValue() * 1000.0F));
      this.autoSellController.setSellTaxPercent(this.sellTax.getCurrentValue());
      this.autoSellController.setAutoSellEnabled(this.autoSellEnabled.isEnabled());
      this.autoSellController.setAutoRepairEnabled(this.autoRepair.isEnabled());
      this.autoMarketController.setWebhookUrl(this.discordWebhookUrl.getText());
      this.autoSellController.setWebhookUrl(this.discordWebhookUrl.getText());
      this.autoMarketController.setWebhookScreenshot(this.webhookScreenshot.isEnabled());
      this.autoMarketController.setCustomMarketTitle(this.customMarketTitle.getText());
      this.autoMarketController.setMinestarSlots((int)this.minestarNextSlot.getCurrentValue(), (int)this.minestarPrevSlot.getCurrentValue());
      this.autoSellController.setMinestarSellMode(mineStar || rapy);
      this.autoSellController.setMinestarConfirmationMode(mineStar);
      this.autoMarketController.setConfirmItemName(this.confirmItemName.getText());
      this.autoSellController.setScanner(this.autoMarketController.getScanner());
   }

   @Override
   public void tick() {
      if (!AutoLeave.isStashing()) {
         long now2 = System.currentTimeMillis();
         if (now2 - this.lastSyncMs >= 500L) {
            this.syncControllersConfig();
            this.lastSyncMs = now2;
         }

         this.handleAntiAfk();
         long now = System.currentTimeMillis();
         int currentSize = this.itemRegistry.getValue().size();
         int currentPriceVersion = (int)this.autoMarketController.getPriceVersion();
         boolean sizeChanged = currentSize != this.lastRegistrySize;
         boolean versionChanged = currentPriceVersion != this.lastPriceVersion;
         boolean periodic = false;
         if (now - this.lastAutoSaveTime > 30000L) {
            this.lastAutoSaveTime = now;
            int fingerprint = this.registryFingerprint();
            periodic = fingerprint != this.lastRegistryFingerprint;
            this.lastRegistryFingerprint = fingerprint;
         }

         if (sizeChanged || versionChanged || periodic) {
            if ((sizeChanged || periodic) && this.lastRegistrySize != -1 && !this.loading) {
               this.autoMarketController.notifyRegistryChanged();
               currentPriceVersion = (int)this.autoMarketController.getPriceVersion();
            }

            this.lastRegistrySize = currentSize;
            this.lastPriceVersion = currentPriceVersion;
            this.lastAutoSaveTime = now;
            if (sizeChanged || versionChanged) {
               this.lastRegistryFingerprint = this.registryFingerprint();
            }
         }

         if (this.profileDirty && now - this.lastProfileChangeTime > 500L && !this.loading && !this.loadingProfile && !GuiSaveBatch.isEditing()) {
            this.configManager.save(this.activeProfile);
            this.profileDirty = false;
         }

         this.lobbyController.onTick();
         this.autoMarketController.onTick();
         if (this.reconnectController.isReconnecting() && mc.player != null && mc.currentScreen == null) {
            this.reconnectController.setReconnecting(false);
            this.lobbyController.onAutoReconnectComplete();
         }

         super.tick();
      }
   }

   private void handleAntiAfk() {
      if (this.autoJump.isEnabled() && mc.player != null) {
         long now = System.currentTimeMillis();
         if (this.reopenTime > 0L) {
            if (now >= this.reopenTime) {
               this.reopenTime = 0L;
               if (this.autoMarketController.isActive() && mc.currentScreen == null) {
                  this.autoMarketController.forceMarketOpen();
               }
            }
         } else {
            AutoCFG autoCfg = AutoCFG.getInstance();
            if (autoCfg == null || !autoCfg.isScanning() || this.jumper.busy()) {
               if (this.jumper.tick(this::closeScreenForJump)) {
                  this.reopenTime = now + 2000L;
               }
            }
         }
      } else {
         this.resetAntiAfkState();
      }
   }

   private void closeScreenForJump() {
      if (mc.player != null) {
         mc.player.closeHandledScreen();
      }

      if (mc.currentScreen != null) {
         mc.setScreen(null);
      }
   }

   public void prepareForAutoLeave() {
      this.autoMarketController.cancel();
      this.autoSellController.reset();
      this.lobbyController.stopAll();
      this.reconnectController.cancel();
      this.resetAntiAfkState();
   }

   private void resetAntiAfkState() {
      this.jumper.reset();
      this.reopenTime = 0L;
   }

   @Override
   protected boolean shouldAutoSaveOnToggle() {
      return false;
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.syncControllersConfig();
      Hud hud = BKClientInit.getInstance().getHud();
      if (hud != null) {
         hud.getElements().stream().filter(element -> element instanceof AutoMarketHud).forEach(element -> element.setShowing(true));
      }
   }

   @Override
   public void onDisable() {
      this.autoMarketController.cancel();
      this.lobbyController.reset();
      this.reconnectController.reset();
      this.autoSellController.reset();
      this.resetAntiAfkState();
      if (!this.loading && !this.loadingProfile) {
         this.configManager.save(this.activeProfile);
         this.profileDirty = false;
      }

      super.onDisable();
   }

   public void shutdown() {
      this.autoMarketController.shutdown();
   }

   public AutoMarketConfigManager getConfigManager() {
      return this.configManager;
   }

   public AutoMarketController getAutoMarketController() {
      return this.autoMarketController;
   }

   public boolean isAutoJumping() {
      return this.isEnabled() && this.autoJump.isEnabled() && this.jumper.busy();
   }

   public LobbyController getLobbyController() {
      return this.lobbyController;
   }

   public ReconnectController getReconnectController() {
      return this.reconnectController;
   }

   public AutoSellController getAutoSellController() {
      return this.autoSellController;
   }

   @Generated
   public EventListener<ReceivePacketEvent> getOnPacket() {
      return this.onPacket;
   }

   @Generated
   public EventListener<KeyPressEvent> getOnKey() {
      return this.onKey;
   }

   public List<Setting> getAllPersistentSettings() {
      List<Setting> all = new ArrayList<>();
      all.add(this.openBind);
      all.add(this.quickAddBind);
      all.add(this.scanKey);
      all.add(this.refreshRate);
      all.add(this.confirmDelay);
      all.add(this.restartDelay);
      all.add(this.sellInterval);
      all.add(this.sellTax);
      all.add(this.sellCommand);
      all.add(this.showHistory);
      all.add(this.reconnectDelay);
      all.add(this.autoJump);
      all.add(this.autoReconnect);
      all.add(this.highlightMode);
      all.add(this.aggressiveMode);
      all.add(this.fastPackets);
      all.add(this.blankScreen);
      all.add(this.debugScreenInfo);
      all.add(this.marketCommand);
      all.add(this.customMarketTitle);
      all.add(this.ignoreMarketTitle);
      all.add(this.rapyMode);
      all.add(this.minestarMode);
      all.add(this.minestarNextSlot);
      all.add(this.minestarPrevSlot);
      all.add(this.confirmSlotSetting);
      all.add(this.sortingSlotSetting);
      all.add(this.refreshSlotSetting);
      all.add(this.nextPageSlotSetting);
      all.add(this.autoSellEnabled);
      all.add(this.loreRegex);
      all.add(this.loreSellerRegex);
      all.add(this.autoRepair);
      all.add(this.cheapColor);
      all.add(this.expensiveColor);
      all.add(this.accountType);
      all.add(this.password);
      all.add(this.loginCommand);
      all.add(this.configName);
      all.add(this.discordWebhookUrl);
      all.add(this.webhookScreenshot);
      all.add(this.unitModeGlobal);
      all.add(this.itemRegistry);
      return all;
   }

   public List<Setting> getMarketSettings() {
      List<Setting> all = new ArrayList<>();
      all.add(this.openBind);
      all.add(this.quickAddBind);
      all.add(this.scanKey);
      all.add(this.refreshRate);
      all.add(this.confirmDelay);
      all.add(this.restartDelay);
      all.add(this.aggressiveMode);
      all.add(this.fastPackets);
      all.add(this.blankScreen);
      all.add(this.debugScreenInfo);
      all.add(this.unitModeGlobal);
      all.add(this.autoJump);
      all.add(this.autoRepair);
      all.add(this.autoSellEnabled);
      all.add(this.sellInterval);
      all.add(this.sellTax);
      all.add(this.showHistory);
      all.add(this.discordWebhookUrl);
      all.add(this.webhookScreenshot);
      all.add(this.accountType);
      all.add(this.password);
      all.add(this.loginCommand);
      all.add(this.sellCommand);
      all.add(this.marketCommand);
      all.add(this.customMarketTitle);
      all.add(this.ignoreMarketTitle);
      all.add(this.rapyMode);
      all.add(this.minestarMode);
      all.add(this.minestarNextSlot);
      all.add(this.minestarPrevSlot);
      all.add(this.confirmSlotSetting);
      all.add(this.sortingSlotSetting);
      all.add(this.refreshSlotSetting);
      all.add(this.nextPageSlotSetting);
      all.add(this.sortingKeyword);
      all.add(this.confirmItemName);
      all.add(this.loreRegex);
      all.add(this.loreSellerRegex);
      all.add(this.itemRegistry);
      return all;
   }

   private int registryFingerprint() {
      try {
         return this.itemRegistry.save().toString().hashCode();
      } catch (RuntimeException var2) {
         return 0;
      }
   }
}
