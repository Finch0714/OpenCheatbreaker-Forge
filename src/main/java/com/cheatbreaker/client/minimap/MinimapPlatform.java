package com.cheatbreaker.client.minimap;

import com.cheatbreaker.client.CheatBreaker;
import com.cheatbreaker.client.emote.RenderReflectionHelper;
import com.cheatbreaker.client.mod.impl.ZansMinimapMod;
import java.io.File;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.AbstractResourcePack;
import net.minecraft.client.resources.FallbackResourceManager;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.SimpleReloadableResourceManager;

public final class MinimapPlatform {
   private MinimapPlatform() { }

   public static void initialize(ZansMinimapMod mod) { }

   static boolean isEnabled() {
      return CheatBreaker.getInstance().getModManager().zansMinimapMod.isEnabled();
   }

   public static boolean permitsMap(Minecraft mc) {
      return true;
   }

   static boolean permitsRemoteWaypointTeleport() {
      return true;
   }

   static boolean permitsNetherInterior(Minecraft mc) {
      return true;
   }

   static boolean permitsCaves(Minecraft mc, boolean fallback) {
      return fallback;
   }

   public static void notifyRestricted(Minecraft mc) {
      CheatBreaker.getInstance().getModManager().notificationsMod
         .handleString("Error", "&4Minimap &fis not allowed on this server.", 4000L);
   }

   static void closeWaypointEditor(Minecraft mc) {
      if (CheatBreaker.getInstance().getKeybindSettings().guiBlur.getBooleanValue()) {
         mc.entityRenderer.run();
      }
      mc.displayGuiScreen(null);
   }

   static RenderManager getRenderManager(Minecraft mc) {
      return RenderManager.renderManager;
   }

   static void registerWaypointRenderer(RenderManager manager, WaypointRenderer renderer) {
      manager.getEntityRenderMap().put(EntityWaypointContainer.class, renderer);
   }

   static DynamicTexture getLightmap(Minecraft mc) {
      return mc.entityRenderer.getLightmapTexture();
   }

   static List<ChatLine> getChatLines(GuiNewChat chat) {
      return chat.chatLines;
   }

   static File getPackFile(AbstractResourcePack pack) {
      return pack.resourcePackFile;
   }

   static Map<String, FallbackResourceManager> getDomainManagers(SimpleReloadableResourceManager manager) {
      return manager.getDomainResourceManagers();
   }

   static List<IResourcePack> getResourcePacks(FallbackResourceManager manager) {
      return manager.getResourcePacks();
   }

   static void resetLavaRenderType() {
      RenderReflectionHelper.handleBlock(Block.getBlockFromName("minecraft:flowing_lava"), 1);
      RenderReflectionHelper.handleBlock(Block.getBlockFromName("minecraft:lava"), 1);
   }
}
