package com.wonderrealms.wyrm;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * One length of the Sky Wyrm's body (see {@link SkyWyrmEntity}, which places every segment along the path its head has
 * flown, each tick). Blows that land on it hurt the Wyrm itself. It's never saved: the head grows its body back when it
 * loads. Some segments carry a pair of clawed legs, and the last is the tail with its lightning fin.
 */
public class WyrmSegmentEntity extends Mob implements GeoEntity {
	/** 0 a plain length of body, 1 one with legs, 2 the tail. */
	private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(WyrmSegmentEntity.class, EntityDataSerializers.BYTE);
	private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("move.swim");

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private SkyWyrmEntity head;

	public WyrmSegmentEntity(EntityType<? extends WyrmSegmentEntity> type, Level level) {
		super(type, level);
		this.refreshDimensions();
		this.setNoGravity(true);
		this.noPhysics = true;
		this.setNoAi(true);
		this.setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 1000.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.SCALE, SkyWyrmEntity.SCALE);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(KIND, (byte) 0);
	}

	public int kind() {
		return this.entityData.get(KIND);
	}

	void attach(SkyWyrmEntity head, int kind, double scale) {
		this.head = head;
		this.entityData.set(KIND, (byte) kind);
		this.getAttribute(Attributes.SCALE).setBaseValue(scale);
	}

	SkyWyrmEntity head() {
		return this.head;
	}

	@Override
	public void tick() {
		super.tick();
		this.yBodyRot = this.getYRot();
		this.yHeadRot = this.getYRot();
		if (!this.level().isClientSide() && (this.head == null || this.head.isRemoved())) {
			this.discard(); // a body without its head
		}
	}

	/** The head lays it out; it's never saved on its own. */
	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	/** A blow to the body hurts the Wyrm. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return this.head != null && this.head.isAlive() && this.head.hurtThroughBody(level, source, amount);
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(Entity entity) {
	}

	@Override
	public void push(double x, double y, double z) {
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<WyrmSegmentEntity>("main", 0, test -> test.setAndContinue(SWIM)));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.cache;
	}
}
