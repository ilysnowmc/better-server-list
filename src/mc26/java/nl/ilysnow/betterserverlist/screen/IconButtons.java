package nl.ilysnow.betterserverlist.screen;

import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.network.chat.Component;
import nl.ilysnow.betterserverlist.BetterServerList;

/**
 * Small 20x20 vanilla buttons with a 16x16 icon. The button itself uses the vanilla button
 * texture, the icon comes from assets/betterserverlist/textures/gui/sprites/icon/&lt;name&gt;.png,
 * so resource packs can replace both.
 */
public final class IconButtons {
	private IconButtons() {
	}

	/** Button of a custom size with an icon of a custom size (used for the 13x13 favorites star). */
	public static SpriteIconButton create(int x, int y, int size, String icon, int iconSize, Component tooltip, Runnable action) {
		SpriteIconButton button = SpriteIconButton.builder(tooltip, b -> action.run(), true)
			.sprite(BetterServerList.id("icon/" + icon), iconSize, iconSize)
			.size(size, size)
			.build();
		button.setPosition(x, y);
		button.setTooltip(Tooltip.create(tooltip));
		return button;
	}

	public static SpriteIconButton create(int x, int y, String icon, Component tooltip, Runnable action) {
		SpriteIconButton button = SpriteIconButton.builder(tooltip, b -> action.run(), true)
			.sprite(BetterServerList.id("icon/" + icon), 16, 16)
			.width(20)
			.build();
		button.setPosition(x, y);
		button.setTooltip(Tooltip.create(tooltip));
		return button;
	}
}
