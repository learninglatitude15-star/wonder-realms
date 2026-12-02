package com.wonderrealms.sky;

import com.wonderrealms.WonderAdvancements;
import com.wonderrealms.WonderRealms;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * Since 2.2: the treasures of the Sky Kingdom's ruins: the Skyguard Blade, and the Cloudstrider Boots, which spare their
 * wearer every fall, put a spring in their step and let them drift down like a cloud while sneaking in the air. And the
 * "Lost Kingdom" advancement, for stepping into the ruins.
 */
public final class KingdomGear {
	public static final TagKey<Item> SKYGUARD_REPAIRS = TagKey.create(Registries.ITEM, WonderRealms.id("repairs_skyguard_blade"));
	public static final ToolMaterial SKYGUARD_TOOL = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1900, 9F, 3.5F, 22, SKYGUARD_REPAIRS);
	public static final Item SKYGUARD_BLADE = item("skyguard_blade",
		properties -> new SkyguardBladeItem(properties.sword(SKYGUARD_TOOL, 3F, -2.4F).rarity(Rarity.RARE)));

	public static final TagKey<Item> CLOUDSTRIDER_REPAIRS = TagKey.create(Registries.ITEM, WonderRealms.id("repairs_cloudstrider_boots"));
	public static final ArmorMaterial CLOUDSTRIDER = new ArmorMaterial(30,
		Map.of(ArmorType.HELMET, 2, ArmorType.CHESTPLATE, 6, ArmorType.LEGGINGS, 5, ArmorType.BOOTS, 3, ArmorType.BODY, 6),
		20, SoundEvents.ARMOR_EQUIP_LEATHER, 1F, 0F, CLOUDSTRIDER_REPAIRS,
		ResourceKey.create(EquipmentAssets.ROOT_ID, WonderRealms.id("cloudstrider")));
	public static final Item CLOUDSTRIDER_BOOTS = item("cloudstrider_boots",
		properties -> new Item(properties.humanoidArmor(CLOUDSTRIDER, ArmorType.BOOTS).rarity(Rarity.RARE)));

	private KingdomGear() {
	}

	private static Item item(String name, Function<Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, WonderRealms.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
	}

	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output -> {
			output.accept(SKYGUARD_BLADE);
			output.accept(CLOUDSTRIDER_BOOTS);
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.getItemBySlot(EquipmentSlot.FEET).is(CLOUDSTRIDER_BOOTS)) {
					player.resetFallDistance(); // light as a cloud: no fall ever hurts
					if (server.getTickCount() % 20 == 0) {
						player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 60, 1, true, false, true));
					}
					if (player.isShiftKeyDown() && !player.onGround() && player.getDeltaMovement().y < -0.1) {
						player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 10, 0, true, false, true));
					}
				}
				if (server.getTickCount() % 40 == 0 && player.level() instanceof ServerLevel level && level.dimension() == com.wonderrealms.overcloud.Overcloud.LEVEL) {
					Structure ruins = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(SkyVillages.SKY_RUINS);
					if (ruins != null && level.structureManager().getStructureWithPieceAt(player.getBlockX(), player.getBlockY(), player.getBlockZ(), ruins).isValid()) {
						WonderAdvancements.award(player, "lost_kingdom");
					}
				}
			}
		});
	}
}
