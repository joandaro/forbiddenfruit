package com.jos.forbiddenfruit;

import com.jos.forbiddenfruit.humanity.HumanityEvents;
import com.jos.forbiddenfruit.item.ForbiddenFruitItem;
import com.mojang.logging.LogUtils;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

@Mod(ForbiddenFruit.MOD_ID)
public final class ForbiddenFruit {
    public static final String MOD_ID = "forbiddenfruit";
    public static final Logger LOGGER = LogUtils.getLogger();
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    public static final RegistryObject<Item> FORBIDDEN_FRUIT = ITEMS.register("forbidden_fruit",
            () -> new ForbiddenFruitItem(new Item.Properties().rarity(Rarity.RARE)
                    .food(new FoodProperties.Builder().nutrition(4).saturationMod(0.3F).alwaysEat().build())));

    public ForbiddenFruit(FMLJavaModLoadingContext context) {
        IEventBus modBus = context.getModEventBus();
        ITEMS.register(modBus);
        modBus.addListener(this::addCreativeItems);
        MinecraftForge.EVENT_BUS.register(new HumanityEvents());
    }

    private void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(FORBIDDEN_FRUIT);
        }
    }
}
