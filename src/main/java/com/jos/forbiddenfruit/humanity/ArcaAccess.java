package com.jos.forbiddenfruit.humanity;

import com.Polarice3.Goety.common.blocks.entities.ArcaBlockEntity;
import com.jos.forbiddenfruit.ForbiddenFruit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-thread-only chunk tickets. Our tickets never replace or remove Goety's own tickets. */
public final class ArcaAccess {
    private static final TicketType<UUID> TICKET = TicketType.create(
            "forbiddenfruit:fake_humanity", UUID::compareTo, 40);
    private static final int TICKET_DISTANCE = 2;
    private static final Map<UUID, Lease> LEASES = new HashMap<>();

    private ArcaAccess() {}

    public enum Result { LOADED, INVALID_RECORD, MISSING_DIMENSION, LOAD_FAILED }

    public record Lookup(Result result, @Nullable ServerLevel level, @Nullable ArcaBlockEntity arca) {
        public boolean accessible() {
            return result == Result.LOADED;
        }
    }

    public static Lookup inspect(ServerPlayer player, SavedArca saved, boolean keepLoaded) {
        ResourceLocation id = ResourceLocation.tryParse(saved.dimension());
        BlockPos position = saved.position();
        if (id == null || position == null || player.getServer() == null) {
            return new Lookup(Result.INVALID_RECORD, null, null);
        }
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, id);
        ServerLevel level = player.getServer().getLevel(key);
        if (level == null) {
            return new Lookup(Result.MISSING_DIMENSION, null, null);
        }
        if (!level.isInWorldBounds(position)) {
            return new Lookup(Result.INVALID_RECORD, level, null);
        }
        try {
            ChunkPos chunk = new ChunkPos(position);
            if (keepLoaded) {
                retain(player.getUUID(), level, chunk);
            }
            // Like Goety's lookup, request the real chunk synchronously.
            level.getChunkAt(position);
            ArcaBlockEntity arca = level.getBlockEntity(position) instanceof ArcaBlockEntity found
                    && player.getUUID().equals(found.getOwnerUUID()) ? found : null;
            return new Lookup(Result.LOADED, level, arca);
        } catch (RuntimeException exception) {
            ForbiddenFruit.LOGGER.warn("Could not load saved Arca location {} {} for {}",
                    saved.dimension(), position, player.getUUID(), exception);
            return new Lookup(Result.LOAD_FAILED, level, null);
        }
    }

    private static void retain(UUID player, ServerLevel level, ChunkPos chunk) {
        Lease previous = LEASES.get(player);
        if (previous != null && (previous.level() != level || !previous.chunk().equals(chunk))) {
            release(player);
        }
        level.getChunkSource().addRegionTicket(TICKET, chunk, TICKET_DISTANCE, player);
        LEASES.put(player, new Lease(level, chunk));
    }

    public static void maintain(ServerPlayer player) {
        Lease lease = LEASES.get(player.getUUID());
        if (lease == null) {
            return;
        }
        if (!SavedArca.isActive(player) || player.getServer() == null
                || player.getServer().getLevel(lease.level().dimension()) != lease.level()) {
            release(player.getUUID());
            return;
        }
        if (player.tickCount % 20 == 0) {
            lease.level().getChunkSource().addRegionTicket(TICKET, lease.chunk(), TICKET_DISTANCE, player.getUUID());
        }
    }

    public static void release(UUID player) {
        Lease lease = LEASES.remove(player);
        if (lease != null) {
            lease.level().getChunkSource().removeRegionTicket(TICKET, lease.chunk(), TICKET_DISTANCE, player);
        }
    }

    public static void releaseAll() {
        for (UUID player : LEASES.keySet().toArray(UUID[]::new)) {
            release(player);
        }
    }

    private record Lease(ServerLevel level, ChunkPos chunk) {}
}
