package dev.bkclient.systems.modules.modules.bkmods.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.bkclient.BKClientInit;
import dev.bkclient.systems.config.ConfigManager;
import dev.bkclient.systems.file.FileManager;
import dev.bkclient.systems.file.SafeJsonFile;
import dev.bkclient.systems.localization.Localizator;
import dev.bkclient.systems.modules.modules.bkmods.AutoMarket;
import dev.bkclient.systems.modules.modules.other.Sounds;
import dev.bkclient.systems.notifications.NotificationType;
import dev.bkclient.systems.setting.Setting;
import dev.bkclient.systems.setting.impl.AbstractSetting;
import dev.bkclient.ui.clicksys.port.data.ConfigSync;
import dev.bkclient.ui.hud.impl.island.impl.ConfigStatus;
import dev.bkclient.utility.game.CloudConfigUtility;
import dev.bkclient.utility.game.XSK;
import dev.bkclient.utility.game.server.ServerUtility;
import dev.bkclient.utility.sounds.ClientSounds;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.MinecraftClient;

public class AutoMarketConfigManager {
   private static final File DIRECTORY = new File(FileManager.DIRECTORY, XSK.DIR_NAME);
   private static final int CLOUD_KEY_LENGTH = 12;
   private final List<AutoMarketConfigManager.ConfigInfo> configs = new ArrayList<>();
   private final AutoMarket autoMarket;

   public AutoMarketConfigManager(AutoMarket autoMarket) {
      this.autoMarket = autoMarket;
      if (!DIRECTORY.exists()) {
         DIRECTORY.mkdir();
      }

      this.refresh(false);
   }

   public static String sanitizeProfileName(String value) {
      return ConfigManager.sanitizeConfigName(value);
   }

   private static File getProfileFile(String name) {
      if (name != null && !name.isBlank()) {
         File exactFile = new File(DIRECTORY, name + ".json");
         if (exactFile.exists()) {
            return exactFile;
         }
      }

      return new File(DIRECTORY, sanitizeProfileName(name) + ".json");
   }

   public boolean profileExists(String name) {
      return getProfileFile(name).exists();
   }

   private File normalizeConfigFile(File file) {
      try {
         SafeJsonFile.read(file.toPath(), AutoMarketConfigManager::validProfile);
      } catch (IOException var8) {
         BKClientInit.LOGGER.warn("Preserving unreadable profile {}", file.getName(), var8);
         return file;
      }

      String filename = file.getName().substring(0, file.getName().length() - ".json".length());
      String safeBase = sanitizeProfileName(filename);
      String finalName = safeBase;
      File targetFile = new File(DIRECTORY, safeBase + ".json");

      for (int i = 1; !file.getName().equals(targetFile.getName()) && targetFile.exists(); i++) {
         finalName = safeBase + "_" + i;
         targetFile = new File(DIRECTORY, finalName + ".json");
      }

      File normalizedFile = file;
      if (!file.getName().equals(targetFile.getName())) {
         if (file.renameTo(targetFile)) {
            normalizedFile = targetFile;
         } else {
            finalName = filename;
         }
      }

      this.patchConfigName(normalizedFile, finalName);
      this.syncActiveProfileName(filename, finalName);
      return normalizedFile;
   }

   private void patchConfigName(File file, String name) {
      try {
         JsonObject json = SafeJsonFile.read(file.toPath(), AutoMarketConfigManager::validProfile);
         if (json.has(XSK.JSON_NAME) && name.equals(json.get(XSK.JSON_NAME).getAsString())) {
            return;
         }

         json.addProperty(XSK.JSON_NAME, name);
         SafeJsonFile.write(file.toPath(), json, AutoMarketConfigManager::validProfile);
      } catch (Exception var4) {
         var4.printStackTrace();
      }
   }

   private void syncActiveProfileName(String oldName, String newName) {
      if (this.autoMarket != null && !oldName.equals(newName)) {
         String activeProfile = this.autoMarket.getActiveProfile();
         String configuredProfile = this.autoMarket.configName.getText();
         if (activeProfile != null && oldName.equalsIgnoreCase(activeProfile) || configuredProfile != null && oldName.equalsIgnoreCase(configuredProfile)) {
            this.autoMarket.setActiveProfile(newName);
            this.autoMarket.setLoadingProfile(true);

            try {
               this.autoMarket.configName.setText(newName);
            } finally {
               this.autoMarket.setLoadingProfile(false);
            }
         }
      }
   }

   private static String sanitizeServer(String value) {
      return value != null && !value.isBlank() && !value.replace("§", "").isBlank() ? value : XSK.DEFAULT_SERVER;
   }

   public void refresh() {
      this.refresh(true);
   }

   private void refresh(boolean normalizeNames) {
      this.configs.clear();
      File[] files = DIRECTORY.listFiles((dir, name) -> name.endsWith(".json") && !name.equals("autocfg-overrides.json"));
      if (files != null) {
         for (File file : files) {
            if (normalizeNames) {
               file = this.normalizeConfigFile(file);
            }

            String filename = file.getName().replace(".json", "");

            try {
               JsonObject json = SafeJsonFile.read(file.toPath(), AutoMarketConfigManager::validProfile);
               long date = json.has(XSK.JSON_DATE) ? json.get(XSK.JSON_DATE).getAsLong() : 0L;
               String server = json.has(XSK.JSON_SERVER) ? sanitizeServer(json.get(XSK.JSON_SERVER).getAsString()) : XSK.DEFAULT_SERVER;
               String favicon = json.has(XSK.JSON_FAVICON) ? json.get(XSK.JSON_FAVICON).getAsString() : null;
               this.configs.add(new AutoMarketConfigManager.ConfigInfo(filename, filename, date, server, favicon));
            } catch (Exception var14) {
               var14.printStackTrace();
               this.configs.add(new AutoMarketConfigManager.ConfigInfo(filename, filename, 0L, XSK.DEFAULT_SERVER, null));
            }
         }
      }
   }

   public void save(String name) {
      if (this.autoMarket != null && !this.autoMarket.isLoading()) {
         String finalName = sanitizeProfileName(name);
         File file = new File(DIRECTORY, finalName + ".json");

         JsonObject json;
         try {
            json = file.exists() ? SafeJsonFile.read(file.toPath(), AutoMarketConfigManager::validProfile) : new JsonObject();
         } catch (IOException var10) {
            BKClientInit.LOGGER.error("Refusing to overwrite unreadable market profile {}", finalName, var10);
            return;
         }

         json.addProperty(XSK.JSON_NAME, finalName);
         json.addProperty(XSK.JSON_DATE, System.currentTimeMillis());
         String currentServer = ServerUtility.getCurrentServerAddress(XSK.DEFAULT_SERVER);
         if (!currentServer.equals(XSK.DEFAULT_SERVER)) {
            json.addProperty(XSK.JSON_SERVER, currentServer);
            String favicon = ServerUtility.getCurrentServerFaviconBase64();
            if (favicon != null) {
               json.addProperty(XSK.JSON_FAVICON, favicon);
            }
         }

         JsonObject settings = json.has(XSK.JSON_SETTINGS) ? json.getAsJsonObject(XSK.JSON_SETTINGS).deepCopy() : new JsonObject();

         for (Setting setting : this.autoMarket.getMarketSettings()) {
            settings.add(setting.getName(), setting.save());
         }

         json.add(XSK.JSON_SETTINGS, settings);
         if (!DIRECTORY.exists()) {
            DIRECTORY.mkdirs();
         }

         try {
            SafeJsonFile.write(file.toPath(), json, AutoMarketConfigManager::validProfile);
         } catch (IOException var9) {
            BKClientInit.LOGGER.error("Failed to save market profile {}", finalName, var9);
            return;
         }

         if (this.autoMarket != null) {
            AutoCFGOverridesManager.save(this.autoMarket.itemRegistry.getValue());
         }
      }
   }

   private void resetToDefaults() {
      this.autoMarket.setLoading(true);

      try {
         this.autoMarket.refreshRate.setCurrentValue(77.0F);
         this.autoMarket.confirmDelay.setCurrentValue(173.0F);
         this.autoMarket.restartDelay.setCurrentValue(1500.0F);
         this.autoMarket.aggressiveMode.setEnabled(false);
         this.autoMarket.autoJump.setEnabled(false);
         this.autoMarket.autoSellEnabled.setEnabled(false);
         this.autoMarket.showHistory.setEnabled(true);
         this.autoMarket.sellCommand.text(XSK.DEFAULT_SELL_CMD);
         this.autoMarket.marketCommand.text(XSK.DEFAULT_MARKET_CMD);
         this.autoMarket.customMarketTitle.text("");
         this.autoMarket.confirmSlotSetting.setCurrentValue(11.0F);
         this.autoMarket.sortingSlotSetting.setCurrentValue(53.0F);
         this.autoMarket.refreshSlotSetting.setCurrentValue(0.0F);
         this.autoMarket.nextPageSlotSetting.setCurrentValue(26.0F);
         this.autoMarket.sortingKeyword.text(XSK.DEFAULT_SORT_KW);
         this.autoMarket.confirmItemName.text("");
         this.autoMarket.loreRegex.text("(?i).*Koszt.*?([\\d.,]+(?:mld|[km])?).*");
         this.autoMarket.loreSellerRegex.text("");
         this.autoMarket.itemRegistry.getValue().clear();
         this.autoMarket.itemRegistry.notifyChanged();
      } finally {
         this.autoMarket.setLoading(false);
      }
   }

   public static boolean validProfile(JsonObject json) {
      return json.has(XSK.JSON_SETTINGS) && json.get(XSK.JSON_SETTINGS).isJsonObject();
   }

   public void load(String name) {
      this.loadProfile(name);
   }

   public boolean loadProfile(String name) {
      if (this.autoMarket == null) {
         return false;
      } else {
         File file = getProfileFile(name);
         if (!file.exists() && !Files.exists(SafeJsonFile.backup(file.toPath()))) {
            BKClientInit.LOGGER.warn("Market profile not found: {}", name);
            return false;
         } else {
            try {
               JsonObject json = SafeJsonFile.read(file.toPath(), AutoMarketConfigManager::validProfile);
               JsonObject settings = json.getAsJsonObject(XSK.JSON_SETTINGS);
               if (settings != null) {
                  boolean previousLoading = this.autoMarket.isLoading();
                  boolean previousSuppress = AbstractSetting.suppressSave;
                  Map<Setting, JsonElement> previous = new LinkedHashMap<>();

                  for (Setting setting : this.autoMarket.getMarketSettings()) {
                     previous.put(setting, setting.save().deepCopy());
                  }

                  this.autoMarket.setLoading(true);
                  AbstractSetting.suppressSave = true;

                  try {
                     for (Setting setting : this.autoMarket.getMarketSettings()) {
                        String fullName = setting.getName();
                        if (settings.has(fullName)) {
                           setting.load(settings.get(fullName));
                        } else {
                           String shortName = fullName.substring(fullName.lastIndexOf(46) + 1);
                           if (settings.has(shortName)) {
                              setting.load(settings.get(shortName));
                           }
                        }
                     }
                  } catch (RuntimeException var20) {
                     RuntimeException invalid = var20;

                     for (Entry<Setting, JsonElement> entry : previous.entrySet()) {
                        try {
                           entry.getKey().load(entry.getValue());
                        } catch (RuntimeException var18) {
                           invalid.addSuppressed(var18);
                        }
                     }

                     throw invalid;
                  } finally {
                     this.autoMarket.setLoading(previousLoading);
                     AbstractSetting.suppressSave = previousSuppress;
                  }
               }

               if (this.autoMarket != null) {
                  AutoCFGOverridesManager.load(this.autoMarket.itemRegistry.getValue());
                  this.autoMarket.syncControllersConfig();
               }

               if (!this.autoMarket.isLoading()) {
                  ConfigStatus.show(name);
                  if (MinecraftClient.getInstance() != null && MinecraftClient.getInstance().getSoundManager() != null) {
                     try {
                        ClientSounds.MODULE.play(BKClientInit.getInstance().getModuleManager().getModule(Sounds.class).getVolume().getCurrentValue(), 1.0F);
                     } catch (Exception var19) {
                     }
                  }
               }

               return true;
            } catch (Exception var22) {
               BKClientInit.getInstance()
                  .getNotificationManager()
                  .addNotificationOther(
                     NotificationType.ERROR, "Auto-Market", Localizator.translate("modules.notifications.auto_market.config_load_error", name)
                  );
               return false;
            }
         }
      }
   }

   public void delete(String name) {
      File file = new File(DIRECTORY, name + ".json");
      if (!file.exists()) {
         file = new File(DIRECTORY, sanitizeProfileName(name) + ".json");
      }

      if (file.exists() && file.delete() && this.autoMarket != null) {
         try {
            Files.deleteIfExists(SafeJsonFile.backup(file.toPath()));
         } catch (IOException var10) {
            BKClientInit.LOGGER.warn("Could not remove market backup", var10);
         }

         String deletedProfile = file.getName().replace(".json", "");
         String activeProfile = this.autoMarket.getActiveProfile();
         String configuredProfile = this.autoMarket.configName.getText();
         if (activeProfile != null && deletedProfile.equalsIgnoreCase(activeProfile)
            || configuredProfile != null && deletedProfile.equalsIgnoreCase(configuredProfile)) {
            this.autoMarket.setActiveProfile("default");
            this.autoMarket.setLoadingProfile(true);

            try {
               this.autoMarket.configName.setText("default");
            } finally {
               this.autoMarket.setLoadingProfile(false);
            }
         }
      }

      this.refresh();
   }

   public boolean rename(String oldName, String newName) {
      if (newName != null && !newName.trim().isEmpty()) {
         String trimmedName = sanitizeProfileName(newName);
         File oldFile = getProfileFile(oldName);
         File newFile = new File(DIRECTORY, trimmedName + ".json");
         if (oldFile.exists() && !newFile.exists()) {
            try {
               JsonObject json = SafeJsonFile.read(oldFile.toPath(), AutoMarketConfigManager::validProfile);
               json.addProperty(XSK.JSON_NAME, trimmedName);
               SafeJsonFile.write(newFile.toPath(), json, AutoMarketConfigManager::validProfile);
               Files.delete(oldFile.toPath());
               Files.deleteIfExists(SafeJsonFile.backup(oldFile.toPath()));
            } catch (Exception var11) {
               BKClientInit.LOGGER.error("Failed to rename market profile", var11);
               return false;
            }

            if (this.autoMarket != null && oldName.equalsIgnoreCase(this.autoMarket.getActiveProfile())) {
               this.autoMarket.setActiveProfile(trimmedName);
               this.autoMarket.setLoadingProfile(true);

               try {
                  this.autoMarket.configName.setText(trimmedName);
               } finally {
                  this.autoMarket.setLoadingProfile(false);
               }
            }

            this.refresh();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public void exportToCloud(String name, boolean privateMode) {
      String finalName = sanitizeProfileName(name);
      if (this.autoMarket != null && finalName.equalsIgnoreCase(this.autoMarket.getActiveProfile())) {
         this.save(finalName);
      }

      File file = new File(DIRECTORY, finalName + ".json");
      if (!file.exists()) {
         BKClientInit.getInstance()
            .getNotificationManager()
            .addNotificationOther(NotificationType.ERROR, "Auto-Market", Localizator.translate("modules.notifications.auto_market.config_file_missing"));
      } else {
         try {
            String content = Files.readString(file.toPath());
            BKClientInit.getInstance()
               .getNotificationManager()
               .addNotificationOther(NotificationType.INFO, "Auto-Market", Localizator.translate("modules.notifications.auto_market.config_sharing"));
            CloudConfigUtility.uploadConfig(finalName, content)
               .thenAccept(
                  result -> {
                     if (result != null) {
                        String code = XSK.CLOUD_PREFIX + result.key;
                        if (privateMode && result.deletionKey != null) {
                           code = code + result.deletionKey;
                        }

                        BKClientInit.mc.keyboard.setClipboard(code);
                        BKClientInit.getInstance()
                           .getNotificationManager()
                           .addNotificationOther(
                              NotificationType.SUCCESS,
                              "Auto-Market",
                              Localizator.translate(
                                 privateMode ? "modules.notifications.auto_market.config_private_shared" : "modules.notifications.auto_market.config_shared"
                              )
                           );
                     } else {
                        BKClientInit.getInstance()
                           .getNotificationManager()
                           .addNotificationOther(
                              NotificationType.ERROR, "Auto-Market", Localizator.translate("modules.notifications.auto_market.config_cloud_error")
                           );
                     }
                  }
               );
         } catch (IOException var6) {
            var6.printStackTrace();
         }
      }
   }

   public void importFromCloud(String bkCode) {
      ConfigSync.getInstance().onConsumerString2(result -> {}, bkCode);
   }

   public List<AutoMarketConfigManager.ConfigInfo> getConfigs() {
      return this.configs;
   }

   public static class ConfigInfo {
      public String name;
      public String filename;
      public long date;
      public String server;
      public String favicon;

      public ConfigInfo(String name, String filename, long date, String server, String favicon) {
         this.name = name;
         this.filename = filename;
         this.date = date;
         this.server = server;
         this.favicon = favicon;
      }
   }
}
