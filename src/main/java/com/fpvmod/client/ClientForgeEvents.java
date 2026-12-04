package com.fpvmod.client;

import com.fpvmod.FpvMod;
import com.fpvmod.entity.FpvDroneEntity;
import com.fpvmod.network.DropBombPacket;
import com.fpvmod.network.ModNetwork;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.NamedGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Everything that puts the player "inside" the drone: the camera moves into the drone,
 * the player's body and hand are hidden, the vanilla HUD is replaced by a small FPV OSD.
 */
@Mod.EventBusSubscriber(modid = FpvMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientForgeEvents {

    /** The drone the local player is flying right now, or null. */
    private static FpvDroneEntity pilotedDrone() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() instanceof FpvDroneEntity drone) {
            return drone;
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Input
    // ------------------------------------------------------------------

    /** While flying, every click is taken over: left click drops the dynamite, nothing else works. */
    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (pilotedDrone() != null) {
            event.setCanceled(true);
            event.setSwingHand(false);
            if (event.isAttack()) {
                ModNetwork.CHANNEL.sendToServer(new DropBombPacket());
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        FpvDroneEntity drone = pilotedDrone();
        if (drone != null) {
            // Camera into the drone. No third person (F5) while piloting.
            if (mc.getCameraEntity() != drone) {
                mc.setCameraEntity(drone);
            }
            if (!mc.options.getCameraType().isFirstPerson()) {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            // Space = up, Ctrl = down. The pilot's client moves the drone, so only the client needs this.
            drone.inputUp = mc.options.keyJump.isDown();
            drone.inputDown = mc.options.keySprint.isDown();
            // W/A/S/D are read directly: with the camera on the drone the player's own movement input is switched off.
            drone.inputForward = (mc.options.keyUp.isDown() ? 1.0F : 0.0F) - (mc.options.keyDown.isDown() ? 1.0F : 0.0F);
            drone.inputStrafe = (mc.options.keyLeft.isDown() ? 1.0F : 0.0F) - (mc.options.keyRight.isDown() ? 1.0F : 0.0F);
        } else if (mc.getCameraEntity() instanceof FpvDroneEntity) {
            // Dismounted, or the drone is gone: camera back to the player.
            mc.setCameraEntity(player);
        }
    }

    // ------------------------------------------------------------------
    // Camera
    // ------------------------------------------------------------------

    /** Smooth per-frame look: the camera uses the player's rotation, not the per-tick rotation of the drone. */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        FpvDroneEntity drone = pilotedDrone();
        if (drone != null && mc.getCameraEntity() == drone && mc.player != null) {
            float partialTick = (float) event.getPartialTick();
            event.setYaw(mc.player.getViewYRot(partialTick));
            // Light camera shake: a little always (motors), more with speed.
            float speed = (float) Mth.clamp(drone.getDeltaMovement().length() / 0.85D, 0.0D, 1.0D);
            float t = (drone.tickCount + partialTick);
            float amp = 0.25F + 1.1F * speed;
            event.setPitch(mc.player.getViewXRot(partialTick) + Mth.sin(t * 1.7F) * 0.5F * amp + Mth.sin(t * 4.3F) * 0.3F * amp);
            event.setYaw(mc.player.getViewYRot(partialTick) + Mth.sin(t * 2.3F + 1.0F) * 0.4F * amp);
            event.setRoll(Mth.sin(t * 1.1F) * 1.2F * amp + Mth.sin(t * 3.7F) * 0.5F * amp);
        }
    }

    /** Wide-angle lens like a real FPV camera. */
    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (pilotedDrone() != null) {
            event.setFOV(event.getFOV() * 1.2D);
        }
    }

    // ------------------------------------------------------------------
    // Hide the pilot
    // ------------------------------------------------------------------

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (pilotedDrone() != null) {
            event.setCanceled(true);
        }
    }

    /** The pilot's body is not shown to anybody, he is "somewhere else". */
    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (event.getEntity().getVehicle() instanceof FpvDroneEntity) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------
    // HUD
    // ------------------------------------------------------------------

    private static boolean isHiddenOverlay(NamedGuiOverlay overlay) {
        return overlay == VanillaGuiOverlay.HOTBAR.type()
                || overlay == VanillaGuiOverlay.PLAYER_HEALTH.type()
                || overlay == VanillaGuiOverlay.ARMOR_LEVEL.type()
                || overlay == VanillaGuiOverlay.FOOD_LEVEL.type()
                || overlay == VanillaGuiOverlay.AIR_LEVEL.type()
                || overlay == VanillaGuiOverlay.MOUNT_HEALTH.type()
                || overlay == VanillaGuiOverlay.JUMP_BAR.type()
                || overlay == VanillaGuiOverlay.EXPERIENCE_BAR.type()
                || overlay == VanillaGuiOverlay.ITEM_NAME.type();
    }

    @SubscribeEvent
    public static void onOverlayPre(RenderGuiOverlayEvent.Pre event) {
        if (pilotedDrone() != null && isHiddenOverlay(event.getOverlay())) {
            event.setCanceled(true);
        }
    }

    /** Small FPV on-screen display: blinking REC, altitude, speed and payload state. */
    @SubscribeEvent
    public static void onOverlayPost(RenderGuiOverlayEvent.Post event) {
        FpvDroneEntity drone = pilotedDrone();
        if (drone == null || event.getOverlay() != VanillaGuiOverlay.CROSSHAIR.type()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics graphics = event.getGuiGraphics();
        int height = event.getWindow().getGuiScaledHeight();

        // Vignette: dark edges, a bit stronger when flying fast.
        int width = event.getWindow().getGuiScaledWidth();
        float fast = (float) Mth.clamp(drone.getDeltaMovement().length() / 0.85D, 0.0D, 1.0D);
        int steps = 28;
        float edge = 0.30F;
        float maxAlpha = 0.55F + 0.2F * fast;
        for (int i = 0; i < steps; i++) {
            float k = 1.0F - (float) i / steps;
            int a = (int) (maxAlpha * 255.0F * k * k);
            int color = a << 24;
            int dx = (int) Math.ceil(width * edge / steps);
            int dy = (int) Math.ceil(height * edge / steps);
            graphics.fill(i * dx, 0, (i + 1) * dx, height, color);
            graphics.fill(width - (i + 1) * dx, 0, width - i * dx, height, color);
            graphics.fill(0, i * dy, width, (i + 1) * dy, color);
            graphics.fill(0, height - (i + 1) * dy, width, height - i * dy, color);
        }

        long time = mc.level != null ? mc.level.getGameTime() : 0L;
        if ((time / 10L) % 2L == 0L) {
            graphics.fill(8, 8, 14, 14, 0xFFFF3030);
        }
        graphics.drawString(mc.font, Component.translatable("hud.fpvmod.rec"), 18, 7, 0xFFFFFFFF);

        long altitude = Math.round(drone.getY());
        long speed = Math.round(drone.getDeltaMovement().length() * 20.0D * 3.6D);
        graphics.drawString(mc.font, Component.translatable("hud.fpvmod.altitude", altitude), 8, height - 38, 0xFFE8E8E8);
        graphics.drawString(mc.font, Component.translatable("hud.fpvmod.speed", speed), 8, height - 28, 0xFFE8E8E8);
        graphics.drawString(mc.font,
                Component.translatable(drone.hasBomb() ? "hud.fpvmod.bomb_ready" : "hud.fpvmod.bomb_empty"),
                8, height - 18, drone.hasBomb() ? 0xFF5CFF7A : 0xFFFF5C5C);
    }
}
