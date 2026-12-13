package dev.bgame.lanplus.network;

import dev.bgame.lanplus.api.ActivityEntry;
import dev.bgame.lanplus.api.Announcement;
import dev.bgame.lanplus.api.CatalogImage;
import dev.bgame.lanplus.api.CosmeticCatalogEntry;
import dev.bgame.lanplus.api.CosmeticShop;
import dev.bgame.lanplus.api.DomainStatus;
import dev.bgame.lanplus.api.Friend;
import dev.bgame.lanplus.api.Invite;
import dev.bgame.lanplus.api.LibrarySkin;
import dev.bgame.lanplus.api.PresenceSnapshot;
import dev.bgame.lanplus.api.PresenceUpdate;
import dev.bgame.lanplus.api.Profile;
import dev.bgame.lanplus.api.RelayTicket;
import dev.bgame.lanplus.api.ResolvedUser;
import dev.bgame.lanplus.api.SkinRef;
import dev.bgame.lanplus.api.SkinUploadResult;
import dev.bgame.lanplus.api.Suggestion;
import dev.bgame.lanplus.api.UserProfile;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface LanPlusNetwork {

    CompletableFuture<Void> pushPresence(PresenceSnapshot snapshot);

    CompletableFuture<List<Friend>> getFriends(UUID uuid);

    CompletableFuture<Boolean> addFriend(UUID uuid, UUID friendUuid);

    CompletableFuture<Boolean> removeFriend(UUID uuid, UUID friendUuid);

    CompletableFuture<Boolean> acceptFriend(UUID uuid, UUID friendUuid);

    CompletableFuture<Boolean> declineFriend(UUID uuid, UUID friendUuid);

    CompletableFuture<Boolean> muteFriend(UUID uuid, UUID targetUuid);

    CompletableFuture<Boolean> unmuteFriend(UUID uuid, UUID targetUuid);

    CompletableFuture<Boolean> blockFriend(UUID uuid, UUID targetUuid);

    CompletableFuture<Boolean> unblockFriend(UUID uuid, UUID targetUuid);

    CompletableFuture<List<ResolvedUser>> getFriendRequests(UUID uuid);

    CompletableFuture<List<Suggestion>> getSuggestions(UUID uuid);

    CompletableFuture<Boolean> equipCosmetic(String slot, String cosmeticId);

    CompletableFuture<Map<String, String>> getCosmeticLoadout(UUID uuid);

    CompletableFuture<CosmeticShop> getCosmeticShop();

    CompletableFuture<CosmeticShop> purchaseCosmetic(String cosmeticId);

    CompletableFuture<List<CosmeticCatalogEntry>> getCosmeticCatalog();

    CompletableFuture<List<ActivityEntry>> getActivity();

    CompletableFuture<List<Friend>> getDiscoverableHosts();

    CompletableFuture<List<Announcement>> getAnnouncements();

    CompletableFuture<List<Announcement>> getUnseenAnnouncements();

    CompletableFuture<Boolean> markAnnouncementsSeen(List<Integer> ids);

    CompletableFuture<ResolvedUser> resolveUser(String query);

    CompletableFuture<List<ResolvedUser>> searchUsers(String query);

    CompletableFuture<SkinRef> getSkinByName(String name);

    CompletableFuture<UserProfile> fetchProfile(UUID uuid);

    CompletableFuture<Profile> getProfile(UUID uuid, UUID viewer);

    CompletableFuture<String> updateProfile(UUID uuid, String bio, String pronouns, Map<String, String> links,
                                            Map<String, String> prompts, Boolean invisible,
                                            Boolean favoriteVisible, Boolean currentlyPlayingVisible,
                                            Boolean recentlyPlayedVisible, Boolean discoverable, Boolean profilePublic);

    CompletableFuture<String> setFavoriteModpack(UUID uuid, String modpackId);

    CompletableFuture<String> setBackground(UUID uuid, String style, int color, int opacity, String imageId);

    CompletableFuture<String> setBanner(UUID uuid, String bannerId);

    CompletableFuture<List<CatalogImage>> getBackgrounds();

    CompletableFuture<List<CatalogImage>> getBanners();

    CompletableFuture<Void> reportAdvancement(UUID uuid, String advancementId);

    CompletableFuture<Void> reportUser(UUID targetUuid, String reason);

    CompletableFuture<List<LibrarySkin>> listSkins();

    CompletableFuture<SkinUploadResult> addSkin(byte[] png, String model);

    CompletableFuture<SkinUploadResult> selectSkin(String skinId);

    CompletableFuture<Boolean> deleteLibrarySkin(String skinId);

    CompletableFuture<Invite> createInvite(UUID hostUuid, String address, String worldName, boolean gated);

    CompletableFuture<Invite> resolveInvite(String code);

    CompletableFuture<RelayTicket> requestRelayTicket(boolean gated, String mode);

    CompletableFuture<DomainStatus> getDomainStatus();

    CompletableFuture<DomainStatus> rerollDomain();

    void connectEvents(UUID uuid, BackendEventListener listener);

    void addEventListener(BackendEventListener listener);

    void disconnect();

    boolean isConnected();

    default boolean isSessionVerified() {
        return false;
    }

    String baseUrl();

    Profile parseProfileJson(String body);

    void setProfileBodySink(java.util.function.BiConsumer<UUID, String> sink);

    default void setSessionServerDownListener(Runnable listener) {
    }

    UUID sessionUuid();

    interface BackendEventListener {

        default void onPresenceUpdate(PresenceUpdate update) {
        }

        default void onFriendStartedHosting(UUID uuid, String joinCode) {
        }

        default void onDiscoverableHostStarted(UUID uuid, String joinCode) {
        }

        default void onFriendRequest(UUID fromUuid, String fromUsername) {
        }

        default void onInviteRedeemed(UUID guestUuid, String guestName) {
        }

        default void onAnnouncement(Announcement announcement) {
        }

        default void onAnnouncementDeleted(int id) {
        }

        default void onTestNotification(String title, String body) {
        }

        default void onVersionInfo(String latest, String url) {
        }

        default void onConnected() {
        }
    }
}
