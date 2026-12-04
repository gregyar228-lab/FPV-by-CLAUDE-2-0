package com.fpvmod.network;

import com.fpvmod.entity.FpvDroneEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: "the pilot pressed the fire button". Carries no data. */
public class DropBombPacket {
    public DropBombPacket() {
    }

    public static void encode(DropBombPacket message, FriendlyByteBuf buffer) {
    }

    public static DropBombPacket decode(FriendlyByteBuf buffer) {
        return new DropBombPacket();
    }

    public static void handle(DropBombPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender != null && sender.getVehicle() instanceof FpvDroneEntity drone) {
                drone.dropBomb(sender);
            }
        });
        context.setPacketHandled(true);
    }
}
