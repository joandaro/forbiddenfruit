package com.jos.forbiddenfruit.humanity;

import com.Polarice3.Goety.common.blocks.ArcaBlock;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class HumanityEvents {
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HumanityService.beforeDeath(player);
        }
        // No cancel, no manual revival, no vanilla/Goety Totem interception.
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !SavedArca.isActive(player)) {
            return;
        }
        boolean placing = event.getItemStack().getItem() instanceof BlockItem item && item.getBlock() instanceof ArcaBlock;
        boolean interacting = event.getLevel().getBlockState(event.getPos()).getBlock() instanceof ArcaBlock;
        if ((placing || interacting) && HumanityService.blockArcaAction(player)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && SavedArca.isActive(player)
                && event.getPlacedBlock().getBlock() instanceof ArcaBlock
                && HumanityService.blockArcaAction(player)) {
            event.setCanceled(true);
            // Nonstandard placement can reach this event after Goety's setPlacedBy already rebound the player.
            HumanityService.disconnectArca(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HumanityService.checkEscape(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onClone(PlayerEvent.Clone event) {
        // Includes an ordinary human death and the End's non-death player replacement.
        SavedArca.copyOnClone(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ArcaAccess.release(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            ArcaAccess.maintain(player);
        }
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        ArcaAccess.releaseAll();
    }
}
