package com.fpvmod.registry;

import com.fpvmod.FpvMod;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, FpvMod.MODID);

    // Spawn egg colors: carbon black + motor green
    public static final RegistryObject<Item> FPV_DRONE_SPAWN_EGG = ITEMS.register("fpv_drone_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.FPV_DRONE, 0x1E1F22, 0x2E9B5A, new Item.Properties()));
}
