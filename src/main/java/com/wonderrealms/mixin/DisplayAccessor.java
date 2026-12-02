package com.wonderrealms.mixin;

import com.mojang.math.Transformation;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Since 2.2: for a Geode dragon's Ore Sight, which lights ores up with glowing display copies of them. */
@Mixin(Display.class)
public interface DisplayAccessor {
	@Invoker("setTransformation")
	void wonderrealms$setTransformation(Transformation transformation);

	@Invoker("setGlowColorOverride")
	void wonderrealms$setGlowColorOverride(int color);
}
