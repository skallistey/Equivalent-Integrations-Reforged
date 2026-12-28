package com.skallistey.equivalentintegrations.emc;

import java.math.BigInteger;
import java.util.Objects;
import java.util.UUID;
import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.proxy.ITransmutationProxy;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Server-thread-confined access to player EMC.
 *
 * <p>Online balances are owned by ProjectE. Offline balances are shadowed in
 * world SavedData because ProjectE explicitly exposes offline providers as immutable.</p>
 */
public final class EmcService {
    private EmcService() {
    }

    public static BigInteger getBalance(MinecraftServer server, UUID playerId) {
        requireServerThread(server);
        ServerPlayer onlinePlayer = server.getPlayerList().getPlayer(playerId);
        if (onlinePlayer != null) {
            return onlineProvider(playerId).getEmc().max(BigInteger.ZERO);
        }

        OfflineEmcSavedData offlineData = OfflineEmcSavedData.get(server);
        if (offlineData.contains(playerId)) {
            return offlineData.get(playerId);
        }

        // ProjectE's offline provider is safe to read, but must never be mutated.
        BigInteger initialBalance = offlineProvider(playerId).getEmc().max(BigInteger.ZERO);
        offlineData.put(playerId, initialBalance);
        return initialBalance;
    }

    /**
     * Sets a player's EMC balance. Intended for controlled reconciliation and
     * future machine transactions; callers must execute on the logical server thread.
     */
    public static void setBalance(MinecraftServer server, UUID playerId, BigInteger balance) {
        requireServerThread(server);
        Objects.requireNonNull(balance, "balance");
        if (balance.signum() < 0) {
            throw new IllegalArgumentException("EMC balance cannot be negative");
        }

        ServerPlayer onlinePlayer = server.getPlayerList().getPlayer(playerId);
        if (onlinePlayer != null) {
            IKnowledgeProvider provider = onlineProvider(playerId);
            provider.setEmc(balance);
            provider.syncEmc(onlinePlayer);
        } else {
            OfflineEmcSavedData.get(server).put(playerId, balance);
        }
        VirtualEmcItemHandler.updateOwnerBalance(playerId, balance);
    }

    /**
     * Adds a non-negative amount. Returns the resulting balance.
     */
    public static BigInteger deposit(MinecraftServer server, UUID playerId, BigInteger amount) {
        requirePositiveOrZero(amount);
        BigInteger result = getBalance(server, playerId).add(amount);
        setBalance(server, playerId, result);
        return result;
    }

    /**
     * Attempts to withdraw an amount without allowing a negative balance.
     *
     * @return false when the owner does not have enough EMC; otherwise true.
     */
    public static boolean withdraw(MinecraftServer server, UUID playerId, BigInteger amount) {
        requirePositiveOrZero(amount);
        BigInteger current = getBalance(server, playerId);
        if (current.compareTo(amount) < 0) {
            return false;
        }
        setBalance(server, playerId, current.subtract(amount));
        return true;
    }

    private static IKnowledgeProvider onlineProvider(UUID playerId) {
        return transmutationProxy().getKnowledgeProviderFor(playerId);
    }

    private static IKnowledgeProvider offlineProvider(UUID playerId) {
        return transmutationProxy().getKnowledgeProviderFor(playerId);
    }

    private static ITransmutationProxy transmutationProxy() {
        ITransmutationProxy proxy = ProjectEAPI.getTransmutationProxy();
        if (proxy == null) {
            throw new IllegalStateException("ProjectE transmutation API is unavailable");
        }
        return proxy;
    }

    private static void requireServerThread(MinecraftServer server) {
        Objects.requireNonNull(server, "server");
        if (!server.isSameThread()) {
            throw new IllegalStateException("EMC operations must run on the logical server thread");
        }
    }

    private static void requirePositiveOrZero(BigInteger amount) {
        Objects.requireNonNull(amount, "amount");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("EMC amount cannot be negative");
        }
    }
}
