package dev.bkclient.ui.clicksys;

import dev.bkclient.systems.setting.Setting;
import dev.bkclient.systems.setting.SettingsContainer;
import dev.bkclient.systems.setting.settings.BooleanSetting;
import dev.bkclient.systems.setting.settings.LinkedModeSetting;
import dev.bkclient.systems.setting.settings.ModeSetting;
import java.util.ArrayList;
import java.util.List;

public final class AutoMarketServerMode {
   private AutoMarketServerMode() {
   }

   public static ModeSetting create(BooleanSetting anarchia, BooleanSetting rapy, BooleanSetting mineStar, Runnable save) {
      List<Setting> local = new ArrayList<>();
      SettingsContainer owner = () -> local;
      BooleanSetting[] flags = new BooleanSetting[]{anarchia, rapy, mineStar};
      return new LinkedModeSetting(owner, "Server", () -> false)
         .choice("Default", () -> !anarchia.isEnabled() && !rapy.isEnabled() && !mineStar.isEnabled(), () -> select(flags, -1, save))
         .choice("Anarchia", () -> anarchia.isEnabled() && !rapy.isEnabled() && !mineStar.isEnabled(), () -> select(flags, 0, save))
         .choice("Rapy", () -> rapy.isEnabled() && !mineStar.isEnabled(), () -> select(flags, 1, save))
         .choice("MineStar", mineStar::isEnabled, () -> select(flags, 2, save));
   }

   private static void select(BooleanSetting[] flags, int selected, Runnable save) {
      boolean same = true;

      for (int i = 0; i < flags.length; i++) {
         same &= flags[i].isEnabled() == (i == selected);
      }

      if (!same) {
         for (int i = 0; i < flags.length; i++) {
            if (i != selected) {
               flags[i].setEnabled(false);
            }
         }

         if (selected >= 0) {
            flags[selected].setEnabled(true);
         }

         save.run();
      }
   }
}
