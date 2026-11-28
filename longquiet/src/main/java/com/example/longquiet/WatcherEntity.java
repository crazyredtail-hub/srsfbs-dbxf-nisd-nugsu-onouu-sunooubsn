package com.example.longquiet;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A silhouette of a player. It never attacks.
 *
 * Rules:
 *  - Moves in a group. If ANY member is being looked at (cone + line of sight), the WHOLE group freezes.
 *  - While frozen it mirrors the observer's crouching with a ~3 second delay.
 *  - Walks silently, leaves no tracks, can't be hurt (only /kill and the void), has no shadow or nametag.
 *  - The leader (lowest UUID) drifts toward the target player and stops at a random distance;
 *    followers hold a loose formation around the leader.
 */
public class WatcherEntity extends PathfinderMob {
    private static final EntityDataAccessor<Optional<UUID>> SKIN_OWNER =
            SynchedEntityData.defineId(WatcherEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    private static final int SAMPLE_INTERVAL = 4;  // ticks between observation checks
    private static final int MIRROR_SAMPLES = 15;  // 15 * 4 ticks = 3 s mirror delay

    private UUID groupId = UUID.randomUUID();
    private UUID targetPlayer;
    private final double stopDistance;
    private boolean frozen;
    private final ArrayDeque<Boolean> crouchHistory = new ArrayDeque<>();

    public WatcherEntity(EntityType<? extends WatcherEntity> type, Level level) {
        super(type, level);
        this.stopDistance = 10 + this.random.nextInt(18);
        this.setInvulnerable(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.12D) // roughly a walking player - tune to taste
                .add(Attributes.FOLLOW_RANGE, 96.0D);
    }

    // ---------- data ----------

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SKIN_OWNER, Optional.empty());
    }

    public Optional<UUID> getSkinOwner() { return this.entityData.get(SKIN_OWNER); }

    public void setSkinOwner(UUID owner) { this.entityData.set(SKIN_OWNER, Optional.ofNullable(owner)); }

    public void setGroupId(UUID id) { this.groupId = id; }

    public UUID getGroupId() { return groupId; }

    public void setTargetPlayer(UUID id) { this.targetPlayer = id; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putUUID("GroupId", groupId);
        if (targetPlayer != null) tag.putUUID("Target", targetPlayer);
        getSkinOwner().ifPresent(id -> tag.putUUID("SkinOwner", id));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("GroupId")) groupId = tag.getUUID("GroupId");
        if (tag.hasUUID("Target")) targetPlayer = tag.getUUID("Target");
        if (tag.hasUUID("SkinOwner")) setSkinOwner(tag.getUUID("SkinOwner"));
    }

    // ---------- behaviour ----------

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        if (this.tickCount % SAMPLE_INTERVAL == 0) updateObservation();

        if (frozen) {
            holdStill();
        } else if (this.tickCount % 10 == 0) {
            steer();
        }

        if (this.tickCount % 100 == 0 && !frozen) despawnIfStale();
    }

    private List<WatcherEntity> groupMembers() {
        List<WatcherEntity> members = this.level().getEntitiesOfClass(
                WatcherEntity.class,
                this.getBoundingBox().inflate(80.0D),
                w -> groupId.equals(w.groupId));
        if (!members.contains(this)) members.add(this);
        members.sort(Comparator.comparing(Entity::getUUID));
        return members;
    }

    private void updateObservation() {
        ServerLevel level = (ServerLevel) this.level();
        List<WatcherEntity> members = groupMembers();

        ServerPlayer observer = null;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            for (WatcherEntity w : members) {
                if (isLookingAt(p, w)) {
                    observer = p;
                    break;
                }
            }
            if (observer != null) break;
        }

        if (observer != null) {
            crouchHistory.addLast(observer.isShiftKeyDown());
            boolean delayed = false;
            if (crouchHistory.size() > MIRROR_SAMPLES) delayed = crouchHistory.pollFirst();
            setCrouchPose(delayed);
        } else {
            crouchHistory.clear();
            setCrouchPose(false);
        }
        frozen = observer != null;
    }

    private void setCrouchPose(boolean crouch) {
        if (crouch && !this.hasPose(Pose.CROUCHING)) {
            this.setPose(Pose.CROUCHING);
        } else if (!crouch && this.hasPose(Pose.CROUCHING)) {
            this.setPose(Pose.STANDING);
        }
    }

    private void holdStill() {
        this.getNavigation().stop();
        this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 0.0D);
        Vec3 v = this.getDeltaMovement();
        this.setDeltaMovement(0.0D, v.y, 0.0D);
        this.setZza(0.0F);
        this.setXxa(0.0F);
    }

    private void steer() {
        List<WatcherEntity> members = groupMembers();
        WatcherEntity leader = members.get(0);

        if (leader == this) {
            Player target = resolveTarget();
            if (target == null) {
                this.getNavigation().stop();
                return;
            }
            if (this.distanceTo(target) > stopDistance) {
                this.getNavigation().moveTo(target.getX(), target.getY(), target.getZ(), 1.0D);
            } else {
                this.getNavigation().stop();
            }
        } else {
            double angle = members.indexOf(this) * 2.4D;
            Vec3 spot = leader.position().add(Math.cos(angle) * 3.5D, 0.0D, Math.sin(angle) * 3.5D);
            if (this.distanceToSqr(spot) > 4.0D) {
                this.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.05D);
            } else {
                this.getNavigation().stop();
            }
        }
    }

    private Player resolveTarget() {
        Level level = this.level();
        Player p = targetPlayer == null ? null : level.getPlayerByUUID(targetPlayer);
        if (p == null || p.isSpectator() || p.level() != level) {
            p = level.getNearestPlayer(this, 160.0D);
        }
        return p;
    }

    private void despawnIfStale() {
        Player nearest = this.level().getNearestPlayer(this, 200.0D);
        if (nearest == null || this.tickCount > Config.LIFETIME_SECONDS.get() * 20) {
            this.discard();
        }
    }

    /** True if the player's view cone contains the entity with an unobstructed line of sight. */
    public static boolean isLookingAt(Player player, Entity entity) {
        Vec3 to = entity.getEyePosition().subtract(player.getEyePosition());
        double dist = to.length();
        if (dist > 128.0D) return false;
        if (dist < 1.0E-3D) return true;
        double cos = Math.cos(Math.toRadians(Config.WATCH_CONE_DEGREES.get()));
        if (player.getViewVector(1.0F).dot(to.scale(1.0D / dist)) < cos) return false;
        return player.hasLineOfSight(entity);
    }

    // ---------- presence ----------

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean isSilent() { return true; }
}
