package com.cheatbreaker.forge;

import com.cheatbreaker.client.CheatBreaker;
import com.cheatbreaker.client.event.EntityEntityPlayerEvent;
import com.cheatbreaker.client.event.ScaledResolutionIntEvent;
import com.cheatbreaker.client.event.ScaledResolutionStringFloatIntEvent;
import com.cheatbreaker.client.mod.ModManager;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.IInventory;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.StringUtils;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

public final class ForgeHudEvents {
   private final Minecraft mc = Minecraft.getMinecraft();
   private final ModManager mods;
   private boolean sidebarSuppressed;
   private GuiIngame titleHud;
   private ScaledResolutionStringFloatIntEvent title;

   public ForgeHudEvents(ModManager mods) {
      this.mods = mods;
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public void onOverlayPre(RenderGameOverlayEvent.Pre event) {
      if (!this.canRender()) {
         return;
      }
      if (event.type == ElementType.CROSSHAIRS && this.mods.crosshairMod.isEnabled() && this.showCrosshair()) {
         ScaledResolutionIntEvent crosshair = new ScaledResolutionIntEvent(event.resolution,
            event.resolution.getScaledWidth() / 2, event.resolution.getScaledHeight() / 2);
         GlStateManager.enableBlend();
         try {
            CheatBreaker.getInstance().getEventBus().handleEvent(crosshair);
         } finally {
            GlStateManager.disableBlend();
         }
         if (crosshair.isFlag()) {
            event.setCanceled(true);
         }
      }
      if (event.type == ElementType.PLAYER_LIST && this.mods.playerListMod.isEnabled()) {
         this.mods.playerListMod.draw(event.resolution);
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
   public void beforeSidebarAndTitle(RenderGameOverlayEvent.Text event) {
      if (!(this.mc.ingameGUI instanceof GuiIngameForge) || !this.canRender()) {
         return;
      }
      if (this.mods.demoTimerMod != null && this.mods.demoTimerMod.isEnabled()) {
         long remaining = 120500L - this.mc.theWorld.getTotalWorldTime();
         String vanillaLine = remaining <= 0 ? I18n.format("demo.demoExpired")
            : I18n.format("demo.remainingTime", StringUtils.ticksToElapsedTime((int)remaining));
         event.right.remove(vanillaLine);
      }
      // Forge draws the title and sidebar after Text and before Chat, with no dedicated events.
      if (this.mods.scoreboardMod.isEnabled() && GuiIngameForge.renderObjective) {
         GuiIngameForge.renderObjective = false;
         this.sidebarSuppressed = true;
      }
      if (this.mods.titlesMod.isEnabled()) {
         GuiIngame hud = this.mc.ingameGUI;
         int ticks = TitleFields.getInt(TitleFields.TIMER, hud);
         if (ticks > 0) {
            this.title = new ScaledResolutionStringFloatIntEvent(event.resolution,
               TitleFields.getText(TitleFields.TITLE, hud), TitleFields.getText(TitleFields.SUBTITLE, hud),
               event.partialTicks, ticks, TitleFields.getInt(TitleFields.STAY, hud),
               TitleFields.getInt(TitleFields.FADE_OUT, hud), TitleFields.getInt(TitleFields.FADE_IN, hud));
            TitleFields.setTimer(hud, 0);
            this.titleHud = hud;
         }
      }
   }

   @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
   public void beforeChat(RenderGameOverlayEvent.Chat event) {
      this.restoreVanillaState();
   }

   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public void afterOverlay(RenderGameOverlayEvent.Post event) {
      if (event.type == ElementType.ALL) {
         this.restoreVanillaState();
         this.mods.playerListMod.finishFrame();
         ScaledResolutionStringFloatIntEvent activeTitle = this.title;
         this.title = null;
         if (activeTitle != null) {
            CheatBreaker.getInstance().getEventBus().handleEvent(activeTitle);
         } else {
            this.mods.titlesMod.intValue = 0;
         }
      }
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public void onAttack(AttackEntityEvent event) {
      if (event.entityPlayer == this.mc.thePlayer && this.mc.objectMouseOver != null
         && this.mc.objectMouseOver.entityHit == event.target && this.mc.objectMouseOver.hitVec != null) {
         CheatBreaker.getInstance().getEventBus().handleEvent(new EntityEntityPlayerEvent(event.entityPlayer, event.target));
      }
   }

   private void restoreVanillaState() {
      if (this.sidebarSuppressed) {
         GuiIngameForge.renderObjective = true;
         this.sidebarSuppressed = false;
      }
      if (this.titleHud != null) {
         TitleFields.setTimer(this.titleHud, this.title.getTitlesTimer());
         this.titleHud = null;
      }
   }

   private boolean canRender() {
      return this.mc.thePlayer != null && this.mc.theWorld != null && !this.mc.gameSettings.hideGUI;
   }

   private boolean showCrosshair() {
      if (this.mc.gameSettings.showDebugInfo && !this.mc.thePlayer.hasReducedDebug() && !this.mc.gameSettings.reducedDebugInfo) {
         return false;
      }
      if (!this.mc.playerController.isSpectator() || this.mc.pointedEntity != null) {
         return true;
      }
      MovingObjectPosition hit = this.mc.objectMouseOver;
      return hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
         && this.mc.theWorld.getTileEntity(hit.getBlockPos()) instanceof IInventory;
   }

   private static final class TitleFields {
      private static final Field TIMER = field("titlesTimer", "field_175195_w");
      private static final Field TITLE = field("displayedTitle", "field_175201_x");
      private static final Field SUBTITLE = field("displayedSubTitle", "field_175200_y");
      private static final Field FADE_IN = field("titleFadeIn", "field_175199_z");
      private static final Field STAY = field("titleDisplayTime", "field_175192_A");
      private static final Field FADE_OUT = field("titleFadeOut", "field_175193_B");

      private static Field field(String name, String srgName) {
         return ReflectionHelper.findField(GuiIngame.class, name, srgName);
      }

      private static int getInt(Field field, GuiIngame hud) {
         try {
            return field.getInt(hud);
         } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
         }
      }

      private static String getText(Field field, GuiIngame hud) {
         try {
            return (String)field.get(hud);
         } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
         }
      }

      private static void setTimer(GuiIngame hud, int ticks) {
         try {
            TIMER.setInt(hud, ticks);
         } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
         }
      }
   }
}
