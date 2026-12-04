package nl.ilysnow.betterserverlist.config;

import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum ListFilter {
	ALL, FAVORITES;

	public Component text() {
		return Component.translatable("bsl.filter." + name().toLowerCase(Locale.ROOT));
	}
}
