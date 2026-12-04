package nl.ilysnow.betterserverlist.screen;

import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import nl.ilysnow.betterserverlist.BetterServerList;
//#if MC>=12002
import net.minecraft.client.gui.widget.TextIconButtonWidget;
//#else
//#if MC>=12000
//$$ import net.minecraft.client.gui.DrawContext;
//#else
//$$ import nl.ilysnow.betterserverlist.compat.DrawContext;
//#endif
//$$ import nl.ilysnow.betterserverlist.compat.Gfx;
//#endif

/**
 * Small 20x20 vanilla buttons with a 16x16 icon. The button itself uses the vanilla button
 * texture, the icon comes from assets/betterserverlist/textures/gui/sprites/icon/&lt;name&gt;.png,
 * so resource packs can replace both.
 */
public final class IconButtons {
	private IconButtons() {
	}

	/** Button of a custom size with an icon of a custom size (used for the 13x13 favorites star). */
	public static ButtonWidget create(int x, int y, int size, String icon, int iconSize, Text tooltip, Runnable action) {
		return create(x, y, size, size, icon, iconSize, tooltip, action);
	}

	public static ButtonWidget create(int x, int y, String icon, Text tooltip, Runnable action) {
		return create(x, y, 20, 20, icon, 16, tooltip, action);
	}

	private static ButtonWidget create(int x, int y, int w, int h, String icon, int iconSize, Text tooltip, Runnable action) {
		//#if MC>=12002
		TextIconButtonWidget button = TextIconButtonWidget.builder(tooltip, b -> action.run(), true)
			.texture(BetterServerList.id("icon/" + icon), iconSize, iconSize)
			.dimension(w, h)
			.build();
		button.setPosition(x, y);
		//#else
		//$$ // before 1.20.2 there is no icon button, so the icon is drawn on top of a normal button
		//$$ ButtonWidget button = new ButtonWidget(x, y, w, h, Text.empty(), b -> action.run(), supplier -> tooltip.copy()) {
		//$$ 	@Override
		//#if MC>=12000
		//$$ 	public void renderButton(DrawContext ctx, int mouseX, int mouseY, float delta) {
		//$$ 		super.renderButton(ctx, mouseX, mouseY, delta);
		//#else
		//$$ 	public void renderButton(net.minecraft.client.util.math.MatrixStack matrices, int mouseX, int mouseY, float delta) {
		//$$ 		super.renderButton(matrices, mouseX, mouseY, delta);
		//$$ 		DrawContext ctx = new DrawContext(matrices, null);
		//#endif
		//$$ 		Gfx.sprite(ctx, BetterServerList.id("icon/" + icon), getX() + (getWidth() - iconSize) / 2, getY() + (getHeight() - iconSize) / 2, iconSize, iconSize);
		//$$ 	}
		//$$ };
		//#endif
		button.setTooltip(Tooltip.of(tooltip));
		return button;
	}
}
