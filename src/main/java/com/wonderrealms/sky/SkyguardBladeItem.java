package com.wonderrealms.sky;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Since 2.2: the Skyguard Blade, sword of the Sky Kingdom's guard, found in its ruins. Every blow lifts the foe on a gust
 * of sky wind, and one in four calls down a bolt of lightning on it.
 */
public class SkyguardBladeItem extends Item {
	public SkyguardBladeItem(Properties properties) {
		super(properties);
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		super.hurtEnemy(stack, target, attacker);
		if (!(attacker.level() instanceof ServerLevel level) || !target.isAlive()) {
			return;
		}
		target.push(0, 0.3, 0);
		target.needsSync = true;
		level.sendParticles(ParticleTypes.GUST, target.getX(), target.getY() + 0.2, target.getZ(), 1, 0, 0, 0, 0);
		if (attacker.getRandom().nextInt(4) == 0) {
			LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
			if (bolt != null) {
				bolt.setVisualOnly(true);
				bolt.snapTo(target.getX(), target.getY(), target.getZ());
				level.addFreshEntity(bolt);
			}
			target.setInvulnerableTime(0);
			target.hurtServer(level, level.damageSources().lightningBolt(), 5F);
		}
	}
}
