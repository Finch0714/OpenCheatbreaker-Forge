package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.mod.setting.Setting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public class ForgeZoomMod extends AbstractMod {
   private static final float MIN_SCROLL_FACTOR = 1.5F;
   private static final float MAX_SCROLL_FACTOR = 20.0F;
   private static final double SMOOTH_SPEED = 18.0;

   public final Setting zoomKeybind;
   public final Setting zoomFactor;
   public final Setting smoothZoom;
   public final Setting smoothCamera;
   public final Setting scrollToZoom;
   public final Setting toggleMode;

   private boolean zooming;
   private boolean wasKeyDown;
   private float activeTargetFactor = 4.0F;
   private float currentFactor = 1.0F;
   private long lastFrameNanos = System.nanoTime();
   private boolean overridingSmoothCamera;
   private boolean savedSmoothCamera;

   public ForgeZoomMod() {
      super("Zoom");
      this.setDescription("Lunar-style smooth zoom with optional cinematic camera and scroll wheel control.");
      this.setLabel("Zoom", 1.0F);
      this.setCategories(ModCategory.MISC);
      this.setEnabledByDefault(true);

      this.zoomKeybind = new Setting(this, "Zoom Keybind")
         .changeValue(Keyboard.KEY_C)
         .setMouseBind(false);
      this.zoomFactor = new Setting(this, "Zoom Factor")
         .changeValue(4.0F)
         .setRange(2.0F, 10.0F)
         .setUnit("x");
      this.smoothZoom = new Setting(this, "Smooth Zoom")
         .changeValue(true);
      this.smoothCamera = new Setting(this, "Smooth Camera")
         .changeValue(true);
      this.scrollToZoom = new Setting(this, "Scroll to Zoom")
         .changeValue(true);
      this.toggleMode = new Setting(this, "Toggle Mode")
         .changeValue(false);
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.stopZoom(true);
   }

   public boolean isZooming() {
      return this.isEnabled() && this.zooming;
   }

   public void onTick() {
      if (!this.isEnabled() || this.mc.theWorld == null || this.mc.thePlayer == null || this.mc.currentScreen != null) {
         if (this.zooming || this.overridingSmoothCamera) {
            this.stopZoom(false);
         }
         this.wasKeyDown = false;
         return;
      }

      boolean keyDown = this.isZoomKeyDown();
      if (this.toggleMode.getBooleanValue()) {
         if (keyDown && !this.wasKeyDown) {
            if (this.zooming) {
               this.stopZoom(false);
            } else {
               this.startZoom();
            }
         }
      } else {
         if (keyDown && !this.zooming) {
            this.startZoom();
         } else if (!keyDown && this.zooming) {
            this.stopZoom(false);
         }
      }
      this.wasKeyDown = keyDown;

      if (this.zooming) {
         this.syncSmoothCamera();
      }
   }

   public boolean handleScroll(int wheelDelta) {
      if (!this.isZooming() || !this.scrollToZoom.getBooleanValue() || wheelDelta == 0) {
         return false;
      }
      float step = wheelDelta > 0 ? 1.15F : (1.0F / 1.15F);
      this.activeTargetFactor = clamp(this.activeTargetFactor * step, MIN_SCROLL_FACTOR, MAX_SCROLL_FACTOR);
      return true;
   }

   public float modifyFov(float vanillaFov) {
      long now = System.nanoTime();
      double dt = Math.min(0.1, Math.max(0.0, (now - this.lastFrameNanos) / 1.0E9));
      this.lastFrameNanos = now;

      float desired = this.isZooming() ? Math.max(1.0F, this.activeTargetFactor) : 1.0F;
      if (this.smoothZoom.getBooleanValue()) {
         float alpha = (float)(1.0 - Math.exp(-dt * SMOOTH_SPEED));
         this.currentFactor += (desired - this.currentFactor) * alpha;
         if (Math.abs(desired - this.currentFactor) < 0.005F) {
            this.currentFactor = desired;
         }
      } else {
         this.currentFactor = desired;
      }

      if (this.currentFactor <= 1.001F) {
         return vanillaFov;
      }
      return vanillaFov / this.currentFactor;
   }

   private void startZoom() {
      this.zooming = true;
      this.activeTargetFactor = Math.max(1.0F, this.zoomFactor.getFloatValue());
      this.syncSmoothCamera();
   }

   private void stopZoom(boolean immediate) {
      this.zooming = false;
      if (immediate) {
         this.currentFactor = 1.0F;
      }
      if (this.overridingSmoothCamera && this.mc != null && this.mc.gameSettings != null) {
         this.mc.gameSettings.smoothCamera = this.savedSmoothCamera;
         this.overridingSmoothCamera = false;
      }
   }

   private void syncSmoothCamera() {
      if (this.mc == null || this.mc.gameSettings == null) {
         return;
      }
      if (this.smoothCamera.getBooleanValue()) {
         if (!this.overridingSmoothCamera) {
            this.savedSmoothCamera = this.mc.gameSettings.smoothCamera;
            this.overridingSmoothCamera = true;
         }
         this.mc.gameSettings.smoothCamera = true;
      } else if (this.overridingSmoothCamera) {
         this.mc.gameSettings.smoothCamera = this.savedSmoothCamera;
         this.overridingSmoothCamera = false;
      }
   }

   private boolean isZoomKeyDown() {
      int code = this.zoomKeybind.getIntValue();
      boolean pressed;
      if (this.zoomKeybind.hasMouseBind()) {
         pressed = code >= 0 && code < Mouse.getButtonCount() && Mouse.isButtonDown(code);
      } else {
         pressed = code > 0 && code < Keyboard.KEYBOARD_SIZE && Keyboard.isKeyDown(code);
      }
      if (!pressed) {
         return false;
      }
      if (this.zoomKeybind.isRequireShift() && !Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) && !Keyboard.isKeyDown(Keyboard.KEY_RSHIFT)) {
         return false;
      }
      if (this.zoomKeybind.isRequireCtrl() && !Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) && !Keyboard.isKeyDown(Keyboard.KEY_RCONTROL)) {
         return false;
      }
      if (this.zoomKeybind.isRequireAlt() && !Keyboard.isKeyDown(Keyboard.KEY_LMENU) && !Keyboard.isKeyDown(Keyboard.KEY_RMENU)) {
         return false;
      }
      return true;
   }

   private static float clamp(float value, float min, float max) {
      return value < min ? min : (value > max ? max : value);
   }
}
