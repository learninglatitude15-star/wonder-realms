package com.wonderrealms.mixin.client;

import net.minecraft.client.gui.screens.WinScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Since 2.2: the Ender dragon is a secret, and its one clue comes at the very end. Straight after the End Poem (which
 * only plays the first time a player beats the game, never in the credits from the title screen), the dragon has a
 * message: it needs a fruit that no one eats (feed the End's Dragon Egg chorus fruit and it hatches).
 */
@Mixin(WinScreen.class)
public abstract class WinScreenMixin {
	@Inject(method = "init", require = 0, at = @At(value = "INVOKE", ordinal = 0, shift = At.Shift.AFTER,
		target = "Lnet/minecraft/client/gui/screens/WinScreen;wrapCreditsIO(Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/gui/screens/WinScreen$CreditsReader;)V"))
	private void wonderrealms$dragonsMessage(CallbackInfo info) {
		WinScreenAccessor screen = (WinScreenAccessor) this;
		screen.wonderrealms$addEmptyLine();
		screen.wonderrealms$addEmptyLine();
		screen.wonderrealms$addPoemLines("§5" + Component.translatable("credits.wonderrealms.dragon_intro").getString());
		screen.wonderrealms$addEmptyLine();
		screen.wonderrealms$addPoemLines("§d" + Component.translatable("credits.wonderrealms.dragon_riddle").getString());
		screen.wonderrealms$addEmptyLine();
		screen.wonderrealms$addEmptyLine();
	}
}
