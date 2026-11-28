package com.jos.forbiddenfruit.humanity;

import com.jos.forbiddenfruit.ForbiddenFruit;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/** Only a binding is saved. Goety retains ownership of the live soul balance and its decay. */
public record SavedArca(String dimension, @Nullable BlockPos position, @Nullable BlockPos revivePosition) {
    private static final String KEY = ForbiddenFruit.MOD_ID + ":fake_humanity";

    public static boolean isActive(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).contains(KEY, Tag.TAG_COMPOUND);
    }

    @Nullable
    public static SavedArca read(Player player) {
        if (!isActive(player)) {
            return null;
        }
        CompoundTag tag = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY);
        return new SavedArca(tag.getString("Dimension"), readPosition(tag, "Arca"), readPosition(tag, "Revive"));
    }

    public void save(Player player) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Version", 1);
        tag.putString("Dimension", dimension);
        writePosition(tag, "Arca", position);
        writePosition(tag, "Revive", revivePosition);
        CompoundTag persistent = player.getPersistentData();
        CompoundTag retained = persistent.getCompound(Player.PERSISTED_NBT_TAG);
        retained.put(KEY, tag);
        persistent.put(Player.PERSISTED_NBT_TAG, retained);
    }

    public static void clear(Player player) {
        player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).remove(KEY);
    }

    public static void copyOnClone(Player original, Player replacement) {
        if (isActive(original)) {
            CompoundTag retained = replacement.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            retained.put(KEY, original.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY).copy());
            replacement.getPersistentData().put(Player.PERSISTED_NBT_TAG, retained);
        }
    }

    private static void writePosition(CompoundTag tag, String key, @Nullable BlockPos position) {
        if (position != null) {
            CompoundTag pos = new CompoundTag();
            pos.putInt("X", position.getX());
            pos.putInt("Y", position.getY());
            pos.putInt("Z", position.getZ());
            tag.put(key, pos);
        }
    }

    @Nullable
    private static BlockPos readPosition(CompoundTag tag, String key) {
        CompoundTag pos = tag.getCompound(key);
        if (!pos.contains("X", Tag.TAG_INT) || !pos.contains("Y", Tag.TAG_INT) || !pos.contains("Z", Tag.TAG_INT)) {
            return null;
        }
        return new BlockPos(pos.getInt("X"), pos.getInt("Y"), pos.getInt("Z"));
    }
}
