package nl.ilysnow.betterserverlist.config;

import net.minecraft.text.Text;

import java.util.Locale;

public enum ListFilter {
	ALL, FAVORITES;

	public Text text() {
		return Text.translatable("bsl.filter." + name().toLowerCase(Locale.ROOT));
	}
}
