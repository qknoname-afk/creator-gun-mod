package com.tacz.fabric.projectile;

import com.tacz.fabric.registration.TaczRegistries;
import com.tacz.fabric.weapon.WeaponDefinition;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * High-velocity kinetic bullet entity reconstructing TACZ's EntityKineticBullet for Fabric 26.4.
 * Performs swept per-tick raycasts against blocks and entities, applies gravity & air drag,
 * calculates distance-damage falloff, headshot multipliers, armor penetration, and piercing.
 */
public class KineticBulletEntity extends Projectile {
    private float baseDamage = 8.0f;
    private float gravity = 0.15f;
    private float friction = 0.02f;
    private float armorIgnore = 0.20f;
    private float headshotMultiplier = 1.5f;
    private int pierceRemaining = 1;
    private int maxLifeTicks = 120;
    private float distanceTraveled = 0.0f;
    private List<WeaponDefinition.DistanceDamageTier> damageTiers = Collections.emptyList();
    private final Set<Integer> piercedEntities = new HashSet<>();

    public KineticBulletEntity(EntityType<? extends KineticBulletEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void configure(
            LivingEntity shooter,
            Vec3 origin,
            Vec3 velocityPerTick,
            float damage,
            float gravity,
            float friction,
            float armorIgnore,
            float headshotMultiplier,
            int pierceCount,
            List<WeaponDefinition.DistanceDamageTier> damageTiers
    ) {
        this.setOwner(shooter);
        this.setPos(origin.x, origin.y, origin.z);
        this.setDeltaMovement(velocityPerTick);
        this.baseDamage = damage;
        this.gravity = gravity;
        this.friction = friction;
        this.armorIgnore = armorIgnore;
        this.headshotMultiplier = headshotMultiplier;
        this.pierceRemaining = Math.max(1, pierceCount);
        this.damageTiers = damageTiers != null ? damageTiers : Collections.emptyList();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount >= maxLifeTicks) {
            this.discard();
            return;
        }

        Vec3 pos = this.position();
        Vec3 vel = this.getDeltaMovement();
        Vec3 nextPos = pos.add(vel);

        // Swept block raycast
        BlockHitResult blockHit = this.level().clip(new ClipContext(
                pos, nextPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this
        ));
        Vec3 entityCheckEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : nextPos;

        // Swept entity raycast
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                this.level(),
                this,
                pos,
                entityCheckEnd,
                this.getBoundingBox().expandTowards(vel).inflate(0.35),
                e -> this.canHitEntity(e) && !piercedEntities.contains(e.getId())
        );

        if (entityHit != null) {
            onHitLiving(entityHit);
            if (pierceRemaining <= 0) {
                this.discard();
                return;
            }
        }

        if (blockHit.getType() != HitResult.Type.MISS) {
            if (this.level() instanceof ServerLevel sl) {
                Vec3 loc = blockHit.getLocation();
                sl.sendParticles(ParticleTypes.CRIT, loc.x, loc.y, loc.z, 3, 0.05, 0.05, 0.05, 0.05);
                if (sl.getBlockState(blockHit.getBlockPos()).is(TaczRegistries.TARGET_BLOCK)
                        && this.getOwner() instanceof ServerPlayer shooter) {
                    float distDmg = BallisticsMath.computeDistanceDamage(baseDamage, distanceTraveled, damageTiers);
                    shooter.sendOverlayMessage(Component.literal(String.format(
                            "TARGET HIT | Dist: %.1f m | Damage: %.1f", distanceTraveled, distDmg
                    )));
                    sl.playSound(null, blockHit.getBlockPos(), TaczRegistries.SOUND_HEADSHOT, SoundSource.BLOCKS, 1.0f, 1.2f);
                }
            }
            this.discard();
            return;
        }

        distanceTraveled += (float) vel.length();
        this.setPos(nextPos.x, nextPos.y, nextPos.z);

        // Apply air friction & bullet drop
        double drag = Math.max(0.5, 1.0 - friction);
        this.setDeltaMovement(vel.x * drag, vel.y * drag - (gravity * 0.05), vel.z * drag);
    }

    private void onHitLiving(EntityHitResult hit) {
        Entity target = hit.getEntity();
        piercedEntities.add(target.getId());
        pierceRemaining--;

        if (this.level() instanceof ServerLevel serverLevel && target instanceof LivingEntity living) {
            double hitY = hit.getLocation().y;
            double headThreshold = target.getY() + target.getBbHeight() * 0.75;
            boolean isHeadshot = hitY >= headThreshold;

            float distDmg = BallisticsMath.computeDistanceDamage(baseDamage, distanceTraveled, damageTiers);
            float finalDmg = BallisticsMath.computeFinalDamage(
                    distDmg, isHeadshot, headshotMultiplier, living.getArmorValue(), armorIgnore
            );

            Entity owner = this.getOwner();
            DamageSource src = owner instanceof LivingEntity lo
                    ? this.damageSources().mobProjectile(this, lo)
                    : this.damageSources().generic();

            living.hurtServer(serverLevel, src, finalDmg);

            if (isHeadshot) {
                serverLevel.sendParticles(ParticleTypes.ENCHANTED_HIT, hit.getLocation().x, hitY, hit.getLocation().z, 6, 0.1, 0.1, 0.1, 0.1);
                if (owner instanceof ServerPlayer sp) {
                    serverLevel.playSound(null, sp.blockPosition(), TaczRegistries.SOUND_HEADSHOT, SoundSource.PLAYERS, 0.9f, 1.0f);
                }
            } else {
                serverLevel.sendParticles(ParticleTypes.DAMAGE_INDICATOR, hit.getLocation().x, hitY, hit.getLocation().z, 2, 0.05, 0.05, 0.05, 0.05);
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.baseDamage = input.getFloatOr("Damage", 8.0f);
        this.distanceTraveled = input.getFloatOr("Distance", 0.0f);
        this.pierceRemaining = input.getIntOr("Pierce", 1);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putFloat("Damage", baseDamage);
        output.putFloat("Distance", distanceTraveled);
        output.putInt("Pierce", pierceRemaining);
    }
}
