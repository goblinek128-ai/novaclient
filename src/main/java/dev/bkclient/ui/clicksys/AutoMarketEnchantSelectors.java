package dev.bkclient.ui.clicksys;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.bkclient.framework.base.UIContext;
import dev.bkclient.systems.localization.Localizator;
import dev.bkclient.systems.setting.settings.rynek.PriceEntry;
import dev.bkclient.ui.clicksys.port.gui.widget.FilterDropdown;
import dev.bkclient.ui.clicksys.port.gui.widget.ScissorStack;
import dev.bkclient.ui.clicksys.port.render.TextShader;
import dev.bkclient.ui.clicksys.port.setting.SearchableListSetting;
import dev.bkclient.utility.gui.ScrollHandler;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import org.lwjgl.opengl.GL11;

public final class AutoMarketEnchantSelectors {
   private PriceEntry entry;
   private SearchableListSetting required;
   private SearchableListSetting banned;
   private FilterDropdown requiredRow;
   private FilterDropdown bannedRow;
   private final ScrollHandler scroll = new ScrollHandler();
   private boolean syncing;
   private boolean visible;
   private float x;
   private float y;
   private float width;
   private float height;

   public void beginFrame() {
      this.visible = false;
   }

   public static String enchantmentLabel(String id) {
      String key = "enchantment." + (id.contains(":") ? id.replace(':', '.') : "minecraft." + id);
      String label = Localizator.translate(key);
      return label.equals(key) ? id : label;
   }

   private void bind(PriceEntry next, String[] options, Runnable save) {
      if (this.entry != next) {
         this.entry = next;
         this.scroll.reset();
         LinkedHashSet<String> ids = new LinkedHashSet<>(List.of(options));
         ids.addAll(this.entry.getEnchantments().keySet());
         ids.addAll(this.entry.getBannedEnchantsList());
         this.required = new SearchableListSetting(
            "Required Enchants",
            "",
            new ArrayList<>(ids),
            new ArrayList<>(this.entry.getEnchantments().keySet()),
            true,
            0,
            AutoMarketEnchantSelectors::enchantmentLabel,
            Localizator::getCurrentLanguage,
            id -> id.replace('_', ' ')
         );
         this.banned = new SearchableListSetting(
            "Banned Enchants",
            "",
            new ArrayList<>(ids),
            new ArrayList<>(this.entry.getBannedEnchantsList()),
            true,
            0,
            AutoMarketEnchantSelectors::enchantmentLabel,
            Localizator::getCurrentLanguage,
            id -> id.replace('_', ' ')
         );
         this.required.setOnChange(() -> {
            if (!this.syncing) {
               List<String> chosen = this.required.getList3();
               this.entry.getEnchantments().keySet().retainAll(chosen);

               for (String id : chosen) {
                  this.entry.getEnchantments().putIfAbsent(id, 1);
               }

               save.run();
            }
         });
         this.banned.setOnChange(() -> {
            if (!this.syncing) {
               this.entry.getBannedEnchantsList().clear();
               this.entry.getBannedEnchantsList().addAll(this.banned.getList3());
               save.run();
            }
         });
         this.requiredRow = new FilterDropdown(this.required);
         this.bannedRow = new FilterDropdown(this.banned);
      }
   }

   public float render(
      UIContext context,
      PriceEntry entry,
      String[] options,
      Runnable save,
      float x,
      float contentY,
      float width,
      float clipY,
      float clipHeight,
      float alpha,
      boolean bounded
   ) {
      this.bind(entry, options, save);
      this.syncing = true;

      try {
         this.required.addList(new ArrayList<>(entry.getEnchantments().keySet()));
         this.banned.addList(new ArrayList<>(entry.getBannedEnchantsList()));
      } finally {
         this.syncing = false;
      }

      this.requiredRow.setValue237(width * 2.0F);
      this.bannedRow.setValue237(width * 2.0F);
      float total = (this.requiredRow.getFloat2() + this.bannedRow.getFloat2()) / 2.0F + 6.0F;
      this.x = x;
      this.y = clipY;
      this.width = width;
      this.height = Math.max(0.0F, clipHeight);
      this.visible = this.height > 0.0F;
      if (!this.visible) {
         return total;
      } else {
         this.scroll.setMax(bounded ? Math.min(0.0F, this.height - total) : 0.0);
         this.scroll.update();
         float rowY = contentY - (bounded ? (float)this.scroll.getValue() : 0.0F);
         context.draw();
         boolean scissor = GL11.glIsEnabled(3089);
         int[] box = new int[4];
         GL11.glGetIntegerv(3088, box);
         ScissorStack.onFloatFloatFloatFloat(width * 2.0F, this.height * 2.0F, clipY * 2.0F, x * 2.0F);

         try {
            for (FilterDropdown row : List.of(this.requiredRow, this.bannedRow)) {
               row.onFloatFloat2(rowY * 2.0F, x * 2.0F);
               row.setValue238(row.getFloat2());
               row.onFloatFloatFloatMatrix4f(alpha, context.getMouseY() * 2, context.getMouseX() * 2, AutoMarketControls.matrix(context));
               TextShader.update2();
               rowY += row.getFloat2() / 2.0F + 6.0F;
            }
         } finally {
            ScissorStack.update();
            if (scissor) {
               RenderSystem.enableScissor(box[0], box[1], box[2], box[3]);
            } else {
               RenderSystem.disableScissor();
            }
         }

         return total;
      }
   }

   private boolean contains(double mx, double my) {
      return this.visible && mx >= this.x && mx < this.x + this.width && my >= this.y && my < this.y + this.height;
   }

   public boolean click(double mx, double my) {
      if (!this.contains(mx, my)) {
         this.unfocus();
         return false;
      } else if (this.requiredRow.isIntDoubleDouble(0, mx * 2.0, my * 2.0)) {
         this.bannedRow.update3();
         return true;
      } else if (this.bannedRow.isIntDoubleDouble(0, mx * 2.0, my * 2.0)) {
         this.requiredRow.update3();
         return true;
      } else {
         this.unfocus();
         return false;
      }
   }

   public boolean keyPressed(int key, int scan, int mods) {
      return this.visible && (this.requiredRow.isIntIntInt2(scan, mods, key) || this.bannedRow.isIntIntInt2(scan, mods, key));
   }

   public boolean charTyped(char character, int mods) {
      return this.visible && (this.requiredRow.isIntChar(mods, character) || this.bannedRow.isIntChar(mods, character));
   }

   private void unfocus() {
      if (this.requiredRow != null) {
         this.requiredRow.update3();
         this.bannedRow.update3();
      }
   }

   public boolean scroll(double mx, double my, double amount, boolean bounded) {
      if (!this.contains(mx, my)) {
         return false;
      } else if (this.requiredRow.isDoubleDoubleDouble(amount, mx * 2.0, my * 2.0) || this.bannedRow.isDoubleDoubleDouble(amount, mx * 2.0, my * 2.0)) {
         return true;
      } else if (bounded) {
         this.scroll.scroll(amount);
         return true;
      } else {
         return false;
      }
   }

   public boolean drag(double mx, double my) {
      return this.visible
         && (
            this.requiredRow.isDoubleDoubleIntDoubleDouble(my * 2.0, mx * 2.0, 0, 0.0, 0.0)
               || this.bannedRow.isDoubleDoubleIntDoubleDouble(my * 2.0, mx * 2.0, 0, 0.0, 0.0)
         );
   }

   public void release() {
      if (this.requiredRow != null) {
         this.requiredRow.isDoubleDoubleInt(0.0, 0.0, 0);
         this.bannedRow.isDoubleDoubleInt(0.0, 0.0, 0);
      }
   }

   public void deactivate() {
      this.visible = false;
      this.unfocus();
      this.scroll.reset();
   }
}
