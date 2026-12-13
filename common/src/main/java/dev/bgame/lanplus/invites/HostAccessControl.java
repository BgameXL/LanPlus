package dev.bgame.lanplus.invites;

import dev.bgame.lanplus.api.HostAccessMode;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class HostAccessControl {

    public static final int DEFAULT_MAX_PLAYERS = 8;

    private static volatile HostAccessMode mode = HostAccessMode.EVERYONE;
    private static volatile UUID hostUuid;
    private static volatile boolean active = false;
    private static volatile int maxPlayers = DEFAULT_MAX_PLAYERS;
    private static final Set<UUID> allowed = ConcurrentHashMap.newKeySet();

    private HostAccessControl() {
    }

    public static void set(HostAccessMode newMode, UUID host, Collection<UUID> initialAllowed, int slots) {
        mode = newMode == null ? HostAccessMode.EVERYONE : newMode;
        hostUuid = host;
        maxPlayers = slots;
        allowed.clear();
        if (initialAllowed != null) {
            allowed.addAll(initialAllowed);
        }
        active = true;
    }

    public static void invite(UUID uuid) {
        if (uuid != null && active && mode != HostAccessMode.EVERYONE) {
            allowed.add(uuid);
        }
    }

    public static void invite(UUID uuid, String username) {
        invite(uuid);
        if (username != null && !username.isBlank()) {
            invite(offlineUuid(username));
        }
    }

    private static UUID offlineUuid(String username) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + username).getBytes(StandardCharsets.UTF_8));
    }

    public static void clear() {
        active = false;
        mode = HostAccessMode.EVERYONE;
        hostUuid = null;
        maxPlayers = DEFAULT_MAX_PLAYERS;
        allowed.clear();
    }

    public static boolean gated(boolean offlineHosting) {
        return offlineHosting;
    }

    public static boolean isActive() {
        return active;
    }

    public static int maxPlayers() {
        return maxPlayers;
    }

    public static HostAccessMode mode() {
        return mode;
    }

    public static Set<UUID> allowedSnapshot() {
        return active ? Set.copyOf(allowed) : Set.of();
    }

    public static boolean isAllowed(UUID uuid) {
        if (!active || mode == HostAccessMode.EVERYONE) {
            return true;
        }
        if (uuid != null && uuid.equals(hostUuid)) {
            return true;
        }
        return uuid != null && allowed.contains(uuid);
    }
}
