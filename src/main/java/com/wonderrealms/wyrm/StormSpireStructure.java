package com.wonderrealms.wyrm;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * Since 2.2: a Storm Spire, a jagged tower of storm-dark rock rising seventy blocks and more from the Overcloud's peaks,
 * a stair winding up round it to the Storm Altar on top, where the Sky Wyrm sleeps. Only where there's land to stand it on.
 */
public final class StormSpireStructure extends Structure {
	public static final MapCodec<StormSpireStructure> CODEC = simpleCodec(StormSpireStructure::new);
	/** Below this there's only the cloud sea. */
	private static final int MIN_GROUND = 90;

	public StormSpireStructure(StructureSettings settings) {
		super(settings);
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		WorldgenRandom random = context.random();
		int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ();
		int ground = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(),
			context.randomState());
		if (ground < MIN_GROUND) {
			return Optional.empty();
		}
		int height = Math.min(70 + random.nextInt(14), context.heightAccessor().getMaxY() - 16 - ground);
		if (height < 45) {
			return Optional.empty();
		}
		long seed = random.nextLong();
		BlockPos base = new BlockPos(x, ground - 1, z);
		return Optional.of(new GenerationStub(base, builder -> builder.addPiece(new StormSpirePiece(base, height, seed))));
	}

	@Override
	public StructureType<?> type() {
		return SkyWyrms.SPIRE;
	}
}
