package com.cheatbreaker.forge;

import com.cheatbreaker.client.CheatBreaker;
import com.cheatbreaker.client.ui.screen.ModsScreen;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.Shader;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.lwjgl.opengl.GL11;

public final class MenuBlur {
   private static final ResourceLocation SHADER = new ResourceLocation("shaders/post/animblur.json");

   private ShaderGroup group;
   private List<Shader> passes = Collections.emptyList();
   private int width;
   private int height;
   private long startedAt;
   private boolean failed;

   @SubscribeEvent
   public void onRenderOverlay(RenderGameOverlayEvent.Pre event) {
      if (event.type != RenderGameOverlayEvent.ElementType.ALL || this.failed) {
         return;
      }
      Minecraft mc = Minecraft.getMinecraft();
      if (!(mc.currentScreen instanceof ModsScreen) || !OpenGlHelper.shadersSupported
         || !OpenGlHelper.isFramebufferEnabled() || !CheatBreaker.getInstance().getKeybindSettings().guiBlur.getBooleanValue()) {
         this.close();
         return;
      }

      GlStateManager.matrixMode(GL11.GL_TEXTURE);
      GlStateManager.pushMatrix();
      GlStateManager.loadIdentity();
      try {
         if (this.group == null) {
            this.group = new ShaderGroup(mc.getTextureManager(), mc.getResourceManager(), mc.getFramebuffer(), SHADER);
            this.passes = ReflectionHelper.getPrivateValue(ShaderGroup.class, this.group, "listShaders", "field_148031_d");
            this.startedAt = System.nanoTime();
         }
         if (mc.displayWidth != this.width || mc.displayHeight != this.height) {
            this.width = mc.displayWidth;
            this.height = mc.displayHeight;
            this.group.createBindFramebuffers(this.width, this.height);
         }
         float elapsed = Math.min(1.0F, (System.nanoTime() - this.startedAt) / 175_000_000.0F);
         for (Shader pass : this.passes) {
            pass.getShaderManager().getShaderUniformOrDefault("Progress").set(elapsed * (2.0F - elapsed));
         }
         this.group.loadShaderGroup(event.partialTicks);
      } catch (Exception error) {
         this.close();
         this.failed = true;
         CheatBreaker.getInstance().getLogger().warn("Unable to render menu blur", error);
      } finally {
         GlStateManager.popMatrix();
         GlStateManager.matrixMode(GL11.GL_MODELVIEW);
         mc.getFramebuffer().bindFramebuffer(true);
      }
   }

   public void close() {
      if (this.group != null) {
         this.group.deleteShaderGroup();
         this.group = null;
         this.passes = Collections.emptyList();
         this.width = 0;
         this.height = 0;
      }
      this.failed = false;
   }
}
