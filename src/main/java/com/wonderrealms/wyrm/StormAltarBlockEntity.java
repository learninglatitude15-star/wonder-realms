package com.wonderrealms.wyrm;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** The Storm Altar's watch: when someone comes near and no Wyrm is about, it calls the Sky Wyrm up out of the storm. */
public class StormAltarBlockEntity extends BlockEntity {
	/** Someone this close (and not in creative) wakes the Wyrm; one already this close means it's awake. */
	private static final double WAKE_RANGE = 40, WYRM_RANGE = 160;

	public StormAltarBlockEntity(BlockPos pos, BlockState state) {
		super(SkyWyrms.ALTAR_ENTITY, pos, state);
	}

	static void serverTick(Level level, BlockPos pos, BlockState state, StormAltarBlockEntity altar) {
		if (!(level instanceof ServerLevel server) || !state.getValue(StormAltarBlock.LIT) || level.getGameTime() % 20 != 7) {
			return;
		}
		if (!server.getEntitiesOfClass(SkyWyrmEntity.class, new AABB(pos).inflate(WYRM_RANGE)).isEmpty()) {
			return; // it's already awake
		}
		ServerPlayer near = null;
		for (ServerPlayer player : server.players()) {
			if (!player.isCreative() && !player.isSpectator() && player.isAlive() && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) < WAKE_RANGE * WAKE_RANGE) {
				near = player;
				break;
			}
		}
		if (near == null || server.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
			return;
		}
		summon(server, pos);
	}

	/** Calls the Sky Wyrm up out of the storm round the altar at {@code pos}. */
	public static SkyWyrmEntity summon(ServerLevel server, BlockPos pos) {
		SkyWyrmEntity wyrm = SkyWyrms.WYRM.create(server, EntitySpawnReason.TRIGGERED);
		if (wyrm == null) {
			return null;
		}
		wyrm.snapTo(pos.getX() + 0.5 + 18, pos.getY() + 6, pos.getZ() + 0.5, 90F, 0F);
		wyrm.setLair(pos);
		wyrm.setPersistenceRequired();
		server.addFreshEntity(wyrm);
		wyrm.rise(server);
		for (ServerPlayer player : server.players()) {
			if (player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) < WYRM_RANGE * WYRM_RANGE) {
				player.sendSystemMessage(Component.translatable("message.wonderrealms.wyrm_rises").withStyle(ChatFormatting.LIGHT_PURPLE));
			}
		}
		return wyrm;
	}

	/** The Wyrm's been beaten: the altar goes dark. */
	void calm(ServerLevel level) {
		BlockState state = level.getBlockState(this.worldPosition);
		if (state.hasProperty(StormAltarBlock.LIT)) {
			level.setBlockAndUpdate(this.worldPosition, state.setValue(StormAltarBlock.LIT, false));
		}
	}
}
