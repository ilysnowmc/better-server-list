package nl.ilysnow.betterserverlist.compat;

//#if MC>=12000
import net.minecraft.client.gui.DrawContext;
//#endif
//#if MC>=12000
import net.minecraft.client.gui.tooltip.TooltipBackgroundRenderer;
//#endif
import net.minecraft.util.Identifier;
//#if MC>=12106
import net.minecraft.client.gl.RenderPipelines;
//#elseif MC>=12102
//$$ import net.minecraft.client.render.RenderLayer;
//#endif

/**
 * Version independent drawing. Minecraft changed how GUI textures, matrices and layers work
 * in 1.21.2 and again in 1.21.6, so every draw call that differs goes through here.
 */
public final class Gfx {
	private Gfx() {}

	//#if MC<12106 && MC>=12102
	//$$ private static final java.util.function.Function<Identifier, RenderLayer> GUI = RenderLayer::getGuiTextured;
	//#endif

	/** Draws a sprite from the GUI atlas (textures/gui/sprites). */
	public static void sprite(DrawContext ctx, Identifier id, int x, int y, int w, int h) {
		//#if MC>=12106
		ctx.drawGuiTexture(RenderPipelines.GUI_TEXTURED, id, x, y, w, h);
		//#elseif MC>=12102
		//$$ ctx.drawGuiTexture(GUI, id, x, y, w, h);
		//#elseif MC>=12002
		//$$ blend(true);
		//$$ ctx.drawGuiTexture(id, x, y, w, h);
		//$$ blend(false);
		//#else
		//$$ blend(true);
		//$$ legacySprite(ctx, id, x, y, w, h);
		//$$ blend(false);
		//#endif
	}

	/** Draws a sprite tinted with an ARGB color. */
	public static void sprite(DrawContext ctx, Identifier id, int x, int y, int w, int h, int color) {
		//#if MC>=12106
		ctx.drawGuiTexture(RenderPipelines.GUI_TEXTURED, id, x, y, w, h, color);
		//#elseif MC>=12102
		//$$ ctx.drawGuiTexture(GUI, id, x, y, w, h, color);
		//#else
		//$$ ctx.setShaderColor(((color >> 16) & 0xFF) / 255F, ((color >> 8) & 0xFF) / 255F, (color & 0xFF) / 255F, ((color >>> 24) & 0xFF) / 255F);
		//$$ blend(true);
		//#if MC>=12002
		//$$ ctx.drawGuiTexture(id, x, y, w, h);
		//#else
		//$$ legacySprite(ctx, id, x, y, w, h);
		//#endif
		//$$ blend(false);
		//$$ ctx.setShaderColor(1F, 1F, 1F, 1F);
		//#endif
	}

	/** Draws (part of) a standalone texture. */
	public static void texture(DrawContext ctx, Identifier id, int x, int y, float u, float v, int w, int h, int texW, int texH) {
		//#if MC>=12106
		ctx.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, texW, texH);
		//#elseif MC>=12102
		//$$ ctx.drawTexture(GUI, id, x, y, u, v, w, h, texW, texH);
		//#else
		//$$ blend(true);
		//$$ ctx.drawTexture(id, x, y, u, v, w, h, texW, texH);
		//$$ blend(false);
		//#endif
	}

	//#if MC<12102
	//$$ /** Before 1.21.2 textures are drawn without transparency unless blending is turned on (like vanilla widgets do). */
	//$$ private static void blend(boolean on) {
	//$$ 	if (on) {
	//$$ 		com.mojang.blaze3d.systems.RenderSystem.enableBlend();
	//$$ 		com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
	//$$ 	} else {
	//$$ 		com.mojang.blaze3d.systems.RenderSystem.disableBlend();
	//$$ 	}
	//$$ }
	//#endif

	/** The vanilla tooltip background and frame. */
	public static void tooltipBackground(DrawContext ctx, int x, int y, int w, int h) {
		//#if MC>=12106
		TooltipBackgroundRenderer.render(ctx, x, y, w, h, null);
		//#elseif MC>=12102
		//$$ TooltipBackgroundRenderer.render(ctx, x, y, w, h, 0, null);
		//#elseif MC>=12000
		//$$ TooltipBackgroundRenderer.render(ctx, x, y, w, h, 0);
		//#else
		//$$ // the vanilla tooltip look: dark background with a purple gradient frame
		//$$ int bg = 0xF0100010, top = 0x505000FF, bottom = 0x5028007F;
		//$$ ctx.fill(x - 3, y - 4, x + w + 3, y - 3, bg);
		//$$ ctx.fill(x - 3, y + h + 3, x + w + 3, y + h + 4, bg);
		//$$ ctx.fill(x - 3, y - 3, x + w + 3, y + h + 3, bg);
		//$$ ctx.fill(x - 4, y - 3, x - 3, y + h + 3, bg);
		//$$ ctx.fill(x + w + 3, y - 3, x + w + 4, y + h + 3, bg);
		//$$ for (int i = 0; i < h + 4; i++) {
		//$$ 	int c = mixColor(top, bottom, i / (float) Math.max(1, h + 3));
		//$$ 	ctx.fill(x - 3, y - 2 + i, x - 2, y - 1 + i, c);
		//$$ 	ctx.fill(x + w + 2, y - 2 + i, x + w + 3, y - 1 + i, c);
		//$$ }
		//$$ ctx.fill(x - 3, y - 3, x + w + 3, y - 2, top);
		//$$ ctx.fill(x - 3, y + h + 2, x + w + 3, y + h + 3, bottom);
		//#endif
	}

	public static void push(DrawContext ctx) {
		//#if MC>=12106
		ctx.getMatrices().pushMatrix();
		//#else
		//$$ ctx.getMatrices().push();
		//#endif
	}

	public static void pop(DrawContext ctx) {
		//#if MC>=12106
		ctx.getMatrices().popMatrix();
		//#else
		//$$ ctx.getMatrices().pop();
		//#endif
	}

	public static void translate(DrawContext ctx, double x, double y) {
		//#if MC>=12106
		ctx.getMatrices().translate((float) x, (float) y);
		//#else
		//$$ ctx.getMatrices().translate((float) x, (float) y, 0F);
		//#endif
	}

	public static void scale(DrawContext ctx, float x, float y) {
		//#if MC>=12106
		ctx.getMatrices().scale(x, y);
		//#else
		//$$ ctx.getMatrices().scale(x, y, 1F);
		//#endif
	}

	/** Everything drawn after this call appears on top of everything drawn before it. */
	public static void newLayer(DrawContext ctx) {
		//#if MC>=12106
		ctx.createNewRootLayer();
		//#else
		//$$ ctx.draw();
		//$$ ctx.getMatrices().translate(0F, 0F, 200F);
		//#endif
	}

	//#if MC>=12005
	private static final Identifier MENU_LIST_BACKGROUND = Ids.vanilla("textures/gui/menu_list_background.png");
	private static final Identifier SCROLLER_BACKGROUND = Ids.vanilla("widget/scroller_background");
	//#else
	//$$ private static final Identifier DIRT = Ids.vanilla("textures/gui/options_background.png");
	//#endif

	/** The dark list background (before 1.20.5 vanilla lists use darkened dirt). */
	public static void listBackground(DrawContext ctx, int x, int y, float u, float v, int w, int h) {
		//#if MC>=12005
		texture(ctx, MENU_LIST_BACKGROUND, x, y, u, v, w, h, 32, 32);
		//#else
		//$$ ctx.setShaderColor(0.25F, 0.25F, 0.25F, 1F);
		//$$ ctx.drawTexture(DIRT, x, y, u, v, w, h, 32, 32);
		//$$ ctx.setShaderColor(1F, 1F, 1F, 1F);
		//#endif
	}

	/** The track behind a scroll bar (a sprite since 1.20.5, plain black before). */
	public static void scrollerBackground(DrawContext ctx, int x, int y, int w, int h) {
		//#if MC>=12005
		sprite(ctx, SCROLLER_BACKGROUND, x, y, w, h);
		//#else
		//$$ ctx.fill(x, y, x + w, y + h, 0xFF000000);
		//#endif
	}

	//#if MC<12002
	//$$ /*
	//$$  * Before 1.20.2 there is no GUI sprite atlas: vanilla widgets use fixed spots on a few big textures.
	//$$  * Every sprite this mod uses is mapped to the texture (and spot) vanilla used for it back then.
	//$$  */
	//$$ private static final Identifier WIDGETS = Ids.vanilla("textures/gui/widgets.png");
	//$$ private static final Identifier ICONS = Ids.vanilla("textures/gui/icons.png");
	//$$ private static final Identifier SERVER_SELECTION = Ids.vanilla("textures/gui/server_selection.png");
	//$$ private static final Identifier TAB_BUTTON = Ids.vanilla("textures/gui/tab_button.png");
	//$$
	//$$ private static void legacySprite(DrawContext ctx, Identifier id, int x, int y, int w, int h) {
	//$$ 	String path = id.getPath();
	//$$ 	if (!id.getNamespace().equals("minecraft")) {
	//$$ 		// our own sprites are plain textures in textures/gui/sprites
	//$$ 		ctx.drawTexture(Ids.of(id.getNamespace(), "textures/gui/sprites/" + path + ".png"), x, y, w, h, 0F, 0F, w, h, w, h);
	//$$ 		return;
	//$$ 	}
	//$$ 	switch (path) {
	//$$ 		case "widget/button" -> ctx.drawNineSlicedTexture(WIDGETS, x, y, w, h, 20, 4, 200, 20, 0, 66);
	//$$ 		case "widget/button_highlighted" -> ctx.drawNineSlicedTexture(WIDGETS, x, y, w, h, 20, 4, 200, 20, 0, 86);
	//$$ 		case "widget/button_disabled" -> ctx.drawNineSlicedTexture(WIDGETS, x, y, w, h, 20, 4, 200, 20, 0, 46);
	//$$ 		case "widget/tab_selected" -> ctx.drawNineSlicedTexture(TAB_BUTTON, x, y, w, h, 2, 2, 2, 0, 130, 24, 0, 0);
	//$$ 		case "widget/tab_selected_highlighted" -> ctx.drawNineSlicedTexture(TAB_BUTTON, x, y, w, h, 2, 2, 2, 0, 130, 24, 0, 24);
	//$$ 		case "widget/tab" -> ctx.drawNineSlicedTexture(TAB_BUTTON, x, y, w, h, 2, 2, 2, 0, 130, 24, 0, 48);
	//$$ 		case "widget/tab_highlighted" -> ctx.drawNineSlicedTexture(TAB_BUTTON, x, y, w, h, 2, 2, 2, 0, 130, 24, 0, 72);
	//$$ 		case "widget/scroller" -> {
	//$$ 			// vanilla scroll bars were plain colored boxes
	//$$ 			ctx.fill(x, y, x + w, y + h, 0xFF808080);
	//$$ 			ctx.fill(x, y, x + w - 1, y + h - 1, 0xFFC0C0C0);
	//$$ 		}
	//$$ 		case "server_list/join" -> ctx.drawTexture(SERVER_SELECTION, x, y, w, h, 0F, 0F, 32, 32, 256, 256);
	//$$ 		case "server_list/join_highlighted" -> ctx.drawTexture(SERVER_SELECTION, x, y, w, h, 0F, 32F, 32, 32, 256, 256);
	//$$ 		case "server_list/move_up" -> ctx.drawTexture(SERVER_SELECTION, x, y, w, h, 96F, 0F, 32, 32, 256, 256);
	//$$ 		case "server_list/move_up_highlighted" -> ctx.drawTexture(SERVER_SELECTION, x, y, w, h, 96F, 32F, 32, 32, 256, 256);
	//$$ 		case "server_list/move_down" -> ctx.drawTexture(SERVER_SELECTION, x, y, w, h, 64F, 0F, 32, 32, 256, 256);
	//$$ 		case "server_list/move_down_highlighted" -> ctx.drawTexture(SERVER_SELECTION, x, y, w, h, 64F, 32F, 32, 32, 256, 256);
	//$$ 		case "server_list/incompatible", "server_list/unreachable" -> ctx.drawTexture(ICONS, x, y, w, h, 0F, 216F, 10, 8, 256, 256);
	//$$ 		case "widget/page_forward", "widget/page_forward_highlighted", "widget/page_backward", "widget/page_backward_highlighted" -> {
	//$$ 			// there were no page arrow sprites yet: draw an arrow character instead
	//$$ 			var font = net.minecraft.client.MinecraftClient.getInstance().textRenderer;
	//$$ 			String arrow = path.contains("forward") ? ">" : "<";
	//$$ 			int color = path.endsWith("highlighted") ? 0xFFFFFFA0 : 0xFFFFFFFF;
	//$$ 			ctx.drawTextWithShadow(font, arrow, x + (w - font.getWidth(arrow)) / 2, y + (h - 8) / 2, color);
	//$$ 		}
	//$$ 		default -> {
	//$$ 			if (path.startsWith("server_list/ping_")) {
	//$$ 				// ping_5 (full) is the top row, ping_1 the fifth
	//$$ 				int bars = Integer.parseInt(path.substring("server_list/ping_".length()));
	//$$ 				ctx.drawTexture(ICONS, x, y, w, h, 0F, 176F + (5 - bars) * 8F, 10, 8, 256, 256);
	//$$ 			} else if (path.startsWith("server_list/pinging_")) {
	//$$ 				int frame = Integer.parseInt(path.substring("server_list/pinging_".length())) - 1;
	//$$ 				ctx.drawTexture(ICONS, x, y, w, h, 10F, 176F + frame * 8F, 10, 8, 256, 256);
	//$$ 			}
	//$$ 		}
	//$$ 	}
	//$$ }
	//#endif

	/** Draws a vanilla widget with our draw context. */
	public static void renderWidget(DrawContext ctx, net.minecraft.client.gui.widget.ClickableWidget widget, int mouseX, int mouseY, float delta) {
		//#if MC>=12000
		widget.render(ctx, mouseX, mouseY, delta);
		//#else
		//$$ widget.render(ctx.getMatrices(), mouseX, mouseY, delta);
		//#endif
	}

	//#if MC<12000
	//$$ private static int mixColor(int a, int b, float t) {
	//$$ 	int r = 0;
	//$$ 	for (int shift = 0; shift < 32; shift += 8) {
	//$$ 		int ca = (a >>> shift) & 0xFF, cb = (b >>> shift) & 0xFF;
	//$$ 		r |= Math.round(ca + (cb - ca) * t) << shift;
	//$$ 	}
	//$$ 	return r;
	//$$ }
	//#endif
}
