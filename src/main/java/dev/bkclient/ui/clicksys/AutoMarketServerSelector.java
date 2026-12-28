package dev.bkclient.ui.clicksys;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.bkclient.framework.base.UIContext;
import dev.bkclient.framework.objects.MouseButton;
import dev.bkclient.systems.modules.modules.bkmods.AutoMarket;
import dev.bkclient.systems.setting.settings.ModeSetting;
import dev.bkclient.ui.clicksys.port.gui.widget.FilterDropdown;
import dev.bkclient.ui.clicksys.port.gui.widget.ScissorStack;
import dev.bkclient.ui.clicksys.port.render.TextShader;
import dev.bkclient.ui.clicksys.port.setting.ListSetting;
import dev.bkclient.ui.menu.csgui.content.mods.settings.CsModeRow;
import java.util.List;
import org.lwjgl.opengl.GL11;

public final class AutoMarketServerSelector {
   private AutoMarket module;
   private ModeSetting mode;
   private ListSetting choice;
   private FilterDropdown row;
   private CsModeRow legacyRow;
   private boolean syncing;
   private boolean visible;
   private boolean nativeStyle;
   private float x;
   private float y;
   private float width;
   private float height;

   public void beginFrame() {
      this.visible = false;
   }

   private void bind(AutoMarket next) {
      if (this.module != next) {
         this.module = next;
         this.mode = AutoMarketServerMode.create(
            next.aggressiveMode, next.rapyMode, next.minestarMode, () -> next.getConfigManager().save(next.getActiveProfile())
         );
         this.choice = new ListSetting(
            "Server", "", this.mode.getValues().stream().map(ModeSetting.Value::getName).toList(), List.of(this.mode.getValue().getName()), false, 1, 1
         );
         this.choice.setOnChange(() -> {
            if (!this.syncing) {
               for (ModeSetting.Value value : this.mode.getValues()) {
                  if (value.getName().equals(this.choice.getString2())) {
                     value.select();
                     break;
                  }
               }
            }
         });
         this.row = new FilterDropdown(this.choice);
         this.legacyRow = new CsModeRow(this.mode);
      }
   }

   public float height(AutoMarket module, float width, boolean nativeStyle) {
      if (module == null) {
         return 0.0F;
      } else {
         this.bind(module);
         this.row.setValue237(width * 2.0F);
         return (nativeStyle ? this.row.getFloat2() / 2.0F : this.legacyRow.getHeight()) + 6.0F;
      }
   }

   public float render(UIContext context, AutoMarket module, float x, float y, float width, float clipTop, float clipBottom, float alpha, boolean nativeStyle) {
      if (module == null) {
         return 0.0F;
      } else {
         float total = this.height(module, width, nativeStyle);
         this.nativeStyle = nativeStyle;
         this.x = x;
         this.y = Math.max(y, clipTop);
         this.width = width;
         this.height = Math.max(0.0F, Math.min(y + total - 6.0F, clipBottom) - this.y);
         this.visible = this.height > 0.0F;
         if (nativeStyle) {
            this.syncing = true;

            try {
               if (!this.choice.getString2().equals(this.mode.getValue().getName())) {
                  this.choice.addList(List.of(this.mode.getValue().getName()));
               }
            } finally {
               this.syncing = false;
            }

            context.draw();
            boolean scissor = GL11.glIsEnabled(3089);
            int[] box = new int[4];
            GL11.glGetIntegerv(3088, box);
            ScissorStack.onFloatFloatFloatFloat(width * 2.0F, (Math.max(0.0F, clipBottom - clipTop) + 3.0F) * 2.0F, (clipTop - 3.0F) * 2.0F, x * 2.0F);

            try {
               this.row.onFloatFloat2(y * 2.0F, x * 2.0F);
               this.row.setValue238(this.row.getFloat2());
               this.row.onFloatFloatFloatMatrix4f(alpha, context.getMouseY() * 2, context.getMouseX() * 2, AutoMarketControls.matrix(context));
               TextShader.update2();
            } finally {
               ScissorStack.update();
               if (scissor) {
                  RenderSystem.enableScissor(box[0], box[1], box[2], box[3]);
               } else {
                  RenderSystem.disableScissor();
               }
            }
         } else {
            this.legacyRow.render(context, x, y, width, alpha);
            total = this.legacyRow.getHeight() + 6.0F;
         }

         return total;
      }
   }

   public boolean click(double mx, double my) {
      if (this.visible && !(mx < this.x) && !(mx > this.x + this.width) && !(my < this.y) && !(my > this.y + this.height)) {
         return this.nativeStyle ? this.row.isIntDoubleDouble(0, mx * 2.0, my * 2.0) : this.legacyRow.handleClick(mx, my, MouseButton.LEFT);
      } else {
         return false;
      }
   }
}
