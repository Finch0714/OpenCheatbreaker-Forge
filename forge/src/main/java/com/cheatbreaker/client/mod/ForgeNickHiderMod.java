package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.CheatBreaker;
import com.cheatbreaker.client.mod.setting.Setting;
import com.cheatbreaker.client.mod.setting.SettingGroup;
import com.cheatbreaker.client.render.RenderUtils;
import com.cheatbreaker.client.ui.screen.StringSettingEditScreen;
import com.cheatbreaker.forge.OfficialSkinCache;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Session;

public class ForgeNickHiderMod extends AbstractMod {
   private static ForgeNickHiderMod instance;

   public Setting skinOptions = new SettingGroup(this, "Skin Options").changeValue(true);
   public Setting hideOwnSkin = new Setting(this, "Hide Own Skin").withHierarchyParents(this.skinOptions).changeValue(false);
   public Setting hideOtherSkins = new Setting(this, "Hide Other Skins").withHierarchyParents(this.skinOptions).changeValue(false);
   public Setting replaceOtherSkins = new Setting(this, "Replace Other Skins")
      .setDescription("Replaces all other players' skins with an official Minecraft player's skin.")
      .withHierarchyParents(this.skinOptions)
      .changeValue(false);
   public Setting otherSkinsPlayer = new Setting(this, "Other Skins Player")
      .setDescription("Official Minecraft username whose skin will be fetched for all other players.")
      .changeValue("")
      .withHierarchyParents(this.replaceOtherSkins);
   public Setting enableSkinRules = new Setting(this, "Match Skin Rules")
      .setDescription("Replaces specific players' skins using Target=OfficialSkinName rules.")
      .withHierarchyParents(this.skinOptions)
      .changeValue(false);
   public Setting skinMatchRules = new Setting(this, "Skin Rules")
      .setDescription("Format: PlayerA=Notch;PlayerB=Dream (separated by ; or ,; overrides global; can target yourself).")
      .changeValue("")
      .withHierarchyParents(this.enableSkinRules);

   public Setting nameOptions = new SettingGroup(this, "Name Options").changeValue(true);
   public Setting hideRealName = new Setting(this, "Hide Real Name").withHierarchyParents(this.nameOptions).changeValue(false);
   public Setting customNameString = new Setting(this, "Custom Name String")
      .changeValue(this.getSessionUsername())
      .withHierarchyParents(this.hideRealName);
   public Setting replaceOtherNames = new Setting(this, "Replace Other Names")
      .setDescription("Replaces all other online players' names globally (excluding yourself).")
      .withHierarchyParents(this.nameOptions)
      .changeValue(false);
   public Setting otherNamesString = new Setting(this, "Other Names String")
      .setDescription("Custom display name used for all other players when Replace Other Names is enabled.")
      .changeValue("Player")
      .withHierarchyParents(this.replaceOtherNames);
   public Setting enableNameRules = new Setting(this, "Match Name Rules")
      .setDescription("Replaces specific player names using Target=Alias rules.")
      .withHierarchyParents(this.nameOptions)
      .changeValue(false);
   public Setting nameMatchRules = new Setting(this, "Name Rules")
      .setDescription("Format: PlayerA=AliasA;PlayerB=AliasB (separated by ; or ,; case-insensitive; overrides global).")
      .changeValue("")
      .withHierarchyParents(this.enableNameRules);

   private int tickCounter = 0;
   private String lastNameRulesRaw;
   private Map<String, String> parsedNameRules = Collections.emptyMap();
   private String lastSkinRulesRaw;
   private Map<String, String> parsedSkinRules = Collections.emptyMap();
   private volatile NameSnapshot nameSnapshot = NameSnapshot.EMPTY;

   public ForgeNickHiderMod() {
      super("Nick Hider");
      this.setIcon(new ResourceLocation("client/icons/mods/nickhider.png"), 32, 32);
      this.setDescription("Hides or replaces player names and skins client-sided.");
      this.setAuthors("Sk1er");
      this.setCategories(ModCategory.MISC);
      this.setEnabledByDefault(false);
      instance = this;
   }

   public static ForgeNickHiderMod active() {
      return instance != null && instance.isEnabled() ? instance : null;
   }

   public void onClientTick() {
      if (!this.isEnabled()) {
         if (this.nameSnapshot != NameSnapshot.EMPTY) {
            this.nameSnapshot = NameSnapshot.EMPTY;
         }
         return;
      }

      this.tickCounter++;
      if (this.tickCounter >= 5 || this.nameSnapshot == NameSnapshot.EMPTY) {
         this.tickCounter = 0;
         this.rebuildNameSnapshot();
      }

      // Pre-warm configured global skin and match skin rules so textures download promptly.
      if (this.replaceOtherSkins.getBooleanValue()) {
         String globalSkin = this.otherSkinsPlayer.getStringValue();
         if (globalSkin != null && !globalSkin.trim().isEmpty()) {
            OfficialSkinCache.getOrFetch(globalSkin);
         }
      }
      if (this.enableSkinRules.getBooleanValue()) {
         Map<String, String> skinRules = this.getSkinRulesMap();
         for (String officialName : skinRules.values()) {
            OfficialSkinCache.getOrFetch(officialName);
         }
      }
   }

   public boolean shouldReplaceText() {
      if (!this.isEnabled() || this.mc.currentScreen instanceof StringSettingEditScreen) {
         return false;
      }
      return this.hideRealName.getBooleanValue()
         || this.replaceOtherNames.getBooleanValue()
         || this.enableNameRules.getBooleanValue();
   }

   public String formatText(String text) {
      if (text == null || text.isEmpty() || !this.shouldReplaceText()) {
         return text;
      }

      NameSnapshot snapshot = this.nameSnapshot;
      if (snapshot == null || snapshot.isEmpty()) {
         this.rebuildNameSnapshot();
         snapshot = this.nameSnapshot;
         if (snapshot == null || snapshot.isEmpty()) {
            return text;
         }
      }

      String result = text;
      if (!snapshot.tokenMap.isEmpty()) {
         result = replaceUsernameTokens(result, snapshot.tokenMap);
      }
      if (!snapshot.literalRules.isEmpty()) {
         for (LiteralRule rule : snapshot.literalRules) {
            result = replaceCaseInsensitive(result, rule.targetLower, rule.replacement);
         }
      }
      return result;
   }

   public ResourceLocation resolveSkin(String playerName, UUID uuid, ResourceLocation vanilla) {
      if (!this.isEnabled() || playerName == null || playerName.isEmpty()) {
         return vanilla;
      }

      OfficialSkinCache.SkinEntry official = this.resolveOfficialSkinEntry(playerName);
      if (official != null && official.location != null) {
         return official.location;
      }

      if (this.shouldHideSkinToDefault(playerName)) {
         return uuid != null ? DefaultPlayerSkin.getDefaultSkin(uuid) : DefaultPlayerSkin.getDefaultSkinLegacy();
      }
      return vanilla;
   }

   public String resolveSkinType(String playerName, UUID uuid, String vanilla) {
      if (!this.isEnabled() || playerName == null || playerName.isEmpty()) {
         return vanilla;
      }

      OfficialSkinCache.SkinEntry official = this.resolveOfficialSkinEntry(playerName);
      if (official != null && official.skinType != null) {
         return official.skinType;
      }

      if (this.shouldHideSkinToDefault(playerName)) {
         return uuid != null ? DefaultPlayerSkin.getSkinType(uuid) : "default";
      }
      return vanilla;
   }

   public boolean shouldHideSkinToDefault(String playerName) {
      if (!this.isEnabled() || playerName == null || playerName.isEmpty()) {
         return false;
      }
      String ownName = this.getSessionUsername();
      boolean isSelf = !ownName.isEmpty() && ownName.equalsIgnoreCase(playerName);
      return isSelf ? this.hideOwnSkin.getBooleanValue() : this.hideOtherSkins.getBooleanValue();
   }

   private OfficialSkinCache.SkinEntry resolveOfficialSkinEntry(String playerName) {
      String lower = playerName.toLowerCase(Locale.ROOT);

      if (this.enableSkinRules.getBooleanValue()) {
         String matchedSkinOwner = this.getSkinRulesMap().get(lower);
         if (matchedSkinOwner != null && !matchedSkinOwner.isEmpty()) {
            return OfficialSkinCache.getOrFetch(matchedSkinOwner);
         }
      }

      if (this.replaceOtherSkins.getBooleanValue()) {
         String ownName = this.getSessionUsername();
         boolean isSelf = !ownName.isEmpty() && ownName.equalsIgnoreCase(playerName);
         if (!isSelf) {
            String globalSkinOwner = this.otherSkinsPlayer.getStringValue();
            if (globalSkinOwner != null && !globalSkinOwner.trim().isEmpty()) {
               return OfficialSkinCache.getOrFetch(globalSkinOwner);
            }
         }
      }

      return null;
   }

   private void rebuildNameSnapshot() {
      Map<String, String> tokenMap = new HashMap<>();
      List<LiteralRule> literalRules = new ArrayList<>();

      String ownName = this.getSessionUsername();
      String ownLower = ownName.toLowerCase(Locale.ROOT);

      // 1. Global replacement for all other online/loaded players (lowest priority)
      if (this.replaceOtherNames.getBooleanValue()) {
         String otherReplacement = this.otherNamesString.getStringValue();
         if (otherReplacement == null || otherReplacement.isEmpty()) {
            otherReplacement = "Player";
         }
         NetHandlerPlayClient netHandler = this.mc != null ? this.mc.getNetHandler() : null;
         if (netHandler != null) {
            Collection<NetworkPlayerInfo> playerInfos = netHandler.getPlayerInfoMap();
            if (playerInfos != null) {
               for (NetworkPlayerInfo info : playerInfos) {
                  if (info != null && info.getGameProfile() != null) {
                     String name = info.getGameProfile().getName();
                     if (name != null && !name.isEmpty() && !name.equalsIgnoreCase(ownName)) {
                        tokenMap.put(name.toLowerCase(Locale.ROOT), otherReplacement);
                     }
                  }
               }
            }
         }
         if (this.mc != null && this.mc.theWorld != null && this.mc.theWorld.playerEntities != null) {
            for (EntityPlayer player : this.mc.theWorld.playerEntities) {
               if (player != null) {
                  String name = player.getName();
                  if (name != null && !name.isEmpty() && !name.equalsIgnoreCase(ownName)) {
                     tokenMap.put(name.toLowerCase(Locale.ROOT), otherReplacement);
                  }
               }
            }
         }
      }

      // 2. Own name replacement
      if (this.hideRealName.getBooleanValue() && !ownName.isEmpty()) {
         String configured = this.customNameString.getStringValue();
         String replacement = configured == null || configured.isEmpty() || configured.equals(ownName) ? "You" : configured;
         tokenMap.put(ownLower, replacement);
      }

      // 3. Explicit match rules (highest priority; overrides global & own)
      if (this.enableNameRules.getBooleanValue()) {
         Map<String, String> rules = this.getNameRulesMap();
         for (Map.Entry<String, String> entry : rules.entrySet()) {
            String keyLower = entry.getKey();
            String value = entry.getValue();
            if (isPlainUsernameToken(keyLower)) {
               tokenMap.put(keyLower, value);
            } else {
               literalRules.add(new LiteralRule(keyLower, value));
            }
         }
      }

      this.nameSnapshot = tokenMap.isEmpty() && literalRules.isEmpty()
         ? NameSnapshot.EMPTY
         : new NameSnapshot(tokenMap, literalRules);
   }

   private Map<String, String> getNameRulesMap() {
      String raw = this.nameMatchRules.getStringValue();
      if (raw == null) {
         raw = "";
      }
      if (!raw.equals(this.lastNameRulesRaw)) {
         this.lastNameRulesRaw = raw;
         this.parsedNameRules = parseRuleMap(raw);
      }
      return this.parsedNameRules;
   }

   private Map<String, String> getSkinRulesMap() {
      String raw = this.skinMatchRules.getStringValue();
      if (raw == null) {
         raw = "";
      }
      if (!raw.equals(this.lastSkinRulesRaw)) {
         this.lastSkinRulesRaw = raw;
         this.parsedSkinRules = parseRuleMap(raw);
      }
      return this.parsedSkinRules;
   }

   private static Map<String, String> parseRuleMap(String raw) {
      if (raw == null || raw.trim().isEmpty()) {
         return Collections.emptyMap();
      }
      Map<String, String> result = new LinkedHashMap<>();
      String[] entries = raw.split("[;,\\uFF1B\\uFF0C\\n]+");
      for (String entry : entries) {
         String trimmed = entry.trim();
         if (trimmed.isEmpty()) {
            continue;
         }
         int sep = trimmed.indexOf('=');
         if (sep < 0) {
            sep = trimmed.indexOf(':');
         }
         if (sep <= 0 || sep >= trimmed.length() - 1) {
            continue;
         }
         String target = trimmed.substring(0, sep).trim();
         String replacement = trimmed.substring(sep + 1).trim();
         if (!target.isEmpty() && !replacement.isEmpty()) {
            result.put(target.toLowerCase(Locale.ROOT), replacement);
         }
      }
      return result;
   }

   private static String replaceUsernameTokens(String text, Map<String, String> tokenMap) {
      int len = text.length();
      StringBuilder out = null;
      int lastCopied = 0;
      int i = 0;

      while (i < len) {
         char c = text.charAt(i);
         // Skip Minecraft formatting code pairs (§x) so the format char is never glued onto a username.
         if (c == '\u00a7' && i + 1 < len) {
            i += 2;
            continue;
         }
         if (isUsernameChar(c)) {
            int start = i;
            i++;
            while (i < len && isUsernameChar(text.charAt(i))) {
               i++;
            }
            int tokenLen = i - start;
            if (tokenLen >= 1 && tokenLen <= 16) {
               String token = text.substring(start, i);
               String replacement = tokenMap.get(token.toLowerCase(Locale.ROOT));
               if (replacement != null) {
                  if (out == null) {
                     out = new StringBuilder(len + 16);
                  }
                  out.append(text, lastCopied, start);
                  out.append(replacement);
                  lastCopied = i;
               }
            }
         } else {
            i++;
         }
      }

      if (out == null) {
         return text;
      }
      out.append(text, lastCopied, len);
      return out.toString();
   }

   private static String replaceCaseInsensitive(String text, String targetLower, String replacement) {
      int targetLen = targetLower.length();
      if (targetLen == 0 || text.length() < targetLen) {
         return text;
      }
      String textLower = text.toLowerCase(Locale.ROOT);
      int idx = textLower.indexOf(targetLower);
      if (idx < 0) {
         return text;
      }
      StringBuilder sb = new StringBuilder(text.length());
      int from = 0;
      while (idx >= 0) {
         sb.append(text, from, idx).append(replacement);
         from = idx + targetLen;
         idx = textLower.indexOf(targetLower, from);
      }
      sb.append(text, from, text.length());
      return sb.toString();
   }

   private static boolean isPlainUsernameToken(String s) {
      if (s == null || s.isEmpty() || s.length() > 16) {
         return false;
      }
      for (int i = 0; i < s.length(); i++) {
         if (!isUsernameChar(s.charAt(i))) {
            return false;
         }
      }
      return true;
   }

   private static boolean isUsernameChar(char c) {
      return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_';
   }

   @Override
   public void renderPreview(int x, int y, int width, int height) {
      float iconWidth = this.getIconWidth();
      float iconHeight = this.getIconHeight();
      GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
      RenderUtils.drawTexture(
         CheatBreaker.getInstance().getFontManager().getHeadTexture(this.getSessionUsername()),
         x + width / 2.0F - iconWidth / 2.0F,
         y + height / 2.0F - 26.0F - iconHeight / 2.0F,
         iconWidth,
         iconHeight
      );
   }

   private String getSessionUsername() {
      Session session = this.mc != null ? this.mc.getSession() : null;
      String username = session != null ? session.getUsername() : null;
      return username != null ? username : "";
   }

   private static final class LiteralRule {
      final String targetLower;
      final String replacement;

      LiteralRule(String targetLower, String replacement) {
         this.targetLower = targetLower;
         this.replacement = replacement;
      }
   }

   private static final class NameSnapshot {
      static final NameSnapshot EMPTY = new NameSnapshot(Collections.<String, String>emptyMap(), Collections.<LiteralRule>emptyList());
      final Map<String, String> tokenMap;
      final List<LiteralRule> literalRules;

      NameSnapshot(Map<String, String> tokenMap, List<LiteralRule> literalRules) {
         this.tokenMap = tokenMap;
         this.literalRules = literalRules;
      }

      boolean isEmpty() {
         return this.tokenMap.isEmpty() && this.literalRules.isEmpty();
      }
   }
}
