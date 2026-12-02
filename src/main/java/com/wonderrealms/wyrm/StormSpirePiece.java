package com.wonderrealms.wyrm;

import com.wonderrealms.WonderRealms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Storm Spire, built a column at a time (each chunk builds what's inside it, the same whichever comes first): a
 * leaning, tapering tower of deepslate, tuff and blackstone studded with storm-lit sea lanterns, flared at its foot,
 * with a stair spiralling up its side to a platform of polished blackstone. On it, the Storm Altar, a chest, and four
 * lightning rods.
 */
public final class StormSpirePiece extends StructurePiece {
	static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, WonderRealms.id("chests/storm_spire"));
	/** How far out from the middle it may reach, the platform's radius, and the stair's turn (blocks of height per turn). */
	private static final int SPREAD = 16, PLATFORM = 6;
	private static final double TURN = 24;

	private final BlockPos base;
	private final int height;
	private final long seed;

	StormSpirePiece(BlockPos base, int height, long seed) {
		super(SkyWyrms.SPIRE_PIECE, 0, new BoundingBox(base.getX() - SPREAD, base.getY() - 8, base.getZ() - SPREAD,
			base.getX() + SPREAD, base.getY() + height + 8, base.getZ() + SPREAD));
		this.base = base;
		this.height = height;
		this.seed = seed;
	}

	public StormSpirePiece(StructurePieceSerializationContext context, CompoundTag tag) {
		super(SkyWyrms.SPIRE_PIECE, tag);
		this.base = new BlockPos(tag.getIntOr("x", 0), tag.getIntOr("y", 120), tag.getIntOr("z", 0));
		this.height = tag.getIntOr("height", 70);
		this.seed = tag.getLongOr("seed", 0L);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putInt("x", this.base.getX());
		tag.putInt("y", this.base.getY());
		tag.putInt("z", this.base.getZ());
		tag.putInt("height", this.height);
		tag.putLong("seed", this.seed);
	}

	// ---- Its shape ------------------------------------------------------------------------------------------

	private double hash(long x, long y, long z) {
		long h = this.seed ^ x * 0x9E3779B97F4A7C15L ^ y * 0x632BE59BD9B4E019L ^ z * 0xC2B2AE3D27D4EB4FL;
		h = (h ^ h >>> 31) * 0xBF58476D1CE4E5B9L;
		h ^= h >>> 29;
		return (h >>> 11) * 0x1.0p-53;
	}

	private double phase(int which) {
		return this.hash(which, 7, 13) * Math.PI * 2;
	}

	/** Where the spire's middle is, at {@code h} blocks up: it leans and wanders a little as it rises. */
	private double axisX(int h) {
		return this.base.getX() + 0.5 + 2.2 * Math.sin(h * 0.09 + this.phase(1)) * Math.min(1, h / 20.0);
	}

	private double axisZ(int h) {
		return this.base.getZ() + 0.5 + 2.2 * Math.cos(h * 0.075 + this.phase(2)) * Math.min(1, h / 20.0);
	}

	private double radius(int h) {
		double t = h / (double) this.height;
		double jag = (this.hash(h / 3, 1, 1) - 0.5) * 1.4;
		double r = 2.4 + 6.6 * Math.pow(Math.max(0, 1 - t), 0.85) + jag;
		if (h < 5) {
			r += (5 - h) * 1.1; // flared at its foot
		}
		return r;
	}

	/** Whether the stair passes {@code angle} round the spire at height {@code h}. */
	private boolean stair(int h, double angle) {
		double at = h * (Math.PI * 2 / TURN) + this.phase(3);
		double diff = ((angle - at) % (Math.PI * 2) + Math.PI * 2) % (Math.PI * 2);
		return diff < Math.PI * 2 / TURN * 1.35;
	}

	private BlockState rock(int x, int y, int z, boolean surface) {
		double n = this.hash(x, y, z);
		if (surface && n < 0.02) {
			return Blocks.SEA_LANTERN.defaultBlockState(); // storm-lit crystal in the rock
		}
		double m = this.hash(x / 2, y / 3, z / 2);
		return (m < 0.38 ? Blocks.DEEPSLATE : m < 0.58 ? Blocks.COBBLED_DEEPSLATE : m < 0.76 ? Blocks.TUFF : m < 0.92 ? Blocks.BLACKSTONE
			: Blocks.SMOOTH_BASALT).defaultBlockState();
	}

	// ---- Building it ----------------------------------------------------------------------------------------

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random,
			BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
		BoundingBox box = this.getBoundingBox();
		int top = this.base.getY() + this.height;
		double topX = this.axisX(this.height), topZ = this.axisZ(this.height);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = Math.max(box.minX(), chunkBox.minX()); x <= Math.min(box.maxX(), chunkBox.maxX()); x++) {
			for (int z = Math.max(box.minZ(), chunkBox.minZ()); z <= Math.min(box.maxZ(), chunkBox.maxZ()); z++) {
				for (int y = this.base.getY() - 6; y <= top + 6; y++) {
					int h = Math.max(0, y - this.base.getY());
					pos.set(x, y, z);
					if (y > top) {
						// The platform's open sky: clear of the spire's tip.
						if (Math.hypot(x + 0.5 - topX, z + 0.5 - topZ) <= PLATFORM + 0.5 && y <= top + 4) {
							level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
						}
						continue;
					}
					if (y >= top - 2) {
						// The platform at the top.
						double d = Math.hypot(x + 0.5 - topX, z + 0.5 - topZ);
						if (d <= PLATFORM + 0.5) {
							BlockState slab = y == top ? (d > PLATFORM - 0.6 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS)
								.defaultBlockState() : Blocks.POLISHED_BLACKSTONE.defaultBlockState();
							level.setBlock(pos, slab, Block.UPDATE_CLIENTS);
							continue;
						}
					}
					double dx = x + 0.5 - this.axisX(h), dz = z + 0.5 - this.axisZ(h);
					double d = Math.sqrt(dx * dx + dz * dz), r = this.radius(h) + (y < this.base.getY() ? 1 : 0);
					if (d <= r) {
						level.setBlock(pos, this.rock(x, y, z, d > r - 1.2), Block.UPDATE_CLIENTS);
					} else if (h >= 1 && y < top - 2 && d <= r + 2.7 && this.stair(h, Math.atan2(dz, dx))) {
						level.setBlock(pos, (this.hash(x, y, z) < 0.15 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS)
							.defaultBlockState(), Block.UPDATE_CLIENTS);
					}
				}
			}
		}
		// On the platform: the altar in the middle, its chest beside it, and a lightning rod at each quarter.
		BlockPos altar = new BlockPos((int) Math.floor(topX), top + 1, (int) Math.floor(topZ));
		this.place(level, chunkBox, altar, SkyWyrms.ALTAR.defaultBlockState());
		BlockPos chest = altar.east(2);
		if (chunkBox.isInside(chest)) {
			level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST), Block.UPDATE_CLIENTS);
			RandomizableContainer.setBlockEntityLootTable(level, random, chest, LOOT);
		}
		BlockState rod = Blocks.LIGHTNING_ROD.waxed().pick(WeatheringCopper.WeatherState.WEATHERED).defaultBlockState();
		for (Direction side : Direction.Plane.HORIZONTAL) {
			this.place(level, chunkBox, altar.relative(side, PLATFORM - 1), rod);
		}
	}

	private void place(WorldGenLevel level, BoundingBox chunkBox, BlockPos pos, BlockState state) {
		if (chunkBox.isInside(pos)) {
			level.setBlock(pos, state, Block.UPDATE_CLIENTS);
		}
	}
}
