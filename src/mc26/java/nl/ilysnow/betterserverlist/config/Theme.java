package nl.ilysnow.betterserverlist.config;

import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Themes only add a tint on top of the vanilla textures, so resource packs keep working
 * (backgrounds, buttons, ping icons, font). VANILLA adds nothing at all.
 */
public enum Theme {
	//       card bg     hover       selected    border      name        motd        list overlay
	VANILLA(0x00000000, 0x18FFFFFF, 0xFFFFFFFF, 0x00000000, 0xFFFFFFFF, 0xFFA0A0A0, 0x00000000),
	DARK(   0xA0101010, 0xC0242424, 0xFFFFFFFF, 0xFF000000, 0xFFFFFFFF, 0xFF9A9A9A, 0x50000000),
	WHITE(  0x26FFFFFF, 0x40FFFFFF, 0xFFFFFFFF, 0x50FFFFFF, 0xFFFFFFFF, 0xFFD0D0D0, 0x00000000);

	public final int cardBg;
	public final int cardHover;
	public final int selected;
	public final int border;
	public final int nameColor;
	public final int motdColor;
	public final int listOverlay;

	Theme(int cardBg, int cardHover, int selected, int border, int nameColor, int motdColor, int listOverlay) {
		this.cardBg = cardBg;
		this.cardHover = cardHover;
		this.selected = selected;
		this.border = border;
		this.nameColor = nameColor;
		this.motdColor = motdColor;
		this.listOverlay = listOverlay;
	}

	public Component text() {
		return Component.translatable("bsl.theme." + name().toLowerCase(Locale.ROOT));
	}
}
