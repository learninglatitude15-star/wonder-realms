package com.wonderrealms.mixin.client;

import net.minecraft.client.gui.screens.WinScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The end screen's own ways of adding lines to the End Poem (see {@link WinScreenMixin}). */
@Mixin(WinScreen.class)
public interface WinScreenAccessor {
	@Invoker("addEmptyLine")
	void wonderrealms$addEmptyLine();

	@Invoker("addPoemLines")
	void wonderrealms$addPoemLines(String line);
}
