package com.wonderrealms.wyrm;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A crackling ball of storm the Sky Wyrm spits: it bursts in a bolt of lightning, and leaves what it hits slowed. Never sets fires. */
public class StormOrbEntity extends Fireball {
	private static final float DAMAGE = 7F;

	public StormOrbEntity(EntityType<? extends StormOrbEntity> type, Level level) {
		super(type, level);
	}

	public StormOrbEntity(Level level, LivingEntity owner, Vec3 direction) {
		super(SkyWyrms.STORM_ORB, owner, direction, level);
		this.setItem(new ItemStack(SkyWyrms.STORM_ORB_ITEM));
	}

	@Override
	protected boolean shouldBurn() {
		return false;
	}

	@Override
	protected ParticleOptions getTrailParticle() {
		return ParticleTypes.ELECTRIC_SPARK;
	}

	@Override
	protected boolean canHitEntity(Entity entity) {
		return super.canHitEntity(entity) && !(entity instanceof WyrmSegmentEntity) && !(entity instanceof SkyWyrmEntity);
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		super.onHitEntity(hit);
		if (this.level() instanceof ServerLevel level && hit.getEntity() instanceof LivingEntity target) {
			target.hurtServer(level, this.damageSources().lightningBolt(), DAMAGE);
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), this.getOwner());
		}
	}

	@Override
	protected void onHit(HitResult hit) {
		super.onHit(hit);
		if (this.level() instanceof ServerLevel level) {
			LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
			if (bolt != null) {
				bolt.setVisualOnly(true);
				bolt.snapTo(hit.getLocation().x, hit.getLocation().y, hit.getLocation().z);
				level.addFreshEntity(bolt);
			}
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, hit.getLocation().x, hit.getLocation().y, hit.getLocation().z, 40, 0.6, 0.6, 0.6, 0.3);
			this.discard();
		}
	}
}
