package com.skallistey.equivalentintegrations.emc;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Stores EMC snapshots for owners who are currently offline.
 *
 * <p>ProjectE's offline knowledge provider is read-only. This class is therefore
 * the authoritative writable store for EMC changes made while an owner is offline.
 * Values are decimal strings so balances are not limited to a machine integer type.</p>
 */
public final class OfflineEmcSavedData extends SavedData {
    private static final String DATA_NAME = "equivalentintegrations_offline_emc";
    private static final String PLAYERS_TAG = "Players";

    private final Map<UUID, BigInteger> balances = new HashMap<>();

    public static OfflineEmcSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                OfflineEmcSavedData::load,
                OfflineEmcSavedData::new,
                DATA_NAME
        );
    }

    private static OfflineEmcSavedData load(CompoundTag root) {
        OfflineEmcSavedData data = new OfflineEmcSavedData();
        CompoundTag players = root.getCompound(PLAYERS_TAG);

        for (String key : players.getAllKeys()) {
            try {
                UUID playerId = UUID.fromString(key);
                BigInteger balance = new BigInteger(players.getString(key));
                if (balance.signum() >= 0) {
                    data.balances.put(playerId, balance);
                }
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed UUIDs or EMC values instead of preventing world load.
            }
        }
        return data;
    }

    public boolean contains(UUID playerId) {
        return balances.containsKey(playerId);
    }

    public BigInteger get(UUID playerId) {
        return balances.getOrDefault(playerId, BigInteger.ZERO);
    }

    public void put(UUID playerId, BigInteger balance) {
        if (balance.signum() < 0) {
            throw new IllegalArgumentException("EMC balance cannot be negative");
        }
        balances.put(playerId, balance);
        setDirty();
    }

    public void remove(UUID playerId) {
        if (balances.remove(playerId) != null) {
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag root) {
        CompoundTag players = new CompoundTag();
        balances.forEach((playerId, balance) -> players.putString(playerId.toString(), balance.toString()));
        root.put(PLAYERS_TAG, players);
        return root;
    }
}
