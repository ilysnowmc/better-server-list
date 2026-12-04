package nl.ilysnow.betterserverlist.config;

import net.minecraft.text.Text;

import java.util.Locale;

public enum Density {
	NORMAL, COMPACT, CAROUSEL, BLOCKS;

	public Text text() {
		return Text.translatable("bsl.density." + name().toLowerCase(Locale.ROOT));
	}
}
