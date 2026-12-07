package com.cheatbreaker.client.mod.impl;

import com.cheatbreaker.client.CheatBreaker;
import com.cheatbreaker.client.event.ClientTickEvent;
import com.cheatbreaker.client.event.ScaledResolutionEvent3;
import com.cheatbreaker.client.event.SimpleEvent14;
import com.cheatbreaker.client.event.SimpleEvent17;
import com.cheatbreaker.client.event.SimpleEvent33;
import com.cheatbreaker.client.minimap.AbstractMinimapScreen;
import com.cheatbreaker.client.minimap.MinimapMap;
import com.cheatbreaker.client.minimap.MinimapPlatform;
import com.cheatbreaker.client.minimap.MinimapSettings;
import com.cheatbreaker.client.minimap.VoxelMap;
import com.cheatbreaker.client.mod.AbstractMod;
import com.cheatbreaker.client.mod.ModCategory;
import com.cheatbreaker.client.mod.ModForceState;
import com.cheatbreaker.client.mod.setting.SettingGroup;
import com.cheatbreaker.client.ui.AnchorPoint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ResourceLocation;

public class ZansMinimapMod extends AbstractMod {
   public static ModForceState modForceState = ModForceState.NEUTRAL;
   public VoxelMap voxelMap;

   public ZansMinimapMod() {
      super("Zans Minimap");
      this.setEnabledByDefault(false);
      this.hudOnly = false;
      this.setAnchorPointAndDefault(AnchorPoint.RIGHT_TOP);
      this.voxelMap = new VoxelMap(true, true);

      String menuKey = MinimapSettings.getKeyName(this.voxelMap.getMapOptions().keyMinimapVoxelmapmenu.getKeyCode());
      new SettingGroup(this, "PRESS '" + menuKey + "' INGAME FOR OPTIONS.").changeValue(true);
      this.setIcon(new ResourceLocation("client/icons/mods/zans.png"), 42, 42);
      this.setDescription("Adds a minimap on the top right and allows you to manage waypoints.");
      this.setAuthors("Zan");
      this.setCategories(ModCategory.HUD);
      this.addEventHandler(ScaledResolutionEvent3.class, this::onScaledResolutionEvent3);
      this.subscribe(SimpleEvent14.class, this::onSimpleEvent14);
      this.subscribe(SimpleEvent33.class, this::onSimpleEvent33);
      this.subscribe(ClientTickEvent.class, event -> this.updateAvailability());
      this.subscribe(SimpleEvent17.class, event -> this.voxelMap.getMapOptions().saveChangedKeyBindings());
      MinimapPlatform.initialize(this);
   }

   public void onScaledResolutionEvent3(ScaledResolutionEvent3 scaledResolutionEvent3) {
      Minecraft mc = Minecraft.getMinecraft();
      if (mc.theWorld == null || mc.thePlayer == null || !MinimapMap.isAllowed(mc)) {
         return;
      }
      float f = 1.0F / CheatBreaker.getInstance().getUiManager().getFloatValue();
      switch (this.voxelMap.getMapOptions().mapCorner) {
         case 0:
            if (this.getAnchorPoint() != AnchorPoint.LEFT_TOP) {
               this.setAnchorPoint(AnchorPoint.LEFT_TOP);
            }
            break;
         case 1:
            if (this.getAnchorPoint() != AnchorPoint.RIGHT_TOP) {
               this.setAnchorPoint(AnchorPoint.RIGHT_TOP);
            }
            break;
         case 2:
            if (this.getAnchorPoint() != AnchorPoint.RIGHT_BOTTOM) {
               this.setAnchorPoint(AnchorPoint.RIGHT_BOTTOM);
            }
            break;
         case 3:
            if (this.getAnchorPoint() != AnchorPoint.LEFT_BOTTOM) {
               this.setAnchorPoint(AnchorPoint.LEFT_BOTTOM);
            }
      }

      switch (this.voxelMap.getMapOptions().mapSize) {
         case -1:
            this.setTranslation((int)(-5.0F * f), (int)(5.0F * f));
            this.setHudSize((int)(100.0F * f), (int)(100.0F * f));
            break;
         case 0:
            this.setTranslation((int)(-5.0F * f), (int)(5.0F * f));
            this.setHudSize((int)(135.0F * f), (int)(135.0F * f));
            break;
         case 1:
            this.setTranslation((int)(-5.0F * f), (int)(5.0F * f));
            this.setHudSize((int)(175.0F * f), (int)(175.0F * f));
      }

      this.voxelMap.onTickInGame(mc);
   }

   public void onSimpleEvent33(SimpleEvent33 simpleEvent33) {
      this.voxelMap.getMapOptions().load();
   }

   public void onSimpleEvent14(SimpleEvent14 simpleEvent14) {
      this.voxelMap.getMapOptions().save();
   }

   @Override
   public void onEnable() {
      super.onEnable();
      Minecraft mc = Minecraft.getMinecraft();
      if (mc.theWorld != null && !MinimapMap.isAllowed(mc)) {
         MinimapPlatform.notifyRestricted(mc);
      }
   }

   private void updateAvailability() {
      Minecraft mc = Minecraft.getMinecraft();
      boolean available = this.isEnabled() && MinimapMap.isAllowed(mc) && mc.theWorld != null && mc.thePlayer != null;
      if (available && mc.currentScreen == null && !mc.gameSettings.hideGUI) {
         return;
      }
      for (KeyBinding binding : this.voxelMap.getMapOptions().keyBindings) {
         while (binding.isPressed()) {
            // Discard presses made while the minimap is unavailable.
         }
      }
      if (!available) {
         this.voxelMap.suspend();
         if (AbstractMinimapScreen.isMinimapScreen(mc.currentScreen)) {
            mc.displayGuiScreen(null);
         }
      }
   }

   public VoxelMap getVoxelMap() {
      return this.voxelMap;
   }
}
