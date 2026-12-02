package com.wonderrealms.sky;

import com.wonderrealms.dragon.DragonElement;
import com.wonderrealms.dragon.DragonEntity;
import com.wonderrealms.dragon.Dragons;
import com.wonderrealms.sky.SkyIslandFeature.Island;
import com.wonderrealms.sky.SkyIslandFeature.Theme;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Since 2.2: the ruins of the Sky Kingdom, floating over the Overcloud. A palace of white stone and gold under verdigris
 * copper, long fallen: a paved courtyard behind a broken curtain wall with a round tower at each corner and a gate to the
 * south, toppled columns and a dry fountain, and in the middle the keep. Its throne room still holds the kingdom's last
 * treasure, and with it the map to the Storm Spire where the Sky Wyrm coils. Stray archers haunt the library upstairs,
 * and a dragon has made the broken top of the keep its roost. Planned whole and built a chunk at a time, as a sky
 * village is (see {@link SkyVillagePiece}).
 */
final class SkyRuinsPlan {
	static final ResourceKey<LootTable> RUINS_LOOT = SkyIslandFeature.loot("chests/sky_ruins");
	static final ResourceKey<LootTable> THRONE_LOOT = SkyIslandFeature.loot("chests/sky_ruins_throne");
	/** The courtyard's half-width (out to the curtain wall) and the keep's. */
	private static final int YARD = 19, KEEP = 7;
	/** The corner towers' radius. */
	private static final double TOWER = 3.6;
	/** Height of each of the keep's three storeys. */
	private static final int STOREY = 6;
	/** The dragons that might roost on the keep. */
	private static final DragonElement[] ROOSTERS = {DragonElement.STORM, DragonElement.ECLIPSE, DragonElement.PHANTOM, DragonElement.HAIL,
		DragonElement.SHADOW, DragonElement.GOLD};

	private static final int KEPT = 4;
	private static final Map<Long, VillageBuffer> PLANS = new LinkedHashMap<Long, VillageBuffer>(8, 0.75F, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Long, VillageBuffer> eldest) {
			return this.size() > KEPT;
		}
	};

	private final Island island;
	private final VillageBuffer buffer;
	private final RandomSource random;
	private final long seed;
	/** The courtyard's ground level. */
	private int floor;

	static VillageBuffer of(BlockPos center, int radius, int reach, long seed) {
		long key = seed * 37 + center.asLong();
		synchronized (PLANS) {
			VillageBuffer plan = PLANS.get(key);
			if (plan != null) {
				return plan;
			}
		}
		VillageBuffer plan = new SkyRuinsPlan(center, radius, reach, seed).draw();
		synchronized (PLANS) {
			PLANS.putIfAbsent(key, plan);
			return PLANS.get(key);
		}
	}

	private SkyRuinsPlan(BlockPos center, int radius, int reach, long seed) {
		this.buffer = new VillageBuffer(SkyVillagePiece.box(center, reach, SkyVillageStructure.RUINS_UP));
		this.random = RandomSource.create(seed);
		this.seed = seed;
		this.island = Island.grand(this.buffer, center, radius, reach, Theme.MEADOW, this.random);
	}

	private VillageBuffer draw() {
		this.island.build(this.random);
		this.floor = this.island.has(0, 0) ? this.island.surface(0, 0) : this.island.center.getY();
		this.courtyard();
		this.curtainWall();
		this.towers();
		this.keep();
		this.fountain(-12, 12);
		this.columns();
		this.overgrowth();
		for (int i = 1 + this.random.nextInt(2); i > 0; i--) {
			SkyIslandFeature.waterfall(this.island, this.random);
		}
		SkyIslandFeature.plants(this.island, this.random);
		this.island.hangUnderside(this.random);
		SkyIslandFeature.islets(this.island, this.random);
		this.rooster();
		return this.buffer;
	}

	// ---- Stone, and how much of it still stands -------------------------------------------------------------

	private BlockPos at(int dx, int h, int dz) {
		return this.island.column(dx, this.floor + h, dz);
	}

	private void set(BlockPos pos, BlockState state) {
		this.island.set(pos, state);
	}

	private void set(BlockPos pos, Block block) {
		this.island.set(pos, block.defaultBlockState());
	}

	/** Smooth noise in [0, 1) through the stone: where it's lower than a part's ruin, that part has fallen away. */
	private double decay(int x, int y, int z) {
		double fx = x / 3.0, fy = y / 2.5, fz = z / 3.0;
		int x0 = Mth.floor(fx), y0 = Mth.floor(fy), z0 = Mth.floor(fz);
		double u = smooth(fx - x0), v = smooth(fy - y0), w = smooth(fz - z0);
		double a = Mth.lerp(u, this.hash(x0, y0, z0), this.hash(x0 + 1, y0, z0));
		double b = Mth.lerp(u, this.hash(x0, y0 + 1, z0), this.hash(x0 + 1, y0 + 1, z0));
		double c = Mth.lerp(u, this.hash(x0, y0, z0 + 1), this.hash(x0 + 1, y0, z0 + 1));
		double d = Mth.lerp(u, this.hash(x0, y0 + 1, z0 + 1), this.hash(x0 + 1, y0 + 1, z0 + 1));
		return Mth.lerp(w, Mth.lerp(v, a, b), Mth.lerp(v, c, d));
	}

	private static double smooth(double t) {
		return t * t * (3 - 2 * t);
	}

	private double hash(int x, int y, int z) {
		long h = this.seed ^ x * 0x9E3779B97F4A7C15L ^ y * 0x632BE59BD9B4E019L ^ z * 0xC2B2AE3D27D4EB4FL;
		h = (h ^ h >>> 31) * 0xBF58476D1CE4E5B9L;
		h ^= h >>> 29;
		return (h >>> 11) * 0x1.0p-53;
	}

	private boolean fallen(BlockPos pos, double ruin) {
		return this.decay(pos.getX(), pos.getY(), pos.getZ()) < ruin;
	}

	/** White stone: quartz bricks, calcite, smooth quartz, and here and there a weathered diorite block. */
	private BlockState stone() {
		float r = this.random.nextFloat();
		return (r < 0.42F ? Blocks.QUARTZ_BRICKS : r < 0.66F ? Blocks.CALCITE : r < 0.86F ? Blocks.SMOOTH_QUARTZ : Blocks.POLISHED_DIORITE)
			.defaultBlockState();
	}

	private BlockState paving() {
		float r = this.random.nextFloat();
		return (r < 0.4F ? Blocks.SMOOTH_QUARTZ : r < 0.64F ? Blocks.CALCITE : r < 0.8F ? Blocks.POLISHED_DIORITE : r < 0.9F ? Blocks.MOSS_BLOCK
			: Blocks.GRAVEL).defaultBlockState();
	}

	private BlockState rubble() {
		float r = this.random.nextFloat();
		return (r < 0.35F ? Blocks.CALCITE : r < 0.6F ? Blocks.QUARTZ_BRICKS : r < 0.8F ? Blocks.DIORITE : Blocks.MOSSY_COBBLESTONE).defaultBlockState();
	}

	private static BlockState pillar(Direction.Axis axis) {
		return Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
	}

	/** A block that has fallen from a wall comes to rest on the ground nearby (now and then). */
	private void tumble(int dx, int dz) {
		if (this.random.nextInt(4) != 0) {
			return;
		}
		int x = dx + this.random.nextInt(5) - 2, z = dz + this.random.nextInt(5) - 2;
		for (int h = 1; h <= 3; h++) {
			BlockPos pos = this.at(x, h, z);
			if (this.island.isAir(pos) && !this.island.isAir(pos.below())) {
				this.set(pos, this.random.nextInt(3) == 0 ? Blocks.QUARTZ_SLAB.defaultBlockState() : this.rubble());
				return;
			}
		}
	}

	// ---- The courtyard and its walls ------------------------------------------------------------------------

	/** Levels the courtyard and paves it; under any edge of it the island doesn't reach, rough foundations hang in the air. */
	private void courtyard() {
		for (int dx = -YARD - 2; dx <= YARD + 2; dx++) {
			for (int dz = -YARD - 2; dz <= YARD + 2; dz++) {
				boolean inside = Math.abs(dx) <= YARD && Math.abs(dz) <= YARD;
				if (!this.island.has(dx, dz)) {
					if (inside) {
						for (int h = -1; h >= -4 - this.random.nextInt(3); h--) {
							this.set(this.at(dx, h, dz), this.island.theme.rock(this.random, 0.5F, this.floor + h));
						}
						this.set(this.at(dx, 0, dz), this.paving());
					}
					continue;
				}
				int was = this.island.surface(dx, dz);
				for (int y = was + 1; y < this.floor; y++) {
					this.set(this.island.column(dx, y, dz), y > this.floor - 3 ? Blocks.DIRT.defaultBlockState()
						: this.island.theme.rock(this.random, 0.5F, y));
				}
				for (int y = this.floor + 1; y <= was; y++) {
					this.set(this.island.column(dx, y, dz), Blocks.AIR.defaultBlockState());
				}
				this.set(this.at(dx, 0, dz), inside ? this.paving() : Blocks.GRASS_BLOCK.defaultBlockState());
				this.island.setSurface(dx, dz, this.floor);
			}
		}
	}

	/** Two blocks thick and seven high, crenellated, broken through in places; the gate is to the south. */
	private void curtainWall() {
		for (int dx = -YARD; dx <= YARD; dx++) {
			for (int dz = -YARD; dz <= YARD; dz++) {
				int ring = Math.max(Math.abs(dx), Math.abs(dz));
				if (ring < YARD - 1 || Math.abs(dx) >= YARD - 3 && Math.abs(dz) >= YARD - 3) {
					continue; // inside, or where a corner tower stands
				}
				boolean gate = dz >= YARD - 1 && Math.abs(dx) <= 1;
				boolean jamb = dz >= YARD - 1 && Math.abs(dx) == 2;
				for (int h = 1; h <= 7; h++) {
					BlockPos pos = this.at(dx, h, dz);
					if (gate && h <= 4) {
						continue;
					}
					if (this.fallen(pos, (jamb ? 0.05 : 0.12) + 0.065 * h)) {
						if (h >= 2) {
							this.tumble(dx, dz);
						}
						continue;
					}
					this.set(pos, jamb ? pillar(Direction.Axis.Y) : gate && h == 5 ? (dx == 0 ? Blocks.GOLD_BLOCK : Blocks.CHISELED_QUARTZ_BLOCK)
						.defaultBlockState() : this.stone());
				}
				if (ring == YARD && ((dx + dz) & 1) == 0 && !gate) {
					BlockPos merlon = this.at(dx, 8, dz);
					if (!this.fallen(merlon, 0.62)) {
						this.set(merlon, this.stone());
					}
				}
			}
		}
	}

	/** A round tower at each corner, broken off at its own height; one still wears its copper roof. */
	private void towers() {
		int roofed = this.random.nextInt(4), haunted = this.random.nextInt(4);
		int i = 0;
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sz = -1; sz <= 1; sz += 2) {
				this.tower(sx * YARD, sz * YARD, 11 + this.random.nextInt(6), i == roofed, i == haunted);
				i++;
			}
		}
	}

	private void tower(int cx, int cz, int height, boolean roofed, boolean haunted) {
		int r = (int) Math.ceil(TOWER);
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				double d = Math.sqrt(dx * dx + dz * dz);
				if (d > TOWER) {
					continue;
				}
				int x = cx + dx, z = cz + dz;
				// Its foot, down into the island (or hanging below the courtyard's edge).
				for (int h = -3; h <= 0; h++) {
					this.set(this.at(x, h, z), h == 0 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : this.island.theme.rock(this.random, 0.5F, this.floor + h));
				}
				boolean wall = d > TOWER - 1;
				for (int h = 1; h <= height; h++) {
					BlockPos pos = this.at(x, h, z);
					if (!wall) {
						this.set(pos, Blocks.AIR.defaultBlockState());
						continue;
					}
					boolean slit = (h == 4 || h == 8) && (dx == 0 || dz == 0);
					if (slit || !roofed && this.fallen(pos, 0.04 + 0.04 * h)) {
						if (!slit && h > 3) {
							this.tumble(x, z);
						}
						if (slit) {
							this.set(pos, Blocks.AIR.defaultBlockState());
						}
						continue;
					}
					this.set(pos, h == height ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : this.stone());
				}
				if (roofed) {
					// A cone of weathered copper.
					for (int h = 1; h <= 5; h++) {
						if (d <= TOWER + 0.6 - h * 0.85) {
							BlockPos pos = this.at(x, height + h, z);
							this.set(pos, (d > TOWER - 0.4 - h * 0.85 || h == 5 ? Blocks.CUT_COPPER.waxed().pick(this.random.nextInt(3) == 0
								? WeatheringCopper.WeatherState.OXIDIZED : WeatheringCopper.WeatherState.WEATHERED) : Blocks.AIR).defaultBlockState());
						}
					}
				}
			}
		}
		BlockPos inside = this.at(cx - Integer.signum(cx), 1, cz - Integer.signum(cz));
		if (haunted) {
			this.spawner(inside, EntityTypes.STRAY);
		} else if (this.random.nextBoolean()) {
			SkyIslandFeature.chest(this.island, inside, RUINS_LOOT, this.random);
		}
		if (roofed) {
			this.set(this.at(cx, height + 6, cz), Blocks.LIGHTNING_ROD.waxed().pick(WeatheringCopper.WeatherState.WEATHERED));
		}
	}

	// ---- The keep -------------------------------------------------------------------------------------------

	private void keep() {
		int top = 3 * STOREY;
		for (int dx = -KEEP; dx <= KEEP; dx++) {
			for (int dz = -KEEP; dz <= KEEP; dz++) {
				boolean edge = Math.abs(dx) == KEEP || Math.abs(dz) == KEEP;
				boolean corner = Math.abs(dx) == KEEP && Math.abs(dz) == KEEP;
				// The ground floor's chequered paving, and the two floors above (much fallen through).
				this.set(this.at(dx, 0, dz), (((dx + dz) & 1) == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.POLISHED_DIORITE).defaultBlockState());
				for (int storey = 1; storey <= 2; storey++) {
					BlockPos pos = this.at(dx, storey * STOREY, dz);
					if (!edge && !(dx == KEEP - 1 && dz == 0) && !this.fallen(pos, 0.2 + 0.14 * storey)) {
						this.set(pos, Blocks.SMOOTH_QUARTZ);
					}
				}
				for (int h = 1; h < top; h++) {
					BlockPos pos = this.at(dx, h, dz);
					if (!edge) {
						if (h % STOREY != 0) {
							this.set(pos, Blocks.AIR.defaultBlockState()); // clear the island's ground out of the rooms
						}
						continue;
					}
					boolean door = dz == KEEP && Math.abs(dx) <= 1 && h <= 4;
					if (door) {
						this.set(pos, Blocks.AIR.defaultBlockState());
						continue;
					}
					double ruin = h <= STOREY ? 0.03 : 0.08 + 0.032 * h;
					if (this.fallen(pos, corner ? ruin * 0.6 : ruin)) {
						if (h > STOREY) {
							this.tumble(dx + Integer.signum(dx) * 2, dz + Integer.signum(dz) * 2);
						}
						continue;
					}
					int along = Math.abs(dx) == KEEP ? dz : dx;
					boolean window = h > STOREY && (h % STOREY == 2 || h % STOREY == 3) && Math.floorMod(along, 4) == 2;
					BlockState state;
					if (corner) {
						state = pillar(Direction.Axis.Y);
					} else if (window) {
						state = this.random.nextInt(3) == 0 ? Blocks.STAINED_GLASS.pick(DyeColor.LIGHT_BLUE).defaultBlockState() : Blocks.AIR.defaultBlockState();
					} else if (h % STOREY == 0) {
						state = Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState(); // a band of carving at every floor
					} else if (dz == KEEP && h == 5 && Math.abs(dx) <= 1) {
						state = (dx == 0 ? Blocks.GOLD_BLOCK : Blocks.CHISELED_QUARTZ_BLOCK).defaultBlockState(); // over the door
					} else {
						state = this.stone();
					}
					this.set(pos, state);
				}
			}
		}
		this.throneRoom();
		this.library();
		this.lookout();
		// A ladder up the east wall, through both floors.
		for (int h = 1; h <= 2 * STOREY + 1; h++) {
			BlockPos pos = this.at(KEEP - 1, h, 0);
			this.set(pos, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
			this.set(this.at(KEEP, h, 0), this.stone()); // something to hang from
		}
	}

	/** The throne room: a blue runner to a gold-trimmed throne on its dais, between two rows of columns. */
	private void throneRoom() {
		for (int dz = -3; dz <= KEEP - 1; dz++) {
			for (int dx = -1; dx <= 1; dx++) {
				this.set(this.at(dx, 1, dz), Blocks.CARPET.pick(DyeColor.LIGHT_BLUE));
			}
		}
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -6; dz <= -5; dz++) {
				this.set(this.at(dx, 1, dz), Blocks.QUARTZ_BLOCK);
			}
			if (Math.abs(dx) <= 1) {
				this.set(this.at(dx, 1, -4), Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
			}
		}
		this.set(this.at(0, 2, -5), Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
		this.set(this.at(-1, 2, -5), Blocks.GOLD_BLOCK);
		this.set(this.at(1, 2, -5), Blocks.GOLD_BLOCK);
		this.set(this.at(0, 2, -6), Blocks.CHISELED_QUARTZ_BLOCK);
		this.set(this.at(0, 3, -6), Blocks.CHISELED_QUARTZ_BLOCK);
		this.set(this.at(0, 4, -6), Blocks.GOLD_BLOCK);
		BlockPos treasure = this.at(2, 2, -6);
		this.island.set(treasure, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
		SkyIslandFeature.fill(this.island, treasure, THRONE_LOOT, this.random);
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int dz = -2; dz <= 4; dz += 3) {
				for (int h = 1; h < STOREY; h++) {
					BlockPos pos = this.at(sx * 4, h, dz);
					if (this.fallen(pos, 0.04 * h)) {
						this.tumble(sx * 4, dz);
						break;
					}
					this.set(pos, pillar(Direction.Axis.Y));
				}
			}
		}
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sz = -1; sz <= 1; sz += 2) {
				if (this.random.nextBoolean()) {
					this.set(this.at(sx * (KEEP - 1), STOREY - 1, sz * (KEEP - 1)), Blocks.COBWEB);
				}
			}
		}
	}

	/** The first floor: the library, its shelves picked over, and the strays that haunt it. */
	private void library() {
		for (int dx = -(KEEP - 1); dx <= KEEP - 1; dx++) {
			for (int h = STOREY + 1; h <= STOREY + 2; h++) {
				BlockPos pos = this.at(dx, h, -(KEEP - 1));
				if (!this.fallen(pos, 0.3)) {
					this.set(pos, this.random.nextInt(4) == 0 ? Blocks.CHISELED_BOOKSHELF.defaultBlockState() : Blocks.BOOKSHELF.defaultBlockState());
				}
			}
		}
		BlockPos haunt = this.at(0, STOREY + 1, 0);
		this.set(haunt.below(), Blocks.SMOOTH_QUARTZ);
		this.spawner(haunt, EntityTypes.STRAY);
		BlockPos chest = this.at(-(KEEP - 2), STOREY + 1, KEEP - 2);
		this.set(chest.below(), Blocks.SMOOTH_QUARTZ);
		SkyIslandFeature.chest(this.island, chest, RUINS_LOOT, this.random);
		for (int i = 0; i < 6; i++) {
			BlockPos web = this.at(this.random.nextInt(2 * KEEP - 1) - (KEEP - 1), STOREY + 1 + this.random.nextInt(4),
				this.random.nextInt(2 * KEEP - 1) - (KEEP - 1));
			if (this.island.isAir(web)) {
				this.set(web, Blocks.COBWEB);
			}
		}
	}

	/** The top floor, open to the sky: a chest the roost's dragon sits over. */
	private void lookout() {
		BlockPos chest = this.at(KEEP - 2, 2 * STOREY + 1, -(KEEP - 2));
		this.set(chest.below(), Blocks.SMOOTH_QUARTZ);
		SkyIslandFeature.chest(this.island, chest, RUINS_LOOT, this.random);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				this.set(this.at(dx, 2 * STOREY, dz), Blocks.SMOOTH_QUARTZ); // where the dragon perches
			}
		}
	}

	private void spawner(BlockPos pos, net.minecraft.world.entity.EntityType<?> type) {
		this.set(pos, Blocks.SPAWNER);
		BlockPos at = pos.immutable();
		this.island.then(at, world -> {
			if (world.getBlockEntity(at) instanceof SpawnerBlockEntity spawner) {
				spawner.setEntityId(type, world.getRandom());
			}
		});
	}

	// ---- The courtyard's ornaments --------------------------------------------------------------------------

	/** A fountain, its basin still half full, round a toppled statue's plinth. */
	private void fountain(int cx, int cz) {
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				int ring = Math.max(Math.abs(dx), Math.abs(dz));
				if (ring == 2) {
					this.set(this.at(cx + dx, 1, cz + dz), Blocks.QUARTZ_BRICKS);
				} else if (dx != 0 || dz != 0) {
					this.set(this.at(cx + dx, 0, cz + dz), Blocks.WATER);
				}
			}
		}
		this.set(this.at(cx, 1, cz), pillar(Direction.Axis.Y));
		this.set(this.at(cx, 2, cz), Blocks.GOLD_BLOCK);
		this.set(this.at(cx + 2, 1, cz - 3), pillar(Direction.Axis.X)); // the statue's broken column, lying beside
		this.set(this.at(cx + 3, 1, cz - 3), pillar(Direction.Axis.X));
	}

	/** Columns round the courtyard, some standing, some toppled where they stood. */
	private void columns() {
		for (int side = 0; side < 4; side++) {
			for (int t = -YARD + 5; t <= YARD - 5; t += 5) {
				int dx = side < 2 ? t : (side == 2 ? -(YARD - 4) : YARD - 4);
				int dz = side < 2 ? (side == 0 ? -(YARD - 4) : YARD - 4) : t;
				if (Math.abs(dx) <= KEEP + 2 && Math.abs(dz) <= KEEP + 2 || Math.abs(dx) <= 2 && dz > 0) {
					continue; // not in the keep, nor on the way in
				}
				if (this.random.nextInt(4) == 0) {
					Direction.Axis axis = this.random.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z;
					for (int i = 0; i < 3 + this.random.nextInt(2); i++) {
						BlockPos pos = this.at(dx + (axis == Direction.Axis.X ? i : 0), 1, dz + (axis == Direction.Axis.Z ? i : 0));
						if (this.island.isAir(pos)) {
							this.set(pos, pillar(axis));
						}
					}
					continue;
				}
				int height = 1 + this.random.nextInt(6);
				for (int h = 1; h <= height; h++) {
					this.set(this.at(dx, h, dz), h == 6 ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : pillar(Direction.Axis.Y));
				}
			}
		}
	}

	/** Moss over the paving, and vines down the outsides of the walls. */
	private void overgrowth() {
		for (int dx = -YARD; dx <= YARD; dx++) {
			for (int dz = -YARD; dz <= YARD; dz++) {
				BlockPos above = this.at(dx, 1, dz);
				if (this.random.nextInt(9) == 0 && this.island.isAir(above) && !this.island.isAir(above.below())) {
					this.set(above, Blocks.MOSS_CARPET);
				}
			}
		}
		for (int t = -YARD; t <= YARD; t++) {
			this.vines(t, YARD + 1, Direction.NORTH);
			this.vines(t, -YARD - 1, Direction.SOUTH);
			this.vines(YARD + 1, t, Direction.WEST);
			this.vines(-YARD - 1, t, Direction.EAST);
		}
	}

	/** Vines hanging in the air at column (dx, dz), clinging to the wall on {@code toward}. */
	private void vines(int dx, int dz, Direction toward) {
		if (this.random.nextInt(4) != 0) {
			return;
		}
		int start = 0;
		for (int h = 8; h >= 2; h--) {
			if (!this.island.isAir(this.at(dx, h, dz).relative(toward))) {
				start = h;
				break;
			}
		}
		BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(toward), true);
		for (int h = start; h > Math.max(0, start - 2 - this.random.nextInt(4)); h--) {
			BlockPos pos = this.at(dx, h, dz);
			if (!this.island.isAir(pos) || this.island.isAir(pos.relative(toward))) {
				break;
			}
			this.set(pos, vine);
		}
	}

	/** A dragon that has made the keep's broken top its roost, and guards it. */
	private void rooster() {
		DragonElement kind = ROOSTERS[this.random.nextInt(ROOSTERS.length)];
		BlockPos perch = this.at(0, 2 * STOREY + 1, 0);
		float yaw = this.random.nextFloat() * 360F;
		this.island.then(perch, world -> {
			DragonEntity guard = Dragons.TYPES.get(kind).create(world.getLevel(), EntitySpawnReason.STRUCTURE);
			if (guard != null) {
				guard.snapTo(perch.getX() + 0.5, perch.getY(), perch.getZ() + 0.5, yaw, 0F);
				guard.setIslandHome(perch, false);
				world.addFreshEntity(guard);
			}
		});
	}
}
