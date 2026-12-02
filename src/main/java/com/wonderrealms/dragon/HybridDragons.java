package com.wonderrealms.dragon;

import com.mojang.math.Transformation;
import com.wonderrealms.mixin.BlockDisplayAccessor;
import com.wonderrealms.mixin.DisplayAccessor;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The ten hybrids of 2.2, never found wild: two tamed dragons of the right kinds, fed and in love, sometimes lay one's egg.
 * Which pairs make which, and the hybrids' breaths, gifts to their riders and powers (among them the Geode dragon's Ore
 * Sight, which lights every ore near up through the rock).
 */
public final class HybridDragons {
	/** One egg in this many laid by a hybrid pair is the hybrid's; the rest are one parent's or the other's. */
	private static final int HYBRID_ODDS = 3;
	/** Ore Sight: how far it reaches, how many ores it lights at most, and for how long. */
	private static final int ORE_SIGHT_RADIUS = 14, ORE_SIGHT_MAX = 72, ORE_SIGHT_TICKS = 20 * 20;
	private static final String ORE_SIGHT_TAG = "wonderrealms_ore_sight";
	/** A Nectar dragon's Healing Bloom reaches friends this far off. */
	private static final double BLOOM_RANGE = 12;

	private record OreGlow(Display.BlockDisplay display, long until) {
	}

	private static final List<OreGlow> GLOWS = new ArrayList<>();

	private HybridDragons() {
	}

	// ---- Breeding -------------------------------------------------------------------------------------------

	/** The kind of egg two parents lay together: now and then their hybrid (if they have one), otherwise one parent's kind. */
	public static DragonElement offspring(DragonElement a, DragonElement b, RandomSource random) {
		if (a == b) {
			return a;
		}
		DragonElement hybrid = hybridOf(a, b);
		if (hybrid != null && random.nextInt(HYBRID_ODDS) == 0) {
			return hybrid;
		}
		return random.nextBoolean() ? a : b;
	}

	/** The hybrid a pair of kinds can have, or null if they have none. */
	public static DragonElement hybridOf(DragonElement a, DragonElement b) {
		for (DragonElement hybrid : DragonElement.HYBRIDS) {
			DragonElement[] parents = hybrid.parents();
			if (parents[0] == a && parents[1] == b || parents[0] == b && parents[1] == a) {
				return hybrid;
			}
		}
		return null;
	}

	// ---- Breath ---------------------------------------------------------------------------------------------

	static float breathDamageScale(DragonElement element) {
		return switch (element) {
			case PLASMA -> 1.25F;
			case OBSIDIAN, GALAXY -> 1.15F;
			default -> 1F;
		};
	}

	static void breathHit(DragonEntity dragon, ServerLevel level, LivingEntity target, Vec3 dir) {
		switch (dragon.breathElement()) {
			case STEAM -> { // scalding steam
				effect(target, dragon, MobEffects.BLINDNESS, 40, 0);
				effect(target, dragon, MobEffects.SLOWNESS, 30, 0);
			}
			case OBSIDIAN -> { // molten glass that sets as it lands
				target.igniteForSeconds(3);
				effect(target, dragon, MobEffects.SLOWNESS, 60, 1);
			}
			case TYPHOON -> { // driving rain that bowls them over
				target.push(dir.x * 1.1, 0.3, dir.z * 1.1);
				target.needsSync = true;
				target.clearFire();
			}
			case PLASMA -> {
				target.igniteForSeconds(3);
				if (dragon.getRandom().nextInt(6) == 0) {
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 20,
						0.3, 0.5, 0.3, 0.2);
					dragon.powerHit(level, target, dragon.damageSources().lightningBolt(), 3F);
				}
			}
			case TWILIGHT -> { // dusk light: the undead burn, the living are dazzled
				if (DragonKinds.undead(target)) {
					target.igniteForSeconds(5);
				} else {
					effect(target, dragon, MobEffects.BLINDNESS, 40, 0);
				}
			}
			case GEODE -> { // crystal grit that sticks and glitters
				effect(target, dragon, MobEffects.GLOWING, 120, 0);
				effect(target, dragon, MobEffects.SLOWNESS, 30, 0);
			}
			case GALAXY -> { // starlight that draws them in, and lights them up
				Vec3 in = dragon.position().subtract(target.position()).multiply(1, 0, 1);
				if (in.lengthSqr() > 1.0E-4) {
					in = in.normalize();
					target.push(in.x * 0.5, 0.1, in.z * 0.5);
					target.needsSync = true;
				}
				effect(target, dragon, MobEffects.GLOWING, 80, 0);
			}
			case WRAITH -> { // it feeds on what it withers
				effect(target, dragon, MobEffects.WITHER, 60, 0);
				dragon.heal(0.5F);
			}
			case BRAMBLE -> { // thorny spores: poisoned, and caught fast
				if (!DragonKinds.undead(target)) {
					effect(target, dragon, MobEffects.POISON, 60, 0);
				}
				effect(target, dragon, MobEffects.SLOWNESS, 40, 2);
			}
			case NECTAR -> { // too sweet to fight through
				effect(target, dragon, MobEffects.SLOWNESS, 60, 0);
				if (target instanceof Mob mob && dragon.getRandom().nextInt(3) == 0) {
					mob.setTarget(null);
				}
			}
			default -> {
			}
		}
	}

	// ---- Gifts ----------------------------------------------------------------------------------------------

	/** What riding each hybrid does for its rider (topped up every second). Some work when blows land: see {@link #registerEvents}. */
	static void gift(DragonEntity dragon, ServerLevel level, Player rider) {
		switch (dragon.element()) {
			case STEAM -> { // neither fire nor frost can touch them
				gift(rider, dragon, MobEffects.FIRE_RESISTANCE, 0);
				rider.setTicksFrozen(0);
			}
			case OBSIDIAN -> {
				gift(rider, dragon, MobEffects.FIRE_RESISTANCE, 0);
				gift(rider, dragon, MobEffects.RESISTANCE, 0);
			}
			case TYPHOON -> {
				gift(rider, dragon, MobEffects.DOLPHINS_GRACE, 0);
				gift(rider, dragon, MobEffects.WATER_BREATHING, 0);
			}
			case PLASMA -> gift(rider, dragon, MobEffects.FIRE_RESISTANCE, 0);
			case TWILIGHT -> { // golden hearts by day, night eyes by night
				if (level.isBrightOutside()) {
					gift(rider, dragon, MobEffects.ABSORPTION, 0);
				} else {
					gift(rider, dragon, MobEffects.NIGHT_VISION, 0, 300);
				}
			}
			case GEODE -> gift(rider, dragon, MobEffects.HASTE, 1);
			case GALAXY -> {
				gift(rider, dragon, MobEffects.SLOW_FALLING, 0);
				gift(rider, dragon, MobEffects.LUCK, 0);
			}
			case WRAITH -> gift(rider, dragon, MobEffects.NIGHT_VISION, 0, 300);
			case NECTAR -> gift(rider, dragon, MobEffects.REGENERATION, 0);
			default -> {
			}
		}
	}

	private static void gift(Player rider, DragonEntity dragon, Holder<MobEffect> effect, int amplifier) {
		gift(rider, dragon, effect, amplifier, 60);
	}

	private static void gift(Player rider, DragonEntity dragon, Holder<MobEffect> effect, int amplifier, int ticks) {
		rider.addEffect(new MobEffectInstance(effect, ticks, amplifier, true, false, true), dragon);
	}

	/** Creatures that leave a rider alone: bees a Nectar dragon's, vexes and phantoms a Wraith's. */
	static boolean ignores(Mob mob, DragonEntity mount) {
		EntityType<?> type = mob.getType();
		return switch (mount.element()) {
			case NECTAR -> type == EntityTypes.BEE;
			case WRAITH -> type == EntityTypes.VEX || type == EntityTypes.PHANTOM;
			default -> false;
		};
	}

	/**
	 * Gifts that work when blows land: a Wraith dragon's rider heals with each, a Plasma's sets foes alight. And when its
	 * rider is hit, a Bramble dragon's thorns prick and poison the attacker. Also keeps Ore Sight's lights in check.
	 */
	static void registerEvents() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, base, taken, blocked) -> {
			if (blocked || taken <= 0F || !(victim.level() instanceof ServerLevel level)) {
				return;
			}
			if (source.getEntity() instanceof Player rider && rider != victim && rider.getVehicle() instanceof DragonEntity mount) {
				switch (mount.element()) {
					case WRAITH -> rider.heal(1.5F);
					case PLASMA -> victim.igniteForSeconds(3);
					default -> {
					}
				}
			}
			if (victim instanceof Player rider && rider.getVehicle() instanceof DragonEntity mount && mount.element() == DragonElement.BRAMBLE
					&& source.getEntity() instanceof LivingEntity attacker && attacker != rider && attacker != mount) {
				attacker.hurtServer(level, rider.damageSources().thorns(rider), 2F);
				if (!DragonKinds.undead(attacker)) {
					effect(attacker, rider, MobEffects.POISON, 60, 0);
				}
			}
		});
		// Ore Sight's lights go out when their time's up; any left behind in a saved world go out as soon as they load.
		ServerTickEvents.END_SERVER_TICK.register(server -> GLOWS.removeIf(glow -> {
			if (glow.display.isAlive() && glow.display.level().getGameTime() < glow.until) {
				return false;
			}
			glow.display.discard();
			return true;
		}));
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Display.BlockDisplay display && display.entityTags().contains(ORE_SIGHT_TAG)
					&& GLOWS.stream().noneMatch(glow -> glow.display == display)) {
				display.discard();
			}
		});
	}

	// ---- Every tick -----------------------------------------------------------------------------------------

	static void tick(DragonEntity dragon, ServerLevel level) {
		if (dragon.tickCount % 30 != 0) {
			return;
		}
		ParticleOptions trail = switch (dragon.element()) {
			case STEAM -> ParticleTypes.WHITE_SMOKE;
			case OBSIDIAN -> ParticleTypes.DRIPPING_OBSIDIAN_TEAR;
			case TYPHOON -> ParticleTypes.FALLING_WATER;
			case PLASMA -> ParticleTypes.ELECTRIC_SPARK;
			case TWILIGHT -> ParticleTypes.END_ROD;
			case GEODE -> ParticleTypes.WAX_ON;
			case GALAXY -> ParticleTypes.REVERSE_PORTAL;
			case WRAITH -> ParticleTypes.SOUL;
			case BRAMBLE -> ParticleTypes.FALLING_SPORE_BLOSSOM;
			case NECTAR -> ParticleTypes.FALLING_NECTAR;
			default -> null;
		};
		if (trail != null) {
			level.sendParticles(trail, dragon.getX(), dragon.getY() + dragon.getBbHeight() * 0.7, dragon.getZ(), 1,
				dragon.getBbWidth() * 0.4, dragon.getBbHeight() * 0.3, dragon.getBbWidth() * 0.4, 0.01);
		}
	}

	// ---- Powers ---------------------------------------------------------------------------------------------

	/** The power key, for the hybrids (see {@link DragonEntity#usePower}). {@code foes} are already chosen. */
	static void power(DragonEntity dragon, ServerLevel level, Player rider, List<LivingEntity> foes) {
		double x = dragon.getX(), y = dragon.getY() + dragon.getBbHeight() * 0.5, z = dragon.getZ();
		switch (dragon.element()) {
			case STEAM -> { // Steam Cloud: a great hissing cloud that scalds and blinds every foe, and hides the riders
				burst(level, dragon, ParticleTypes.CLOUD, 400, SoundEvents.FIRE_EXTINGUISH, 0.5F);
				level.sendParticles(ParticleTypes.WHITE_SMOKE, x, y, z, 250, 5, 2, 5, 0.02);
				for (LivingEntity foe : foes) {
					dragon.powerHit(level, foe, dragon.damageSources().mobAttack(dragon), 4F);
					effect(foe, dragon, MobEffects.BLINDNESS, 120, 0);
					effect(foe, dragon, MobEffects.SLOWNESS, 100, 1);
					if (foe instanceof Mob mob) {
						mob.setTarget(null);
					}
				}
				for (Entity passenger : dragon.getPassengers()) {
					if (passenger instanceof LivingEntity living) {
						living.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0, false, false), dragon);
					}
				}
			}
			case OBSIDIAN -> { // Obsidian Skin: the dragon and its riders turn hard as obsidian, and every foe near is seared
				burst(level, dragon, ParticleTypes.DRIPPING_OBSIDIAN_TEAR, 200, SoundEvents.ANVIL_PLACE, 0.5F);
				level.sendParticles(ParticleTypes.LAVA, x, y, z, 40, 3, 1, 3, 0);
				friends(dragon, friend -> {
					friend.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 300, 2), dragon);
					friend.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0), dragon);
				});
				for (LivingEntity foe : foes) {
					away(dragon, foe, 0.8, 0.3);
					foe.igniteForSeconds(4);
					dragon.powerHit(level, foe, dragon.damageSources().mobAttack(dragon), 4F);
				}
			}
			case TYPHOON -> { // Waterspout: every foe swept up into a whirling column of water, and dropped
				burst(level, dragon, ParticleTypes.SPLASH, 400, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 0.7F);
				level.playSound(null, x, y, z, SoundEvents.TRIDENT_RIPTIDE_1.value(), SoundSource.NEUTRAL, 2F, 0.7F);
				for (LivingEntity foe : foes) {
					for (int i = 0; i < 8; i++) {
						level.sendParticles(ParticleTypes.SPLASH, foe.getX(), foe.getY() + i * 0.6, foe.getZ(), 12, 0.6, 0.2, 0.6, 0.1);
					}
					Vec3 out = foe.position().subtract(dragon.position()).multiply(1, 0, 1);
					out = out.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : out.normalize();
					foe.push(-out.z * 0.5, 1.3, out.x * 0.5); // up, and round
					foe.needsSync = true;
					foe.clearFire();
					dragon.powerHit(level, foe, dragon.damageSources().drown(), 4F);
				}
			}
			case PLASMA -> { // Plasma Nova: a blinding blast that hurls back, burns and shocks every foe
				level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 0, 0, 0, 0);
				level.sendParticles(dragon.element().breathParticle, x, y, z, 300, 5, 2, 5, 0.1);
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 200, 5, 2, 5, 0.3);
				level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 2F, 1.3F);
				for (LivingEntity foe : foes) {
					away(dragon, foe, 1.4, 0.5);
					foe.igniteForSeconds(6);
					dragon.powerHit(level, foe, dragon.damageSources().lightningBolt(), 7F);
				}
			}
			case TWILIGHT -> { // Day and Night: day turns to night, or night to day
				boolean nightFalls = level.isBrightOutside();
				Optional<Holder<WorldClock>> clock = level.dimensionType().defaultClock();
				if (clock.isEmpty()) {
					clock = level.getServer().overworld().dimensionType().defaultClock();
				}
				clock.ifPresent(c -> level.getServer().clockManager().moveToTimeMarker(c, nightFalls ? ClockTimeMarkers.NIGHT : ClockTimeMarkers.DAY));
				burst(level, dragon, dragon.element().breathParticle, 400, nightFalls ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.BEACON_ACTIVATE, 0.8F);
				level.sendParticles(ParticleTypes.END_ROD, x, y + 2, z, 80, 4, 3, 4, 0.05);
				for (LivingEntity foe : foes) {
					if (!nightFalls && DragonKinds.undead(foe)) {
						foe.igniteForSeconds(8); // the dawn they dread
					} else {
						effect(foe, dragon, MobEffects.BLINDNESS, 80, 0);
					}
				}
			}
			case GEODE -> { // Ore Sight: every ore near shines out through the rock for twenty seconds
				burst(level, dragon, dragon.element().breathParticle, 150, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2F);
				oreSight(level, dragon.blockPosition());
				for (LivingEntity foe : foes) {
					effect(foe, dragon, MobEffects.GLOWING, 200, 0);
				}
			}
			case GALAXY -> { // Meteor Shower: shooting stars streak down onto every foe
				level.playSound(null, x, y, z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.NEUTRAL, 2F, 0.6F);
				level.playSound(null, x, y, z, SoundEvents.ENDER_EYE_LAUNCH, SoundSource.NEUTRAL, 2F, 0.5F);
				for (LivingEntity foe : foes) {
					for (int i = 0; i < 14; i++) {
						double h = 14 - i;
						level.sendParticles(ParticleTypes.FIREWORK, foe.getX() + h * 0.35, foe.getY() + h, foe.getZ() + h * 0.2, 2, 0.1, 0.1, 0.1, 0);
						level.sendParticles(ParticleTypes.FLAME, foe.getX() + h * 0.35, foe.getY() + h, foe.getZ() + h * 0.2, 1, 0.05, 0.05, 0.05, 0);
					}
					level.sendParticles(ParticleTypes.EXPLOSION, foe.getX(), foe.getY() + 0.5, foe.getZ(), 1, 0, 0, 0, 0);
					dragon.powerHit(level, foe, dragon.damageSources().magic(), 6F);
					foe.igniteForSeconds(2);
					effect(foe, dragon, MobEffects.GLOWING, 160, 0);
				}
			}
			case WRAITH -> { // Soul Drain: life drawn out of every foe, to heal the dragon and its riders
				level.playSound(null, x, y, z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.NEUTRAL, 2F, 0.6F);
				level.playSound(null, x, y, z, SoundEvents.WITHER_AMBIENT, SoundSource.NEUTRAL, 1F, 1.4F);
				float drawn = 0F;
				for (LivingEntity foe : foes) {
					float before = foe.getHealth();
					dragon.powerHit(level, foe, dragon.damageSources().magic(), 5F);
					drawn += Math.max(0F, before - foe.getHealth());
					effect(foe, dragon, MobEffects.WITHER, 100, 0);
					Vec3 from = foe.position().add(0, foe.getBbHeight() * 0.5, 0), to = dragon.position().add(0, dragon.getBbHeight() * 0.5, 0);
					for (int i = 0; i <= 10; i++) {
						Vec3 at = from.lerp(to, i / 10.0);
						level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 1, 0.1, 0.1, 0.1, 0.01);
					}
				}
				float heal = Math.min(16F, 2F + drawn * 0.6F);
				friends(dragon, friend -> friend.heal(heal));
			}
			case BRAMBLE -> { // Thorn Snare: thorns burst from the ground and hold every foe fast
				burst(level, dragon, dragon.element().breathParticle, 200, SoundEvents.SWEET_BERRY_BUSH_BREAK, 0.6F);
				BlockParticleOption thorns = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SWEET_BERRY_BUSH.defaultBlockState());
				for (LivingEntity foe : foes) {
					level.sendParticles(thorns, foe.getX(), foe.getY() + 0.3, foe.getZ(), 30, 0.4, 0.3, 0.4, 0.05);
					dragon.powerHit(level, foe, dragon.damageSources().thorns(dragon), 3F);
					effect(foe, dragon, MobEffects.SLOWNESS, 120, 5);
					if (!DragonKinds.undead(foe)) {
						effect(foe, dragon, MobEffects.POISON, 100, 1);
					}
					foe.setDeltaMovement(0, Math.min(0, foe.getDeltaMovement().y), 0);
					foe.needsSync = true;
				}
			}
			case NECTAR -> { // Healing Bloom: every friend near is healed, and every foe soothed
				burst(level, dragon, dragon.element().breathParticle, 250, SoundEvents.BEE_POLLINATE, 1.2F);
				level.sendParticles(ParticleTypes.HEART, x, y + 1, z, 20, 3, 1, 3, 0);
				level.sendParticles(ParticleTypes.FALLING_NECTAR, x, y + 2, z, 80, 4, 1, 4, 0);
				for (LivingEntity friend : level.getEntitiesOfClass(LivingEntity.class, dragon.getBoundingBox().inflate(BLOOM_RANGE),
						living -> living.isAlive() && isFriend(dragon, rider, living))) {
					friend.heal(10F);
					friend.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1), dragon);
					level.sendParticles(ParticleTypes.HEART, friend.getX(), friend.getY() + friend.getBbHeight() + 0.3, friend.getZ(), 3, 0.3, 0.2, 0.3, 0);
				}
				for (LivingEntity foe : foes) {
					effect(foe, dragon, MobEffects.SLOWNESS, 100, 1);
					if (foe instanceof Mob mob) {
						mob.setTarget(null);
					}
				}
			}
			default -> {
			}
		}
	}

	/** The dragon itself, its riders, players, and the rider's own tamed animals (dragons among them). */
	private static boolean isFriend(DragonEntity dragon, Player rider, LivingEntity living) {
		return living == dragon || dragon.hasPassenger(living) || living instanceof Player
			|| living instanceof TamableAnimal pet && pet.isTame() && pet.isOwnedBy(rider);
	}

	/**
	 * Ore Sight: a glowing copy of every ore near (the nearest few dozen), tucked just inside the ore itself, so that its
	 * outline shows through the rock, coloured by what it is. They go out after twenty seconds.
	 */
	private static void oreSight(ServerLevel level, BlockPos center) {
		List<BlockPos> ores = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-ORE_SIGHT_RADIUS, -ORE_SIGHT_RADIUS, -ORE_SIGHT_RADIUS),
				center.offset(ORE_SIGHT_RADIUS, ORE_SIGHT_RADIUS, ORE_SIGHT_RADIUS))) {
			if (level.getBlockState(pos).is(ConventionalBlockTags.ORES)) {
				ores.add(pos.immutable());
			}
		}
		ores.sort(Comparator.comparingDouble(pos -> pos.distSqr(center)));
		long until = level.getGameTime() + ORE_SIGHT_TICKS;
		Transformation inset = new Transformation(new Vector3f(0.01F), new Quaternionf(), new Vector3f(0.98F), new Quaternionf());
		for (BlockPos pos : ores.subList(0, Math.min(ores.size(), ORE_SIGHT_MAX))) {
			Display.BlockDisplay display = EntityTypes.BLOCK_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
			if (display == null) {
				continue;
			}
			BlockState state = level.getBlockState(pos);
			((BlockDisplayAccessor) display).wonderrealms$setBlockState(state);
			((DisplayAccessor) display).wonderrealms$setTransformation(inset);
			((DisplayAccessor) display).wonderrealms$setGlowColorOverride(glowColor(state));
			display.setGlowingTag(true);
			display.addTag(ORE_SIGHT_TAG);
			display.snapTo(pos.getX(), pos.getY(), pos.getZ(), 0F, 0F);
			GLOWS.add(new OreGlow(display, until)); // before it's added, so the load check knows it
			level.addFreshEntity(display);
		}
	}

	private static int glowColor(BlockState state) {
		if (state.is(ConventionalBlockTags.DIAMOND_ORES)) {
			return 0x5CE8FF;
		} else if (state.is(ConventionalBlockTags.EMERALD_ORES)) {
			return 0x40F070;
		} else if (state.is(ConventionalBlockTags.GOLD_ORES)) {
			return 0xFFD040;
		} else if (state.is(ConventionalBlockTags.IRON_ORES)) {
			return 0xE8C0A0;
		} else if (state.is(ConventionalBlockTags.COPPER_ORES)) {
			return 0xF08040;
		} else if (state.is(ConventionalBlockTags.REDSTONE_ORES)) {
			return 0xFF3030;
		} else if (state.is(ConventionalBlockTags.LAPIS_ORES)) {
			return 0x3060FF;
		} else if (state.is(ConventionalBlockTags.COAL_ORES)) {
			return 0x808080;
		} else if (state.is(ConventionalBlockTags.NETHERITE_SCRAP_ORES)) {
			return 0xB0705A;
		}
		return 0xFFFFFF;
	}

	// ---- Helpers --------------------------------------------------------------------------------------------

	private static void effect(LivingEntity target, Entity from, Holder<MobEffect> effect, int ticks, int amplifier) {
		target.addEffect(new MobEffectInstance(effect, ticks, amplifier), from);
	}

	/** Particles bursting out all round the dragon, and a sound. */
	private static void burst(ServerLevel level, DragonEntity dragon, ParticleOptions particle, int count, SoundEvent sound, float pitch) {
		double y = dragon.getY() + dragon.getBbHeight() * 0.5;
		level.sendParticles(particle, dragon.getX(), y, dragon.getZ(), count, 4, 1.5, 4, 0.05);
		level.playSound(null, dragon.getX(), y, dragon.getZ(), sound, SoundSource.NEUTRAL, 2F, pitch);
	}

	/** The dragon and everyone riding it. */
	private static void friends(DragonEntity dragon, java.util.function.Consumer<LivingEntity> action) {
		action.accept(dragon);
		for (Entity passenger : dragon.getPassengers()) {
			if (passenger instanceof LivingEntity living) {
				action.accept(living);
			}
		}
	}

	/** Knocks a foe away from the dragon. */
	private static void away(DragonEntity dragon, LivingEntity foe, double strength, double lift) {
		Vec3 out = foe.position().subtract(dragon.position()).multiply(1, 0, 1);
		out = out.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : out.normalize();
		foe.push(out.x * strength, lift, out.z * strength);
		foe.needsSync = true;
	}
}
