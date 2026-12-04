package nl.ilysnow.betterserverlist.config;

import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum PingDisplay {
	BARS, MILLIS;

	public Component text() {
		return Component.translatable("bsl.ping." + name().toLowerCase(Locale.ROOT));
	}
}
