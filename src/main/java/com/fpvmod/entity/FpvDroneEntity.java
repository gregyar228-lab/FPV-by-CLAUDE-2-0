package com.fpvmod.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * FPV drone. Right click to take control: the camera moves into the drone.
 * W/A/S/D fly (forward = where you look), Space up, Ctrl down.
 * Left click drops the single stick of dynamite under the drone.
 * Right click an empty drone with TNT to reload it.
 */
public class FpvDroneEntity extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> HAS_BOMB =
            SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.BOOLEAN);

    /** Fuse of the dropped dynamite in ticks. */
    private static final int BOMB_FUSE_TICKS = 40;

    private static final double MAX_SPEED = 0.85D;
    private static final double VERTICAL_SPEED = 0.45D;
    /** 0..1, how fast the velocity moves towards the wanted velocity each tick. */
    private static final double ACCELERATION = 0.08D;

    /** Set every tick by the client of the pilot (see ClientForgeEvents). */
    public boolean inputUp;
    public boolean inputDown;
    /** W/S (+1 / -1) and A/D (+1 left / -1 right), read straight from the keys by the pilot's client. */
    public float inputForward;
    public float inputStrafe;

    /** Visual lean of the drone in degrees (nose down / bank right are positive). Used by the renderer. */
    public float tiltPitch;
    public float tiltPitchO;
    public float tiltRoll;
    public float tiltRollO;

    public FpvDroneEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setNoGravity(true); // gravity is handled manually in travel()
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(HAS_BOMB, true);
    }

    public boolean hasBomb() {
        return this.entityData.get(HAS_BOMB);
    }

    public void setHasBomb(boolean value) {
        this.entityData.set(HAS_BOMB, value);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("HasBomb", this.hasBomb());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("HasBomb")) {
            this.setHasBomb(tag.getBoolean("HasBomb"));
        }
    }

    /** The camera sits at the drone's camera module (in blocks above the feet). */
    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return 0.45F;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();

        // Visual lean from the real movement of this tick (works for the pilot and for onlookers).
        double dx = this.getX() - this.xo;
        double dz = this.getZ() - this.zo;
        float yawRad = this.getYRot() * ((float) Math.PI / 180F);
        double forward = -dx * Mth.sin(yawRad) + dz * Mth.cos(yawRad);
        double left = dx * Mth.cos(yawRad) + dz * Mth.sin(yawRad);
        float targetPitch = (float) Mth.clamp(forward * 55.0D, -35.0D, 35.0D);
        float targetRoll = (float) Mth.clamp(-left * 50.0D, -30.0D, 30.0D);
        this.tiltPitchO = this.tiltPitch;
        this.tiltRollO = this.tiltRoll;
        this.tiltPitch += (targetPitch - this.tiltPitch) * 0.25F;
        this.tiltRoll += (targetRoll - this.tiltRoll) * 0.25F;

        // Propeller buzz while somebody is flying it.
        if (!this.level().isClientSide && this.isVehicle() && this.tickCount % 4 == 0) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BEE_LOOP_AGGRESSIVE, SoundSource.NEUTRAL, 0.6F, 1.5F);
        }
    }

    // ------------------------------------------------------------------
    // Riding
    // ------------------------------------------------------------------

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Reload with TNT.
        if (!this.hasBomb() && stack.is(Items.TNT)) {
            if (!this.level().isClientSide) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                this.setHasBomb(true);
                this.playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (!this.level().isClientSide) {
            if (player.startRiding(this)) {
                player.displayClientMessage(Component.translatable("message.fpvmod.controls"), true);
            }
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        Entity first = this.getFirstPassenger();
        return first instanceof Player player ? player : null;
    }

    @Override
    public double getPassengersRidingOffset() {
        return 0.0D;
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction moveFunction) {
        if (!this.hasPassenger(passenger)) {
            return;
        }
        // The pilot is "remote": his body is hidden by the client, he just rides along inside the drone.
        moveFunction.accept(passenger, this.getX(), this.getY() + passenger.getMyRidingOffset() + 0.3D, this.getZ());
    }

    // ------------------------------------------------------------------
    // Flight
    // ------------------------------------------------------------------

    @Override
    public void travel(Vec3 travelVector) {
        LivingEntity driver = this.getControllingPassenger();
        if (this.isVehicle() && driver != null) {
            // The drone points where the pilot looks.
            this.setYRot(driver.getYRot());
            this.yRotO = this.getYRot();
            this.setXRot(driver.getXRot());
            this.setRot(this.getYRot(), this.getXRot());
            this.yBodyRot = this.getYRot();
            this.yHeadRot = this.yBodyRot;

            if (this.isControlledByLocalInstance()) {
                float yawRad = this.getYRot() * ((float) Math.PI / 180F);
                double sin = Mth.sin(yawRad);
                double cos = Mth.cos(yawRad);

                float forward = this.inputForward;
                if (forward < 0.0F) {
                    forward *= 0.6F; // reverse is slower
                }
                float strafe = this.inputStrafe * 0.8F; // positive = left

                // W flies along the full look direction (including pitch), like a real FPV dive.
                Vec3 look = driver.getLookAngle();
                double targetX = look.x * forward * MAX_SPEED + cos * strafe * MAX_SPEED;
                double targetY = look.y * forward * MAX_SPEED;
                double targetZ = look.z * forward * MAX_SPEED + sin * strafe * MAX_SPEED;
                if (this.inputUp) {
                    targetY += VERTICAL_SPEED;
                }
                if (this.inputDown) {
                    targetY -= VERTICAL_SPEED;
                }
                // Do not fly out of the world.
                if (this.getY() > this.level().getMaxBuildHeight() - 4) {
                    targetY = Math.min(targetY, 0.0D);
                }

                Vec3 current = this.getDeltaMovement();
                this.setDeltaMovement(
                        current.x + (targetX - current.x) * ACCELERATION,
                        current.y + (targetY - current.y) * ACCELERATION,
                        current.z + (targetZ - current.z) * ACCELERATION);
                this.move(MoverType.SELF, this.getDeltaMovement());
            } else {
                this.setDeltaMovement(Vec3.ZERO);
            }
            this.calculateEntityAnimation(false);
            return;
        }

        // Nobody is flying: fall to the ground.
        this.inputUp = false;
        this.inputDown = false;
        this.inputForward = 0.0F;
        this.inputStrafe = 0.0F;
        Vec3 current = this.getDeltaMovement();
        double y = Math.max(current.y - 0.04D, -0.6D);
        this.setDeltaMovement(current.x * 0.8D, y, current.z * 0.8D);
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.calculateEntityAnimation(false);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // ------------------------------------------------------------------
    // Payload
    // ------------------------------------------------------------------

    /** Called on the server when the pilot presses the fire button. Drops the dynamite straight down. */
    public void dropBomb(Player pilot) {
        Level level = this.level();
        if (level.isClientSide || !this.hasBomb()) {
            return;
        }
        this.setHasBomb(false);

        PrimedTnt tnt = new PrimedTnt(level, this.getX(), this.getY() - 0.4D, this.getZ(), pilot);
        tnt.setFuse(BOMB_FUSE_TICKS);
        // The dynamite keeps the speed of the drone.
        Vec3 velocity = new Vec3(this.getX() - this.xo, this.getY() - this.yo, this.getZ() - this.zo);
        tnt.setDeltaMovement(velocity.scale(0.8D));
        level.addFreshEntity(tnt);

        level.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.TNT_PRIMED, SoundSource.NEUTRAL, 1.0F, 1.0F);
    }

    // ------------------------------------------------------------------
    // Misc
    // ------------------------------------------------------------------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // The pilot's own dynamite does not destroy the drone.
        Entity cause = source.getEntity();
        if (source.is(DamageTypeTags.IS_EXPLOSION) && cause != null && this.hasPassenger(cause)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
