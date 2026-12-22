package dev.bgame.lanplus;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import dev.bgame.lanplus.platform.PlatformHolder;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Config {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "lanplus.json";
    public static boolean enabled = true;
    public static String backendUrl = "https://backend.lanplus.dev";
    public static int heartbeatSeconds = 15;
    public static boolean relayEnabled = true;
    public static String relayDevAddress = "";
    public static boolean relayDevPlaintext = false;
    public static String skinUrl = "";
    public static boolean skinSlim = false;
    public static boolean skinCustomActive = true;
    public static boolean discordEnabled = true;
    public static String discordAppId = "1516914761626030170";
    public static String theme = "amethyst";
    public static int customAccent = 0x7B3FC4;
    public static int customBackground = 0x1E1926;
    public static int customText = 0xECEEF2;
    public static int customMuted = 0x8B909A;
    public static int uiOpacity = 100;
    public static boolean voiceEnabled = true;
    public static boolean identityLockNotice = true;
    public static String voiceHost = "";
    public static String seenUpdateVersion = "";
    private static final Map<String, String> LOCAL_COSMETIC_LOADOUT = new LinkedHashMap<>();

    private Config() {
    }

    public static void load() {
        LOCAL_COSMETIC_LOADOUT.clear();
        Path file = PlatformHolder.get().getConfigDir().resolve(FILE_NAME);
        if (Files.isRegularFile(file)) {
            JsonObject json;
            try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                json = JsonParser.parseReader(reader).getAsJsonObject();
            } catch (Exception e) {
                LOGGER.warn("LAN+ configuration at {} is corrupt; backing it up", file, e);
                backupCorrupt(file);
                save();
                return;
            }
            enabled = getBool(json, "enabled", enabled);
            backendUrl = getString(json, "backendUrl", backendUrl);
            heartbeatSeconds = getInt(json, "heartbeatSeconds", heartbeatSeconds);
            relayEnabled = getBool(json, "relayEnabled", relayEnabled);
            relayDevAddress = getString(json, "relayDevAddress", relayDevAddress);
            relayDevPlaintext = getBool(json, "relayDevPlaintext", relayDevPlaintext);
            skinUrl = getString(json, "skinUrl", skinUrl);
            skinSlim = getBool(json, "skinSlim", skinSlim);
            skinCustomActive = getBool(json, "skinCustomActive", skinCustomActive);
            discordEnabled = getBool(json, "discordEnabled", discordEnabled);
            discordAppId = getString(json, "discordAppId", discordAppId);
            theme = getString(json, "theme", theme);
            customAccent = getInt(json, "customAccent", customAccent);
            customBackground = getInt(json, "customBackground", customBackground);
            customText = getInt(json, "customText", customText);
            customMuted = getInt(json, "customMuted", customMuted);
            uiOpacity = Math.clamp(getInt(json, "uiOpacity", uiOpacity), 0, 100);
            voiceEnabled = getBool(json, "voiceEnabled", voiceEnabled);
            identityLockNotice = getBool(json, "identityLockNotice", identityLockNotice);
            voiceHost = getString(json, "voiceHost", voiceHost);
            seenUpdateVersion = getString(json, "seenUpdateVersion", seenUpdateVersion);
            if (json.has("localCosmeticLoadout") && json.get("localCosmeticLoadout").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry
                        : json.getAsJsonObject("localCosmeticLoadout").entrySet()) {
                    if (entry.getValue().isJsonPrimitive()) {
                        LOCAL_COSMETIC_LOADOUT.put(entry.getKey(), entry.getValue().getAsString());
                    }
                }
            }
        }
        save();
    }

    private static void backupCorrupt(Path file) {
        try {
            Files.move(file, file.resolveSibling(FILE_NAME + ".corrupt"),
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOGGER.warn("Failed to back up corrupt LAN+ configuration at {}", file, e);
        }
    }

    public static boolean save() {
        Path file = PlatformHolder.get().getConfigDir().resolve(FILE_NAME);
        JsonObject json = createJson();
        JsonObject localCosmetics = new JsonObject();
        LOCAL_COSMETIC_LOADOUT.forEach(localCosmetics::addProperty);
        json.add("localCosmeticLoadout", localCosmetics);

        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(FILE_NAME + ".tmp");
            try (BufferedWriter writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(json, writer);
            }
            try {
                Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            LOGGER.warn("Failed to save LAN+ configuration to {}", file, e);
            return false;
        }
    }

    private static @NotNull JsonObject createJson() {
        JsonObject json = new JsonObject();
        json.addProperty("enabled", enabled);
        json.addProperty("backendUrl", backendUrl);
        json.addProperty("heartbeatSeconds", heartbeatSeconds);
        json.addProperty("relayEnabled", relayEnabled);
        json.addProperty("relayDevAddress", relayDevAddress);
        json.addProperty("relayDevPlaintext", relayDevPlaintext);
        json.addProperty("skinUrl", skinUrl);
        json.addProperty("skinSlim", skinSlim);
        json.addProperty("skinCustomActive", skinCustomActive);
        json.addProperty("discordEnabled", discordEnabled);
        json.addProperty("discordAppId", discordAppId);
        json.addProperty("theme", theme);
        json.addProperty("customAccent", customAccent);
        json.addProperty("customBackground", customBackground);
        json.addProperty("customText", customText);
        json.addProperty("customMuted", customMuted);
        json.addProperty("uiOpacity", uiOpacity);
        json.addProperty("voiceEnabled", voiceEnabled);
        json.addProperty("identityLockNotice", identityLockNotice);
        json.addProperty("voiceHost", voiceHost);
        json.addProperty("seenUpdateVersion", seenUpdateVersion);
        return json;
    }

    public static void setSkin(String url, boolean slim) {
        skinUrl = url == null ? "" : url;
        skinSlim = slim;
        skinCustomActive = true;
        save();
    }

    public static void setSkinCustomActive(boolean active) {
        skinCustomActive = active;
        save();
    }

    public static boolean setTheme(String id) {
        theme = id;
        return save();
    }

    public static Map<String, String> localCosmeticLoadout() {
        return Map.copyOf(LOCAL_COSMETIC_LOADOUT);
    }

    public static void setLocalCosmetic(String slot, String id) {
        if (id == null) {
            LOCAL_COSMETIC_LOADOUT.remove(slot);
        } else {
            LOCAL_COSMETIC_LOADOUT.put(slot, id);
        }
        save();
    }

    private static boolean getBool(JsonObject json, String key, boolean fallback) {
        if (!json.has(key) || json.get(key).isJsonNull()) return fallback;
        try {
            return json.get(key).getAsBoolean();
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static int getInt(JsonObject json, String key, int fallback) {
        if (!json.has(key) || json.get(key).isJsonNull()) return fallback;
        try {
            return json.get(key).getAsInt();
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static String getString(JsonObject json, String key, String fallback) {
        if (!json.has(key) || json.get(key).isJsonNull()) return fallback;
        try {
            return json.get(key).getAsString();
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}
