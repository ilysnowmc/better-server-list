//#if MC<12000
//$$ package nl.ilysnow.betterserverlist.compat;
//$$
//$$ import com.mojang.blaze3d.systems.RenderSystem;
//$$ import net.minecraft.client.font.TextRenderer;
//$$ import net.minecraft.client.gui.DrawableHelper;
//$$ import net.minecraft.client.gui.screen.Screen;
//$$ import net.minecraft.client.util.math.MatrixStack;
//$$ import net.minecraft.text.OrderedText;
//$$ import net.minecraft.text.Text;
//$$ import net.minecraft.util.Identifier;
//$$
//$$ import java.util.List;
//$$
//$$ /**
//$$  * Before 1.20 Minecraft had no DrawContext: GUI drawing went through static DrawableHelper methods
//$$  * and a MatrixStack. This small stand-in offers the part of DrawContext this mod uses, so the
//$$  * drawing code is the same for every version.
//$$  */
//$$ public class DrawContext {
//$$ 	private final MatrixStack matrices;
//$$ 	private final Screen screen;
//$$
//$$ 	public DrawContext(MatrixStack matrices, Screen screen) {
//$$ 		this.matrices = matrices;
//$$ 		this.screen = screen;
//$$ 	}
//$$
//$$ 	public MatrixStack getMatrices() {
//$$ 		return matrices;
//$$ 	}
//$$
//$$ 	public void fill(int x1, int y1, int x2, int y2, int color) {
//$$ 		DrawableHelper.fill(matrices, x1, y1, x2, y2, color);
//$$ 	}
//$$
//$$ 	public int drawTextWithShadow(TextRenderer font, String text, int x, int y, int color) {
//$$ 		return font.drawWithShadow(matrices, text, (float) x, (float) y, color);
//$$ 	}
//$$
//$$ 	public int drawTextWithShadow(TextRenderer font, Text text, int x, int y, int color) {
//$$ 		return font.drawWithShadow(matrices, text, (float) x, (float) y, color);
//$$ 	}
//$$
//$$ 	public int drawTextWithShadow(TextRenderer font, OrderedText text, int x, int y, int color) {
//$$ 		return font.drawWithShadow(matrices, text, (float) x, (float) y, color);
//$$ 	}
//$$
//$$ 	public void drawCenteredTextWithShadow(TextRenderer font, String text, int x, int y, int color) {
//$$ 		DrawableHelper.drawCenteredTextWithShadow(matrices, font, text, x, y, color);
//$$ 	}
//$$
//$$ 	public void drawCenteredTextWithShadow(TextRenderer font, Text text, int x, int y, int color) {
//$$ 		DrawableHelper.drawCenteredTextWithShadow(matrices, font, text, x, y, color);
//$$ 	}
//$$
//$$ 	public void drawCenteredTextWithShadow(TextRenderer font, OrderedText text, int x, int y, int color) {
//$$ 		DrawableHelper.drawCenteredTextWithShadow(matrices, font, text, x, y, color);
//$$ 	}
//$$
//$$ 	public void enableScissor(int x1, int y1, int x2, int y2) {
//$$ 		DrawableHelper.enableScissor(x1, y1, x2, y2);
//$$ 	}
//$$
//$$ 	public void disableScissor() {
//$$ 		DrawableHelper.disableScissor();
//$$ 	}
//$$
//$$ 	public void setShaderColor(float r, float g, float b, float a) {
//$$ 		RenderSystem.setShaderColor(r, g, b, a);
//$$ 	}
//$$
//$$ 	/** Everything is drawn right away before 1.20, so there is nothing to flush. */
//$$ 	public void draw() {
//$$ 	}
//$$
//$$ 	public void drawTexture(Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight) {
//$$ 		RenderSystem.setShaderTexture(0, texture);
//$$ 		DrawableHelper.drawTexture(matrices, x, y, u, v, width, height, textureWidth, textureHeight);
//$$ 	}
//$$
//$$ 	public void drawTexture(Identifier texture, int x, int y, int width, int height, float u, float v, int regionWidth, int regionHeight, int textureWidth, int textureHeight) {
//$$ 		RenderSystem.setShaderTexture(0, texture);
//$$ 		DrawableHelper.drawTexture(matrices, x, y, width, height, u, v, regionWidth, regionHeight, textureWidth, textureHeight);
//$$ 	}
//$$
//$$ 	public void drawNineSlicedTexture(Identifier texture, int x, int y, int width, int height, int outerSliceWidth, int outerSliceHeight, int centerSliceWidth, int centerSliceHeight, int u, int v) {
//$$ 		quadrants(texture, x, y, width, height, centerSliceWidth, centerSliceHeight, u, v);
//$$ 	}
//$$
//$$ 	public void drawNineSlicedTexture(Identifier texture, int x, int y, int width, int height, int left, int top, int right, int bottom, int centerSliceWidth, int centerSliceHeight, int u, int v) {
//$$ 		quadrants(texture, x, y, width, height, centerSliceWidth, centerSliceHeight, u, v);
//$$ 	}
//$$
//$$ 	/**
//$$ 	 * Stretches a button-like texture region over any size the way 1.19 buttons did it:
//$$ 	 * each quarter of the widget takes the matching corner of the region (up to twice its size).
//$$ 	 */
//$$ 	private void quadrants(Identifier texture, int x, int y, int width, int height, int regionW, int regionH, int u, int v) {
//$$ 		RenderSystem.setShaderTexture(0, texture);
//$$ 		int lw = width / 2, rw = width - lw;
//$$ 		int th = height / 2, bh = height - th;
//$$ 		DrawableHelper.drawTexture(matrices, x, y, (float) u, (float) v, lw, th, 256, 256);
//$$ 		DrawableHelper.drawTexture(matrices, x + lw, y, (float) (u + regionW - rw), (float) v, rw, th, 256, 256);
//$$ 		DrawableHelper.drawTexture(matrices, x, y + th, (float) u, (float) (v + regionH - bh), lw, bh, 256, 256);
//$$ 		DrawableHelper.drawTexture(matrices, x + lw, y + th, (float) (u + regionW - rw), (float) (v + regionH - bh), rw, bh, 256, 256);
//$$ 	}
//$$
//$$ 	/** Draws a tooltip like vanilla does (next to the mouse, kept inside the screen). */
//$$ 	public void drawTooltip(TextRenderer font, List<Text> lines, int x, int y) {
//$$ 		if (lines.isEmpty()) return;
//$$ 		int w = 0;
//$$ 		for (Text line : lines) w = Math.max(w, font.getWidth(line));
//$$ 		int h = lines.size() == 1 ? 8 : 10 + (lines.size() - 1) * 10;
//$$ 		int tx = x + 12;
//$$ 		int ty = y - 12;
//$$ 		if (screen != null) {
//$$ 			if (tx + w > screen.width - 4) tx = Math.max(4, x - 16 - w);
//$$ 			if (ty + h + 6 > screen.height) ty = screen.height - h - 6;
//$$ 		}
//$$ 		ty = Math.max(6, ty);
//$$ 		matrices.push();
//$$ 		matrices.translate(0F, 0F, 400F);
//$$ 		Gfx.tooltipBackground(this, tx, ty, w, h);
//$$ 		int ly = ty;
//$$ 		for (int i = 0; i < lines.size(); i++) {
//$$ 			drawTextWithShadow(font, lines.get(i), tx, ly, 0xFFFFFFFF);
//$$ 			ly += i == 0 ? 12 : 10;
//$$ 		}
//$$ 		matrices.pop();
//$$ 	}
//$$ }
//#endif
