package com.cheatbreaker.client.mod;

import com.cheatbreaker.client.mod.setting.Setting;
import com.cheatbreaker.client.mod.setting.SettingGroup;
import com.cheatbreaker.client.mod.setting.SettingsLevel;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.WorldInfo;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.apache.commons.io.IOUtils;
import org.lwjgl.opengl.GL11;

public class ForgeHypixelCollectionMod extends AbstractMod {
   private static final long AUTO_TIP_INITIAL_DELAY_MS = TimeUnit.SECONDS.toMillis(15L);
   private static final long AUTO_TIP_INTERVAL_MS = TimeUnit.MINUTES.toMillis(1L);
   private static final long AUTO_GG_COOLDOWN_MS = TimeUnit.SECONDS.toMillis(5L);
   private static final int LEVEL_UNAVAILABLE = -1;

   public final Pattern friendRequestPattern = Pattern.compile(
      "(?:[-]{20,}\\s*)?Friend request from (?<name>.+?)\\s*\\[ACCEPT\\] - \\[DENY\\] - \\[IGNORE\\].*"
   );
   public final Pattern bedDestructionPattern = Pattern.compile("BED DESTRUCTION > Your Bed .*");
   public final String[] eliminationMessages = new String[]{"You have been eliminated!", "Reward Summary"};
   public final Pattern guildJoinPattern = Pattern.compile("Guild > (?<name>.+) joined\\..*");
   public final Pattern friendJoinPattern = Pattern.compile("Friend > (?<name>.+) joined\\..*");
   public final List<String> winMessages = Arrays.asList(
      "1st Killer - ",
      "1st Place - ",
      "Winner: ",
      " - Damage Dealt - ",
      "Winning Team -",
      "1st - ",
      "Winners: ",
      "Winning Team: ",
      " won the game!",
      "Top Seeker: ",
      "1st Place: ",
      "Last team standing!",
      "Winner #1 (",
      "Top Survivors",
      "Winners - ",
      "Sumo Duel - "
   );

   public final Map<UUID, Integer> levels = new ConcurrentHashMap<>();
   public final Set<UUID> pendingLevelLookups = ConcurrentHashMap.newKeySet();
   private final JsonParser jsonParser = new JsonParser();
   private final Queue<ScheduledMessage> scheduledMessages = new ConcurrentLinkedQueue<>();
   private final ExecutorService levelLookupExecutor = Executors.newSingleThreadExecutor(runnable -> {
      Thread thread = new Thread(runnable, "Hypixel Level Thread");
      thread.setDaemon(true);
      return thread;
   });

   private WorldClient lastWorld;
   private long nextAutoTipTimeMs = 0L;
   private long lastAutoGgTimeMs = 0L;
   private boolean hardcoreApplied = false;

   public Setting autoCommandOptions = new SettingGroup(this, "Auto Command Options").changeValue(true);
   public Setting autoTip = new Setting(this, "Auto Tip").changeValue(false).withHierarchyParents(this.autoCommandOptions);
   public Setting autoFriend = new Setting(this, "Auto Friend").changeValue(false).withHierarchyParents(this.autoCommandOptions);
   public Setting autoFriendMode = new Setting(this, "Auto Friend Mode")
      .changeValue("Accept")
      .setStringValues("Accept", "Deny", "Ignore")
      .withHierarchyParents(this.autoFriend);
   public Setting autoFriendDelay = new Setting(this, "Auto Friend Delay")
      .setUnit("s")
      .changeValue(0.0F)
      .setRange(0.0F, 15.0F)
      .withHierarchyParents(this.autoFriend);

   public Setting autoChatOptions = new SettingGroup(this, "Auto Chat Options").changeValue(true);
   public AutoChatOption autoGg = new AutoChatOption("GG").withMaxDelay(5.0F);
   public AutoChatOption autoGl = new AutoChatOption("GL");
   public AutoChatOption autoWb = new AutoChatOption("WB").withMinDelay(2.0F);
   public Setting welcomeBackFriends = new Setting(this, "Welcome Back Friends").changeValue(true).withHierarchyParents(this.autoWb.auto);
   public Setting welcomeBackGuildMembers = new Setting(this, "Welcome Back Guild Members").changeValue(true).withHierarchyParents(this.autoWb.auto);

   public Setting bedWarsOptions = new SettingGroup(this, "Bed Wars Options").changeValue(true);
   public Setting hardcoreHearts = new Setting(this, "Hardcore Hearts")
      .setDescription("Changes your hearts to show hardcore hearts when you lose your own bed.")
      .changeValue(false)
      .withParents(this.bedWarsOptions);

   public Setting levelheadOptions = new SettingGroup(this, "Levelhead Options").changeValue(true);
   public Setting levelhead = new Setting(this, "Levelhead").changeValue(false).withParents(this.levelheadOptions);
   public Setting showOnSelf = new Setting(this, "Show on self").changeValue(true).withParents(this.levelhead);
   public Setting levelTagPosition = new Setting(this, "Level Tag Position")
      .changeValue(false)
      .setToggleTexts("Below", "Above")
      .withHierarchyParents(this.levelhead);
   public Setting levelPrefixString = new Setting(this, "Level Prefix String").changeValue("Level:").withParents(this.levelhead);
   public Setting levelSuffixString = new Setting(this, "Level Suffix String").changeValue("").withParents(this.levelhead);
   public Setting levelPrefixColor = new Setting(this, "Level Prefix Color")
      .changeValue(-11141121)
      .setRange(Integer.MIN_VALUE, Integer.MAX_VALUE)
      .withHierarchyParents(this.levelhead);
   public Setting levelAmountColor = new Setting(this, "Level Amount Color")
      .changeValue(-171)
      .setRange(Integer.MIN_VALUE, Integer.MAX_VALUE)
      .withHierarchyParents(this.levelhead);
   public Setting levelSuffixColor = new Setting(this, "Level Suffix Color")
      .changeValue(-11141121)
      .setRange(Integer.MIN_VALUE, Integer.MAX_VALUE)
      .withHierarchyParents(this.levelhead);

   public ForgeHypixelCollectionMod() {
      super("Hypixel Collection");
      this.setIcon(new ResourceLocation("client/icons/mods/hypixel.png"), 21, 40);
      this.setDescription("A collection of mods made for the Hypixel Network.");
      this.setAuthors("2Pi (Auto GG, Auto Friend, Auto Tip)", "Sk1er (Auto GL, Hardcore Hearts, Levelhead)", "MayaqqDev (Auto WB)");
      this.setCategories(ModCategory.SERVER);
      this.setEnabledByDefault(true);
   }

   public boolean isOnHypixel() {
      ServerData serverData = this.mc.getCurrentServerData();
      return serverData != null && serverData.serverIP != null && serverData.serverIP.toLowerCase().contains("hypixel");
   }

   public void sendChatDelayed(String message, float delaySeconds) {
      if (message == null || message.trim().isEmpty()) {
         return;
      }
      long delayMs = Math.max(0L, (long)(delaySeconds * 1000.0F));
      this.scheduledMessages.add(new ScheduledMessage(message, System.currentTimeMillis() + delayMs));
   }

   private static void setWorldHardcore(WorldInfo info, boolean value) {
      if (info == null) {
         return;
      }
      try {
         ReflectionHelper.setPrivateValue(WorldInfo.class, info, value, "hardcore", "field_76099_t");
      } catch (Throwable ignored) {
      }
   }

   public void onClientTick() {
      WorldClient world = this.mc.theWorld;
      if (world != this.lastWorld) {
         this.lastWorld = world;
         this.scheduledMessages.clear();
         this.lastAutoGgTimeMs = 0L;
         if (this.hardcoreApplied && world != null && world.getWorldInfo() != null) {
            setWorldHardcore(world.getWorldInfo(), false);
         }
         this.hardcoreApplied = false;
         this.nextAutoTipTimeMs = world != null ? System.currentTimeMillis() + AUTO_TIP_INITIAL_DELAY_MS : 0L;
      }

      if (!this.isEnabled() || this.mc.thePlayer == null || world == null || !this.isOnHypixel()) {
         if (world == null) {
            this.scheduledMessages.clear();
            this.nextAutoTipTimeMs = 0L;
         }
         return;
      }

      long now = System.currentTimeMillis();
      Iterator<ScheduledMessage> iterator = this.scheduledMessages.iterator();
      while (iterator.hasNext()) {
         ScheduledMessage queued = iterator.next();
         if (now >= queued.sendAtMs) {
            iterator.remove();
            this.mc.thePlayer.sendChatMessage(queued.message);
         }
      }

      if (this.autoTip.getBooleanValue()) {
         if (this.nextAutoTipTimeMs == 0L) {
            this.nextAutoTipTimeMs = now + AUTO_TIP_INITIAL_DELAY_MS;
         } else if (now >= this.nextAutoTipTimeMs) {
            this.nextAutoTipTimeMs = now + AUTO_TIP_INTERVAL_MS;
            this.mc.thePlayer.sendChatMessage("/tip all");
         }
      }
   }

   public void onChatReceived(ClientChatReceivedEvent event) {
      if (event.type == 2 || event.message == null || !this.isEnabled() || !this.isOnHypixel() || this.mc.thePlayer == null) {
         return;
      }

      String rawText = event.message.getUnformattedText();
      if (rawText == null) {
         return;
      }
      String text = EnumChatFormatting.getTextWithoutFormattingCodes(rawText);
      if (text == null) {
         return;
      }

      if (this.shouldHideMessage(text)) {
         event.setCanceled(true);
         return;
      }

      if (this.mc.thePlayer.worldObj != null && this.mc.thePlayer.worldObj.getWorldInfo() != null) {
         if (text.contains(this.eliminationMessages[0]) || text.contains(this.eliminationMessages[1])) {
            setWorldHardcore(this.mc.thePlayer.worldObj.getWorldInfo(), false);
            this.hardcoreApplied = false;
         } else if (this.hardcoreHearts.getBooleanValue() && this.bedDestructionPattern.matcher(text.trim()).matches()) {
            setWorldHardcore(this.mc.thePlayer.worldObj.getWorldInfo(), true);
            this.hardcoreApplied = true;
         }
      }

      if (this.autoGg.auto.getBooleanValue() && this.winMessages.stream().anyMatch(text::contains)) {
         long now = System.currentTimeMillis();
         if (now - this.lastAutoGgTimeMs >= AUTO_GG_COOLDOWN_MS) {
            this.lastAutoGgTimeMs = now;
            this.sendChatDelayed("/achat " + this.autoGg.auto2.getStringValue(), this.autoGg.send.getFloatValue());
         }
      }

      if (this.autoGl.auto.getBooleanValue() && text.trim().startsWith("The game starts in 5 seconds!")) {
         this.sendChatDelayed("/achat " + this.autoGl.auto2.getStringValue(), this.autoGl.send.getFloatValue());
      }

      if (this.autoWb.auto.getBooleanValue()) {
         this.sendWelcomeBack(text);
      }

      if (this.autoFriend.getBooleanValue()) {
         Matcher matcher = this.friendRequestPattern.matcher(text.replace("\n", ""));
         if (matcher.matches()) {
            String name = stripRankPrefix(matcher.group("name"));
            if (!name.isEmpty()) {
               this.sendChatDelayed(
                  "/friend " + this.autoFriendMode.getStringValue().toLowerCase() + " " + name,
                  this.autoFriendDelay.getFloatValue()
               );
            }
         }
      }
   }

   public boolean shouldHideMessage(String text) {
      if (this.autoTip.getBooleanValue()
         && (text.startsWith("You can't tip the same person")
            || text.equals("Still processing your most recent request!")
            || text.startsWith("You've already tipped that person")
            || text.equals("You cannot tip yourself!")
            || text.startsWith("You can only use the /tip command")
            || text.equals("You are not allowed to use commands as a spectator!")
            || text.equals("Slow down! You can only use /tip every few seconds.")
            || text.startsWith("You've already tipped someone in the past hour in "))) {
         return true;
      }

      if (this.autoGl.filter.getBooleanValue() && Arrays.stream(text.split(" ")).anyMatch(word -> word.equalsIgnoreCase(this.autoGl.keyword))) {
         return true;
      }

      return this.autoGg.filter.getBooleanValue() && Arrays.stream(text.split(" ")).anyMatch(word -> word.equalsIgnoreCase(this.autoGg.keyword));
   }

   public void sendWelcomeBack(String text) {
      Matcher matcher;
      if (this.welcomeBackGuildMembers.getBooleanValue() && (matcher = this.guildJoinPattern.matcher(text)).matches()) {
         String name = stripRankPrefix(matcher.group("name"));
         if (!name.isEmpty()) {
            this.sendChatDelayed(
               "/gc " + this.autoWb.auto2.getStringValue().replace("%USER%", name),
               this.autoWb.send.getFloatValue()
            );
         }
      }

      if (this.welcomeBackFriends.getBooleanValue() && (matcher = this.friendJoinPattern.matcher(text)).matches()) {
         String name = stripRankPrefix(matcher.group("name"));
         if (!name.isEmpty()) {
            this.sendChatDelayed(
               "/msg " + name + " " + this.autoWb.auto2.getStringValue().replace("%USER%", name),
               this.autoWb.send.getFloatValue()
            );
         }
      }
   }

   public void onRenderPlayerSpecials(RenderLivingEvent.Specials.Post<EntityLivingBase> event) {
      if (!this.isEnabled() || !this.isOnHypixel() || !this.levelhead.getBooleanValue() || this.mc.gameSettings.hideGUI) {
         return;
      }
      if (!(event.entity instanceof EntityPlayer)) {
         return;
      }
      EntityPlayer player = (EntityPlayer) event.entity;
      if (player.isInvisibleToPlayer(this.mc.thePlayer) || player.riddenByEntity != null) {
         return;
      }
      if (player == this.mc.thePlayer && !this.showOnSelf.getBooleanValue()) {
         return;
      }

      UUID uuid = player.getUniqueID();
      if (uuid == null || uuid.version() != 4) {
         return;
      }

      Integer level = this.levels.get(uuid);
      if (level == null) {
         this.queueLevelLookup(uuid);
         return;
      }
      if (level <= 0) {
         return;
      }

      String prefix = this.levelPrefixString.getStringValue();
      String suffix = this.levelSuffixString.getStringValue();
      String amount = (!prefix.isEmpty() ? " " : "") + level + (!suffix.isEmpty() ? " " : "");
      double lineOffset = this.mc.fontRendererObj.FONT_HEIGHT * 1.15F * 0.02666667D;
      double y = this.levelTagPosition.getBooleanValue() ? event.y + lineOffset : event.y - lineOffset;
      this.renderLevelTag(player, prefix, amount, suffix, event.x, y, event.z);
   }

   private void queueLevelLookup(UUID uuid) {
      if (this.levels.putIfAbsent(uuid, LEVEL_UNAVAILABLE) != null || !this.pendingLevelLookups.add(uuid)) {
         return;
      }
      this.levelLookupExecutor.submit(() -> {
         HttpURLConnection connection = null;
         try {
            URL url = new URL("https://api.slothpixel.me/api/players/" + uuid);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestProperty(
               "User-Agent",
               "Mozilla/5.0 (Windows NT 10.0; Win64; x64) OpenCheatBreaker-Forge/1.8.9"
            );
            connection.setRequestMethod("GET");
            connection.setReadTimeout(8000);
            connection.setConnectTimeout(8000);
            if (connection.getResponseCode() == 200) {
               try (InputStream stream = connection.getInputStream()) {
                  String body = IOUtils.toString(stream, StandardCharsets.UTF_8);
                  JsonObject json = this.jsonParser.parse(body).getAsJsonObject();
                  if (json != null && json.has("level") && !json.get("level").isJsonNull()) {
                     this.levels.put(uuid, json.get("level").getAsInt());
                  }
               }
            }
         } catch (Exception ignored) {
            // Keep cached sentinel so unreachable API endpoints are not queried repeatedly.
         } finally {
            this.pendingLevelLookups.remove(uuid);
            if (connection != null) {
               connection.disconnect();
            }
         }
      });
   }

   public void renderLevelTag(EntityLivingBase entity, String prefix, String amount, String suffix, double x, double y, double z) {
      RenderManager renderManager = this.mc.getRenderManager();
      if (renderManager == null || renderManager.livingPlayer == null) {
         return;
      }
      double distanceSq = entity.getDistanceSqToEntity(renderManager.livingPlayer);
      float maxDistance = entity.isSneaking() ? 32.0F : 64.0F;
      if (distanceSq >= maxDistance * maxDistance) {
         return;
      }

      FontRenderer fontRenderer = this.mc.fontRendererObj;
      double yPos = y + entity.height + 0.5D - (entity.isChild() ? entity.height / 2.0F : 0.0D);
      GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
      GlStateManager.pushMatrix();
      GlStateManager.translate(x, yPos, z);
      GL11.glNormal3f(0.0F, 1.0F, 0.0F);
      GlStateManager.rotate(-renderManager.playerViewY, 0.0F, 1.0F, 0.0F);
      GlStateManager.rotate(renderManager.playerViewX, 1.0F, 0.0F, 0.0F);
      GlStateManager.scale(-0.02666667F, -0.02666667F, 0.02666667F);
      if (entity.isSneaking()) {
         GlStateManager.translate(0.0F, 9.374999F, 0.0F);
      }
      GlStateManager.disableLighting();
      GlStateManager.depthMask(false);
      GlStateManager.disableDepth();
      GlStateManager.enableBlend();
      GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);

      int prefixWidth = fontRenderer.getStringWidth(prefix);
      int amountWidth = fontRenderer.getStringWidth(amount);
      int suffixWidth = fontRenderer.getStringWidth(suffix);
      int halfWidth = (prefixWidth + amountWidth + suffixWidth) / 2;

      GlStateManager.disableTexture2D();
      Tessellator tessellator = Tessellator.getInstance();
      WorldRenderer worldRenderer = tessellator.getWorldRenderer();
      worldRenderer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
      worldRenderer.pos(-halfWidth - 1, -1.0D, 0.0D).color(0.0F, 0.0F, 0.0F, 0.25F).endVertex();
      worldRenderer.pos(-halfWidth - 1, 8.0D, 0.0D).color(0.0F, 0.0F, 0.0F, 0.25F).endVertex();
      worldRenderer.pos(halfWidth + 1, 8.0D, 0.0D).color(0.0F, 0.0F, 0.0F, 0.25F).endVertex();
      worldRenderer.pos(halfWidth + 1, -1.0D, 0.0D).color(0.0F, 0.0F, 0.0F, 0.25F).endVertex();
      tessellator.draw();

      GlStateManager.enableTexture2D();
      if (!entity.isSneaking()) {
         GlStateManager.enableDepth();
      }
      GlStateManager.depthMask(true);
      fontRenderer.drawString(prefix, -halfWidth, 0, this.levelPrefixColor.getColorValue());
      fontRenderer.drawString(amount, -halfWidth + prefixWidth, 0, this.levelAmountColor.getColorValue());
      fontRenderer.drawString(suffix, -halfWidth + prefixWidth + amountWidth, 0, this.levelSuffixColor.getColorValue());
      if (entity.isSneaking()) {
         GlStateManager.enableDepth();
      }
      GlStateManager.enableLighting();
      GlStateManager.disableBlend();
      GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
      GlStateManager.popMatrix();
   }

   private static String stripRankPrefix(String rawName) {
      if (rawName == null) {
         return "";
      }
      String trimmed = rawName.trim();
      if (trimmed.startsWith("[")) {
         int endBracket = trimmed.indexOf("] ");
         if (endBracket >= 0 && endBracket + 2 < trimmed.length()) {
            trimmed = trimmed.substring(endBracket + 2).trim();
         }
      }
      return trimmed;
   }

   private static final class ScheduledMessage {
      private final String message;
      private final long sendAtMs;

      private ScheduledMessage(String message, long sendAtMs) {
         this.message = message;
         this.sendAtMs = sendAtMs;
      }
   }

   public class AutoChatOption {
      public float minDelay = 0.0F;
      public float maxDelay = 15.0F;
      public String keyword;
      public Setting auto;
      public Setting send;
      public Setting auto2;
      public Setting filter;

      public AutoChatOption withMinDelay(float minDelay) {
         this.minDelay = minDelay;
         this.send.setRange(this.minDelay, this.maxDelay);
         if (this.send.getFloatValue() < this.minDelay) {
            this.send.changeValue(this.minDelay);
         }
         return this;
      }

      public AutoChatOption withMaxDelay(float maxDelay) {
         this.maxDelay = maxDelay;
         this.send.setRange(this.minDelay, this.maxDelay);
         if (this.send.getFloatValue() > this.maxDelay) {
            this.send.changeValue(this.maxDelay);
         }
         return this;
      }

      public AutoChatOption(String keyword) {
         this.keyword = keyword;
         this.auto = new Setting(ForgeHypixelCollectionMod.this, "Auto " + keyword)
            .changeValue(false)
            .withParents(ForgeHypixelCollectionMod.this.autoChatOptions);
         this.send = new Setting(ForgeHypixelCollectionMod.this, "Send " + keyword + " Message Delay")
            .setUnit("s")
            .changeValue(this.minDelay)
            .setRange(this.minDelay, this.maxDelay)
            .withHierarchyParents(this.auto);
         this.auto2 = new Setting(ForgeHypixelCollectionMod.this, "Auto " + keyword + " String")
            .changeValue(keyword.toLowerCase())
            .withHierarchyParents(this.auto)
            .setCustomizationLevel(SettingsLevel.MEDIUM);
         this.filter = new Setting(ForgeHypixelCollectionMod.this, "Filter " + keyword + " Messages")
            .changeValue(false)
            .withHierarchyParents(this.auto);
      }
   }
}
