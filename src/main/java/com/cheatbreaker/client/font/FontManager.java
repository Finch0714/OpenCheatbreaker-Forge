package com.cheatbreaker.client.font;

import com.cheatbreaker.client.manager.AbstractManager;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.ThreadDownloadImageData;
import net.minecraft.util.ResourceLocation;

public class FontManager extends AbstractManager {
   public CustomFontRenderer robotoRegular13;
   public CustomFontRenderer playRegular14;
   public CustomFontRenderer playBold18;
   public Map<String, ResourceLocation> object2ObjectOpenHashMap = new HashMap<>();
   public ResourceLocation playBoldTtf = new ResourceLocation("client/font/Play-Bold.ttf");
   public CustomFontRenderer ubuntuM14;
   public ResourceLocation robotoRegularTtf = new ResourceLocation("client/font/Roboto-Regular.ttf");
   public ResourceLocation robotoBoldTtf = new ResourceLocation("client/font/Roboto-Bold.ttf");
   public CustomFontRenderer playRegular22;
   public CustomFontRenderer playRegular12;
   public CustomFontRenderer playBold22;
   public CustomFontRenderer playBold16;
   public ResourceLocation playRegularTtf = new ResourceLocation("client/font/Play-Regular.ttf");
   public CustomFontRenderer playRegular16;
   public CustomFontRenderer robotoBold14;
   public CustomFontRenderer ubuntuM16;
   public CustomFontRenderer robotoRegular24;
   public CustomFontRenderer robotoBold10;
   public ResourceLocation ubuntuMTtf = new ResourceLocation("client/font/Ubuntu-M.ttf");
   public CustomFontRenderer playRegular18;

   @Override
   public void run() {
      this.createFonts();
   }

   public ResourceLocation getHeadTexture(String str) {
      ResourceLocation orDefault = (ResourceLocation)this.object2ObjectOpenHashMap.getOrDefault(str, new ResourceLocation("client/heads/" + str + ".png"));
      ResourceLocation resourceLocation = new ResourceLocation("client/defaults/steve.png");
      if (!this.object2ObjectOpenHashMap.containsKey(str)) {
         ThreadDownloadImageData threadDownloadImageData = new ThreadDownloadImageData(null, "https://minotar.net/helm/" + str + "/32.png", resourceLocation, null);
         this.mc.renderEngine.loadTexture(orDefault, threadDownloadImageData);
         this.object2ObjectOpenHashMap.put(str, orDefault);
      }

      return orDefault;
   }

   public void createFonts() {
      this.playBold22 = new CustomFontRenderer(this.playBoldTtf, 22.0F);
      this.playRegular22 = new CustomFontRenderer(this.playRegularTtf, 22.0F);
      this.playRegular18 = new CustomFontRenderer(this.playRegularTtf, 18.0F);
      this.playRegular14 = new CustomFontRenderer(this.playRegularTtf, 14.0F);
      this.playRegular12 = new CustomFontRenderer(this.playRegularTtf, 12.0F);
      this.playRegular16 = new CustomFontRenderer(this.playRegularTtf, 16.0F);
      this.playBold18 = new CustomFontRenderer(this.playBoldTtf, 18.0F);
      this.playBold16 = new CustomFontRenderer(this.playBoldTtf, 16.0F);
      this.ubuntuM16 = new CustomFontRenderer(this.ubuntuMTtf, 16.0F);
      this.ubuntuM14 = new CustomFontRenderer(this.ubuntuMTtf, 14.0F);
      this.robotoRegular13 = new CustomFontRenderer(this.robotoRegularTtf, 13.0F);
      this.robotoBold14 = new CustomFontRenderer(this.robotoBoldTtf, 14.0F);
      this.robotoBold10 = new CustomFontRenderer(this.robotoBoldTtf, 10.0F);
      this.robotoRegular24 = new CustomFontRenderer(this.robotoRegularTtf, 24.0F);
   }
}
