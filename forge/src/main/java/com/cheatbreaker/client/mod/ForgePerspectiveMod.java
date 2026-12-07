package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.event.IntEvent1;
import com.cheatbreaker.client.event.IntEvent4;
import com.cheatbreaker.client.mod.setting.Setting;
import com.cheatbreaker.client.mod.setting.SettingGroup;
import com.cheatbreaker.client.mod.setting.SettingsLevel;

public final class ForgePerspectiveMod extends AbstractBackgroundHudMod {
   public Setting thirdPersonOptions;
   public Setting toggleBackCamera;
   public Setting toggleFrontCamera;
   public Setting backCameraKeybind;
   public Setting frontCameraKeybind;
   public Setting firstPersonOptions;
   public Setting centeredSwinging;
   public Setting straightSwinging;
   public Setting staticItemScale;
   public Setting dragToLookOptions;
   public Setting lookView;
   public Setting toggleDragToLook;
   public Setting pitchLock;
   public Setting invertPitchUpAndDown;
   public Setting invertYawLeftAndRight;
   public Setting dragToLookKeybind;

   private boolean freeLookActive;
   private int savedFreeLookPerspective;
   private float freeLookYaw;
   private float freeLookPitch;
   private float prevFreeLookYaw;
   private float prevFreeLookPitch;

   private boolean snapCameraActive;
   private int snapCameraPerspective;
   private int savedSnapPerspective;

   public ForgePerspectiveMod() {
      super("Perspective");
      this.setDescription("Allows you to change how your perspective looks.");
      this.setKeywords("Freelook", "Snaplook", "Spinlook", "Spin View", "360 Perspective");
      this.setCategories(ModCategory.MISC);
      this.hudOnly = false;
      this.setRenderHudAndDefault(false);
      this.setLabel("[Drag View]", 1.5F);
      this.thirdPersonOptions = new SettingGroup(this, "Third Person Options").changeValue(false);
      this.toggleBackCamera = new Setting(this, "Toggle Back Camera")
         .setDescription("Make the back camera keybind toggled instead of held.")
         .withHierarchyParents(this.thirdPersonOptions)
         .changeValue(false);
      this.toggleFrontCamera = new Setting(this, "Toggle Front Camera")
         .setDescription("Make the front camera keybind toggled instead of held.")
         .withHierarchyParents(this.thirdPersonOptions)
         .changeValue(false);
      this.backCameraKeybind = new Setting(this, "Back Camera Keybind")
         .setDescription("The key to use the Back Camera.")
         .changeValue(0)
         .setMouseBind(false)
         .withParents(this.thirdPersonOptions);
      this.frontCameraKeybind = new Setting(this, "Front Camera Keybind")
         .setDescription("The key to use the Front Camera.")
         .changeValue(0)
         .setMouseBind(false)
         .withParents(this.thirdPersonOptions);
      this.firstPersonOptions = new SettingGroup(this, "First Person Options").changeValue(false);
      this.centeredSwinging = new Setting(this, "Centered Swinging").withHierarchyParents(this.firstPersonOptions).changeValue(false);
      this.straightSwinging = new Setting(this, "Straight Swinging").withHierarchyParents(this.firstPersonOptions).changeValue(false);
      this.staticItemScale = new Setting(this, "Static Item Scale")
         .withHierarchyParents(this.firstPersonOptions)
         .changeValue(0.4F)
         .setRange(0.1F, 0.5F)
         .setCustomizationLevel(SettingsLevel.MEDIUM)
         .setUnit("x")
         .setIconNames("letter-t-64", "letter-t-64")
         .setIconScales(6.0F, 8.0F)
         .setIconXOffsets(0.0F, -2.0F)
         .setIconYOffsets(2.0F, -1.5F);
      this.dragToLookOptions = new SettingGroup(this, "Drag to Look Options").changeValue(true);
      this.lookView = new Setting(this, "Look View")
         .setDescription("Change which perspective mode to use when toggling Drag to Look.")
         .withHierarchyParents(this.dragToLookOptions)
         .changeValue("Third")
         .setStringValues("Third", "Reverse", "First");
      this.toggleDragToLook = new Setting(this, "Toggle Drag to Look")
         .setDescription("Make the Drag to Look keybind toggled instead of held.")
         .withHierarchyParents(this.dragToLookOptions)
         .changeValue(false);
      this.pitchLock = new Setting(this, "Pitch Lock")
         .setDescription("Toggle the pitch axis limitation.")
         .withHierarchyParents(this.dragToLookOptions)
         .changeValue(true);
      this.invertPitchUpAndDown = new Setting(this, "Invert Pitch (Up and Down)")
         .setDescription("Invert the rotation pitch when moving the camera.")
         .withHierarchyParents(this.dragToLookOptions)
         .changeValue(false);
      this.invertYawLeftAndRight = new Setting(this, "Invert Yaw (Left and Right)")
         .setDescription("Invert the rotation yaw when moving the camera.")
         .withHierarchyParents(this.dragToLookOptions)
         .changeValue(false);
      this.dragToLookKeybind = new Setting(this, "Drag to Look Keybind")
         .setDescription("The key to use Drag to Look.")
         .changeValue(56)
         .setMouseBind(false)
         .withParents(this.dragToLookOptions);
      this.addEventHandler(IntEvent4.class, event -> this.onInputPress());
      this.addEventHandler(IntEvent1.class, event -> this.onInputPress());
      this.setEnabledByDefault(true);
   }

   private void onInputPress() {
      if (!this.isEnabled() || this.mc.thePlayer == null || this.mc.currentScreen != null) {
         return;
      }

      if (this.dragToLookKeybind.isKeybindDown() && !this.isRestricted()) {
         if (this.toggleDragToLook.getBooleanValue()) {
            if (this.freeLookActive) {
               this.deactivateFreeLook();
            } else {
               this.activateFreeLook();
            }
         } else {
            this.activateFreeLook();
         }
      }

      if (this.backCameraKeybind.isKeybindDown()) {
         if (this.toggleBackCamera.getBooleanValue()) {
            this.toggleSnapCamera(1);
         } else {
            this.startSnapCamera(1);
         }
      }

      if (this.frontCameraKeybind.isKeybindDown()) {
         if (this.toggleFrontCamera.getBooleanValue()) {
            this.toggleSnapCamera(2);
         } else {
            this.startSnapCamera(2);
         }
      }
   }

   public void onClientTick() {
      if (!this.isEnabled() || this.mc.thePlayer == null) {
         this.deactivateFreeLook();
         this.stopSnapCamera();
         return;
      }

      if (this.freeLookActive) {
         if (this.isRestricted() || !this.toggleDragToLook.getBooleanValue() && !this.dragToLookKeybind.isKeybindDown()) {
            this.deactivateFreeLook();
         } else {
            this.prevFreeLookYaw = this.freeLookYaw;
            this.prevFreeLookPitch = this.freeLookPitch;
         }
      }

      if (this.snapCameraActive) {
         if (this.snapCameraPerspective == 1 && !this.toggleBackCamera.getBooleanValue() && !this.backCameraKeybind.isKeybindDown()) {
            this.stopSnapCamera();
         } else if (this.snapCameraPerspective == 2 && !this.toggleFrontCamera.getBooleanValue() && !this.frontCameraKeybind.isKeybindDown()) {
            this.stopSnapCamera();
         }
      }
   }

   public void activateFreeLook() {
      if (!this.isEnabled() || this.mc.thePlayer == null) {
         return;
      }
      if (!this.freeLookActive) {
         if (this.snapCameraActive) {
            this.stopSnapCamera();
         }
         this.freeLookYaw = this.mc.thePlayer.rotationYaw;
         this.freeLookPitch = this.mc.thePlayer.rotationPitch;
         this.prevFreeLookYaw = this.mc.thePlayer.prevRotationYaw;
         this.prevFreeLookPitch = this.mc.thePlayer.prevRotationPitch;
         this.savedFreeLookPerspective = this.mc.gameSettings.thirdPersonView;
         switch (this.lookView.getStringValue()) {
            case "Third":
               this.mc.gameSettings.thirdPersonView = 1;
               break;
            case "Reverse":
               this.mc.gameSettings.thirdPersonView = 2;
               break;
            default:
               this.mc.gameSettings.thirdPersonView = 0;
         }
         this.freeLookActive = true;
         if (this.mc.renderGlobal != null) {
            this.mc.renderGlobal.setDisplayListEntitiesDirty();
         }
      }
   }

   public void deactivateFreeLook() {
      if (!this.freeLookActive) {
         return;
      }
      this.mc.gameSettings.thirdPersonView = this.savedFreeLookPerspective;
      this.freeLookActive = false;
      if (this.mc.renderGlobal != null) {
         this.mc.renderGlobal.setDisplayListEntitiesDirty();
      }
   }

   public void onMouseMoved(float deltaYaw, float deltaPitch) {
      float previousYaw = this.freeLookYaw;
      float previousPitch = this.freeLookPitch;
      this.freeLookYaw += (this.invertYawLeftAndRight.getBooleanValue() ? -deltaYaw : deltaYaw) * 0.15F;
      this.freeLookPitch -= (this.invertPitchUpAndDown.getBooleanValue() ? -deltaPitch : deltaPitch) * 0.15F;
      if (this.pitchLock.getBooleanValue()) {
         if (this.freeLookPitch < -90.0F) {
            this.freeLookPitch = -90.0F;
         } else if (this.freeLookPitch > 90.0F) {
            this.freeLookPitch = 90.0F;
         }
      }
      this.prevFreeLookYaw += this.freeLookYaw - previousYaw;
      this.prevFreeLookPitch += this.freeLookPitch - previousPitch;
      if (this.mc.renderGlobal != null) {
         this.mc.renderGlobal.setDisplayListEntitiesDirty();
      }
   }

   private void toggleSnapCamera(int perspective) {
      if (this.snapCameraActive && this.snapCameraPerspective == perspective) {
         this.stopSnapCamera();
      } else {
         this.startSnapCamera(perspective);
      }
   }

   private void startSnapCamera(int perspective) {
      if (this.freeLookActive) {
         this.deactivateFreeLook();
      }
      if (!this.snapCameraActive) {
         this.savedSnapPerspective = this.mc.gameSettings.thirdPersonView;
      }
      this.snapCameraActive = true;
      this.snapCameraPerspective = perspective;
      this.mc.gameSettings.thirdPersonView = perspective;
      if (this.mc.renderGlobal != null) {
         this.mc.renderGlobal.setDisplayListEntitiesDirty();
      }
   }

   private void stopSnapCamera() {
      if (!this.snapCameraActive) {
         return;
      }
      this.mc.gameSettings.thirdPersonView = this.savedSnapPerspective;
      this.snapCameraActive = false;
      this.snapCameraPerspective = 0;
      if (this.mc.renderGlobal != null) {
         this.mc.renderGlobal.setDisplayListEntitiesDirty();
      }
   }

   public boolean isFreeLookActive() {
      return this.isEnabled() && this.freeLookActive;
   }

   public float getFreeLookYaw() {
      return this.freeLookYaw;
   }

   public float getFreeLookPitch() {
      return this.freeLookPitch;
   }

   public float getPrevFreeLookYaw() {
      return this.prevFreeLookYaw;
   }

   public float getPrevFreeLookPitch() {
      return this.prevFreeLookPitch;
   }

   @Override
   public void onDisable() {
      this.deactivateFreeLook();
      this.stopSnapCamera();
      super.onDisable();
   }

   @Override
   public String getDynamicText() {
      if (this.freeLookActive) {
         return "Drag";
      }
      switch (this.mc.gameSettings.thirdPersonView) {
         case 1:
            return "Back";
         case 2:
            return "Front";
         default:
            return "Eye";
      }
   }

   @Override
   public String getLabelText() {
      return "View";
   }

   @Override
   public String getDefaultFormat() {
      return "%VALUE% %LABEL%";
   }
}
