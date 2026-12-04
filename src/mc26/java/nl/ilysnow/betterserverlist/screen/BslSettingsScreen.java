package nl.ilysnow.betterserverlist.screen;

import nl.ilysnow.betterserverlist.compat.Scr;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.protocol.status.ServerStatus;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import nl.ilysnow.betterserverlist.BetterServerList;
import nl.ilysnow.betterserverlist.BslServerList;
import nl.ilysnow.betterserverlist.compat.Mc;
import nl.ilysnow.betterserverlist.compat.Widgets;
import nl.ilysnow.betterserverlist.config.BslConfig;
import nl.ilysnow.betterserverlist.config.Density;
import nl.ilysnow.betterserverlist.config.PingDisplay;
import nl.ilysnow.betterserverlist.config.Profile;
import nl.ilysnow.betterserverlist.config.Theme;
import org.joml.Matrix3x2fStack;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Better Server List settings. Vanilla widgets and textures (tabs, buttons, list background).
 * Options are grouped in flat boxes, and the Appearance tab has a live preview of the server list.
 */
public class BslSettingsScreen extends Screen {

	private static final Identifier MENU_LIST_BACKGROUND = Identifier.withDefaultNamespace("textures/gui/menu_list_background.png");
	private static final Identifier HEADER_SEPARATOR = Identifier.withDefaultNamespace("textures/gui/header_separator.png");
	private static final Identifier FOOTER_SEPARATOR = Identifier.withDefaultNamespace("textures/gui/footer_separator.png");
	private static final Identifier SCROLLER = Identifier.withDefaultNamespace("widget/scroller");
	private static final Identifier SCROLLER_BACKGROUND = Identifier.withDefaultNamespace("widget/scroller_background");
	private static final Identifier TAB = Identifier.withDefaultNamespace("widget/tab");
	private static final Identifier TAB_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/tab_highlighted");
	private static final Identifier TAB_SELECTED = Identifier.withDefaultNamespace("widget/tab_selected");
	private static final Identifier TAB_SELECTED_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/tab_selected_highlighted");

	private static final int TAB_H = 24;
	private static final int TAB_W = 100;
	private static final int FOOTER_H = 33;
	private static final int ROW_H = 24;
	private static final int BUTTON_W = 150;
	private static final int GROUP_PAD = 8;
	private static final int CAPTION_H = 16;
	private static final int GROUP_GAP = 10;

	private static final int PANEL = 0x60000000;
	private static final int PANEL_BORDER = 0x40FFFFFF;
	private static final int CAPTION = 0xFFFFFFFF;

	public enum Tab {
		APPEARANCE, BEHAVIOR, OTHER;

		Component text() {
			return Component.translatable("bsl.tab." + name().toLowerCase(Locale.ROOT));
		}
	}

	/** A rounded panel with a caption and either a preview or a grid of buttons. */
	private static final class Group {
		Component caption;
		boolean preview;
		final List<AbstractWidget> widgets = new ArrayList<>();
		int y;
		int h;
	}

	private final Screen parent;
	private Tab tab = Tab.APPEARANCE;
	private final List<Group> groups = new ArrayList<>();
	private Group current;
	private double scroll;
	private int contentHeight;
	private List<ServerCard> previewCards;
	private double mouseX;
	private double mouseY;

	public BslSettingsScreen(Screen parent) {
		super(Component.translatable("bsl.settings.title"));
		this.parent = parent;
	}

	private static BslConfig config() {
		return BetterServerList.config();
	}

	// ------------------------------------------------------------------ init

	@Override
	protected void init() {
		BslConfig cfg = config();
		Profile p = cfg.profile();
		groups.clear();

		switch (tab) {
			case APPEARANCE -> {
				Group preview = group("bsl.group.preview");
				preview.preview = true;

				group("bsl.group.layout");
				cycle("bsl.option.columns", p.columns, new Integer[]{1, 2, 3}, v -> Component.literal(String.valueOf(v)), v -> p.columns = v);
				List<Integer> scales = new ArrayList<>();
				for (int i = 0; i <= BetterServerListScreen.maxScale(); i++) scales.add(i);
				if (!scales.contains(p.scale)) scales.add(p.scale);
				add(Widgets.<Integer>cycling(
						v -> v == 0 ? Component.translatable("bsl.scale.auto") : Component.literal(String.valueOf(v)), p.scale, scales)
					.withTooltip(v -> Tooltip.create(Component.translatable("bsl.option.scale.desc")))
					.create(0, 0, BUTTON_W, 20, Component.translatable("bsl.option.scale"), (b, v) -> save(() -> p.scale = v)));


				group("bsl.group.cards");
				cycle("bsl.option.theme", p.theme, Theme.values(), Theme::text, v -> p.theme = v);
				cycle("bsl.option.ping", p.ping, PingDisplay.values(), PingDisplay::text, v -> p.ping = v);
				toggle("bsl.option.players", p.showPlayers, v -> p.showPlayers = v);
				toggle("bsl.option.address", p.showAddress, v -> p.showAddress = v);
			}
			case BEHAVIOR -> {
				group("bsl.group.scrolling");
				toggle("bsl.option.smooth_scroll", p.smoothScroll, v -> p.smoothScroll = v);

				group("bsl.group.list");
				List<Integer> refresh = new ArrayList<>();
				for (int s : BslConfig.AUTO_REFRESH_OPTIONS) refresh.add(s);
				if (!refresh.contains(cfg.autoRefreshSeconds)) refresh.add(cfg.autoRefreshSeconds);
				add(Widgets.<Integer>cycling(
						v -> v == 0 ? CommonComponents.OPTION_OFF : Component.translatable("bsl.option.refresh.value", v), cfg.autoRefreshSeconds, refresh)
					.withTooltip(v -> Tooltip.create(Component.translatable("bsl.option.refresh.desc")))
					.create(0, 0, BUTTON_W, 20, Component.translatable("bsl.option.refresh"), (b, v) -> save(() -> cfg.autoRefreshSeconds = v)));
				toggle("bsl.option.one_click_join", cfg.oneClickJoin, v -> cfg.oneClickJoin = v);
				toggle("bsl.option.keep_scroll", cfg.keepScrollOnRefresh, v -> cfg.keepScrollOnRefresh = v);
				toggle("bsl.option.layout_switcher", cfg.layoutSwitcher, v -> cfg.layoutSwitcher = v);
				toggle("bsl.option.confirm_delete", cfg.confirmDelete, v -> cfg.confirmDelete = v);
				toggle("bsl.option.classic_buttons", cfg.classicButtons, v -> cfg.classicButtons = v);
			}
			case OTHER -> {
				group("bsl.group.mod");
				toggle("bsl.option.enabled", cfg.enabled, v -> cfg.enabled = v);
				Tooltip syncTip = Tooltip.create(Component.translatable("bsl.option.sync.recommended").withStyle(Mc.YELLOW)
					.append(Component.literal(" "))
					.append(Component.translatable("bsl.option.sync.desc")));
				add(CycleButton.onOffBuilder(cfg.syncWithVanilla)
					.withTooltip(v -> syncTip)
					.create(0, 0, BUTTON_W, 20, Component.translatable("bsl.option.sync"), (b, v) -> {
						if (v) {
							BslServerList.enableSync(minecraft);
						} else {
							BslServerList.disableSync(minecraft, true);
						}
					}));

				group("bsl.group.reset");
				add(Button.builder(Component.translatable("bsl.option.reset_all").withStyle(Mc.RED),
						b -> Scr.set(new ConfirmScreen(confirmed -> {
							if (confirmed) BetterServerList.resetConfig();
							Scr.set(this);
						}, Component.translatable("bsl.option.reset_all.question"), Component.translatable("bsl.option.reset_all.warning"))))
					.bounds(0, 0, BUTTON_W, 20)
					.tooltip(Tooltip.create(Component.translatable("bsl.option.reset_all.desc")))
					.build());
			}
		}

		// group positions
		int y = 8;
		for (Group g : groups) {
			g.y = y;
			if (g.preview) {
				g.h = CAPTION_H + Math.round(ServerCardRenderer.cardHeight(p) * BetterServerListScreen.listScaleFactor(p)) + GROUP_PAD * 2;
			} else {
				int rows = (g.widgets.size() + 1) / 2;
				g.h = CAPTION_H + rows * ROW_H + GROUP_PAD;
			}
			y += g.h + GROUP_GAP;
		}
		contentHeight = y;
		clampScroll();

		// footer: done in the middle
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
			.bounds(width / 2 - 100, height - 27, 200, 20).build());

		positionWidgets();
	}

	@Override
	protected void repositionElements() {
		// rebuild after coming back from a confirm screen
		rebuildWidgets();
	}

	// ------------------------------------------------------------------ building

	/** Set when the screen has to be rebuilt; done on the next tick, never while a click is being handled. */
	private boolean rebuildPending;

	private void save(Runnable change) {
		change.run();
		config().save();
		if (tab == Tab.APPEARANCE) rebuildPending = true; // preview size depends on these settings
	}

	@Override
	public void tick() {
		super.tick();
		if (rebuildPending) {
			rebuildPending = false;
			rebuildWidgets();
		}
	}

	private Group group(String key) {
		Group g = new Group();
		g.caption = Component.translatable(key);
		groups.add(g);
		current = g;
		return g;
	}

	private void add(AbstractWidget widget) {
		addRenderableWidget(widget);
		current.widgets.add(widget);
	}

	private <T> void cycle(String key, T value, T[] values, Function<T, Component> toText, Consumer<T> setter) {
		Tooltip tip = Tooltip.create(Component.translatable(key + ".desc"));
		add(Widgets.cycling(toText, value, values).withTooltip(v -> tip)
			.create(0, 0, BUTTON_W, 20, Component.translatable(key), (b, v) -> save(() -> setter.accept(v))));
	}

	private void toggle(String key, boolean value, Consumer<Boolean> setter) {
		Tooltip tip = Tooltip.create(Component.translatable(key + ".desc"));
		add(CycleButton.onOffBuilder(value).withTooltip(v -> tip)
			.create(0, 0, BUTTON_W, 20, Component.translatable(key), (b, v) -> save(() -> setter.accept(v))));
	}

	// ------------------------------------------------------------------ geometry

	private int top() {
		return TAB_H;
	}

	private int bottom() {
		return height - FOOTER_H;
	}

	/** Left edge and width of the option panels (two vanilla buttons + gap + padding). */
	private int panelX() {
		return width / 2 - 155 - GROUP_PAD;
	}

	private int panelW() {
		return 310 + GROUP_PAD * 2;
	}

	/** The preview panel is wider so the columns are visible. */
	private int previewX() {
		return (width - previewW()) / 2;
	}

	private int previewW() {
		return Math.max(panelW(), Math.min(width - 32, 640));
	}

	private int maxScroll() {
		return Math.max(0, contentHeight - (bottom() - top()));
	}

	private void clampScroll() {
		scroll = Math.max(0, Math.min(scroll, maxScroll()));
	}

	private void positionWidgets() {
		int top = top();
		int bottom = bottom();
		for (Group g : groups) {
			int gy = top + g.y - (int) scroll;
			for (int i = 0; i < g.widgets.size(); i++) {
				AbstractWidget w = g.widgets.get(i);
				int col = i % 2;
				int row = i / 2;
				boolean alone = col == 0 && i == g.widgets.size() - 1 && g.widgets.size() % 2 == 1 && g.widgets.size() == 1;
				int x = alone ? width / 2 - BUTTON_W / 2 : width / 2 - 155 + col * 160;
				int y = gy + CAPTION_H + row * ROW_H + 2;
				w.setX(x);
				w.setY(y);
				w.visible = y >= top && y + w.getHeight() <= bottom;
			}
		}
	}

	/** Tabs fill the top bar like the vanilla tab navigation (Create World screen). */
	private int[] tabRect(int i) {
		int n = Tab.values().length;
		int total = Math.max(n * 60, width - 56);
		int x0 = (width - total) / 2;
		int x = x0 + total * i / n;
		int x2 = x0 + total * (i + 1) / n;
		return new int[]{x, 0, x2 - x, TAB_H};
	}

	// ------------------------------------------------------------------ input

	@Override
	public void mouseMoved(double mx, double my) {
		mouseX = mx;
		mouseY = my;
		super.mouseMoved(mx, my);
	}

	@Override
	public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent click, boolean doubled) {
		return clickTabs(click.button()) || super.mouseClicked(click, doubled);
	}

	private boolean clickTabs(int button) {
		if (button == InputConstants.MOUSE_BUTTON_LEFT) {
			Tab[] tabs = Tab.values();
			for (int i = 0; i < tabs.length; i++) {
				int[] r = tabRect(i);
				if (mouseX >= r[0] && mouseX < r[0] + r[2] && mouseY >= r[1] && mouseY < r[1] + r[3]) {
					if (tabs[i] != tab) {
						AbstractWidget.playButtonClickSound(minecraft.getSoundManager());
						tab = tabs[i];
						scroll = 0;
						rebuildWidgets();
					}
					return true;
				}
			}
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double horizontalAmount, double verticalAmount) {
		if (my >= top() && my < bottom()) {
			scroll -= verticalAmount * ROW_H;
			clampScroll();
			positionWidgets();
			return true;
		}
		return super.mouseScrolled(mx, my, horizontalAmount, verticalAmount);
	}

	// ------------------------------------------------------------------ render

	@Override
	public void extractBackground(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
		super.extractBackground(ctx, mx, my, delta);
		positionWidgets();
		int top = top();
		int bottom = bottom();

		// vanilla list background + separators
		ctx.blit(RenderPipelines.GUI_TEXTURED, MENU_LIST_BACKGROUND, 0, top, 0.0F, (float) scroll, width, bottom - top, 32, 32);
		ctx.blit(RenderPipelines.GUI_TEXTURED, HEADER_SEPARATOR, 0, top - 2, 0.0F, 0.0F, width, 2, 32, 2);
		ctx.blit(RenderPipelines.GUI_TEXTURED, FOOTER_SEPARATOR, 0, bottom, 0.0F, 0.0F, width, 2, 32, 2);

		// group panels (drawn before the buttons so the buttons sit on top)
		Profile p = config().profile();
		ctx.enableScissor(0, top, width, bottom);
		for (Group g : groups) {
			int gy = top + g.y - (int) scroll;
			if (gy + g.h < top || gy > bottom) continue;
			int x = g.preview ? previewX() : panelX();
			int w = g.preview ? previewW() : panelW();
			// flat, square box with a 1px border (vanilla style)
			ctx.fill(x, gy, x + w, gy + g.h, PANEL);
			ctx.fill(x, gy, x + w, gy + 1, PANEL_BORDER);
			ctx.fill(x, gy + g.h - 1, x + w, gy + g.h, PANEL_BORDER);
			ctx.fill(x, gy + 1, x + 1, gy + g.h - 1, PANEL_BORDER);
			ctx.fill(x + w - 1, gy + 1, x + w, gy + g.h - 1, PANEL_BORDER);
			ctx.centeredText(font, g.caption, x + w / 2, gy + 5, CAPTION);
			if (g.preview) renderPreview(ctx, p, x, gy + CAPTION_H + GROUP_PAD / 2, w, mx, my);
		}
		ctx.disableScissor();

		if (maxScroll() > 0) {
			int view = bottom - top;
			int thumb = Math.max(32, view * view / Math.max(1, contentHeight));
			int ty = top + (int) (scroll * (view - thumb) / maxScroll());
			int x = Math.min(width - 7, previewX() + previewW() + 6);
			ctx.blitSprite(RenderPipelines.GUI_TEXTURED, SCROLLER_BACKGROUND, x, top, 6, view);
			ctx.blitSprite(RenderPipelines.GUI_TEXTURED, SCROLLER, x, ty, 6, thumb);
		}
	}

	/** Your first servers, or example servers when the list is empty. */
	private List<ServerCard> previewCards() {
		if (previewCards == null) {
			previewCards = new ArrayList<>();
			if (parent instanceof BetterServerListScreen bsl) previewCards.addAll(bsl.firstCards(3));
			if (previewCards.isEmpty()) {
				net.minecraft.client.multiplayer.ServerList list = BslServerList.create(minecraft);
				list.load();
				for (int i = 0; i < Math.min(3, list.size()); i++) previewCards.add(new ServerCard(list.get(i)));
			}
			if (previewCards.isEmpty()) {
				previewCards.add(new ServerCard(fakeServer("Better Server List", "play.example.net", "\u00a7aWelcome! \u00a77An example server", 12, 100, 42)));
				previewCards.add(new ServerCard(fakeServer("Survival World", "survival.example.net", "\u00a76Survival \u00a77- season 4", 57, 200, 230)));
				previewCards.add(new ServerCard(fakeServer("Creative Plots", "creative.example.net", "\u00a7bBuild anything", 8, 50, 95)));
			}
		}
		return previewCards;
	}

	/** Draws the preview with the same scale as the server list. */
	private void renderPreview(GuiGraphicsExtractor ctx, Profile p, int px, int y, int pw, int mx, int my) {
		List<ServerCard> sample = previewCards();
		float f = BetterServerListScreen.listScaleFactor(p);
		float availUnits = (pw - GROUP_PAD * 2) / f;
		boolean blocks = ServerCardRenderer.view(p) == nl.ilysnow.betterserverlist.config.Density.BLOCKS;
		int cols;
		int listW;
		int cardW;
		if (blocks) {
			// tiles, like the Blocks layout
			cols = (int) Math.max(1, Math.min(3, (availUnits + 6) / (ServerCardRenderer.BLOCK_W + 6)));
			cardW = ServerCardRenderer.BLOCK_W;
			listW = cols * cardW + (cols - 1) * ServerCardRenderer.GAP_X;
		} else {
			cols = Math.max(1, Math.min(3, p.columns));
			while (cols > 1 && (availUnits - (cols - 1) * ServerCardRenderer.GAP_X) / cols < 110) cols--;
			listW = (int) Math.min(availUnits, cols * ServerCardRenderer.MAX_CARD_WIDTH + (cols - 1) * ServerCardRenderer.GAP_X);
			cardW = (listW - (cols - 1) * ServerCardRenderer.GAP_X) / cols;
		}
		int cardH = ServerCardRenderer.cardHeight(p);
		int originX = px + Math.round((pw - listW * f) / 2);
		if ((p.theme.listOverlay >>> 24) != 0) {
			ctx.fill(originX - 2, y - 2, originX + Math.round(listW * f) + 2, y + Math.round(cardH * f) + 2, p.theme.listOverlay);
		}
		int umx = (int) Math.floor((mx - originX) / f);
		int umy = (int) Math.floor((my - y) / f);
		Matrix3x2fStack m = ctx.pose();
		m.pushMatrix();
		m.translate(originX, y);
		m.scale(f, f);
		List<Component> ignored = new ArrayList<>();
		for (int i = 0; i < Math.min(cols, sample.size()); i++) {
			int x = i * (cardW + ServerCardRenderer.GAP_X);
			boolean hovered = ServerCardRenderer.inside(umx, umy, x, 0, cardW, cardH);
			boolean fav = config().isFavorite(sample.get(i).ip());
			ServerCardRenderer.render(ctx, minecraft, sample.get(i), p, x, 0, cardW, cardH, umx, umy, hovered, false, fav, i, ignored);
		}
		m.popMatrix();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
		super.extractRenderState(ctx, mx, my, delta);
		mouseX = mx;
		mouseY = my;

		// vanilla tabs (same textures as the Create World screen)
		Tab[] tabs = Tab.values();
		for (int i = 0; i < tabs.length; i++) {
			int[] r = tabRect(i);
			boolean selected = tabs[i] == tab;
			boolean hover = mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
			Identifier sprite = selected ? (hover ? TAB_SELECTED_HIGHLIGHTED : TAB_SELECTED) : (hover ? TAB_HIGHLIGHTED : TAB);
			ctx.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, r[0], r[1], r[2], r[3]);
			Component motd = tabs[i].text();
			int color = selected ? 0xFFFFFFFF : 0xFFA0A0A0;
			ctx.centeredText(font, motd, r[0] + r[2] / 2, r[1] + (r[3] - 8) / 2 + (selected ? 0 : 1), color);
			if (selected) {
				int tw = font.width(motd);
				ctx.fill(r[0] + (r[2] - tw) / 2, r[1] + r[3] - 4, r[0] + (r[2] + tw) / 2, r[1] + r[3] - 3, 0xFFFFFFFF);
			}
		}

		// version number, bottom right (normal size so it stays crisp)
		String version = "v" + BetterServerList.version();
		ctx.text(font, version, width - font.width(version) - 6, height - 14, 0xFF808080);
	}

	// ------------------------------------------------------------------ drawing helpers

	private static ServerData fakeServer(String name, String address, String motd, int online, int max, long ping) {
		ServerData s = new ServerData(name, address, Mc.OTHER);
		s.motd = Component.literal(motd);
		s.ping = ping;
		s.protocol = net.minecraft.SharedConstants.getProtocolVersion();
		s.players = new ServerStatus.Players(max, online, List.of());
		s.status = Component.translatable("multiplayer.status.player_count",
			Component.literal(Integer.toString(online)).withStyle(Mc.GRAY),
			Component.literal(Integer.toString(max)).withStyle(Mc.GRAY)).withStyle(Mc.DARK_GRAY);
		s.setState(Mc.SUCCESSFUL);
		return s;
	}

	@Override
	public void onClose() {
		config().save();
		if (minecraft == null) return;
		if (!config().enabled && parent instanceof BetterServerListScreen bsl) {
			Scr.set(new JoinMultiplayerScreen(bsl.getParent()));
		} else {
			Scr.set(parent);
		}
	}
}
