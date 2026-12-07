package com.cheatbreaker.client.minimap;

import com.cheatbreaker.client.mod.impl.ZansMinimapMod;
import java.io.File;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.AbstractResourcePack;
import net.minecraft.client.resources.FallbackResourceManager;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.SimpleReloadableResourceManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.network.NetworkManager;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

public final class MinimapPlatform {
   private static ZansMinimapMod mod;
   private static NetworkManager permittedConnection;

   private MinimapPlatform() { }

   public static void initialize(ZansMinimapMod minimap) {
      mod = minimap;
      for (KeyBinding binding : mod.getVoxelMap().getMapOptions().keyBindings) {
         ClientRegistry.registerKeyBinding(binding);
      }
   }

   /** Call on the client thread with a minimap rule received from the active server. */
   public static void applyServerRule(NetworkManager source, String status) {
      NetworkManager connection = getConnection(Minecraft.getMinecraft());
      if (source == null || source != connection || source.isLocalChannel()) {
         return;
      }
      permittedConnection = "NEUTRAL".equals(status) || "ALLOWED".equals(status) ? source : null;
   }

   private static NetworkManager getConnection(Minecraft mc) {
      NetHandlerPlayClient handler = mc.getNetHandler();
      return handler == null ? null : handler.getNetworkManager();
   }

   static boolean isEnabled() {
      return mod != null && mod.isEnabled();
   }

   public static boolean permitsMap(Minecraft mc) {
      NetworkManager connection = getConnection(mc);
      if (permittedConnection != connection) {
         permittedConnection = null;
      }
      return connection != null && connection.isChannelOpen()
         && (connection == permittedConnection || connection.isLocalChannel() && mc.isIntegratedServerRunning());
   }

   static boolean permitsRemoteWaypointTeleport() {
      return false;
   }

   static boolean permitsNetherInterior(Minecraft mc) {
      NetworkManager connection = getConnection(mc);
      return connection != null && connection.isLocalChannel() && mc.isIntegratedServerRunning();
   }

   static boolean permitsCaves(Minecraft mc, boolean fallback) {
      return permitsNetherInterior(mc);
   }

   public static void notifyRestricted(Minecraft mc) {
      if (mc.thePlayer != null) {
         mc.thePlayer.addChatMessage(new ChatComponentText("Zans Minimap is unavailable without permission from this server."));
      }
   }

   static void closeWaypointEditor(Minecraft mc) {
      mc.displayGuiScreen(null);
   }

   static RenderManager getRenderManager(Minecraft mc) {
      return mc.getRenderManager();
   }

   static void registerWaypointRenderer(RenderManager manager, WaypointRenderer renderer) {
      Map<Class<?>, Render<?>> renderers = ReflectionHelper.getPrivateValue(
         RenderManager.class, manager, "entityRenderMap", "field_78729_o");
      renderers.put(EntityWaypointContainer.class, renderer);
   }

   static DynamicTexture getLightmap(Minecraft mc) {
      return ReflectionHelper.getPrivateValue(EntityRenderer.class, mc.entityRenderer, "lightmapTexture", "field_78513_d");
   }

   static List<ChatLine> getChatLines(GuiNewChat chat) {
      return ReflectionHelper.getPrivateValue(GuiNewChat.class, chat, "chatLines", "field_146252_h");
   }

   static File getPackFile(AbstractResourcePack pack) {
      return ReflectionHelper.getPrivateValue(AbstractResourcePack.class, pack, "resourcePackFile", "field_110597_b");
   }

   static Map<String, FallbackResourceManager> getDomainManagers(SimpleReloadableResourceManager manager) {
      return ReflectionHelper.getPrivateValue(SimpleReloadableResourceManager.class, manager, "domainResourceManagers", "field_110548_a");
   }

   static List<IResourcePack> getResourcePacks(FallbackResourceManager manager) {
      return ReflectionHelper.getPrivateValue(FallbackResourceManager.class, manager, "resourcePacks", "field_110540_a");
   }

   static void resetLavaRenderType() { }
}
