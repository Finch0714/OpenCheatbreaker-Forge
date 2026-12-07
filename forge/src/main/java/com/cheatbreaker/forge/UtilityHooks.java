package com.cheatbreaker.forge;

import com.cheatbreaker.client.mod.ForgeNickHiderMod;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.util.ResourceLocation;

public final class UtilityHooks {
   private UtilityHooks() {
   }

   public static String formatText(String text) {
      if (text == null || text.isEmpty()) {
         return text;
      }
      ForgeNickHiderMod mod = ForgeNickHiderMod.active();
      return mod != null ? mod.formatText(text) : text;
   }

   public static ResourceLocation resolvePlayerSkin(AbstractClientPlayer player, ResourceLocation vanilla) {
      ForgeNickHiderMod mod = ForgeNickHiderMod.active();
      if (mod != null && player != null) {
         return mod.resolveSkin(player.getName(), player.getUniqueID(), vanilla);
      }
      return vanilla;
   }

   public static String resolveSkinType(AbstractClientPlayer player, String vanilla) {
      ForgeNickHiderMod mod = ForgeNickHiderMod.active();
      if (mod != null && player != null) {
         return mod.resolveSkinType(player.getName(), player.getUniqueID(), vanilla);
      }
      return vanilla;
   }

   public static ResourceLocation resolvePlayerInfoSkin(NetworkPlayerInfo info, ResourceLocation vanilla) {
      ForgeNickHiderMod mod = ForgeNickHiderMod.active();
      if (mod != null && info != null) {
         GameProfile profile = info.getGameProfile();
         if (profile != null) {
            return mod.resolveSkin(profile.getName(), profile.getId(), vanilla);
         }
      }
      return vanilla;
   }

   public static String resolvePlayerInfoSkinType(NetworkPlayerInfo info, String vanilla) {
      ForgeNickHiderMod mod = ForgeNickHiderMod.active();
      if (mod != null && info != null) {
         GameProfile profile = info.getGameProfile();
         if (profile != null) {
            return mod.resolveSkinType(profile.getName(), profile.getId(), vanilla);
         }
      }
      return vanilla;
   }
}
