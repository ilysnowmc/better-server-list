package nl.ilysnow.betterserverlist.screen;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
//#if MC>=12000
import net.minecraft.client.gui.DrawContext;
//#else
//$$ import nl.ilysnow.betterserverlist.compat.DrawContext;
//#endif
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import nl.ilysnow.betterserverlist.compat.Gfx;
import nl.ilysnow.betterserverlist.compat.Sounds;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Right-click menu drawn with the vanilla tooltip background and frame, so it looks like
 * Minecraft and follows resource packs.
 */
public final class ContextMenu {
	private static final int ITEM_HEIGHT = 12;
	private static final int SEPARATOR_HEIGHT = 5;
	private static final int PADDING_X = 4;

	/** Result of a click. */
	public enum Result { OUTSIDE, CLOSE, KEEP_OPEN }

	private record Item(Supplier<Text> label, Runnable action, int color, boolean enabled, boolean separator, boolean keepOpen) {
	}

	private final List<Item> items = new ArrayList<>();
	private int x;
	private int y;
	private int width;
	private int height;
	private int screenW;

	public ContextMenu add(Text label, Runnable action) {
		items.add(new Item(() -> label, action, 0xFFFFFFFF, true, false, false));
		return this;
	}

	public ContextMenu addDanger(Text label, Runnable action) {
		items.add(new Item(() -> label, action, 0xFFFF5555, true, false, false));
		return this;
	}

	/** An item whose label can change and that keeps the menu open when clicked. */
	public ContextMenu addCycling(Supplier<Text> label, Runnable action) {
		items.add(new Item(label, action, 0xFFFFFFFF, true, false, true));
		return this;
	}

	public ContextMenu separator() {
		if (!items.isEmpty() && !items.get(items.size() - 1).separator()) {
			items.add(new Item(Text::empty, null, 0, false, true, false));
		}
		return this;
	}

	private void measure(TextRenderer tr) {
		int w = 60;
		int h = 0;
		for (Item item : items) {
			if (item.separator()) {
				h += SEPARATOR_HEIGHT;
			} else {
				w = Math.max(w, tr.getWidth(item.label().get()) + PADDING_X * 2);
				h += ITEM_HEIGHT;
			}
		}
		width = w;
		height = h;
		x = Math.max(6, Math.min(x, screenW - width - 6));
	}

	/** Positions the menu at the mouse, kept fully inside the screen. */
	public ContextMenu open(TextRenderer tr, int mouseX, int mouseY, int screenW, int screenH) {
		this.screenW = screenW;
		this.x = mouseX + 4;
		measure(tr);
		x = Math.max(6, Math.min(mouseX + 4, screenW - width - 6));
		y = Math.max(6, Math.min(mouseY + 4, screenH - height - 6));
		return this;
	}

	public boolean contains(double mx, double my) {
		return mx >= x - 4 && mx < x + width + 4 && my >= y - 4 && my < y + height + 4;
	}

	public void render(DrawContext ctx, TextRenderer tr, int mouseX, int mouseY) {
		measure(tr);
		Gfx.tooltipBackground(ctx, x, y, width, height);
		int iy = y;
		for (Item item : items) {
			if (item.separator()) {
				ctx.fill(x + 2, iy + 2, x + width - 2, iy + 3, 0x40FFFFFF);
				iy += SEPARATOR_HEIGHT;
				continue;
			}
			boolean hovered = item.enabled() && mouseX >= x - 2 && mouseX < x + width + 2 && mouseY >= iy && mouseY < iy + ITEM_HEIGHT;
			if (hovered) {
				ctx.fill(x - 2, iy, x + width + 2, iy + ITEM_HEIGHT, 0x40FFFFFF);
			}
			int color = hovered && item.color() == 0xFFFFFFFF ? 0xFFFFFFA0 : item.color();
			ctx.drawTextWithShadow(tr, item.label().get(), x + PADDING_X, iy + 2, color);
			iy += ITEM_HEIGHT;
		}
	}

	/** Handles a click and plays the vanilla button click sound when an item is used. */
	public Result click(double mx, double my) {
		if (!contains(mx, my)) return Result.OUTSIDE;
		int iy = y;
		for (Item item : items) {
			int h = item.separator() ? SEPARATOR_HEIGHT : ITEM_HEIGHT;
			if (!item.separator() && my >= iy && my < iy + h && item.enabled() && item.action() != null) {
				Sounds.click();
				item.action().run();
				return item.keepOpen() ? Result.KEEP_OPEN : Result.CLOSE;
			}
			iy += h;
		}
		return Result.KEEP_OPEN;
	}
}
