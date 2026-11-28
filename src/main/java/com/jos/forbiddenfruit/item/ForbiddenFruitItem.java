package com.jos.forbiddenfruit.item;

import com.jos.forbiddenfruit.humanity.HumanityService;
import com.jos.forbiddenfruit.humanity.SavedArca;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

public final class ForbiddenFruitItem extends Item {
    public ForbiddenFruitItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer && HumanityService.prepare(serverPlayer).isEmpty()) {
            serverPlayer.displayClientMessage(Component.translatable("message.forbiddenfruit.cannot_eat"), true);
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        // Vanilla food use: EAT animation, 32 ticks, nutrition, saturation, statistics and advancement.
        return super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity consumer) {
        if (consumer instanceof ServerPlayer player) {
            Optional<SavedArca> prepared = HumanityService.prepare(player);
            if (prepared.isEmpty()) {
                player.displayClientMessage(Component.translatable("message.forbiddenfruit.cannot_eat"), true);
                return stack;
            }
            ItemStack result = super.finishUsingItem(stack, level, consumer);
            HumanityService.begin(player, prepared.get());
            return result;
        }
        return super.finishUsingItem(stack, level, consumer);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flags) {
        tooltip.add(Component.translatable("tooltip.forbiddenfruit.forbidden_fruit").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.forbiddenfruit.forbidden_fruit.arca").withStyle(ChatFormatting.DARK_GRAY));
    }
}
