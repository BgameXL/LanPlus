package dev.bgame.lanplus.network;

import com.mojang.logging.LogUtils;
import dev.bgame.lanplus.api.GameplayState;
import dev.bgame.lanplus.api.PresenceSnapshot;
import dev.bgame.lanplus.api.RelayTicket;
import dev.bgame.lanplus.invites.HostAccessControl;
import dev.bgame.lanplus.presence.PresenceManager;
import org.slf4j.Logger;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class RelayHostingCoordinator implements PresenceManager.PresenceListener {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long[] RECONNECT_DELAYS_MS = {5_000, 10_000, 20_000, 40_000, 60_000};

    private final PresenceManager presence;
    private final RelayTunnel tunnel;
    private final LanPlusNetwork network;
    private final BooleanSupplier relayEnabled;
    private final BooleanSupplier offlineHosting;
    private final Supplier<RelayTicket> devTicket;
    private long generation;

    private boolean tunneling;
    private boolean active;
    private int hostPort = -1;
    private String hostWorld;
    private int reconnectAttempt = -1;

    public RelayHostingCoordinator(PresenceManager presence, RelayTunnel tunnel, LanPlusNetwork network,
                                   BooleanSupplier relayEnabled, BooleanSupplier offlineHosting,
                                   Supplier<RelayTicket> devTicket) {
        this.presence = presence;
        this.tunnel = tunnel;
        this.network = network;
        this.relayEnabled = relayEnabled;
        this.offlineHosting = offlineHosting;
        this.devTicket = devTicket;
        presence.addListener(this);
        tunnel.unexpectedClose(this::onTunneLost);
    }

    @Override
    public void onPresenceChanged(PresenceSnapshot snapshot) {
        synchronized (presence) {
            if (snapshot.state() == GameplayState.HOSTING) {
                onHosting(snapshot);
            } else {
                stop();
            }
        }
    }

    private void onHosting(PresenceSnapshot snapshot) {
        if (!relayEnabled.getAsBoolean() || tunneling) {
            return;
        }
        int localPort = loopbackPort(snapshot.address());
        if (localPort < 0) {
            return;
        }
        hostPort = localPort;
        hostWorld = snapshot.worldName();
        reconnectAttempt = -1;
        start();
    }

    private void start() {
        tunneling = true;
        active = true;
        long attempt = ++generation;
        int localPort = hostPort;
        String worldName = hostWorld;
        ticket().whenComplete((ticket, err) -> {
            synchronized (presence) {
                if (!isCurrent(attempt)) {
                    return;
                }
                if (ticket == null) {
                    tunneling = false;
                    LOGGER.info("LAN+ relay unavailable - hosting LAN-only");
                    scheduleReconnect();
                    return;
                }
                tunnel.open(localPort, ticket).whenComplete((domain, e) -> {
                    synchronized (presence) {
                        if (!isCurrent(attempt)) {
                            return;
                        }
                        if (domain == null) {
                            tunneling = false;
                            LOGGER.warn("LAN+ relay tunnel failed - hosting LAN-only");
                            scheduleReconnect();
                            return;
                        }
                        if (presence.current().state() == GameplayState.HOSTING) {
                            reconnectAttempt = -1;
                            presence.updateState(GameplayState.HOSTING, worldName, domain);
                            LOGGER.info("LAN+ hosting via relay: {}", domain);
                        } else {
                            tunnel.close();
                            tunneling = false;
                        }
                    }
                });
            }
        });
    }

    private void onTunneLost() {
        synchronized (presence) {
            if (!active || !tunneling) {
                return;
            }
            tunneling = false;
            reconnectAttempt = 0;
            scheduleReconnect();
        }
    }

    private void scheduleReconnect() {
        if (reconnectAttempt < 0) {
            return;
        }
        if (reconnectAttempt >= RECONNECT_DELAYS_MS.length) {
            reconnectAttempt = -1;
            LOGGER.warn("LAN+ relay reconnect gave up - hosting LAN-only");
            return;
        }
        long delay = RECONNECT_DELAYS_MS[reconnectAttempt++];
        long expected = generation;
        LOGGER.info("LAN+ relay reconnecting in {} ms", delay);
        CompletableFuture.delayedExecutor(delay, TimeUnit.MILLISECONDS).execute(() -> {
            synchronized (presence) {
                if (!active || tunneling || generation != expected || !relayEnabled.getAsBoolean()
                        || presence.current().state() != GameplayState.HOSTING) {
                    return;
                }
                start();
            }
        });
    }

    private void stop() {
        if (active || tunneling || tunnel.isOpen()) {
            generation++;
            active = false;
            tunneling = false;
            reconnectAttempt = -1;
            tunnel.close();
        }
    }

    private boolean isCurrent(long attempt) {
        return active && generation == attempt;
    }

    private CompletableFuture<RelayTicket> ticket() {
        return devTicket != null
                ? CompletableFuture.completedFuture(devTicket.get())
                : network.requestRelayTicket(HostAccessControl.gated(offlineHosting.getAsBoolean()),
                HostAccessControl.mode().name());
    }

    private static int loopbackPort(String address) {
        if (address == null) {
            return -1;
        }
        int colon = address.lastIndexOf(':');
        if (colon < 0) {
            return -1;
        }
        String host = address.substring(0, colon);
        if (!host.equals("localhost") && !host.equals("127.0.0.1")) {
            return -1;
        }
        try {
            return Integer.parseInt(address.substring(colon + 1).trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
