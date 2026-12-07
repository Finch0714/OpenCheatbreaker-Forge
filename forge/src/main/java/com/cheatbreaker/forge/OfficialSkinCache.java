package com.cheatbreaker.forge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.minecraft.MinecraftProfileTexture.Type;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Fetches and caches official Minecraft player skins by username via Mojang APIs and MC's SkinManager. */
public final class OfficialSkinCache {
   private static final Logger LOGGER = LogManager.getLogger("OpenCheatBreaker NickHider");
   private static final Pattern VALID_USERNAME = Pattern.compile("^[A-Za-z0-9_]{1,16}$");
   private static final long RETRY_COOLDOWN_MS = 60_000L;
   private static final int CONNECT_TIMEOUT_MS = 5000;
   private static final int READ_TIMEOUT_MS = 5000;

   private static final ConcurrentHashMap<String, SkinEntry> CACHE = new ConcurrentHashMap<>();
   private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
      Thread thread = new Thread(runnable, "NickHider Skin Fetcher");
      thread.setDaemon(true);
      return thread;
   });

   private OfficialSkinCache() {
   }

   public static SkinEntry getOrFetch(String username) {
      if (username == null) {
         return null;
      }
      String trimmed = username.trim();
      if (!VALID_USERNAME.matcher(trimmed).matches()) {
         return null;
      }
      String key = trimmed.toLowerCase(Locale.ROOT);
      SkinEntry existing = CACHE.get(key);
      long now = System.currentTimeMillis();
      if (existing != null) {
         if (existing.ready) {
            return existing;
         }
         if (existing.loading || now < existing.retryAfterMs) {
            return null;
         }
         if (CACHE.replace(key, existing, SkinEntry.loading())) {
            submitFetch(key, trimmed);
         }
         return null;
      }

      SkinEntry pending = SkinEntry.loading();
      if (CACHE.putIfAbsent(key, pending) == null) {
         submitFetch(key, trimmed);
      }
      return null;
   }

   public static void clear() {
      CACHE.clear();
   }

   private static void submitFetch(final String key, final String username) {
      EXECUTOR.submit(() -> {
         try {
            String uuid = fetchUuid(username);
            if (uuid == null || uuid.isEmpty()) {
               markFailed(key);
               return;
            }
            SkinPayload payload = fetchSkinPayload(uuid);
            if (payload == null || payload.url == null || payload.url.isEmpty()) {
               markFailed(key);
               return;
            }
            final Map<String, String> metadata = "slim".equals(payload.model)
               ? Collections.singletonMap("model", "slim")
               : Collections.<String, String>emptyMap();
            final MinecraftProfileTexture profileTexture = new MinecraftProfileTexture(payload.url, metadata);
            final String skinModel = payload.model;

            Minecraft mc = Minecraft.getMinecraft();
            if (mc == null) {
               markFailed(key);
               return;
            }
            mc.addScheduledTask(() -> {
               try {
                  SkinManager skinManager = mc.getSkinManager();
                  if (skinManager == null) {
                     markFailed(key);
                     return;
                  }
                  skinManager.loadSkin(profileTexture, Type.SKIN, (type, location, texture) -> {
                     if (type == Type.SKIN && location != null) {
                        CACHE.put(key, SkinEntry.ready(location, skinModel));
                     }
                  });
               } catch (Throwable t) {
                  LOGGER.warn("Failed to register fetched skin for {}", username, t);
                  markFailed(key);
               }
            });
         } catch (Throwable t) {
            LOGGER.warn("Failed to fetch official skin for {}", username, t);
            markFailed(key);
         }
      });
   }

   private static void markFailed(String key) {
      CACHE.put(key, SkinEntry.failed(System.currentTimeMillis() + RETRY_COOLDOWN_MS));
   }

   private static String fetchUuid(String username) {
      try {
         String encoded = URLEncoder.encode(username, "UTF-8");
         JsonObject obj = getJson("https://api.mojang.com/users/profiles/minecraft/" + encoded);
         if (obj == null) {
            obj = getJson("https://api.minecraftservices.com/minecraft/profile/lookup/name/" + encoded);
         }
         if (obj != null && obj.has("id") && !obj.get("id").isJsonNull()) {
            return obj.get("id").getAsString().replace("-", "");
         }
      } catch (Throwable ignored) {
      }
      return null;
   }

   private static SkinPayload fetchSkinPayload(String uuidNoDashes) {
      JsonObject profile = getJson("https://sessionserver.mojang.com/session/minecraft/profile/" + uuidNoDashes);
      if (profile == null || !profile.has("properties") || !profile.get("properties").isJsonArray()) {
         return null;
      }
      JsonArray properties = profile.getAsJsonArray("properties");
      for (JsonElement element : properties) {
         if (!element.isJsonObject()) {
            continue;
         }
         JsonObject prop = element.getAsJsonObject();
         if (!prop.has("name") || !"textures".equals(prop.get("name").getAsString())) {
            continue;
         }
         if (!prop.has("value") || prop.get("value").isJsonNull()) {
            continue;
         }
         String decoded = new String(Base64.getDecoder().decode(prop.get("value").getAsString()), StandardCharsets.UTF_8);
         JsonObject texturesRoot = new JsonParser().parse(decoded).getAsJsonObject();
         if (!texturesRoot.has("textures") || !texturesRoot.get("textures").isJsonObject()) {
            return null;
         }
         JsonObject textures = texturesRoot.getAsJsonObject("textures");
         if (!textures.has("SKIN") || !textures.get("SKIN").isJsonObject()) {
            return null;
         }
         JsonObject skin = textures.getAsJsonObject("SKIN");
         if (!skin.has("url") || skin.get("url").isJsonNull()) {
            return null;
         }
         String url = skin.get("url").getAsString();
         String model = "default";
         if (skin.has("metadata") && skin.get("metadata").isJsonObject()) {
            JsonObject meta = skin.getAsJsonObject("metadata");
            if (meta.has("model") && !meta.get("model").isJsonNull() && "slim".equalsIgnoreCase(meta.get("model").getAsString())) {
               model = "slim";
            }
         }
         return new SkinPayload(url, model);
      }
      return null;
   }

   private static JsonObject getJson(String urlString) {
      HttpURLConnection connection = null;
      try {
         connection = (HttpURLConnection)new URL(urlString).openConnection();
         connection.setRequestMethod("GET");
         connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
         connection.setReadTimeout(READ_TIMEOUT_MS);
         connection.setRequestProperty("User-Agent", "OpenCheatBreaker-Forge/1.8.9");
         connection.setRequestProperty("Accept", "application/json");
         int code = connection.getResponseCode();
         if (code != 200) {
            return null;
         }
         try (InputStream stream = connection.getInputStream();
              InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            JsonElement parsed = new JsonParser().parse(reader);
            return parsed != null && parsed.isJsonObject() ? parsed.getAsJsonObject() : null;
         }
      } catch (Throwable ignored) {
         return null;
      } finally {
         if (connection != null) {
            connection.disconnect();
         }
      }
   }

   private static final class SkinPayload {
      final String url;
      final String model;

      SkinPayload(String url, String model) {
         this.url = url;
         this.model = model;
      }
   }

   public static final class SkinEntry {
      public final ResourceLocation location;
      public final String skinType;
      public final boolean ready;
      public final boolean loading;
      public final long retryAfterMs;

      private SkinEntry(ResourceLocation location, String skinType, boolean ready, boolean loading, long retryAfterMs) {
         this.location = location;
         this.skinType = skinType;
         this.ready = ready;
         this.loading = loading;
         this.retryAfterMs = retryAfterMs;
      }

      static SkinEntry loading() {
         return new SkinEntry(null, "default", false, true, 0L);
      }

      static SkinEntry failed(long retryAfterMs) {
         return new SkinEntry(null, "default", false, false, retryAfterMs);
      }

      static SkinEntry ready(ResourceLocation location, String skinType) {
         return new SkinEntry(location, skinType != null ? skinType : "default", true, false, 0L);
      }
   }
}
