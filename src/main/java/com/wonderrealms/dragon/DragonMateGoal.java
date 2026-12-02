package com.wonderrealms.dragon;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Since 2.2: a tamed dragon in love goes looking for its mate. Once the two are close, {@link DragonEntity#tick} has them
 * lay an egg together (even if they're sitting, so two waiting dragons can simply be fed side by side).
 */
final class DragonMateGoal extends Goal {
	private static final double SEARCH = 16;

	private final DragonEntity dragon;
	private DragonEntity partner;

	DragonMateGoal(DragonEntity dragon) {
		this.dragon = dragon;
		this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (!this.dragon.isInLove() || this.dragon.isOrderedToSit() || this.dragon.isVehicle()) {
			return false;
		}
		this.partner = this.dragon.findMate(SEARCH);
		return this.partner != null;
	}

	@Override
	public boolean canContinueToUse() {
		return this.partner != null && this.partner.isAlive() && this.partner.isInLove() && this.dragon.isInLove()
			&& !this.dragon.isOrderedToSit() && !this.dragon.isVehicle();
	}

	@Override
	public void stop() {
		this.partner = null;
		this.dragon.getNavigation().stop();
	}

	@Override
	public void tick() {
		this.dragon.getLookControl().setLookAt(this.partner, 10F, this.dragon.getMaxHeadXRot());
		if (this.dragon.closeEnoughToMate(this.partner)) {
			this.dragon.getNavigation().stop();
		} else if (this.dragon.tickCount % 10 == 0) {
			this.dragon.getNavigation().moveTo(this.partner, 1.0);
		}
	}
}
