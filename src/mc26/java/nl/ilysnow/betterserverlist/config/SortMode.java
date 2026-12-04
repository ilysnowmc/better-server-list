package nl.ilysnow.betterserverlist.config;

import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum SortMode {
	MANUAL, NAME, PING, PLAYERS;

	public Component text() {
		return Component.translatable("bsl.sort." + name().toLowerCase(Locale.ROOT));
	}
}
