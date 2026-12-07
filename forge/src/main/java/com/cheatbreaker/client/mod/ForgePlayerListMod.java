package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.mod.setting.Setting;
import java.lang.reflect.Field;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

public final class ForgePlayerListMod extends AbstractMod {
   private final Setting scale = new Setting(this, "Scale").changeValue(1.0F).setRange(0.5F, 1.0F).setUnit("x");
   private final Setting offset = new Setting(this, "Vertical Offset").changeValue(0).setRange(0, 100).setUnit("px");
   private final Setting showHeader = new Setting(this, "Show Header").changeValue(true);
   private final Setting showFooter = new Setting(this, "Show Footer").changeValue(true);
   private final Setting showPing = new Setting(this, "Show Ping").changeValue(true);
   private final Setting numericPing = new Setting(this, "Show Ping as Number").changeValue(false).withHierarchyParents(this.showPing);
   private final Setting highlightOwnName = new Setting(this, "Highlight Own Name").changeValue(false);
   private GuiIngame hud;
   private TabOverlay overlay;
   private boolean drawn;

   public ForgePlayerListMod() {
      super("Player List");
      this.setDescription("Customize the tab list, including numeric latency in milliseconds.");
      this.setCategories(ModCategory.HUD, ModCategory.SERVER);
      this.setKeywords("Tab");
   }

   public void draw(ScaledResolution resolution) {
      if (this.hud != this.mc.ingameGUI) {
         this.hud = this.mc.ingameGUI;
         this.overlay = new TabOverlay(this, this.hud);
      }
      GuiPlayerTabOverlay vanilla = this.hud.getTabList();
      this.overlay.setHeader(this.showHeader.getBooleanValue() ? TabOverlay.getText(TabOverlay.HEADER, vanilla) : null);
      this.overlay.setFooter(this.showFooter.getBooleanValue() ? TabOverlay.getText(TabOverlay.FOOTER, vanilla) : null);
      this.overlay.updatePlayerList(true);
      this.drawn = true;

      Scoreboard scoreboard = this.mc.theWorld.getScoreboard();
      float width = resolution.getScaledWidth();
      float factor = this.scale.getFloatValue();
      GlStateManager.pushMatrix();
      try {
         GlStateManager.translate(width * (1.0F - factor) / 2.0F, this.offset.getIntValue(), 0.0F);
         GlStateManager.scale(factor, factor, 1.0F);
         this.overlay.renderPlayerlist((int)width, scoreboard, scoreboard.getObjectiveInDisplaySlot(0));
      } finally {
         GlStateManager.popMatrix();
      }
   }

   public void finishFrame() {
      if (!this.drawn && this.overlay != null) {
         this.overlay.updatePlayerList(false);
      }
      this.drawn = false;
   }

   private static final class TabOverlay extends GuiPlayerTabOverlay {
      private static final Field HEADER = ReflectionHelper.findField(GuiPlayerTabOverlay.class, "header", "field_175256_i");
      private static final Field FOOTER = ReflectionHelper.findField(GuiPlayerTabOverlay.class, "footer", "field_175255_h");

      private final ForgePlayerListMod mod;

      private TabOverlay(ForgePlayerListMod mod, GuiIngame hud) {
         super(mod.mc, hud);
         this.mod = mod;
      }

      @Override
      public String getPlayerName(NetworkPlayerInfo info) {
         if (this.mod.highlightOwnName.getBooleanValue()
            && this.mod.mc.thePlayer.getUniqueID().equals(info.getGameProfile().getId())) {
            return EnumChatFormatting.YELLOW + EnumChatFormatting.getTextWithoutFormattingCodes(super.getPlayerName(info));
         }
         return super.getPlayerName(info);
      }

      @Override
      protected void drawPing(int width, int x, int y, NetworkPlayerInfo info) {
         if (!this.mod.showPing.getBooleanValue()) {
            return;
         }
         if (!this.mod.numericPing.getBooleanValue()) {
            super.drawPing(width, x, y, info);
            return;
         }
         int ping = info.getResponseTime();
         String text = ping < 0 ? "?" : ping > 999 ? "999+" : Integer.toString(ping);
         int color = ping < 0 ? 0xAAAAAA : ping < 150 ? 0x55FF55 : ping < 300 ? 0xFFFF55 : 0xFF5555;
         FontRenderer font = this.mod.mc.fontRendererObj;
         int textWidth = font.getStringWidth(text);
         float factor = Math.min(0.8F, 10.0F / Math.max(1, textWidth));
         GlStateManager.pushMatrix();
         try {
            GlStateManager.translate(x + width - 1 - textWidth * factor, y + (8 - font.FONT_HEIGHT * factor) / 2, 100.0F);
            GlStateManager.scale(factor, factor, 1.0F);
            font.drawStringWithShadow(text, 0, 0, color);
         } finally {
            GlStateManager.popMatrix();
         }
      }

      private static IChatComponent getText(Field field, GuiPlayerTabOverlay overlay) {
         try {
            return (IChatComponent)field.get(overlay);
         } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
         }
      }
   }
}
