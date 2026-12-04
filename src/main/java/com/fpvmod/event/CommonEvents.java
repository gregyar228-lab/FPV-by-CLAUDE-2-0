package com.fpvmod.event;

import com.fpvmod.FpvMod;
import com.fpvmod.entity.FpvDroneEntity;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FpvMod.MODID)
public class CommonEvents {

    /** The pilot is "remote": explosions next to the drone do not hurt him. */
    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player player
                && player.getVehicle() instanceof FpvDroneEntity
                && event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            event.setCanceled(true);
        }
    }
}
