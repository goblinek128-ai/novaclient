package dev.bkclient.ui.menu.automarket;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class ListReorder<T> {
   static final float START = 3.0F;
   static final float EDGE = 24.0F;
   static final float CROSS = 1.1F;
   private final Map<T, Float> at = new IdentityHashMap<>();
   private T pressed;
   private T held;
   private T dropped;
   private float pressX;
   private float pressY;
   private float grab;
   private float mouseY;
   private float top;
   private float view;
   private float row;
   private float scroll;
   private float max;
   private float wheel;
   private float edgeTime;
   private float lift;
   private int gap;
   private boolean fresh;
   private boolean restless;

   public void press(T item, float mouseX, float mouseY, float y) {
      this.cancel();
      this.pressed = item;
      this.pressX = mouseX;
      this.pressY = this.mouseY = mouseY;
      this.grab = mouseY - y;
   }

   public boolean drag(float mouseX, float mouseY) {
      if (this.pressed == null) {
         return false;
      } else {
         this.mouseY = mouseY;
         if (this.held == null && Math.hypot(mouseX - this.pressX, mouseY - this.pressY) >= 3.0) {
            this.held = this.pressed;
            this.fresh = true;
            this.lift = this.wheel = this.edgeTime = 0.0F;
         }

         return this.held != null;
      }
   }

   public void wheel(float distance) {
      this.wheel += distance;
   }

   public float frame(List<T> shown, float top, float view, float row, float scroll, float collapsed, float seconds) {
      this.top = top;
      this.view = view;
      this.row = row;
      this.max = Math.max(0.0F, shown.size() * row - view);
      if (this.fresh) {
         this.fresh = false;
         this.scroll = scroll;
         this.shift(Math.clamp(scroll - collapsed, 0.0F, this.max) - scroll);
      }

      this.lift = Math.min(1.0F, this.lift + seconds / 0.14F);
      float edge = Math.min(24.0F, view / 4.0F);
      float up = this.mouseY < this.pressY ? edge - (this.mouseY - top) : 0.0F;
      float down = this.mouseY > this.pressY ? edge - (top + view - this.mouseY) : 0.0F;
      float depth = Math.clamp(Math.max(up, down) / edge, 0.0F, 1.0F);
      this.edgeTime = depth > 0.0F ? this.edgeTime + seconds : 0.0F;
      float speed = Math.max(180.0F, this.max / 1.1F) * depth * depth * Math.min(1.0F, 0.2F + this.edgeTime / 0.5F);
      float turned = this.wheel * (1.0F - (float)Math.exp(-seconds * 14.0F));
      this.wheel -= turned;
      this.scroll = Math.clamp(this.scroll + turned + (up > down ? -speed : speed) * seconds, 0.0F, this.max);
      this.gap = Math.clamp((long)Math.round(this.heldAt() / row), 0, Math.max(0, shown.size() - 1));
      return this.scroll;
   }

   public float slide(T item, float target, float seconds) {
      Float before = this.at.get(item);
      float now = before == null ? target : before + (target - before) * (1.0F - (float)Math.exp(-seconds * 18.0F));
      if (Math.abs(target - now) < 0.2F) {
         now = target;
      } else {
         this.restless = true;
      }

      this.at.put(item, now);
      return now;
   }

   public void note(T item, float y) {
      this.at.put(item, y);
   }

   public boolean drop(List<T> all, List<T> shown) {
      T item = this.held;
      this.pressed = this.held = null;
      if (item != null && !this.fresh) {
         int to = target(all, shown, item, this.gap);
         this.at.put(item, this.heldAt());
         this.dropped = item;
         return move(all, item, to);
      } else {
         return false;
      }
   }

   public float land(float opened) {
      this.shift(opened);
      return this.scroll;
   }

   public void settle(float seconds) {
      this.lift = Math.max(0.0F, this.lift - seconds / 0.18F);
      if (!this.restless && this.lift == 0.0F) {
         this.forget();
      }

      this.restless = false;
   }

   public void cancel() {
      this.pressed = this.held = null;
      this.fresh = false;
      this.forget();
   }

   private void forget() {
      this.dropped = null;
      this.restless = false;
      this.lift = 0.0F;
      this.at.clear();
   }

   private void shift(float by) {
      this.scroll += by;
      this.at.replaceAll((item, y) -> y + by);
   }

   public T pressed() {
      return this.pressed;
   }

   public T held() {
      return this.held;
   }

   public T raised() {
      return this.held != null ? this.held : this.dropped;
   }

   public boolean settling() {
      return this.held == null && this.dropped != null;
   }

   public int gap() {
      return this.gap;
   }

   public float lift() {
      return this.lift;
   }

   private float heldAt() {
      return this.mouseY - this.grab - this.top + this.scroll;
   }

   public float heldY() {
      return Math.clamp(this.mouseY - this.grab, this.top - 4.0F, this.top + this.view - this.row + 4.0F);
   }

   static <T> int target(List<T> all, List<T> shown, T item, int gap) {
      int from = indexOf(all, item);
      List<T> rest = new ArrayList<>(shown.size());
      int before = -1;

      for (T other : shown) {
         if (other == item) {
            before = rest.size();
         } else {
            rest.add(other);
         }
      }

      if (from < 0 || rest.isEmpty() || gap == before) {
         return from;
      } else if (gap < rest.size()) {
         int next = indexOf(all, rest.get(gap));
         return next > from ? next - 1 : next;
      } else {
         int last = indexOf(all, rest.getLast());
         return last < from ? last + 1 : last;
      }
   }

   static <T> boolean move(List<T> all, T item, int to) {
      int from = indexOf(all, item);
      if (from >= 0 && to >= 0 && to < all.size() && from != to) {
         Collections.rotate(all.subList(Math.min(from, to), Math.max(from, to) + 1), from < to ? -1 : 1);
         return true;
      } else {
         return false;
      }
   }

   private static <T> int indexOf(List<T> list, T item) {
      for (int i = 0; i < list.size(); i++) {
         if (list.get(i) == item) {
            return i;
         }
      }

      return -1;
   }
}
