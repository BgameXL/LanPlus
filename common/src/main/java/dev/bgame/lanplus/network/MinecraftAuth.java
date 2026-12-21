package dev.bgame.lanplus.network;

public interface MinecraftAuth {

    String username();

    boolean isPremium();

    void joinServer(String serverId) throws Exception;

    final class Unavailable extends Exception {
        public Unavailable(Throwable cause) {
            super(cause);
        }
    }
}
