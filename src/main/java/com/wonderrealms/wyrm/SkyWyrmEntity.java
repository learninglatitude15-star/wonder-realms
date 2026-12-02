package com.wonderrealms.wyrm;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import com.wonderrealms.WonderAdvancements;
import com.wonderrealms.overcloud.Overcloud;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Since 2.2: the Sky Wyrm, the storm serpent that coils round the Storm Spire, the final foe of the Overcloud. Its long
 * body of {@link WyrmSegmentEntity segments} follows the path its head flies, every one of them a target. It circles the
 * spire, dives to bite, spits {@link StormOrbEntity storm orbs}, and once badly hurt calls lightning down all round its
 * prey. Beaten, it drops the Wyrm Crown (wild dragons treat its wearer as their leader), Wyrm Scales and a Storm Eye,
 * and its altar goes dark.
 */
public class SkyWyrmEntity extends Monster implements GeoEntity {
	/** How big it is next to its model. */
	public static final double SCALE = 2.6;
	/** Its body: how many segments (the last the tail), which have legs, and how far apart they ride (at full size). */
	private static final int SEGMENTS = 13;
	private static final double SPACING = 2.7, NECK = 3.4;
	/** How far off it spots prey, how far its boss bar shows, and how far its prey may stray from the spire before it follows. */
	private static final int SIGHT = 72, BAR_RANGE = 112, LEASH = 48;
	/** Circling: round the spire, how far out, and how fast. */
	private static final double ORBIT_RADIUS = 22, CRUISE = 0.55, DIVE_SPEED = 1.15;
	private static final float BITE_DAMAGE = 12F, BODY_DAMAGE = 5F, BOLT_DAMAGE = 9F;
	private static final int DIVE_TICKS = 50, BOLT_DELAY = 30;
	/** With nobody to fight, it heals this often (ticks per half-heart). */
	private static final int REST_HEAL = 20;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");
	private static final RawAnimation BITE = RawAnimation.begin().thenPlay("attack.bite");
	private static final RawAnimation ROAR = RawAnimation.begin().thenPlay("attack.roar");

	private record Strike(Vec3 at, int when) {
	}

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final ServerBossEvent bossBar = new ServerBossEvent(UUID.randomUUID(), Component.translatable("entity.wonderrealms.sky_wyrm"),
		BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_12);
	private final List<WyrmSegmentEntity> segments = new ArrayList<>();
	/** Where its head has been, newest first: the body follows this path. */
	private final ArrayDeque<Vec3> trail = new ArrayDeque<>();
	private final List<Strike> strikes = new ArrayList<>();
	/** Its Storm Altar, at the top of the spire it guards (null for one summoned some other way). */
	private BlockPos lair;
	private double orbit;
	private int attackTimer = 80, diving, spitting, calm;
	private Vec3 diveDirection;

	public SkyWyrmEntity(EntityType<? extends SkyWyrmEntity> type, Level level) {
		super(type, level);
		this.refreshDimensions();
		this.setNoGravity(true);
		this.noPhysics = true;
		this.xpReward = 500;
		this.lookControl = new LookControl(this) {
			@Override
			protected boolean resetXRotOnTick() {
				return false; // it pitches as it flies
			}
		};
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 500.0)
			.add(Attributes.ARMOR, 12.0)
			.add(Attributes.ATTACK_DAMAGE, BITE_DAMAGE)
			.add(Attributes.FOLLOW_RANGE, SIGHT)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.FLYING_SPEED, 0.6)
			.add(Attributes.SCALE, SCALE);
	}

	@Override
	protected void registerGoals() {
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false,
			(target, level) -> this.distanceToSqr(target) < SIGHT * SIGHT));
	}

	/** Coils round the spire whose altar is at {@code altar}. */
	public void setLair(BlockPos altar) {
		this.lair = altar.immutable();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		if (this.lair != null) {
			output.putLong("lair", this.lair.asLong());
		}
		output.putDouble("orbit", this.orbit);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		long lair = input.getLongOr("lair", Long.MIN_VALUE);
		this.lair = lair == Long.MIN_VALUE ? null : BlockPos.of(lair);
		this.orbit = input.getDoubleOr("orbit", 0);
	}

	// ---- Hurt, and not hurt ---------------------------------------------------------------------------------

	@Override
	public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	/** It rides the storm: lightning can't hurt it, nor can it be suffocated or drowned in the spire it coils through. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (source.is(DamageTypes.LIGHTNING_BOLT) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN)) {
			return false;
		}
		return super.hurtServer(level, source, amount);
	}

	/** A blow to the body: it hurts, if a little less than one to the head. */
	boolean hurtThroughBody(ServerLevel level, DamageSource source, float amount) {
		return this.hurtServer(level, source, amount * 0.8F);
	}

	// ---- Every tick: the body follows the head --------------------------------------------------------------

	@Override
	public void tick() {
		super.tick();
		this.yBodyRot = this.getYRot();
		this.yHeadRot = this.getYRot();
		if (this.level() instanceof ServerLevel level && this.isAlive()) {
			this.recordTrail();
			this.layOutBody(level);
		}
	}

	private void recordTrail() {
		Vec3 now = this.position();
		if (this.trail.isEmpty()) {
			// Freshly come: its body stretches out straight behind it.
			Vec3 back = Vec3.directionFromRotation(0, this.getYRot()).scale(-0.5);
			this.trail.addFirst(now);
			for (int i = 1; i <= 80; i++) {
				this.trail.addLast(now.add(back.scale(i)));
			}
		}
		if (this.trail.peekFirst().distanceToSqr(now) > 0.04) {
			this.trail.addFirst(now);
		}
		while (this.trail.size() > 700) {
			this.trail.removeLast();
		}
	}

	/** How big each segment is: full size along most of the body, tapering to the tail. */
	private static double segmentScale(int i) {
		double t = i / (double) (SEGMENTS - 1);
		return SCALE * (t < 0.55 ? 1.0 : 1.0 - (t - 0.55) / 0.45 * 0.55);
	}

	private void layOutBody(ServerLevel level) {
		boolean whole = this.segments.size() == SEGMENTS;
		for (WyrmSegmentEntity segment : this.segments) {
			whole &= !segment.isRemoved();
		}
		if (!whole) {
			this.segments.forEach(Entity::discard);
			this.segments.clear();
			for (int i = 0; i < SEGMENTS; i++) {
				WyrmSegmentEntity segment = SkyWyrms.SEGMENT.create(level, EntitySpawnReason.TRIGGERED);
				if (segment == null) {
					return;
				}
				int kind = i == SEGMENTS - 1 ? 2 : i == 2 || i == 7 ? 1 : 0;
				segment.attach(this, kind, segmentScale(i));
				segment.snapTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), 0F);
				level.addFreshEntity(segment);
				this.segments.add(segment);
			}
		}
		// Walk back along the trail, dropping each segment where it belongs.
		Iterator<Vec3> path = this.trail.iterator();
		Vec3 from = this.position(), to = path.hasNext() ? path.next() : from;
		double walked = 0, want = NECK * SCALE / 2.6;
		Vec3 ahead = this.position();
		double headMiddle = this.getBbHeight() * 0.5;
		for (int i = 0; i < SEGMENTS; i++) {
			WyrmSegmentEntity segment = this.segments.get(i);
			double scale = segmentScale(i);
			if (i > 0) {
				want += SPACING * (segmentScale(i - 1) + scale) * 0.5 / 2.6;
			}
			while (walked + from.distanceTo(to) < want && path.hasNext()) {
				walked += from.distanceTo(to);
				from = to;
				to = path.next();
			}
			Vec3 point;
			double left = want - walked, step = from.distanceTo(to);
			if (step > 1.0E-4 && left <= step) {
				point = from.lerp(to, left / step);
			} else {
				Vec3 back = step > 1.0E-4 ? to.subtract(from).normalize() : Vec3.directionFromRotation(0, this.getYRot()).scale(-1);
				point = to.add(back.scale(Math.max(0, left - step)));
			}
			double middle = segment.getBbHeight() * 0.5;
			Vec3 at = point.add(0, headMiddle - middle, 0);
			Vec3 facing = ahead.subtract(at);
			float yaw = segment.getYRot(), pitch = segment.getXRot();
			if (facing.lengthSqr() > 1.0E-4) {
				yaw = (float) (Mth.atan2(facing.z, facing.x) * Mth.RAD_TO_DEG) - 90F;
				pitch = (float) -(Mth.atan2(facing.y, facing.horizontalDistance()) * Mth.RAD_TO_DEG);
			}
			segment.setPos(at.x, at.y, at.z);
			segment.setYRot(yaw);
			segment.setXRot(Mth.clamp(pitch, -70F, 70F));
			segment.yBodyRot = yaw;
			segment.yHeadRot = yaw;
			ahead = at;
		}
		// Anything that blunders into its coils is battered.
		if (this.tickCount % 5 == 0) {
			for (WyrmSegmentEntity segment : this.segments) {
				for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, segment.getBoundingBox(), this::isPrey)) {
					victim.hurtServer(level, this.damageSources().mobAttack(this), BODY_DAMAGE);
				}
			}
		}
	}

	/** Players, and anything carrying one (their dragons), unless they're in creative or watching. */
	private boolean isPrey(LivingEntity living) {
		if (living instanceof Player player) {
			return player.isAlive() && !player.isCreative() && !player.isSpectator();
		}
		return living.getControllingPassenger() instanceof Player rider && !rider.isCreative() && !rider.isSpectator();
	}

	@Override
	public void remove(RemovalReason reason) {
		super.remove(reason);
		this.segments.forEach(Entity::discard);
		this.segments.clear();
	}

	// ---- The hunt -------------------------------------------------------------------------------------------

	private boolean wounded() {
		return this.getHealth() < this.getMaxHealth() * 0.5F;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		this.bossBar.setProgress(this.getHealth() / this.getMaxHealth());
		if (this.tickCount % 10 == 0) {
			this.updateWatchers(level);
		}
		// Lightning it called down lands now.
		this.strikes.removeIf(strike -> {
			if (this.tickCount < strike.when()) {
				return false;
			}
			LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
			if (bolt != null) {
				bolt.setVisualOnly(true);
				bolt.snapTo(strike.at().x, strike.at().y, strike.at().z);
				level.addFreshEntity(bolt);
			}
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(strike.at(), strike.at()).inflate(3), this::isPrey)) {
				victim.hurtServer(level, this.damageSources().lightningBolt(), BOLT_DAMAGE);
			}
			return true;
		});
		LivingEntity target = this.getTarget();
		if (target == null || !target.isAlive() || target instanceof Player player && (player.isCreative() || player.isSpectator())) {
			this.diving = 0;
			this.spitting = 0;
			if (++this.calm % REST_HEAL == 0 && this.getHealth() < this.getMaxHealth()) {
				this.heal(1F); // it rests in the storm, and mends
			}
			return;
		}
		this.calm = 0;
		if (this.diving > 0) {
			this.diving--;
			if (this.getBoundingBox().inflate(1.5).intersects(target.getBoundingBox())) {
				// Bitten!
				target.hurtServer(level, this.damageSources().mobAttack(this), BITE_DAMAGE);
				Vec3 push = this.getDeltaMovement().multiply(1, 0, 1);
				push = push.lengthSqr() < 1.0E-4 ? Vec3.ZERO : push.normalize().scale(1.6);
				target.push(push.x, 0.7, push.z);
				target.needsSync = true;
				this.triggerAnim("attack", "bite");
				this.playSound(SoundEvents.ENDER_DRAGON_HURT, 3F, 0.5F);
				this.diving = 0;
			}
		} else if (--this.attackTimer <= 0) {
			int choice = this.random.nextInt(this.wounded() ? 3 : 2);
			if (choice == 0) {
				// A dive.
				this.diving = DIVE_TICKS;
				this.triggerAnim("attack", "roar");
				this.playSound(SoundEvents.ENDER_DRAGON_GROWL, 4F, 0.7F);
			} else if (choice == 1) {
				this.spitting = 31; // three storm orbs
			} else {
				// The storm answers: lightning all round its prey, after a crackle of warning.
				this.triggerAnim("attack", "roar");
				this.playSound(SoundEvents.ENDER_DRAGON_GROWL, 4F, 0.5F);
				for (int i = 0; i < 6; i++) {
					double angle = i * Math.PI / 3 + this.random.nextDouble() * 0.5;
					double out = i == 0 ? 0 : 3 + this.random.nextDouble() * 4;
					Vec3 at = target.position().add(Math.cos(angle) * out, 0, Math.sin(angle) * out);
					this.strikes.add(new Strike(at, this.tickCount + BOLT_DELAY + i * 4));
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.2, at.z, 40, 1, 0.1, 1, 0.05);
				}
			}
			this.attackTimer = (this.wounded() ? 60 : 100) + this.random.nextInt(60);
		}
		if (this.spitting > 0) {
			if (--this.spitting % 10 == 0) {
				Vec3 mouth = this.position().add(0, this.getBbHeight() * 0.5, 0).add(Vec3.directionFromRotation(this.getXRot(), this.getYRot()).scale(3));
				Vec3 aim = target.getEyePosition().subtract(mouth);
				StormOrbEntity orb = new StormOrbEntity(level, this, aim.normalize());
				orb.snapTo(mouth.x, mouth.y, mouth.z, this.getYRot(), this.getXRot());
				level.addFreshEntity(orb);
				this.playSound(SoundEvents.TRIDENT_THUNDER.value(), 2F, 1.6F);
				this.triggerAnim("attack", "bite");
			}
		}
	}

	@Override
	public void travel(Vec3 input) {
		if (this.level().isClientSide()) {
			this.calculateEntityAnimation(true);
			return;
		}
		LivingEntity target = this.getTarget();
		Vec3 wanted;
		double ease;
		if (this.diving > 0 && target != null) {
			wanted = this.toward(target.getEyePosition(), DIVE_SPEED);
			ease = 0.12;
		} else {
			// Round and round the spire (or, if its prey strays too far, round its prey), rising and falling as it goes.
			Vec3 center;
			Vec3 home = this.lair == null ? null : Vec3.atCenterOf(this.lair).add(0, 10, 0);
			if (target != null && (home == null || target.position().distanceTo(home) > LEASH)) {
				center = target.position().add(0, 12, 0);
			} else {
				center = home != null ? home : this.position();
			}
			this.orbit += this.wounded() ? 0.03 : 0.022;
			double radius = ORBIT_RADIUS + 6 * Math.sin(this.orbit * 0.7);
			Vec3 point = center.add(Math.cos(this.orbit) * radius, 7 * Math.sin(this.orbit * 1.3), Math.sin(this.orbit) * radius);
			wanted = this.toward(point, CRUISE * (this.wounded() ? 1.25 : 1));
			ease = 0.06;
		}
		Vec3 motion = this.getDeltaMovement().lerp(wanted, ease);
		this.setDeltaMovement(motion);
		this.move(MoverType.SELF, motion);
		if (motion.lengthSqr() > 1.0E-4) {
			float yaw = (float) (Mth.atan2(motion.z, motion.x) * Mth.RAD_TO_DEG) - 90F;
			float pitch = (float) -(Mth.atan2(motion.y, motion.horizontalDistance()) * Mth.RAD_TO_DEG);
			this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, this.diving > 0 ? 9F : 5F));
			this.setXRot(Mth.approach(this.getXRot(), Mth.clamp(pitch, -60F, 60F), 4F));
			this.yBodyRot = this.getYRot();
			this.yHeadRot = this.getYRot();
		}
		this.calculateEntityAnimation(true);
	}

	private Vec3 toward(Vec3 point, double speed) {
		Vec3 to = point.subtract(this.position());
		double length = to.length();
		return length < 1.0E-3 ? Vec3.ZERO : to.scale(Math.min(speed, length * 0.08) / length);
	}

	// ---- Boss bar, death and spoils -------------------------------------------------------------------------

	private void updateWatchers(ServerLevel level) {
		Set<ServerPlayer> near = new HashSet<>(level.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.distanceToSqr(this) < BAR_RANGE * BAR_RANGE));
		for (ServerPlayer player : List.copyOf(this.bossBar.getPlayers())) {
			if (!near.contains(player)) {
				this.bossBar.removePlayer(player);
			}
		}
		for (ServerPlayer player : near) {
			if (!this.bossBar.getPlayers().contains(player)) {
				this.bossBar.addPlayer(player);
				WonderAdvancements.award(player, "wyrm_awakened");
			}
		}
	}

	/** It rises from the storm: a roar, and lightning all about. */
	void rise(ServerLevel level) {
		this.triggerAnim("attack", "roar");
		this.playSound(SoundEvents.ENDER_DRAGON_GROWL, 6F, 0.5F);
		for (int i = 0; i < 4; i++) {
			LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
			if (bolt != null) {
				bolt.setVisualOnly(true);
				bolt.snapTo(this.getX() + this.random.nextGaussian() * 8, this.getY() - 10, this.getZ() + this.random.nextGaussian() * 8);
				level.addFreshEntity(bolt);
			}
		}
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		this.bossBar.removePlayer(player);
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (this.level() instanceof ServerLevel level) {
			for (ServerPlayer player : List.copyOf(this.bossBar.getPlayers())) {
				WonderAdvancements.award(player, "wyrmslayer");
				player.sendSystemMessage(Component.translatable("message.wonderrealms.wyrm_defeated").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
			}
			if (this.lair != null && level.getBlockEntity(this.lair) instanceof StormAltarBlockEntity altar) {
				altar.calm(level);
			}
			for (WyrmSegmentEntity segment : this.segments) {
				level.sendParticles(ParticleTypes.EXPLOSION, segment.getX(), segment.getY() + segment.getBbHeight() * 0.5, segment.getZ(), 2, 0.5, 0.5, 0.5, 0);
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, segment.getX(), segment.getY() + segment.getBbHeight() * 0.5, segment.getZ(), 30, 1, 1, 1, 0.3);
			}
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 8F, 0.6F);
		}
		this.bossBar.removeAllPlayers();
	}

	/** The Wyrm Crown, a heap of Wyrm Scales, a Storm Eye, and diamonds. */
	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
		super.dropCustomDeathLoot(level, source, killedByPlayer);
		this.spawnAtLocation(level, new ItemStack(SkyWyrms.WYRM_CROWN));
		this.spawnAtLocation(level, new ItemStack(SkyWyrms.WYRM_SCALE, 8 + this.random.nextInt(5)));
		this.spawnAtLocation(level, new ItemStack(Overcloud.STORM_EYE));
		this.spawnAtLocation(level, new ItemStack(Items.DIAMOND, 4 + this.random.nextInt(5)));
	}

	// ---- Sounds and animation -------------------------------------------------------------------------------

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.ENDER_DRAGON_AMBIENT;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 160;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ENDER_DRAGON_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.ENDER_DRAGON_DEATH;
	}

	@Override
	protected float getSoundVolume() {
		return 4F;
	}

	@Override
	public float getVoicePitch() {
		return Mth.randomBetween(this.random, 0.55F, 0.7F);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<SkyWyrmEntity>("main", 0, test -> test.setAndContinue(IDLE)));
		controllers.add(new AnimationController<SkyWyrmEntity>("attack", 2, test -> com.geckolib.animation.object.PlayState.STOP)
			.triggerableAnim("bite", BITE)
			.triggerableAnim("roar", ROAR));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.cache;
	}
}
