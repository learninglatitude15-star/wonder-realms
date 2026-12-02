package com.wonderrealms.wyrm;

import com.wonderrealms.WonderAdvancements;
import com.wonderrealms.WonderRealms;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Since 2.2: the Sky Wyrm and all that goes with it: the Wyrm and its body, its storm orbs, the Storm Altar and the
 * Storm Spire it stands on, and its spoils, the Wyrm Crown (wild dragons treat whoever wears it as their leader: they
 * never attack them, and take to them as quickly as hatchlings do) and Wyrm Scales.
 */
public final class SkyWyrms {
	private static final ResourceKey<EntityType<?>> WYRM_KEY = entityKey("sky_wyrm");
	public static final EntityType<SkyWyrmEntity> WYRM = Registry.register(BuiltInRegistries.ENTITY_TYPE, WYRM_KEY,
		EntityType.Builder.of(SkyWyrmEntity::new, MobCategory.MONSTER)
			.sized(1.4F, 1.2F) // grown by its scale attribute
			.eyeHeight(0.7F)
			.fireImmune()
			.clientTrackingRange(16)
			.updateInterval(1)
			.build(WYRM_KEY));
	private static final ResourceKey<EntityType<?>> SEGMENT_KEY = entityKey("sky_wyrm_segment");
	public static final EntityType<WyrmSegmentEntity> SEGMENT = Registry.register(BuiltInRegistries.ENTITY_TYPE, SEGMENT_KEY,
		EntityType.Builder.of(WyrmSegmentEntity::new, MobCategory.MISC)
			.sized(1.3F, 1.2F)
			.eyeHeight(0.6F)
			.fireImmune()
			.noSummon()
			.clientTrackingRange(16)
			.updateInterval(1)
			.build(SEGMENT_KEY));
	private static final ResourceKey<EntityType<?>> ORB_KEY = entityKey("storm_orb");
	public static final EntityType<StormOrbEntity> STORM_ORB = Registry.register(BuiltInRegistries.ENTITY_TYPE, ORB_KEY,
		EntityType.Builder.<StormOrbEntity>of(StormOrbEntity::new, MobCategory.MISC)
			.sized(0.75F, 0.75F)
			.clientTrackingRange(8)
			.updateInterval(2)
			.build(ORB_KEY));

	public static final Item STORM_ORB_ITEM = item("storm_orb", Item::new);
	public static final Item WYRM_SCALE = item("wyrm_scale", properties -> new Item(properties.fireResistant().rarity(Rarity.RARE)));
	public static final TagKey<Item> CROWN_REPAIRS = TagKey.create(Registries.ITEM, WonderRealms.id("repairs_wyrm_crown"));
	public static final ArmorMaterial CROWN = new ArmorMaterial(40,
		Map.of(ArmorType.HELMET, 4, ArmorType.CHESTPLATE, 8, ArmorType.LEGGINGS, 6, ArmorType.BOOTS, 3, ArmorType.BODY, 11),
		25, SoundEvents.ARMOR_EQUIP_GOLD, 3F, 0.1F, CROWN_REPAIRS, ResourceKey.create(EquipmentAssets.ROOT_ID, WonderRealms.id("wyrm_crown")));
	public static final Item WYRM_CROWN = item("wyrm_crown",
		properties -> new Item(properties.humanoidArmor(CROWN, ArmorType.HELMET).fireResistant().rarity(Rarity.EPIC)));
	public static final Item SPAWN_EGG = item("sky_wyrm_spawn_egg", properties -> new SpawnEggItem(properties.spawnEgg(WYRM)));

	private static final ResourceKey<Block> ALTAR_KEY = ResourceKey.create(Registries.BLOCK, WonderRealms.id("storm_altar"));
	public static final StormAltarBlock ALTAR = Registry.register(BuiltInRegistries.BLOCK, ALTAR_KEY, new StormAltarBlock(BlockBehaviour.Properties.of()
		.setId(ALTAR_KEY)
		.mapColor(MapColor.COLOR_BLACK)
		.strength(-1F, 3600000F)
		.lightLevel(state -> state.getValue(StormAltarBlock.LIT) ? 12 : 3)
		.sound(SoundType.POLISHED_DEEPSLATE)
		.pushReaction(PushReaction.IMMOVEABLE)));
	public static final Item ALTAR_ITEM = item("storm_altar", properties -> new BlockItem(ALTAR, properties.useBlockDescriptionPrefix()));
	public static final BlockEntityType<StormAltarBlockEntity> ALTAR_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
		WonderRealms.id("storm_altar"), FabricBlockEntityTypeBuilder.create(StormAltarBlockEntity::new, ALTAR).build());

	public static final StructureType<StormSpireStructure> SPIRE = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
		WonderRealms.id("storm_spire"), () -> StormSpireStructure.CODEC);
	public static final StructurePieceType SPIRE_PIECE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE,
		WonderRealms.id("storm_spire"), StormSpirePiece::new);
	public static final ResourceKey<Structure> STORM_SPIRE = ResourceKey.create(Registries.STRUCTURE, WonderRealms.id("storm_spire"));

	private SkyWyrms() {
	}

	private static ResourceKey<EntityType<?>> entityKey(String name) {
		return ResourceKey.create(Registries.ENTITY_TYPE, WonderRealms.id(name));
	}

	private static Item item(String name, Function<Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, WonderRealms.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
	}

	/** Whether {@code entity} wears the Wyrm Crown, so wild dragons take it for their leader. */
	public static boolean wearsCrown(LivingEntity entity) {
		return entity != null && entity.getItemBySlot(EquipmentSlot.HEAD).is(WYRM_CROWN);
	}

	public static void init() {
		FabricDefaultAttributeRegistry.register(WYRM, SkyWyrmEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(SEGMENT, WyrmSegmentEntity.createAttributes());
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(output -> output.accept(SPAWN_EGG));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output -> output.accept(WYRM_CROWN));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(output -> output.accept(WYRM_SCALE));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> output.accept(ALTAR_ITEM));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 != 0) {
				return;
			}
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (wearsCrown(player)) {
					WonderAdvancements.award(player, "dragon_leader");
				}
			}
		});
	}
}
