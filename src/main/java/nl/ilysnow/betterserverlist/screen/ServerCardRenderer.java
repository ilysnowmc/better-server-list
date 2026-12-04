package nl.ilysnow.betterserverlist.screen;

import nl.ilysnow.betterserverlist.compat.Ids;
import nl.ilysnow.betterserverlist.compat.Gfx;
import nl.ilysnow.betterserverlist.compat.Mc;
import net.minecraft.SharedConstants;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
//#if MC>=12000
import net.minecraft.client.gui.DrawContext;
//#else
//$$ import nl.ilysnow.betterserverlist.compat.DrawContext;
//#endif
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import nl.ilysnow.betterserverlist.BetterServerList;
import nl.ilysnow.betterserverlist.config.Density;
import nl.ilysnow.betterserverlist.config.PingDisplay;
import nl.ilysnow.betterserverlist.config.Profile;
import nl.ilysnow.betterserverlist.config.Theme;

import java.util.List;

/**
 * Draws a single server card. All icons are the original Minecraft sprites
 * (server_list/ping_*, server_list/join, ...) so resource packs can replace them.
 */
public final class ServerCardRenderer {
	private static final Identifier INCOMPATIBLE = Ids.vanilla("server_list/incompatible");
	private static final Identifier UNREACHABLE = Ids.vanilla("server_list/unreachable");
	private static final Identifier JOIN = Ids.vanilla("server_list/join");
	private static final Identifier JOIN_HIGHLIGHTED = Ids.vanilla("server_list/join_highlighted");
	private static final Identifier MOVE_UP = Ids.vanilla("server_list/move_up");
	private static final Identifier MOVE_UP_HIGHLIGHTED = Ids.vanilla("server_list/move_up_highlighted");
	private static final Identifier MOVE_DOWN = Ids.vanilla("server_list/move_down");
	private static final Identifier MOVE_DOWN_HIGHLIGHTED = Ids.vanilla("server_list/move_down_highlighted");

	public static final int CAN_MOVE_UP = 1;
	public static final int CAN_MOVE_DOWN = 2;
	private static final Identifier[] PING = {
		Ids.vanilla("server_list/ping_1"),
		Ids.vanilla("server_list/ping_2"),
		Ids.vanilla("server_list/ping_3"),
		Ids.vanilla("server_list/ping_4"),
		Ids.vanilla("server_list/ping_5")
	};
	private static final Identifier[] PINGING = {
		Ids.vanilla("server_list/pinging_1"),
		Ids.vanilla("server_list/pinging_2"),
		Ids.vanilla("server_list/pinging_3"),
		Ids.vanilla("server_list/pinging_4"),
		Ids.vanilla("server_list/pinging_5")
	};
	public static final Identifier STAR_FULL = BetterServerList.id("icon/star");
	public static final Identifier STAR_EMPTY = BetterServerList.id("icon/star_empty");

	/** Size of the favorite star sprite. */
	public static final int STAR = 9;
	public static final int GAP_X = 4;
	public static final int GAP_Y = 2;
	public static final int MAX_CARD_WIDTH = 305;

	private ServerCardRenderer() {
	}

	public static int cardHeight(Profile p) {
		Density v = view(p);
		return v == Density.COMPACT ? 22 : v == Density.BLOCKS ? BLOCK_H : 36;
	}

	public static int iconSize(Profile p) {
		return view(p) == Density.COMPACT ? 16 : 32;
	}

	/** {x, y, size} of the server icon (also the "join" click area). */
	/** The layout actually used: always Normal when the layout switcher is turned off. */
	public static Density view(Profile p) {
		return BetterServerList.config().layoutSwitcher ? p.density : Density.NORMAL;
	}

	/** Size of a tile in the Blocks layout. */
	public static final int BLOCK_W = 104;
	public static final int BLOCK_H = 74;

	public static int[] iconRect(Profile p, int x, int y, int w, int h) {
		if (view(p) == Density.BLOCKS) return new int[]{x + (w - 32) / 2, y + 8, 32};
		return iconRect(p, x, y, h);
	}

	public static int[] iconRect(Profile p, int x, int y, int h) {
		int size = iconSize(p);
		return new int[]{x + 2, y + (h - size) / 2, size};
	}

	/** {x, y, w, h} of the favorite star. */
	public static int[] starRect(Profile p, int x, int y, int w, int h) {
		if (view(p) == Density.BLOCKS) {
			return new int[]{x + 4, y + 4, STAR, STAR};
		}
		if (view(p) == Density.COMPACT) {
			return new int[]{x + w - 12, y + (h - STAR) / 2, STAR, STAR};
		}
		return new int[]{x + w - 12, y + h - 12, STAR, STAR};
	}

	public static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	public static void render(DrawContext ctx, MinecraftClient client, ServerCard card, Profile p,
							  int x, int y, int w, int h, int mx, int my,
							  boolean hovered, boolean selected, boolean favorite, int animIndex,
							  List<Text> tooltip) {
		render(ctx, client, card, p, x, y, w, h, mx, my, hovered, selected, favorite, animIndex, 0, tooltip);
	}

	/**
	 * @param moveFlags {@link #CAN_MOVE_UP} / {@link #CAN_MOVE_DOWN}: shows the vanilla move arrows on the
	 *                  left half of the icon (the right half is the join arrow), exactly like vanilla.
	 */
	public static void render(DrawContext ctx, MinecraftClient client, ServerCard card, Profile p,
							  int x, int y, int w, int h, int mx, int my,
							  boolean hovered, boolean selected, boolean favorite, int animIndex, int moveFlags,
							  List<Text> tooltip) {
		TextRenderer tr = client.textRenderer;
		Theme theme = p.theme;
		if (view(p) == Density.BLOCKS) {
			renderBlock(ctx, client, card, p, x, y, w, h, mx, my, hovered, selected, favorite, animIndex, tooltip);
			return;
		}
		boolean compact = view(p) == Density.COMPACT;

		// --- background ---
		if (selected) {
			fillOutline(ctx, x, y, w, h, theme.selected);
			ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, theme == Theme.VANILLA ? 0xFF000000 : theme.cardHover);
		} else {
			if ((theme.border >>> 24) != 0) fillOutline(ctx, x, y, w, h, theme.border);
			if ((theme.cardBg >>> 24) != 0) ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, theme.cardBg);
			if (hovered) ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, theme.cardHover);
		}

		// --- icon ---
		int[] icon = iconRect(p, x, y, w, h);
		int textX = x + 4;
		if (p.showIcons) {
			int s = icon[2];
			Identifier tex = card.iconTexture(client);
			Gfx.texture(ctx, tex, icon[0], icon[1], 0.0F, 0.0F, s, s, s, s);
			if (hovered) {
				int u = mx - icon[0];
				int v = my - icon[1];
				int half = s / 2;
				boolean overIcon = inside(mx, my, icon[0], icon[1], s, s);
				boolean leftHalf = overIcon && u < half;
				boolean joinArea = overIcon && (!leftHalf || moveFlags == 0);
				ctx.fill(icon[0], icon[1], icon[0] + s, icon[1] + s, 0xA0909090);
				Gfx.sprite(ctx, joinArea ? JOIN_HIGHLIGHTED : JOIN, icon[0], icon[1], s, s);
				if ((moveFlags & CAN_MOVE_UP) != 0) {
					Gfx.sprite(ctx, leftHalf && v < half ? MOVE_UP_HIGHLIGHTED : MOVE_UP, icon[0], icon[1], s, s);
				}
				if ((moveFlags & CAN_MOVE_DOWN) != 0) {
					Gfx.sprite(ctx, leftHalf && v >= half ? MOVE_DOWN_HIGHLIGHTED : MOVE_DOWN, icon[0], icon[1], s, s);
				}
				if (joinArea) tooltip.add(Text.translatable("bsl.tooltip.join"));
			}
			textX = icon[0] + s + 3;
		}

		// --- right side (ping, players) ---
		int right = x + w - 3;
		if (compact) right -= STAR + 3; // room for the star
		int lineY = compact ? y + (h - 8) / 2 : y + 3;

		if (card.isLan()) {
			Text title = Text.translatable("lanServer.title");
			drawTrimmed(ctx, tr, title.getString(), textX, lineY, right - textX, theme.nameColor);
			if (!compact) {
				drawTrimmed(ctx, tr, card.lan.getMotd(), textX, y + 14, x + w - 4 - textX, theme.motdColor);
				String addr = p.showAddress ? card.lan.getAddressPort() : Text.translatable("selectServer.hiddenAddress").getString();
				drawTrimmed(ctx, tr, addr, textX, y + 24, x + w - 4 - textX, 0xFF606060);
			}
			return;
		}

		ServerInfo s = card.server;
		Mc.Ping status = Mc.status(s);
		boolean incompatible = status == Mc.INCOMPATIBLE
			|| (status == Mc.SUCCESSFUL && s.protocolVersion != SharedConstants.getProtocolVersion());

		// ping icon
		Identifier pingSprite = null;
		Text pingTooltip;
		String pingText = null;
		int pingColor = 0xFFAAAAAA;
		if (incompatible) {
			pingSprite = INCOMPATIBLE;
			pingTooltip = Text.translatable("multiplayer.status.incompatible");
		} else if (status == Mc.UNREACHABLE) {
			pingSprite = UNREACHABLE;
			pingTooltip = Text.translatable("multiplayer.status.no_connection");
		} else if (status == Mc.SUCCESSFUL) {
			long ping = s.ping;
			int level = ping < 0 ? 0 : ping < 150 ? 4 : ping < 300 ? 3 : ping < 600 ? 2 : ping < 1000 ? 1 : 0;
			pingSprite = PING[level];
			pingTooltip = Text.translatable("bsl.tooltip.ping", ping);
			pingText = ping + "ms";
			pingColor = ping < 150 ? 0xFF55FF55 : ping < 300 ? 0xFFFFFF55 : ping < 600 ? 0xFFFFAA00 : 0xFFFF5555;
		} else {
			int i = (int) (Util.getMeasuringTimeMs() / 100L + (long) animIndex * 2L & 7L);
			if (i > 4) i = 8 - i;
			pingSprite = PINGING[i];
			pingTooltip = Text.translatable("multiplayer.status.pinging");
		}

		// Milliseconds replaces the bars completely (bars are still used for pinging/offline states)
		boolean showMillis = p.ping == PingDisplay.MILLIS && pingText != null;
		boolean showBars = !showMillis;
		int pingAreaStart = right;
		if (showBars) {
			right -= 10;
			Gfx.sprite(ctx, pingSprite, right, lineY, 10, 8);
			right -= 2;
		}
		if (showMillis) {
			int tw = tr.getWidth(pingText);
			right -= tw;
			ctx.drawTextWithShadow(tr, pingText, right, lineY, pingColor);
			right -= 4;
		}
		if (inside(mx, my, right, lineY - 1, pingAreaStart - right, 10)) {
			tooltip.add(pingTooltip);
			if (status == Mc.UNREACHABLE && s.label != null) tooltip.add(s.label);
		}

		// player count / version
		if (incompatible && s.version != null) {
			Text v = s.version.copy().formatted(Mc.RED);
			int tw = tr.getWidth(v);
			right -= tw;
			ctx.drawTextWithShadow(tr, v, right, lineY, 0xFFFF5555);
			if (inside(mx, my, right, lineY - 1, tw, 10)) tooltip.add(Text.translatable("multiplayer.status.incompatible"));
			right -= 4;
		} else if (p.showPlayers && s.playerCountLabel != null && status == Mc.SUCCESSFUL) {
			int tw = tr.getWidth(s.playerCountLabel);
			right -= tw;
			ctx.drawTextWithShadow(tr, s.playerCountLabel, right, lineY, 0xFF808080);
			if (inside(mx, my, right, lineY - 1, tw, 10) && s.playerListSummary != null && !s.playerListSummary.isEmpty()) {
				tooltip.addAll(s.playerListSummary);
			}
			right -= 4;
		}

		// name
		drawTrimmed(ctx, tr, s.name, textX, lineY, right - textX, theme.nameColor);

		// MOTD / address
		if (!compact) {
			int lineW = x + w - 16 - textX;
			int ly = y + 14;
			int lines = 0;
			if (p.showMotd && s.label != null && lineW > 10) {
				List<OrderedText> wrapped = tr.wrapLines(s.label, lineW);
				int max = p.showAddress ? 1 : 2;
				for (int i = 0; i < Math.min(max, wrapped.size()); i++) {
					ctx.drawTextWithShadow(tr, wrapped.get(i), textX, ly, theme.motdColor);
					ly += 10;
					lines++;
				}
			}
			if (p.showAddress && lines < 2) {
				drawTrimmed(ctx, tr, s.address, textX, ly, lineW, 0xFF707070);
			}
		}

		// favorite star
		int[] star = starRect(p, x, y, w, h);
		boolean overStar = inside(mx, my, star[0], star[1], star[2], star[3]);
		if (favorite || hovered) {
			Gfx.sprite(ctx, favorite ? STAR_FULL : STAR_EMPTY, star[0], star[1], STAR, STAR);
		}
		if (overStar) {
			tooltip.add(Text.translatable(favorite ? "bsl.tooltip.unfavorite" : "bsl.tooltip.favorite"));
		}
	}


	/**
	 * Blocks layout: a tile with the icon in the middle, the name underneath, the player count
	 * (or address), ping in the top right and the favorite star in the top left.
	 */
	private static void renderBlock(DrawContext ctx, MinecraftClient client, ServerCard card, Profile p,
									int x, int y, int w, int h, int mx, int my,
									boolean hovered, boolean selected, boolean favorite, int animIndex,
									List<Text> tooltip) {
		TextRenderer tr = client.textRenderer;
		Theme theme = p.theme;
		// tile background: always a little darker than the list so the grid is visible
		int bg = (theme.cardBg >>> 24) != 0 ? theme.cardBg : 0x50000000;
		if (selected) {
			fillOutline(ctx, x, y, w, h, theme.selected);
			ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, theme == Theme.VANILLA ? 0xFF000000 : theme.cardHover);
		} else {
			fillOutline(ctx, x, y, w, h, (theme.border >>> 24) != 0 ? theme.border : 0x40FFFFFF);
			ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, bg);
			if (hovered) ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, theme.cardHover);
		}

		int[] icon = iconRect(p, x, y, w, h);
		Gfx.texture(ctx, card.iconTexture(client), icon[0], icon[1], 0.0F, 0.0F, 32, 32, 32, 32);
		if (hovered && inside(mx, my, icon[0], icon[1], 32, 32)) {
			ctx.fill(icon[0], icon[1], icon[0] + 32, icon[1] + 32, 0xA0909090);
			Gfx.sprite(ctx, JOIN_HIGHLIGHTED, icon[0], icon[1], 32, 32);
			tooltip.add(Text.translatable("bsl.tooltip.join"));
		}

		int cx = x + w / 2;
		if (card.isLan()) {
			ctx.drawCenteredTextWithShadow(tr, tr.trimToWidth(Text.translatable("lanServer.title").getString(), w - 8), cx, y + 46, theme.nameColor);
			ctx.drawCenteredTextWithShadow(tr, tr.trimToWidth(card.lan.getMotd(), w - 8), cx, y + 58, theme.motdColor);
			return;
		}
		ServerInfo s = card.server;
		String name = s.name == null ? "" : s.name;
		int nameMax = w - 8;
		if (tr.getWidth(name) > nameMax) name = tr.trimToWidth(name, Math.max(0, nameMax - tr.getWidth("..."))) + "...";
		ctx.drawCenteredTextWithShadow(tr, name, cx, y + 46, theme.nameColor);

		Text second = null;
		int secondColor = 0xFF808080;
		if (p.showPlayers && Mc.status(s) == Mc.SUCCESSFUL && s.playerCountLabel != null) {
			second = s.playerCountLabel;
		} else if (p.showAddress) {
			second = Text.literal(s.address);
			secondColor = 0xFF707070;
		}
		if (second != null) {
			String t = tr.trimToWidth(second.getString(), w - 8);
			if (second == s.playerCountLabel && tr.getWidth(second) <= w - 8) {
				ctx.drawCenteredTextWithShadow(tr, second, cx, y + 58, secondColor);
			} else {
				ctx.drawCenteredTextWithShadow(tr, t, cx, y + 58, secondColor);
			}
		}

		// ping, top right
		PingInfo ping = pingInfo(s, animIndex);
		int pr = x + w - 4;
		if (p.ping == PingDisplay.MILLIS && ping.millis() != null) {
			int tw = tr.getWidth(ping.millis());
			ctx.drawTextWithShadow(tr, ping.millis(), pr - tw, y + 4, ping.millisColor());
			if (inside(mx, my, pr - tw, y + 3, tw, 10)) tooltip.add(ping.tooltip());
		} else {
			Gfx.sprite(ctx, ping.sprite(), pr - 10, y + 4, 10, 8);
			if (inside(mx, my, pr - 10, y + 3, 10, 10)) tooltip.add(ping.tooltip());
		}

		// favorite star, top left
		int[] star = starRect(p, x, y, w, h);
		if (favorite || hovered) {
			Gfx.sprite(ctx, favorite ? STAR_FULL : STAR_EMPTY, star[0], star[1], STAR, STAR);
		}
		if (inside(mx, my, star[0], star[1], star[2], star[3])) {
			tooltip.add(Text.translatable(favorite ? "bsl.tooltip.unfavorite" : "bsl.tooltip.favorite"));
		}
	}

	/** Ping state of a server: the sprite, the "ms" text (when known) and its color, plus a tooltip. */
	public record PingInfo(Identifier sprite, String millis, int millisColor, Text tooltip) {
	}

	public static PingInfo pingInfo(ServerInfo s, int animIndex) {
		var status = Mc.status(s);
		boolean incompatible = status == Mc.INCOMPATIBLE
			|| (status == Mc.SUCCESSFUL && s.protocolVersion != SharedConstants.getProtocolVersion());
		if (incompatible) return new PingInfo(INCOMPATIBLE, null, 0, Text.translatable("multiplayer.status.incompatible"));
		if (status == Mc.UNREACHABLE) return new PingInfo(UNREACHABLE, null, 0, Text.translatable("multiplayer.status.no_connection"));
		if (status == Mc.SUCCESSFUL) {
			long ping = s.ping;
			int level = ping < 0 ? 0 : ping < 150 ? 4 : ping < 300 ? 3 : ping < 600 ? 2 : ping < 1000 ? 1 : 0;
			int color = ping < 150 ? 0xFF55FF55 : ping < 300 ? 0xFFFFFF55 : ping < 600 ? 0xFFFFAA00 : 0xFFFF5555;
			return new PingInfo(PING[level], ping + "ms", color, Text.translatable("bsl.tooltip.ping", ping));
		}
		int i = (int) (Util.getMeasuringTimeMs() / 100L + (long) animIndex * 2L & 7L);
		if (i > 4) i = 8 - i;
		return new PingInfo(PINGING[i], null, 0, Text.translatable("multiplayer.status.pinging"));
	}

	public static void drawTrimmed(DrawContext ctx, TextRenderer tr, String text, int x, int y, int maxWidth, int color) {
		if (text == null || maxWidth <= 4) return;
		String out = text;
		if (tr.getWidth(text) > maxWidth) {
			out = tr.trimToWidth(text, Math.max(0, maxWidth - tr.getWidth("..."))) + "...";
		}
		ctx.drawTextWithShadow(tr, out, x, y, color);
	}

	public static void fillOutline(DrawContext ctx, int x, int y, int w, int h, int color) {
		ctx.fill(x, y, x + w, y + 1, color);
		ctx.fill(x, y + h - 1, x + w, y + h, color);
		ctx.fill(x, y + 1, x + 1, y + h - 1, color);
		ctx.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}
}
