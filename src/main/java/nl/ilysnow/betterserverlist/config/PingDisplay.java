package nl.ilysnow.betterserverlist.config;

import net.minecraft.text.Text;

import java.util.Locale;

public enum PingDisplay {
	BARS, MILLIS;

	public Text text() {
		return Text.translatable("bsl.ping." + name().toLowerCase(Locale.ROOT));
	}
}
