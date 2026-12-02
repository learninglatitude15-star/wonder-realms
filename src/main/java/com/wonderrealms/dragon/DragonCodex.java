package com.wonderrealms.dragon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wonderrealms.WonderAdvancements;
import com.wonderrealms.WonderRealms;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/**
 * Since 2.2: the Dragon Codex, a book that fills itself in. Carried, it notes every kind of dragon its owner sees (within
 * {@link #SIGHT} blocks, in plain view), tames and rides; read, it tells where each kind lives, what it eats, and what its
 * breath, gift and power do (the screen is in the client's DragonCodexScreen). Unmet kinds show only where to look.
 */
public final class DragonCodex {
	/** How far off a dragon can be seen for the codex. */
	private static final double SIGHT = 24;

	/** What a codex has noted: the ids of the kinds its owner has seen, tamed and ridden. */
	public record Pages(List<String> seen, List<String> tamed, List<String> ridden) {
		public static final Pages EMPTY = new Pages(List.of(), List.of(), List.of());
		public static final Codec<Pages> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.listOf().optionalFieldOf("seen", List.of()).forGetter(Pages::seen),
			Codec.STRING.listOf().optionalFieldOf("tamed", List.of()).forGetter(Pages::tamed),
			Codec.STRING.listOf().optionalFieldOf("ridden", List.of()).forGetter(Pages::ridden)).apply(instance, Pages::new));
		public static final StreamCodec<ByteBuf, Pages> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Pages::seen,
			ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Pages::tamed,
			ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Pages::ridden,
			Pages::new);

		public boolean hasSeen(DragonElement kind) {
			return this.seen.contains(kind.id);
		}

		public boolean hasTamed(DragonElement kind) {
			return this.tamed.contains(kind.id);
		}

		public boolean hasRidden(DragonElement kind) {
			return this.ridden.contains(kind.id);
		}
	}

	public static final DataComponentType<Pages> PAGES = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, WonderRealms.id("codex_pages"),
		new DataComponentType.Builder<Pages>().persistent(Pages.CODEC).networkSynchronized(Pages.STREAM_CODEC).build());

	private static final ResourceKey<Item> KEY = ResourceKey.create(Registries.ITEM, WonderRealms.id("dragon_codex"));
	public static final Item CODEX = Registry.register(BuiltInRegistries.ITEM, KEY,
		new DragonCodexItem(new Item.Properties().setId(KEY).stacksTo(1).rarity(Rarity.UNCOMMON).component(PAGES, Pages.EMPTY)));

	/** Opens the book on the client (set by the client; a no-op on a dedicated server). */
	public static Consumer<InteractionHand> opener = hand -> {
	};

	private DragonCodex() {
	}

	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> output.accept(CODEX));
	}

	/** Notes the dragons around a player carrying a codex: those in plain view, their own, and the one they ride. */
	public static void record(ItemStack stack, ServerLevel level, ServerPlayer player) {
		Pages pages = stack.getOrDefault(PAGES, Pages.EMPTY);
		Set<String> seen = new LinkedHashSet<>(pages.seen()), tamed = new LinkedHashSet<>(pages.tamed()), ridden = new LinkedHashSet<>(pages.ridden());
		List<DragonElement> found = new ArrayList<>();
		for (DragonEntity dragon : level.getEntitiesOfClass(DragonEntity.class, player.getBoundingBox().inflate(SIGHT),
				dragon -> dragon.isAlive() && !(dragon instanceof ElderDragonEntity))) {
			boolean mine = dragon.isOwnedBy(player);
			if ((mine || player.hasLineOfSight(dragon)) && seen.add(dragon.element().id)) {
				found.add(dragon.element());
			}
			if (mine) {
				tamed.add(dragon.element().id);
			}
		}
		if (player.getVehicle() instanceof DragonEntity mount && !(mount instanceof ElderDragonEntity)) {
			if (seen.add(mount.element().id)) {
				found.add(mount.element());
			}
			ridden.add(mount.element().id);
		}
		if (seen.size() == pages.seen().size() && tamed.size() == pages.tamed().size() && ridden.size() == pages.ridden().size()) {
			return;
		}
		stack.set(PAGES, new Pages(List.copyOf(seen), List.copyOf(tamed), List.copyOf(ridden)));
		if (!found.isEmpty()) {
			player.sendOverlayMessage(Component.translatable("message.wonderrealms.codex_new_page", Dragons.TYPES.get(found.get(0)).getDescription())
				.withStyle(ChatFormatting.AQUA));
			level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1F, 1.2F);
			WonderAdvancements.award(player, "first_page");
		}
		boolean every = true;
		for (DragonElement kind : DragonElement.values()) {
			every &= seen.contains(kind.id);
		}
		if (every) {
			WonderAdvancements.award(player, "dragon_scholar");
		}
	}
}
