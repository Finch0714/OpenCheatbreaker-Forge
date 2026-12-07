package com.cheatbreaker.client.minimap;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.gui.GuiYesNoCallback;
import net.minecraft.client.renderer.GlStateManager;

public class AbstractMinimapScreen extends GuiScreen {
   public static boolean isMinimapScreen(GuiScreen screen) {
      return screen instanceof AbstractMinimapScreen || screen instanceof WaypointConfirmation;
   }

   static final class WaypointConfirmation extends GuiYesNo {
      WaypointConfirmation(GuiYesNoCallback callback, String title, String message, String yes, String no, int id) {
         super(callback, title, message, yes, no, id);
      }
   }

   public FontRenderer getFontRendererObj() {
      return this.fontRendererObj;
   }

   public Minecraft getMc() {
      return this.mc;
   }

   public int getWidth() {
      return this.width;
   }

   public List getButtonList() {
      return this.buttonList;
   }

   @Override
   public void onGuiClosed() {
      MinimapSettings.instance.save();
   }

   public void run8() {
      if (!AbstractVoxelMap.instance.getMapOptions().showInScreens) {
         AbstractVoxelMap.instance.getMap().drawMinimap(this.mc);
         GlStateManager.clear(256);
      }
   }

   public int getHeight() {
      return this.height;
   }
}
