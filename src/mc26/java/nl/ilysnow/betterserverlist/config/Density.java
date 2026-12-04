package nl.ilysnow.betterserverlist.config;

import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum Density {
	NORMAL, COMPACT, CAROUSEL, BLOCKS;

	public Component text() {
		return Component.translatable("bsl.density." + name().toLowerCase(Locale.ROOT));
	}
}
