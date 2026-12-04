package nl.ilysnow.betterserverlist.config;

import net.minecraft.text.Text;

import java.util.Locale;

public enum SortMode {
	MANUAL, NAME, PING, PLAYERS;

	public Text text() {
		return Text.translatable("bsl.sort." + name().toLowerCase(Locale.ROOT));
	}
}
