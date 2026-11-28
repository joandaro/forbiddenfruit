package com.jos.forbiddenfruit.humanity;

import com.Polarice3.Goety.common.capabilities.lichdom.ILichdom;
import com.Polarice3.Goety.common.capabilities.soulenergy.ISoulEnergy;
import com.Polarice3.Goety.utils.LichdomHelper;
import com.Polarice3.Goety.utils.SEHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;

import java.util.Optional;

public final class HumanityService {
    private HumanityService() {}

    public static Optional<SavedArca> prepare(ServerPlayer player) {
        if (SavedArca.isActive(player) || !LichdomHelper.isLich(player)) {
            return Optional.empty();
        }
        ISoulEnergy energy = SEHelper.getCapability(player);
        BlockPos position = energy.getArcaBlock();
        if (!energy.getSEActive() || position == null) {
            return Optional.empty();
        }
        ResourceKey<Level> dimension = energy.getArcaBlockDimension();
        if (dimension == null) {
            dimension = player.level().dimension();
        }
        SavedArca saved = new SavedArca(dimension.location().toString(), position.immutable(),
                energy.getArcaRevivePos() == null ? null : energy.getArcaRevivePos().immutable());
        ArcaAccess.Lookup lookup = ArcaAccess.inspect(player, saved, false);
        return lookup.accessible() && lookup.arca() != null ? Optional.of(saved) : Optional.empty();
    }

    /** Called only after vanilla has finished consuming the food. */
    public static void begin(ServerPlayer player, SavedArca saved) {
        saved.save(player);
        ILichdom lich = LichdomHelper.getCapability(player);
        lich.setLichdom(false);
        lich.setLichMode(false);
        lich.setNightVision(false);
        player.removeEffect(MobEffects.NIGHT_VISION);
        disconnectArca(player);
        LichdomHelper.sendLichUpdatePacket(player);
        ArcaAccess.inspect(player, saved, true);
        player.displayClientMessage(Component.translatable("message.forbiddenfruit.became_human"), true);
    }

    public static void disconnectArca(ServerPlayer player) {
        ISoulEnergy energy = SEHelper.getCapability(player);
        energy.setSEActive(false);
        energy.setArcaBlock(null);
        energy.setArcaBlockDimension(null);
        energy.setArcaRevivePos(null);
        // Deliberately leave soulEnergy alone. Goety applies Soul Hunger and drains it naturally.
        SEHelper.sendSEUpdatePacket(player);
    }

    /** Escape is permitted on login and blocked Arca actions, not from the death handler. */
    public static boolean checkEscape(ServerPlayer player) {
        SavedArca saved = SavedArca.read(player);
        if (saved == null) {
            return false;
        }
        ArcaAccess.Lookup lookup = ArcaAccess.inspect(player, saved, true);
        if (lookup.accessible()) {
            return false;
        }
        SavedArca.clear(player);
        ArcaAccess.release(player.getUUID());
        grantLichdom(player);
        player.displayClientMessage(Component.translatable("message.forbiddenfruit.escaped"), true);
        return true;
    }

    /** Return true to block the action; false allows normal Goety behavior after an escape. */
    public static boolean blockArcaAction(ServerPlayer player) {
        if (!SavedArca.isActive(player) || checkEscape(player)) {
            return false;
        }
        SavedArca saved = SavedArca.read(player);
        if (saved != null && saved.position() != null) {
            BlockPos pos = saved.position();
            player.displayClientMessage(Component.translatable("message.forbiddenfruit.recorded_arca",
                    saved.dimension(), pos.getX(), pos.getY(), pos.getZ()), true);
        }
        return true;
    }

    /** Runs before Goety. Leave the event uncanceled and retain humanity if no intact Arca is found. */
    public static void beforeDeath(ServerPlayer player) {
        SavedArca saved = SavedArca.read(player);
        if (saved == null) {
            return;
        }
        ArcaAccess.Lookup lookup = ArcaAccess.inspect(player, saved, true);
        if (!lookup.accessible() || lookup.arca() == null || lookup.level() == null) {
            return;
        }
        ISoulEnergy energy = SEHelper.getCapability(player);
        // Goety's Arca.onRemove compares positions by identity; retain the actual block-entity position.
        energy.setArcaBlock(lookup.arca().getBlockPos());
        energy.setArcaBlockDimension(lookup.level().dimension());
        energy.setArcaRevivePos(saved.revivePosition());
        energy.setSEActive(true);
        SavedArca.clear(player);
        ArcaAccess.release(player.getUUID());
        SEHelper.sendSEUpdatePacket(player);
        grantLichdom(player);
        player.displayClientMessage(Component.translatable("message.forbiddenfruit.returned"), true);
    }

    private static void grantLichdom(ServerPlayer player) {
        ILichdom lich = LichdomHelper.getCapability(player);
        lich.setLichdom(true);
        lich.setNightVision(true);
        // Match /lichdom grant.
        LichdomHelper.sendLichUpdatePacket(player);
    }
}
