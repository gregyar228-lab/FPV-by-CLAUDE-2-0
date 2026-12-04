package com.fpvmod.registry;

import com.fpvmod.FpvMod;
import com.fpvmod.entity.FpvDroneEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, FpvMod.MODID);

    public static final RegistryObject<EntityType<FpvDroneEntity>> FPV_DRONE = ENTITY_TYPES.register("fpv_drone",
            () -> EntityType.Builder.of(FpvDroneEntity::new, MobCategory.CREATURE)
                    .sized(1.2F, 0.7F)
                    .clientTrackingRange(12)
                    .build("fpv_drone"));
}
