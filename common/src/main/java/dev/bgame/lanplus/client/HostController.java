package dev.bgame.lanplus.client;

import com.mojang.logging.LogUtils;
import dev.bgame.lanplus.Config;
import dev.bgame.lanplus.api.Friend;
import dev.bgame.lanplus.api.HostAccessMode;
import dev.bgame.lanplus.friends.FriendsService;
import dev.bgame.lanplus.invites.HostAccessControl;
import dev.bgame.lanplus.network.SVCBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.HttpUtil;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import org.slf4j.Logger;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class HostController {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long REQUEST_TTL_MS = 60_000;

    private static volatile HostSettings pending;
    private static volatile long pendingAt;
    private static volatile boolean offlineHosting;
    private static volatile long hostingSince;

    private HostController() {
    }

    public record HostSettings(HostAccessMode mode, Set<UUID> preInvited, boolean allowNonPremium,
                               GameType gameType, Difficulty difficulty, boolean allowCommands, int maxPlayers) {
    }

    public static boolean isOfflineHosting() {
        return offlineHosting;
    }

    public static long hostingSince() {
        return hostingSince;
    }

    public static boolean isHosting() {
        return hostingSince != 0L || pending != null;
    }

    public static void requestHost(HostSettings settings) {
        pending = settings;
        pendingAt = System.currentTimeMillis();
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();

        if (!mc.hasSingleplayerServer()) {
            if (HostAccessControl.isActive()) {
                HostAccessControl.clear();
            }
            offlineHosting = false;
            hostingSince = 0L;
        }

        HostSettings settings = pending;
        if (settings == null) {
            return;
        }
        if (System.currentTimeMillis() - pendingAt > REQUEST_TTL_MS) {
            pending = null;
            return;
        }
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) {
            return;
        }
        pending = null;
        publish(server, settings);
    }

    private static void publish(IntegratedServer server, HostSettings s) {
        UUID host = localUuid();
        HostIdentityGuard.Decision identity =
                HostIdentityGuard.resolve(server, s.allowNonPremium(), hostIdentities());
        boolean offline = identity.offline();
        Set<UUID> initial = allowlistFor(s.mode(), s.preInvited(), offline);
        offlineHosting = offline;
        server.execute(() -> {
            HostAccessControl.set(s.mode(), host, initial, s.maxPlayers());
            if (hostingSince == 0L) {
                hostingSince = System.currentTimeMillis();
            }
            if (offline) {
                server.setUsesAuthentication(false);
            }
            if (s.gameType() != null) {
                server.setDefaultGameType(s.gameType());
            }
            if (s.difficulty() != null) {
                server.setDifficulty(s.difficulty(), false);
            }
            if (!server.isPublished()) {
                boolean ok = server.publishServer(
                        s.gameType() != null ? s.gameType() : server.getDefaultGameType(),
                        s.allowCommands(), hostLanPort());
                LOGGER.info("LAN+ opened world to LAN ({}), access={}, nonPremium={}, gameType={}, cheats={}, difficulty={}",
                        ok ? "ok" : "failed", s.mode(), offline, s.gameType(), s.allowCommands(), s.difficulty());
            }
            if (identity.overridden() && Config.identityLockNotice) {
                warnIdentityLocked(offline);
            }
        });
    }

    private static Set<UUID> hostIdentities() {
        Set<UUID> ids = new HashSet<>();
        UUID local = localUuid();
        if (local != null) {
            ids.add(local);
        }
        try {
            String name = Minecraft.getInstance().getUser().getName();
            if (name != null && !name.isBlank()) {
                ids.add(HostAccessControl.offlineUuid(name));
            }
        } catch (RuntimeException ignored) {
        }
        return ids;
    }

    private static void warnIdentityLocked(boolean offline) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.player != null) {
                mc.player.displayClientMessage(
                        Component.translatable(offline
                                ? "chat.lanplus.host.identity_locked.offline"
                                : "chat.lanplus.host.identity_locked.online"), false);
            }
        });
    }

    private static int hostLanPort() {
        int port = 24454;
        if (Config.voiceEnabled && SVCBridge.installed() && portAvailable(port)) {
            return port;
        }
        return HttpUtil.getAvailablePort();
    }

    private static boolean portAvailable(int port) {
        try (ServerSocket socket = new ServerSocket()) {
            socket.bind(new InetSocketAddress(port));
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static Set<UUID> allowlistFor(HostAccessMode mode, Set<UUID> preInvited, boolean allowNonPremium) {
        Set<UUID> set = new HashSet<>(preInvited);
        FriendsService friends = LanPlusClient.friends();
        if (mode == HostAccessMode.FRIENDS && friends != null) {
            for (Friend f : friends.friends()) {
                set.add(f.uuid());
            }
        }
        if (allowNonPremium && friends != null) {
            Set<UUID> offline = new HashSet<>();
            for (Friend f : friends.friends()) {
                if (set.contains(f.uuid())) {
                    offline.add(HostAccessControl.offlineUuid(f.username()));
                }
            }
            set.addAll(offline);
        }
        return set;
    }

    private static UUID localUuid() {
        try {
            return Minecraft.getInstance().getUser().getProfileId();
        } catch (RuntimeException e) {
            return null;
        }
    }
}
