package com.cheatbreaker.forge;

import com.cheatbreaker.client.CheatBreaker;
import com.cheatbreaker.client.minimap.MinimapMap;
import com.cheatbreaker.client.minimap.Waypoint;
import com.cheatbreaker.client.mod.AbstractMod;
import com.cheatbreaker.client.mod.ForgeEnchantmentGlintMod;
import com.cheatbreaker.client.mod.ForgeEnvironmentChangerMod;
import com.cheatbreaker.client.mod.ForgeFullbrightMod;
import com.cheatbreaker.client.mod.ForgeItemPhysicsMod;
import com.cheatbreaker.client.mod.ForgeNametagMod;
import com.cheatbreaker.client.mod.ForgeZoomMod;
import com.cheatbreaker.client.mod.impl.DirectionHUDMod;
import com.cheatbreaker.client.mod.impl.ZansMinimapMod;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Forge event bridge for visual and QoL mods plus Direction HUD waypoint markers. */
public final class ForgeVisualEvents {
   private final ForgeEnvironmentChangerMod environmentChanger;
   private final ForgeEnchantmentGlintMod enchantmentGlint;
   private final ForgeNametagMod nametag;
   private final ForgeItemPhysicsMod itemPhysics;
   private final ForgeFullbrightMod fullbright;
   private final ForgeZoomMod zoom;

   public ForgeVisualEvents(
      ForgeEnvironmentChangerMod environmentChanger,
      ForgeEnchantmentGlintMod enchantmentGlint,
      ForgeNametagMod nametag,
      ForgeItemPhysicsMod itemPhysics,
      ForgeFullbrightMod fullbright,
      ForgeZoomMod zoom
   ) {
      this.environmentChanger = environmentChanger;
      this.enchantmentGlint = enchantmentGlint;
      this.nametag = nametag;
      this.itemPhysics = itemPhysics;
      this.fullbright = fullbright;
      this.zoom = zoom;
      VisualHooks.registerMods(environmentChanger, enchantmentGlint, nametag, itemPhysics, fullbright, zoom);
   }

   @SubscribeEvent
   public void onClientTick(TickEvent.ClientTickEvent event) {
      if (event.phase != TickEvent.Phase.END) {
         return;
      }
      if (this.environmentChanger != null) {
         this.environmentChanger.onTick();
      }
      if (this.itemPhysics != null && this.itemPhysics.isEnabled()) {
         this.itemPhysics.markTick();
      }
      if (this.fullbright != null) {
         this.fullbright.onTick();
      }
      if (this.zoom != null) {
         this.zoom.onTick();
      }
   }

   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public void onMouse(MouseEvent event) {
      if (this.zoom != null && event.dwheel != 0 && this.zoom.handleScroll(event.dwheel)) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public void onRenderLivingSpecialsPre(RenderLivingEvent.Specials.Pre<?> event) {
      if (this.nametag != null && this.nametag.isNametagsHidden()) {
         event.setCanceled(true);
      }
   }

   /** Renders active Zans Minimap waypoints onto the Direction HUD compass. */
   public static void renderCompassMarkers(DirectionHUDMod compass, EntityPlayer player, float x, float y, float yaw) {
      if (compass == null || player == null) {
         return;
      }
      Minecraft mc = Minecraft.getMinecraft();
      if (mc.theWorld == null || !MinimapMap.isAllowed(mc)) {
         return;
      }
      AbstractMod mod = CheatBreaker.getInstance().getModManager().findAbstractMod("Zans Minimap");
      if (!(mod instanceof ZansMinimapMod) || !mod.isEnabled()) {
         return;
      }
      ZansMinimapMod minimap = (ZansMinimapMod)mod;
      if (minimap.getVoxelMap() == null || minimap.getVoxelMap().getWaypointManager() == null) {
         return;
      }
      List<Waypoint> waypoints = minimap.getVoxelMap().getWaypointManager().getWaypoints();
      if (waypoints == null || waypoints.isEmpty()) {
         return;
      }
      for (Waypoint waypoint : waypoints) {
         if (waypoint != null && waypoint.isActive()) {
            compass.renderWaypointMarker(player, waypoint.getX(), waypoint.getZ(), waypoint.getRgbColor(), x, y, yaw);
         }
      }
   }
}
