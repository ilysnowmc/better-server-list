package nl.ilysnow.betterserverlist.screen;

import nl.ilysnow.betterserverlist.compat.Ids;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import net.minecraft.SharedConstants;
//#if MC>=12000
import net.minecraft.client.gui.DrawContext;
//#else
//$$ import nl.ilysnow.betterserverlist.compat.DrawContext;
//#endif
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.Screen;
//#if MC>=12003
import net.minecraft.client.gui.screen.multiplayer.AddServerScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.DirectConnectScreen;
//#else
//$$ import net.minecraft.client.gui.screen.AddServerScreen;
//$$ import net.minecraft.client.gui.screen.ConnectScreen;
//$$ import net.minecraft.client.gui.screen.DirectConnectScreen;
//#endif
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
//#if MC>=12109
import net.minecraft.client.input.KeyInput;
//#endif
import net.minecraft.client.network.LanServerInfo;
import net.minecraft.client.network.LanServerQueryManager;
import net.minecraft.client.network.MultiplayerServerListPinger;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import nl.ilysnow.betterserverlist.compat.Gfx;
import nl.ilysnow.betterserverlist.compat.Sounds;
import nl.ilysnow.betterserverlist.BetterServerList;
import nl.ilysnow.betterserverlist.ServerKeys;
import nl.ilysnow.betterserverlist.BslServerList;
import nl.ilysnow.betterserverlist.compat.Keys;
import nl.ilysnow.betterserverlist.compat.Mc;
import nl.ilysnow.betterserverlist.compat.Screens;
import nl.ilysnow.betterserverlist.compat.Widgets;
import nl.ilysnow.betterserverlist.config.BslConfig;
import nl.ilysnow.betterserverlist.config.ListFilter;
import nl.ilysnow.betterserverlist.config.Profile;
import nl.ilysnow.betterserverlist.config.SortMode;
import nl.ilysnow.betterserverlist.config.Density;
import nl.ilysnow.betterserverlist.config.Theme;
import org.lwjgl.glfw.GLFW;

import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The Better Server List multiplayer screen.
 *
 * <p>The server list itself is laid out in "list units". When a custom scale is chosen the list
 * is drawn with a matrix scale of (listScale / guiScale), which keeps text pixel perfect because
 * every list unit is a whole number of real pixels.
 */
public class BetterServerListScreen extends Screen {
	/**
	 * Ping threads. Vanilla bug: spamming refresh queues new pings behind old connections that are
	 * still hanging, so servers stay on "pinging". We replace the whole pool on every refresh and
	 * ignore stale tasks, so new pings always start right away.
	 */
	private static volatile ExecutorService pingPool = newPingPool();
	private static final AtomicInteger PING_GENERATION = new AtomicInteger();
	/** A ping that takes longer than this is retried. */
	private static final long PING_TIMEOUT_MS = 15000L;

	private static ExecutorService newPingPool() {
		return Executors.newFixedThreadPool(6,
			new ThreadFactoryBuilder().setNameFormat("BSL Server Pinger #%d").setDaemon(true).build());
	}

	private static final Identifier HEADER_SEPARATOR = Ids.vanilla("textures/gui/header_separator.png");
	private static final Identifier FOOTER_SEPARATOR = Ids.vanilla("textures/gui/footer_separator.png");
	private static final Identifier SCROLLER = Ids.vanilla("widget/scroller");

	private static final Text CANNOT_RESOLVE = Text.translatable("multiplayer.status.cannot_resolve").formatted(Mc.DARK_RED);
	private static final Text CANNOT_CONNECT = Text.translatable("multiplayer.status.cannot_connect").formatted(Mc.DARK_RED);

	private static final int LIST_TOP = 34;
	private static final int DRAG_THRESHOLD = 4;

	private final Screen parent;
	private final MultiplayerServerListPinger pinger = new MultiplayerServerListPinger();
	private ServerList serverList;
	private int loadedGeneration = -1;

	private LanServerQueryManager.LanServerEntryList lanEntries;
	private LanServerQueryManager.LanServerDetector lanDetector;
	private List<LanServerInfo> lanServers = new ArrayList<>();

	private final Map<ServerInfo, ServerCard> cards = new IdentityHashMap<>();
	private final Map<LanServerInfo, ServerCard> lanCards = new IdentityHashMap<>();
	private final List<Placed> placed = new ArrayList<>();
	private final List<Text> tooltip = new ArrayList<>();
	private final Map<ServerInfo, Long> pingStarted = new IdentityHashMap<>();

	private ServerCard selected;
	private double scroll;
	private double targetScroll;
	private long lastFrameNanos;
	private boolean draggingScrollbar;
	private double lastMouseX;
	private double lastMouseY;
	private long lastAutoRefresh = Util.getMeasuringTimeMs();
	private String search = "";
	private ContextMenu menu;

	// address popup
	private ServerCard dialogCard;
	private TextFieldWidget dialogField;
	private CyclingButtonWidget<ServerInfo.ResourcePackPolicy> dialogPacks;
	private ButtonWidget dialogDone;
	private ButtonWidget dialogCancel;

	// welcome popup (shown once)
	private ButtonWidget tutorialClose;

	// inline rename
	private TextFieldWidget editField;
	private ServerCard editCard;
	private boolean editAddress;

	// drag & drop
	private ServerCard pressCard;
	private double pressX;
	private double pressY;
	private double grabDX;
	private double grabDY;
	private boolean dragging;
	private int dropColumn;
	private int dropIndex;

	private TextFieldWidget searchField;

	// view switcher (top left)
	private static final int VIEW_X = 8;
	private static final int VIEW_Y = 8;
	private static final int VIEW_SEG_W = 22;
	private static final int VIEW_H = 20;
	private static final Identifier BUTTON = Ids.vanilla("widget/button");
	private static final Identifier BUTTON_DISABLED = Ids.vanilla("widget/button_disabled");
	private static final Identifier BUTTON_HIGHLIGHTED = Ids.vanilla("widget/button_highlighted");

	// carousel
	private int carouselIndex;
	private double carouselPos;
	private long carouselNanos;
	private static final Identifier PAGE_FORWARD = Ids.vanilla("widget/page_forward");
	private static final Identifier PAGE_FORWARD_HIGHLIGHTED = Ids.vanilla("widget/page_forward_highlighted");
	private static final Identifier PAGE_BACKWARD = Ids.vanilla("widget/page_backward");
	private static final Identifier PAGE_BACKWARD_HIGHLIGHTED = Ids.vanilla("widget/page_backward_highlighted");
	private ButtonWidget joinButton;
	private ButtonWidget editButton;
	private ButtonWidget deleteButton;

	// layout (GUI units)
	private int listTop;
	private int listBottom;
	// layout (list units)
	private float scale = 1F;
	private int realPixelsPerUnit = 1;
	private int columns = 1;
	private int listX;
	private int listW;
	private int cardW;
	private int cardH;
	private int contentHeight;

	/** A card (or the LAN header when card == null) positioned in list units. */
	private record Placed(ServerCard card, int x, int y, int w, int h, int column) {
		boolean header() {
			return card == null;
		}
	}

	public BetterServerListScreen(Screen parent) {
		super(Text.translatable("multiplayer.title"));
		this.parent = parent;
	}

	public Screen getParent() {
		return parent;
	}

	private static BslConfig config() {
		return BetterServerList.config();
	}

	private static Profile profile() {
		return config().profile();
	}

	// ------------------------------------------------------------------ init

	@Override
	protected void init() {
		ensureRunning();
		BslConfig cfg = config();
		Profile p = profile();

		// --- top bar: search + favorites | refresh ---
		int y = 8;
		// with classic buttons the refresh button sits at the bottom instead
		if (!cfg.classicButtons) addDrawableChild(IconButtons.create(width - 28, y, "refresh", Text.translatable("selectServer.refresh"), this::refresh));

		// search | favorites
		int sw = Math.min(120, Math.max(60, width - 2 * 120));
		int groupW = sw + 23;
		int leftLimit = cfg.layoutSwitcher ? VIEW_X + VIEW_SEG_W * VIEWS.length + 8 : 8;
		int sx = Math.max(leftLimit, width / 2 - groupW / 2);
		searchField = new TextFieldWidget(textRenderer, sx, y + 1, sw, 18, Text.translatable("bsl.search"));
		searchField.setMaxLength(64);
		searchField.setText(search);
		searchField.setPlaceholder(Text.translatable("bsl.search").formatted(Mc.DARK_GRAY));
		searchField.setChangedListener(s -> {
			search = s;
			targetScroll = 0;
		});
		addDrawableChild(searchField);

		boolean favOnly = p.filter == ListFilter.FAVORITES;
		// 19x19 so the 13x13 star sits exactly in the middle
		addDrawableChild(IconButtons.create(sx + sw + 4, y, 19, favOnly ? "favorites_on" : "favorites", 13,
			Text.translatable(favOnly ? "bsl.toolbar.favorites.on" : "bsl.toolbar.favorites.off"), () -> {
				Profile pr = profile();
				pr.filter = pr.filter == ListFilter.FAVORITES ? ListFilter.ALL : ListFilter.FAVORITES;
				config().save();
				setScrollInstant(0);
				rebuildPending = true; // rebuilt on the next tick, not while the click is handled
			}));

		// --- optional classic vanilla buttons ---
		joinButton = null;
		editButton = null;
		deleteButton = null;
		if (cfg.classicButtons) {
			int blockW = Math.min(308, width - 34 - 8);
			int blockX = Math.max(34, (width - blockW) / 2);
			int w3 = (blockW - 8) / 3;
			int w4 = (blockW - 12) / 4;
			int row1 = height - 52;
			int row2 = height - 28;
			joinButton = addDrawableChild(ButtonWidget.builder(Text.translatable("selectServer.select"), b -> joinSelected())
				.dimensions(blockX, row1, w3, 20).build());
			addDrawableChild(ButtonWidget.builder(Text.translatable("selectServer.direct"), b -> openDirectConnect())
				.dimensions(blockX + w3 + 4, row1, w3, 20).build());
			addDrawableChild(ButtonWidget.builder(Text.translatable("selectServer.add"), b -> openAddServer())
				.dimensions(blockX + (w3 + 4) * 2, row1, blockW - (w3 + 4) * 2, 20).build());
			editButton = addDrawableChild(ButtonWidget.builder(Text.translatable("selectServer.edit"), b -> openEditServer())
				.dimensions(blockX, row2, w4, 20).build());
			deleteButton = addDrawableChild(ButtonWidget.builder(Text.translatable("selectServer.delete"), b -> deleteSelected())
				.dimensions(blockX + w4 + 4, row2, w4, 20).build());
			addDrawableChild(ButtonWidget.builder(Text.translatable("selectServer.refresh"), b -> refresh())
				.dimensions(blockX + (w4 + 4) * 2, row2, w4, 20).build());
			addDrawableChild(ButtonWidget.builder(ScreenTexts.BACK, b -> close())
				.dimensions(blockX + (w4 + 4) * 3, row2, blockW - (w4 + 4) * 3, 20).build());
		}

		if (!cfg.classicButtons) {
			addDrawableChild(ButtonWidget.builder(ScreenTexts.BACK, b -> close())
				.dimensions(width - 8 - 60, height - 26, 60, 20).build());
		}

		// --- settings gear, bottom left ---
		addDrawableChild(IconButtons.create(8, height - (cfg.classicButtons ? 28 : 26), "settings",
			Text.translatable("bsl.settings.title"), () -> client.setScreen(new BslSettingsScreen(this))));

		updateButtons();
	}

	//#if MC>=12102
	@Override
	//#endif
	protected void refreshWidgetPositions() {
		clearAndInit();
	}

	@Override
	public void onDisplayed() {
		super.onDisplayed();
		ensureRunning();
	}

	/** Loads the server list (again if its source changed) and starts the LAN scanner. */
	private void ensureRunning() {
		if (client == null) return;
		if (serverList == null || loadedGeneration != BetterServerList.listGeneration) {
			for (ServerCard c : cards.values()) c.destroyIcon();
			cards.clear();
			selected = null;
			loadedGeneration = BetterServerList.listGeneration;
			serverList = BslServerList.create(client);
			serverList.loadFile();
		}
		// restart pings that were cut off when the screen was left
		for (int i = 0; i < serverList.size(); i++) {
			ServerInfo s = serverList.get(i);
			if (Mc.status(s) == Mc.PINGING) Mc.setStatus(s, Mc.INITIAL);
		}
		if (lanDetector == null && profile().showLan) {
			try {
				lanEntries = new LanServerQueryManager.LanServerEntryList();
				lanDetector = new LanServerQueryManager.LanServerDetector(lanEntries);
				lanDetector.start();
			} catch (Exception e) {
				BetterServerList.LOGGER.warn("LAN scanner could not start: {}", e.getMessage());
				lanDetector = null;
			}
		}
	}

	private void stopLan() {
		if (lanDetector != null) {
			lanDetector.interrupt();
			lanDetector = null;
		}
	}

	@Override
	public void removed() {
		if (tutorialClose != null) {
			remove(tutorialClose);
			tutorialClose = null;
		}
		cancelEdit();
		closeDialog();
		pinger.cancel();
		stopLan();
		for (ServerCard c : cards.values()) c.destroyIcon();
		super.removed();
	}

	@Override
	public void close() {
		if (client != null) client.setScreen(parent);
	}

	// ------------------------------------------------------------------ first run

	/** Asks once whether the existing vanilla server list should be used. */
	private void handleFirstRun() {
		BslConfig cfg = config();
		cfg.firstRunHandled = true;
		ServerList vanilla = new ServerList(client);
		vanilla.loadFile();
		if (vanilla.size() == 0) {
			// fresh install / new modpack: nothing to sync, just use the (empty) vanilla list
			cfg.syncWithVanilla = true;
			cfg.save();
			return;
		}
		cfg.save();
		client.setScreen(new ConfirmScreen(yes -> {
			if (yes) {
				BslServerList.enableSync(client);
			} else {
				BslServerList.disableSync(client, false);
			}
			client.setScreen(this);
		}, Text.translatable("bsl.sync.title"), Text.translatable("bsl.sync.message", vanilla.size()),
			Text.translatable("bsl.sync.yes").formatted(Mc.GREEN), Text.translatable("bsl.sync.no")));
	}

	// ------------------------------------------------------------------ tick / pinging

	/** Set when the screen has to be rebuilt from inside a button callback. */
	private boolean rebuildPending;

	@Override
	public void tick() {
		super.tick();
		if (rebuildPending) {
			rebuildPending = false;
			clearAndInit();
		}
		if (serverList == null) return;
		BslConfig cfg = config();
		if (!cfg.firstRunHandled) {
			handleFirstRun();
			return;
		}
		if (!cfg.tutorialShown && tutorialClose == null && client.currentScreen == this) openTutorial();
		pinger.tick();

		if (cfg.autoRefreshSeconds > 0) {
			long now = Util.getMeasuringTimeMs();
			if (now - lastAutoRefresh > cfg.autoRefreshSeconds * 1000L) {
				lastAutoRefresh = now;
				for (int i = 0; i < serverList.size(); i++) {
					ServerInfo s = serverList.get(i);
					if (Mc.status(s) != Mc.PINGING) Mc.setStatus(s, Mc.INITIAL);
				}
			}
		}

		long now = Util.getMeasuringTimeMs();
		for (int i = 0; i < serverList.size(); i++) {
			ServerInfo s = serverList.get(i);
			if (Mc.status(s) == Mc.PINGING) {
				// watchdog: retry pings that hang
				Long started = pingStarted.get(s);
				if (started != null && now - started > PING_TIMEOUT_MS) Mc.setStatus(s, Mc.INITIAL);
			}
			if (Mc.status(s) == Mc.INITIAL) startPing(s);
		}

		if (lanEntries != null) {
			List<LanServerInfo> updated = lanEntries.getEntriesIfUpdated();
			if (updated != null) lanServers = new ArrayList<>(updated);
		}
		if (!profile().showLan) stopLan();
		updateButtons();
	}

	private void startPing(ServerInfo s) {
		Mc.setStatus(s, Mc.PINGING);
		s.label = Text.empty();
		s.playerCountLabel = Text.empty();
		pingStarted.put(s, Util.getMeasuringTimeMs());
		final boolean useNative = client.options.shouldUseNativeTransport();
		final ServerList list = serverList;
		final int generation = PING_GENERATION.get();
		pingPool.submit(() -> {
			if (generation != PING_GENERATION.get()) return; // stale task from before a refresh
			try {
				//#if MC>=12111
				pinger.add(s, () -> client.execute(list::saveFile),
					() -> Mc.setStatus(s, s.protocolVersion == SharedConstants.getProtocolVersion() ? Mc.SUCCESSFUL : Mc.INCOMPATIBLE),
					net.minecraft.network.NetworkingBackend.remote(useNative));
				//#elseif MC>=12005
				//$$ pinger.add(s, () -> client.execute(list::saveFile),
				//$$ 	() -> Mc.setStatus(s, s.protocolVersion == SharedConstants.getProtocolVersion() ? Mc.SUCCESSFUL : Mc.INCOMPATIBLE));
				//#else
				//$$ // before 1.20.5 the state follows from the ping result itself
				//$$ pinger.add(s, () -> client.execute(list::saveFile));
				//#endif
			} catch (Exception e) {
				Mc.setStatus(s, Mc.UNREACHABLE);
				s.label = e instanceof UnknownHostException ? CANNOT_RESOLVE : CANNOT_CONNECT;
			}
		});
	}

	// ------------------------------------------------------------------ scale

	/** Highest pixel-perfect scale this window supports (same rule as the vanilla GUI scale). */
	public static int maxScale() {
		var client = net.minecraft.client.MinecraftClient.getInstance();
		return Math.max(1, client.getWindow().calculateScaleFactor(0, false));
	}

	private void updateScale() {
		int gui = Math.max(1, (int) client.getWindow().getScaleFactor());
		int wanted = profile().scale;
		if (wanted <= 0) {
			realPixelsPerUnit = gui;
		} else {
			realPixelsPerUnit = Math.min(wanted, maxScale());
		}
		scale = (float) realPixelsPerUnit / gui;
	}

	/** Scale factor (list units -> GUI units) for a profile, same rule as the server list uses. */
	public static float listScaleFactor(Profile p) {
		var client = net.minecraft.client.MinecraftClient.getInstance();
		int gui = Math.max(1, (int) client.getWindow().getScaleFactor());
		int real = p.scale <= 0 ? gui : Math.min(p.scale, maxScale());
		return (float) real / gui;
	}

	/** The first servers of the list (for the settings preview). */
	public List<ServerCard> firstCards(int n) {
		List<ServerCard> out = new ArrayList<>();
		if (serverList == null) return out;
		for (int i = 0; i < Math.min(n, serverList.size()); i++) {
			out.add(cards.computeIfAbsent(serverList.get(i), ServerCard::new));
		}
		return out;
	}

	private double toListX(double guiX) {
		return guiX / scale;
	}

	private double toListY(double guiY) {
		return (guiY - listTop) / scale + scroll;
	}

	private double viewHeightUnits() {
		return (listBottom - listTop) / scale;
	}

	// ------------------------------------------------------------------ layout

	/** Config key of a card (see {@link ServerKeys}). */
	private String key(ServerCard c) {
		return c.isLan() ? BslConfig.key(c.address()) : key(c.server);
	}

	private String key(ServerInfo s) {
		return ServerKeys.key(serverList, s);
	}

	/** Runs a change to the server list while keeping every server's column and favorite. */
	private void preserveKeys(Runnable change) {
		ServerKeys.preserve(serverList, config(), change);
	}

	/** All servers that pass the search/filter, split per column and sorted. */
	private List<List<ServerCard>> visibleColumns() {
		Profile p = profile();
		BslConfig cfg = config();
		List<List<ServerCard>> cols = new ArrayList<>();
		for (int i = 0; i < columns; i++) cols.add(new ArrayList<>());
		if (serverList == null) return cols;

		// build cards and clean up removed servers
		Map<ServerInfo, Boolean> alive = new IdentityHashMap<>();
		List<ServerCard> all = new ArrayList<>();
		for (int i = 0; i < serverList.size(); i++) {
			ServerInfo s = serverList.get(i);
			alive.put(s, Boolean.TRUE);
			ServerCard c = cards.computeIfAbsent(s, ServerCard::new);
			c.index = i;
			all.add(c);
		}
		Iterator<Map.Entry<ServerInfo, ServerCard>> it = cards.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<ServerInfo, ServerCard> e = it.next();
			if (!alive.containsKey(e.getKey())) {
				e.getValue().destroyIcon();
				if (selected == e.getValue()) selected = null;
				it.remove();
			}
		}

		// give servers without a column the emptiest column
		int[] counts = new int[columns];
		for (ServerCard c : all) {
			Integer col = cfg.serverColumns.get(key(c));
			if (col != null) counts[Math.min(col, columns - 1)]++;
		}
		boolean changed = false;
		for (ServerCard c : all) {
			if (cfg.serverColumns.containsKey(key(c))) continue;
			int best = 0;
			for (int i = 1; i < columns; i++) if (counts[i] < counts[best]) best = i;
			cfg.serverColumns.put(key(c), best);
			counts[best]++;
			changed = true;
		}
		if (changed) cfg.save();

		String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
		for (ServerCard c : all) {
			if (p.filter == ListFilter.FAVORITES && !cfg.isFavorite(key(c.server))) continue;
			if (!q.isEmpty() && !matches(c.server, q)) continue;
			int col = Math.max(0, Math.min(cfg.serverColumns.getOrDefault(key(c), 0), columns - 1));
			cols.get(col).add(c);
		}

		Comparator<ServerCard> order = switch (p.sort) {
			case NAME -> Comparator.comparing((ServerCard c) -> c.server.name == null ? "" : c.server.name, String.CASE_INSENSITIVE_ORDER);
			case PING -> Comparator.comparingLong(BetterServerListScreen::pingKey);
			case PLAYERS -> Comparator.comparingInt((ServerCard c) -> c.server.players == null ? -1 : c.server.players.online()).reversed();
			default -> Comparator.comparingInt(c -> c.index);
		};
		if (p.favoritesFirst && p.sort != SortMode.MANUAL) {
			order = Comparator.comparingInt((ServerCard c) -> cfg.isFavorite(key(c.server)) ? 0 : 1).thenComparing(order);
		}
		Comparator<ServerCard> finalOrder = order.thenComparingInt(c -> c.index);
		for (List<ServerCard> col : cols) col.sort(finalOrder);
		return cols;
	}

	private static long pingKey(ServerCard c) {
		ServerInfo s = c.server;
		if (Mc.status(s) == Mc.SUCCESSFUL && s.ping >= 0) return s.ping;
		return Long.MAX_VALUE;
	}

	private static boolean matches(ServerInfo s, String q) {
		if (s.name != null && s.name.toLowerCase(Locale.ROOT).contains(q)) return true;
		if (s.address != null && s.address.toLowerCase(Locale.ROOT).contains(q)) return true;
		return s.label != null && s.label.getString().toLowerCase(Locale.ROOT).contains(q);
	}

	/** Blocks layout: tiles in a grid that fills the width of the screen. */
	private void layoutBlocks(List<List<ServerCard>> cols, Profile p, float unitsW) {
		int gap = 6;
		int avail = (int) Math.max(ServerCardRenderer.BLOCK_W, Math.min(unitsW - 24, 900));
		int perRow = Math.max(1, (avail + gap) / (ServerCardRenderer.BLOCK_W + gap));
		int tileW = Math.min(140, (avail - gap * (perRow - 1)) / perRow);
		int tileH = ServerCardRenderer.BLOCK_H;
		listW = perRow * tileW + gap * (perRow - 1);
		listX = (int) ((unitsW - listW) / 2);
		cardW = tileW;
		cardH = tileH;
		List<ServerCard> all = new ArrayList<>();
		for (List<ServerCard> col : cols) all.addAll(col);
		all.sort(Comparator.comparingInt(c -> c.index));
		int y = 4;
		y = placeTiles(all, perRow, tileW, tileH, gap, y);
		if (p.showLan) {
			y += 2;
			placed.add(new Placed(null, listX, y, listW, 20, -1));
			y += 22;
			Map<LanServerInfo, Boolean> alive = new IdentityHashMap<>();
			List<ServerCard> lan = new ArrayList<>();
			for (LanServerInfo info : lanServers) {
				alive.put(info, Boolean.TRUE);
				lan.add(lanCards.computeIfAbsent(info, ServerCard::new));
			}
			lanCards.keySet().removeIf(k -> !alive.containsKey(k));
			y = placeTiles(lan, perRow, tileW, tileH, gap, y);
		}
		contentHeight = y + 2;
		clampScroll();
	}

	private int placeTiles(List<ServerCard> list, int perRow, int tileW, int tileH, int gap, int y) {
		for (int i = 0; i < list.size(); i++) {
			int col = i % perRow;
			if (col == 0 && i > 0) y += tileH + gap;
			placed.add(new Placed(list.get(i), listX + col * (tileW + gap), y, tileW, tileH, col));
		}
		if (!list.isEmpty()) y += tileH + gap;
		return y;
	}

	/**
	 * Spreads the servers over the new number of columns, keeping the order you read them in
	 * (left to right, top to bottom), so no column stays empty.
	 */
	private void redistributeColumns(int oldCols, int newCols) {
		BslConfig cfg = config();
		List<List<ServerInfo>> old = new ArrayList<>();
		for (int c = 0; c < oldCols; c++) old.add(new ArrayList<>());
		for (int i = 0; i < serverList.size(); i++) {
			ServerInfo s = serverList.get(i);
			Integer c = cfg.serverColumns.get(key(s));
			int col = c == null ? 0 : Math.max(0, Math.min(c, oldCols - 1));
			old.get(col).add(s);
		}
		List<ServerInfo> sequence = new ArrayList<>();
		for (int row = 0; ; row++) {
			boolean any = false;
			for (List<ServerInfo> col : old) {
				if (row < col.size()) {
					sequence.add(col.get(row));
					any = true;
				}
			}
			if (!any) break;
		}
		// put the servers in reading order, then deal them out over the columns
		for (int i = 0; i < sequence.size(); i++) {
			int j = i;
			while (j < serverList.size() && serverList.get(j) != sequence.get(i)) j++;
			while (j > i) {
				serverList.swapEntries(j - 1, j);
				j--;
			}
		}
		// keys depend on the order, so they are written once everything is in place
		for (int i = 0; i < sequence.size(); i++) cfg.serverColumns.put(key(sequence.get(i)), i % newCols);
		serverList.saveFile();
		cfg.save();
	}

	private int columnX(int col) {
		return listX + col * (cardW + ServerCardRenderer.GAP_X);
	}

	private int columnWidth(int col) {
		return col == columns - 1 ? listX + listW - columnX(col) : cardW;
	}

	private void layout() {
		updateScale();
		Profile p = profile();
		listTop = LIST_TOP;
		listBottom = height - (config().classicButtons ? 60 : 32);
		columns = Math.max(1, Math.min(3, p.columns));
		float unitsW = width / scale;
		listW = (int) Math.max(150, Math.min(unitsW - 24, columns * ServerCardRenderer.MAX_CARD_WIDTH + (columns - 1) * ServerCardRenderer.GAP_X));
		listX = (int) ((unitsW - listW) / 2);
		cardW = (listW - (columns - 1) * ServerCardRenderer.GAP_X) / columns;
		cardH = ServerCardRenderer.cardHeight(p);
		placed.clear();
		if (p.lastColumns != columns) {
			if (p.lastColumns > 0 && serverList != null) redistributeColumns(p.lastColumns, columns);
			p.lastColumns = columns;
			config().save();
		}

		List<List<ServerCard>> cols = visibleColumns();
		if (ServerCardRenderer.view(p) == Density.BLOCKS) {
			layoutBlocks(cols, p, unitsW);
			return;
		}
		int maxY = 2;
		boolean flow = !canReorder();
		if (flow) {
			// favorites / search results: simply fill left to right, ignoring the column each server lives in
			List<ServerCard> all = new ArrayList<>();
			for (List<ServerCard> col : cols) all.addAll(col);
			all.sort(Comparator.comparingInt(c -> c.index));
			int y = 2;
			for (int i = 0; i < all.size(); i++) {
				int c = i % columns;
				if (c == 0 && i > 0) y += cardH + ServerCardRenderer.GAP_Y;
				placed.add(new Placed(all.get(i), columnX(c), y, columnWidth(c), cardH, c));
			}
			if (!all.isEmpty()) y += cardH + ServerCardRenderer.GAP_Y;
			maxY = y;
		} else {
			for (int c = 0; c < columns; c++) {
				int y = 2;
				for (ServerCard card : cols.get(c)) {
					placed.add(new Placed(card, columnX(c), y, columnWidth(c), cardH, c));
					y += cardH + ServerCardRenderer.GAP_Y;
				}
				maxY = Math.max(maxY, y);
			}
		}
		int y = maxY;

		if (p.showLan) {
			y += 2;
			placed.add(new Placed(null, listX, y, listW, 20, -1));
			y += 22;
			Map<LanServerInfo, Boolean> alive = new IdentityHashMap<>();
			int i = 0;
			for (LanServerInfo info : lanServers) {
				alive.put(info, Boolean.TRUE);
				ServerCard card = lanCards.computeIfAbsent(info, ServerCard::new);
				int col = i % columns;
				if (col == 0 && i > 0) y += cardH + ServerCardRenderer.GAP_Y;
				placed.add(new Placed(card, columnX(col), y, columnWidth(col), cardH, col));
				i++;
			}
			if (i > 0) y += cardH + ServerCardRenderer.GAP_Y;
			lanCards.keySet().removeIf(k -> !alive.containsKey(k));
		}
		contentHeight = y + 2;
		clampScroll();
	}

	private double maxScroll() {
		return Math.max(0, contentHeight - viewHeightUnits());
	}

	private void clampScroll() {
		targetScroll = Math.max(0, Math.min(targetScroll, maxScroll()));
		scroll = Math.max(0, Math.min(scroll, maxScroll()));
	}

	private void setScrollInstant(double value) {
		targetScroll = value;
		scroll = value;
		clampScroll();
	}

	private Placed placedOf(ServerCard card) {
		for (Placed pl : placed) if (pl.card() == card) return pl;
		return null;
	}

	private Placed cardAt(double guiX, double guiY) {
		if (guiY < listTop || guiY >= listBottom) return null;
		double ux = toListX(guiX);
		double uy = toListY(guiY);
		for (Placed pl : placed) {
			if (!pl.header() && ServerCardRenderer.inside(ux, uy, pl.x(), pl.y(), pl.w(), pl.h())) return pl;
		}
		return null;
	}

	// ------------------------------------------------------------------ render

	//#if MC>=12000
	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
	//#else
	//$$ @Override
	//$$ public void render(net.minecraft.client.util.math.MatrixStack matrices, int mouseX, int mouseY, float delta) {
	//$$ 	DrawContext ctx = new DrawContext(matrices, this);
	//#endif
		//#if MC>=12002
		super.render(ctx, mouseX, mouseY, delta);
		//#elseif MC>=12000
		//$$ renderBackground(ctx); // before 1.20.2 screens draw their own background
		//$$ super.render(ctx, mouseX, mouseY, delta);
		//#else
		//$$ renderBackground(matrices);
		//$$ super.render(matrices, mouseX, mouseY, delta);
		//#endif
		lastMouseX = mouseX;
		lastMouseY = mouseY;
		layout();
		updateSmoothScroll();
		if (dragging) autoScrollWhileDragging();

		Profile p = profile();
		BslConfig cfg = config();
		tooltip.clear();
		boolean interactive = menu == null && !dragging && dialogField == null && tutorialClose == null;
		boolean pointer = false;

		if (ServerCardRenderer.view(p) == Density.CAROUSEL) {
			renderListBackground(ctx, p);
			pointer = renderCarousel(ctx, mouseX, mouseY, interactive);
		} else {
		// list background (vanilla textures, follows resource packs)
		int viewH = listBottom - listTop;
		Gfx.listBackground(ctx, 0, listTop, (float) width, (float) (listBottom + (int) scroll), width, viewH);
		if ((p.theme.listOverlay >>> 24) != 0) ctx.fill(0, listTop, width, listBottom, p.theme.listOverlay);
		Gfx.texture(ctx, HEADER_SEPARATOR, 0, listTop - 2, 0.0F, 0.0F, width, 2, 32, 2);
		Gfx.texture(ctx, FOOTER_SEPARATOR, 0, listBottom, 0.0F, 0.0F, width, 2, 32, 2);

		boolean mouseInList = interactive && mouseY >= listTop && mouseY < listBottom;
		int mx = (int) Math.floor(toListX(mouseX));
		int my = (int) Math.floor(toListY(mouseY));
		// snap the scroll offset to whole real pixels so text stays crisp
		float renderScroll = (float) (Math.round(scroll * realPixelsPerUnit) / (double) realPixelsPerUnit);

		ctx.enableScissor(0, listTop, width, listBottom);
		Gfx.push(ctx);
		Gfx.translate(ctx, 0, listTop);
		Gfx.scale(ctx, scale, scale);
		Gfx.translate(ctx, 0, -renderScroll);
		double view = viewHeightUnits();
		int anim = 0;
		for (Placed pl : placed) {
			if (pl.y() + pl.h() < scroll || pl.y() > scroll + view) {
				anim++;
				continue;
			}
			if (pl.header()) {
				renderLanHeader(ctx, pl);
				continue;
			}
			if (dragging && pl.card() == pressCard) {
				// empty slot where the dragged card came from
				ServerCardRenderer.fillOutline(ctx, pl.x(), pl.y(), pl.w(), pl.h(), 0x60FFFFFF);
				anim++;
				continue;
			}
			boolean hovered = mouseInList && ServerCardRenderer.inside(mx, my, pl.x(), pl.y(), pl.w(), pl.h());
			boolean fav = !pl.card().isLan() && cfg.isFavorite(key(pl.card()));
			ServerCardRenderer.render(ctx, client, pl.card(), p, pl.x(), pl.y(), pl.w(), pl.h(), mx, my,
				hovered, pl.card() == selected, fav, anim++, hovered ? moveFlags(pl) : 0, hovered ? tooltip : new ArrayList<>());
			if (hovered && p.showIcons) {
				int[] icon = ServerCardRenderer.iconRect(p, pl.x(), pl.y(), pl.w(), pl.h());
				if (ServerCardRenderer.inside(mx, my, icon[0], icon[1], icon[2], icon[2])) pointer = true;
			}
		}
		if (dragging) renderDropIndicator(ctx, p);
		Gfx.pop(ctx);
		ctx.disableScissor();

		boolean anyServer = placed.stream().anyMatch(pl -> !pl.header() && !pl.card().isLan());
		if (!anyServer) renderEmptyHint(ctx);

		renderScrollbar(ctx);

		// the card being dragged follows the mouse, on top of everything
		if (dragging && pressCard != null) {
			Gfx.newLayer(ctx);
			Gfx.push(ctx);
			Gfx.translate(ctx, 0, listTop);
			Gfx.scale(ctx, scale, scale);
			int dx = (int) Math.round(toListX(mouseX) - grabDX);
			int dy = (int) Math.round((mouseY - listTop) / scale - grabDY);
			Placed pl = placedOf(pressCard);
			int w = pl != null ? pl.w() : cardW;
			ctx.fill(dx + 2, dy + 2, dx + w + 2, dy + cardH + 2, 0x60000000);
			ServerCardRenderer.render(ctx, client, pressCard, p, dx, dy, w, cardH, -1000, -1000,
				false, true, cfg.isFavorite(key(pressCard)), 0, new ArrayList<>());
			Gfx.pop(ctx);
		}
		} // end normal list

		pointer |= renderViewSwitcher(ctx, mouseX, mouseY, interactive);

		if (editField != null) {
			positionEditField();
			if (editField.visible) {
				Gfx.newLayer(ctx);
				Gfx.renderWidget(ctx, editField, mouseX, mouseY, delta);
			}
		}

		//#if MC>=12109
		if (pointer) ctx.setCursor(net.minecraft.client.gui.cursor.StandardCursors.POINTING_HAND);
		//#endif
		if (interactive && editField == null && dialogField == null && tutorialClose == null && !tooltip.isEmpty()) ctx.drawTooltip(textRenderer, tooltip, mouseX, mouseY);

		if (menu != null) {
			Gfx.newLayer(ctx);
			menu.render(ctx, textRenderer, mouseX, mouseY);
		}
		if (dialogField != null) renderDialog(ctx, mouseX, mouseY, delta);
		if (tutorialClose != null) renderTutorial(ctx, mouseX, mouseY, delta);
	}

	private void renderListBackground(DrawContext ctx, Profile p) {
		int viewH = listBottom - listTop;
		Gfx.listBackground(ctx, 0, listTop, (float) width, (float) listBottom, width, viewH);
		if ((p.theme.listOverlay >>> 24) != 0) ctx.fill(0, listTop, width, listBottom, p.theme.listOverlay);
		Gfx.texture(ctx, HEADER_SEPARATOR, 0, listTop - 2, 0.0F, 0.0F, width, 2, 32, 2);
		Gfx.texture(ctx, FOOTER_SEPARATOR, 0, listBottom, 0.0F, 0.0F, width, 2, 32, 2);
	}

	// ------------------------------------------------------------------ view switcher

	private static final Density[] VIEWS = {Density.NORMAL, Density.COMPACT, Density.BLOCKS, Density.CAROUSEL};
	private static final String[] VIEW_ICONS = {"view_normal", "view_compact", "view_blocks", "view_carousel"};

	private int viewAt(double mx, double my) {
		if (!config().layoutSwitcher) return -1;
		if (my < VIEW_Y || my >= VIEW_Y + VIEW_H || mx < VIEW_X) return -1;
		int i = (int) ((mx - VIEW_X) / VIEW_SEG_W);
		return i >= 0 && i < VIEWS.length ? i : -1;
	}

	/**
	 * Textured segmented control: a dark stone strip with the active view raised as a normal
	 * button. Uses the vanilla button textures, so it follows resource packs.
	 */
	private boolean renderViewSwitcher(DrawContext ctx, int mouseX, int mouseY, boolean interactive) {
		if (!config().layoutSwitcher) return false;
		Density current = profile().density;
		int hover = interactive ? viewAt(mouseX, mouseY) : -1;
		int totalW = VIEW_SEG_W * VIEWS.length;
		Gfx.sprite(ctx, BUTTON_DISABLED, VIEW_X, VIEW_Y, totalW, VIEW_H);
		for (int i = 0; i < VIEWS.length; i++) {
			int x = VIEW_X + i * VIEW_SEG_W;
			boolean selected = VIEWS[i] == current;
			if (selected) {
				Gfx.sprite(ctx, hover == i ? BUTTON_HIGHLIGHTED : BUTTON, x, VIEW_Y, VIEW_SEG_W, VIEW_H);
			} else if (hover == i) {
				ctx.fill(x + 1, VIEW_Y + 1, x + VIEW_SEG_W - 1, VIEW_Y + VIEW_H - 1, 0x30FFFFFF);
			}
			if (i > 0 && !selected && VIEWS[i - 1] != current) {
				ctx.fill(x, VIEW_Y + 4, x + 1, VIEW_Y + VIEW_H - 4, 0x60000000);
			}
			Gfx.sprite(ctx, BetterServerList.id("icon/" + VIEW_ICONS[i]),
				x + (VIEW_SEG_W - 16) / 2, VIEW_Y + (VIEW_H - 16) / 2, 16, 16, selected ? 0xFFFFFFFF : 0xFFA0A0A0);
		}
		if (hover >= 0) {
			tooltip.clear();
			tooltip.add(VIEWS[hover].text());
		}
		return hover >= 0;
	}

	private boolean viewSwitcherClick(double mx, double my) {
		int i = viewAt(mx, my);
		if (i < 0) return false;
		Profile p = profile();
		if (p.density != VIEWS[i]) {
			Sounds.click();
			p.density = VIEWS[i];
			config().save();
			cancelEdit();
			clearAndInit();
			if (selected != null && ServerCardRenderer.view(p) == Density.CAROUSEL) {
				List<ServerCard> items = carouselItems();
				int idx = items.indexOf(selected);
				if (idx >= 0) {
					carouselIndex = idx;
					carouselPos = idx;
				}
			}
		}
		return true;
	}

	// ------------------------------------------------------------------ carousel

	/** Visible servers in list order (filters applied). */
	private List<ServerCard> carouselItems() {
		List<ServerCard> all = new ArrayList<>();
		for (List<ServerCard> col : visibleColumns()) all.addAll(col);
		all.sort(Comparator.comparingInt(c -> c.index));
		return all;
	}

	/** {x, y, w, h} of the big card in the middle. */
	private int[] carouselRect() {
		int w = Math.max(160, Math.min(250, width - 150));
		int h = 100;
		int x = width / 2 - w / 2;
		int y = listTop + (listBottom - listTop) / 2 - h / 2 - 6;
		return new int[]{x, y, w, h};
	}

	private int sideX(int i, int[] r) {
		double d = i - carouselPos;
		double first = r[2] / 2.0 + 38;
		double off = Math.abs(d) < 1 ? d * first : Math.signum(d) * (first + (Math.abs(d) - 1) * 72);
		return (int) Math.round(width / 2.0 + off);
	}

	private boolean[] carouselArrows(List<ServerCard> items) {
		return new boolean[]{carouselIndex > 0, carouselIndex < items.size() - 1};
	}

	private int[] arrowRect(boolean forward, int[] r) {
		int cy = r[1] + r[3] / 2;
		return forward ? new int[]{width - 12 - 23, cy - 6, 23, 13} : new int[]{12, cy - 6, 23, 13};
	}

	private boolean renderCarousel(DrawContext ctx, int mouseX, int mouseY, boolean interactive) {
		List<ServerCard> items = carouselItems();
		if (items.isEmpty()) {
			renderEmptyHint(ctx);
			return false;
		}
		carouselIndex = Math.max(0, Math.min(carouselIndex, items.size() - 1));
		long now = System.nanoTime();
		double dt = carouselNanos == 0 ? 1 : Math.min(0.1, (now - carouselNanos) / 1.0E9);
		carouselNanos = now;
		carouselPos += (carouselIndex - carouselPos) * (1.0 - Math.pow(0.00005, dt));
		if (Math.abs(carouselIndex - carouselPos) < 0.01) carouselPos = carouselIndex;

		Profile p = profile();
		BslConfig cfg = config();
		int[] r = carouselRect();
		int cy = r[1] + r[3] / 2;
		ServerCard center = items.get(carouselIndex);
		selected = center;
		boolean pointer = false;

		ctx.enableScissor(0, listTop, width, listBottom);
		// side servers, far ones first so near ones are drawn on top
		List<Integer> order = new ArrayList<>();
		for (int i = 0; i < items.size(); i++) if (i != carouselIndex && Math.abs(i - carouselPos) < 4.5) order.add(i);
		order.sort((a, b) -> Double.compare(Math.abs(b - carouselPos), Math.abs(a - carouselPos)));
		for (int i : order) {
			ServerCard c = items.get(i);
			int sx = sideX(i, r);
			boolean hover = interactive && mouseX >= sx - 34 && mouseX < sx + 34 && mouseY >= cy - 30 && mouseY < cy + 24;
			if (hover) {
				ctx.fill(sx - 34, cy - 30, sx + 34, cy + 24, 0x30FFFFFF);
				ServerCardRenderer.fillOutline(ctx, sx - 34, cy - 30, 68, 54, 0x80FFFFFF);
				pointer = true;
			}
			Gfx.texture(ctx, c.iconTexture(client), sx - 16, cy - 26, 0.0F, 0.0F, 32, 32, 32, 32);
			double dist = Math.abs(i - carouselPos);
			int dim = (int) Math.min(170, 40 + dist * 40);
			if (!hover) ctx.fill(sx - 16, cy - 26, sx + 16, cy + 6, dim << 24);
			String name = textRenderer.trimToWidth(c.server.name == null ? "" : c.server.name, 64);
			ctx.drawCenteredTextWithShadow(textRenderer, name, sx, cy + 10, hover ? 0xFFFFFFFF : 0xFF909090);
		}
		ctx.disableScissor();

		// the big card in the middle
		Theme theme = p.theme;
		ctx.fill(r[0] + 3, r[1] + 3, r[0] + r[2] + 3, r[1] + r[3] + 3, 0x60000000);
		ctx.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], theme == Theme.VANILLA ? 0xE0000000 : (theme.cardBg | 0xC0000000));
		ServerCardRenderer.fillOutline(ctx, r[0], r[1], r[2], r[3], theme.selected);
		int ix = r[0] + 10;
		int iy = r[1] + (r[3] - 64) / 2;
		Gfx.texture(ctx, center.iconTexture(client), ix, iy, 0.0F, 0.0F, 64, 64, 64, 64);
		boolean overIcon = interactive && mouseX >= ix && mouseX < ix + 64 && mouseY >= iy && mouseY < iy + 64;
		if (overIcon) {
			ctx.fill(ix, iy, ix + 64, iy + 64, 0xA0909090);
			Gfx.sprite(ctx, Ids.vanilla("server_list/join_highlighted"), ix, iy, 64, 64);
			tooltip.add(Text.translatable("bsl.tooltip.join"));
			pointer = true;
		}

		ServerInfo s = center.server;
		int tx = ix + 64 + 10;
		int avail = r[0] + r[2] - 10 - tx;
		// name at 2x (pixel perfect)
		String name = textRenderer.trimToWidth(s.name == null ? "" : s.name, Math.max(10, (avail - 14) / 2));
		Gfx.push(ctx);
		Gfx.translate(ctx, tx, r[1] + 10);
		Gfx.scale(ctx, 2F, 2F);
		ctx.drawTextWithShadow(textRenderer, name, 0, 0, theme.nameColor);
		Gfx.pop(ctx);
		int ty = r[1] + 32;
		if (s.label != null) {
			List<net.minecraft.text.OrderedText> lines = textRenderer.wrapLines(s.label, avail);
			for (int i = 0; i < Math.min(2, lines.size()); i++) {
				ctx.drawTextWithShadow(textRenderer, lines.get(i), tx, ty, theme.motdColor);
				ty += 10;
			}
		}
		int by = r[1] + r[3] - 14;
		if (p.showPlayers && Mc.status(s) == Mc.SUCCESSFUL && s.playerCountLabel != null) {
			ctx.drawTextWithShadow(textRenderer, s.playerCountLabel, tx, by, 0xFF808080);
		} else if (p.showAddress) {
			ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(s.address, avail - 14), tx, by, 0xFF707070);
		}

		// ping (top right)
		ServerCardRenderer.PingInfo ping = ServerCardRenderer.pingInfo(s, 0);
		int px = r[0] + r[2] - 8;
		int py = r[1] + 8;
		int pw;
		if (p.ping == nl.ilysnow.betterserverlist.config.PingDisplay.MILLIS && ping.millis() != null) {
			pw = textRenderer.getWidth(ping.millis());
			ctx.drawTextWithShadow(textRenderer, ping.millis(), px - pw, py, ping.millisColor());
		} else {
			pw = 10;
			Gfx.sprite(ctx, ping.sprite(), px - 10, py, 10, 8);
		}
		if (interactive && mouseX >= px - pw && mouseX < px && mouseY >= py - 1 && mouseY < py + 9) {
			tooltip.add(ping.tooltip());
		}

		// favorite star (bottom right)
		boolean fav = cfg.isFavorite(key(s));
		int stx = r[0] + r[2] - 13;
		int sty = r[1] + r[3] - 13;
		boolean overStar = interactive && mouseX >= stx && mouseX < stx + 9 && mouseY >= sty && mouseY < sty + 9;
		Gfx.sprite(ctx, fav ? ServerCardRenderer.STAR_FULL : ServerCardRenderer.STAR_EMPTY, stx, sty, 9, 9);
		if (overStar) {
			tooltip.add(Text.translatable(fav ? "bsl.tooltip.unfavorite" : "bsl.tooltip.favorite"));
			pointer = true;
		}

		// page dots
		int n = items.size();
		int dotsY = r[1] + r[3] + 10;
		if (n <= 24) {
			int total = n * 7 - 3;
			int dx = width / 2 - total / 2;
			for (int i = 0; i < n; i++) {
				ctx.fill(dx + i * 7, dotsY, dx + i * 7 + 4, dotsY + 4, i == carouselIndex ? 0xFFFFFFFF : 0x60FFFFFF);
			}
		} else {
			ctx.drawCenteredTextWithShadow(textRenderer, (carouselIndex + 1) + " / " + n, width / 2, dotsY - 2, 0xFFA0A0A0);
		}

		// book page arrows
		boolean[] can = carouselArrows(items);
		for (int k = 0; k < 2; k++) {
			if (!can[k]) continue;
			boolean forward = k == 1;
			int[] a = arrowRect(forward, r);
			boolean h = interactive && mouseX >= a[0] && mouseX < a[0] + a[2] && mouseY >= a[1] && mouseY < a[1] + a[3];
			Identifier sprite = forward ? (h ? PAGE_FORWARD_HIGHLIGHTED : PAGE_FORWARD) : (h ? PAGE_BACKWARD_HIGHLIGHTED : PAGE_BACKWARD);
			Gfx.sprite(ctx, sprite, a[0], a[1], a[2], a[3]);
			pointer |= h;
		}
		return pointer;
	}

	private void carouselGo(int index, List<ServerCard> items) {
		int next = Math.max(0, Math.min(items.size() - 1, index));
		if (next != carouselIndex) {
			cancelEdit();
			carouselIndex = next;
		}
	}

	/** Mouse click in carousel mode. */
	private boolean carouselClick(int button, double mx, double my, boolean doubled) {
		List<ServerCard> items = carouselItems();
		if (items.isEmpty()) {
			if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && my >= listTop && my < listBottom) openListMenu((int) mx, (int) my);
			return false;
		}
		int[] r = carouselRect();
		int cy = r[1] + r[3] / 2;
		ServerCard center = items.get(Math.max(0, Math.min(carouselIndex, items.size() - 1)));
		boolean inCenter = mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];

		if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
			if (inCenter) {
				openCardMenu(center, (int) mx, (int) my);
				return true;
			}
			for (int i = 0; i < items.size(); i++) {
				if (i == carouselIndex) continue;
				int sx = sideX(i, r);
				if (mx >= sx - 34 && mx < sx + 34 && my >= cy - 30 && my < cy + 24) {
					openCardMenu(items.get(i), (int) mx, (int) my);
					return true;
				}
			}
			if (my >= listTop && my < listBottom) openListMenu((int) mx, (int) my);
			return true;
		}
		if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) return false;

		boolean[] can = carouselArrows(items);
		for (int k = 0; k < 2; k++) {
			int[] a = arrowRect(k == 1, r);
			if (can[k] && mx >= a[0] && mx < a[0] + a[2] && my >= a[1] && my < a[1] + a[3]) {
				Sounds.click();
				carouselGo(carouselIndex + (k == 1 ? 1 : -1), items);
				return true;
			}
		}
		if (inCenter) {
			int stx = r[0] + r[2] - 13;
			int sty = r[1] + r[3] - 13;
			if (mx >= stx && mx < stx + 9 && my >= sty && my < sty + 9) {
				config().toggleFavorite(key(center));
				return true;
			}
			int ix = r[0] + 10;
			int iy = r[1] + (r[3] - 64) / 2;
			boolean onIcon = mx >= ix && mx < ix + 64 && my >= iy && my < iy + 64;
			if (onIcon || doubled || config().oneClickJoin) join(center);
			return true;
		}
		for (int i = 0; i < items.size(); i++) {
			if (i == carouselIndex) continue;
			int sx = sideX(i, r);
			if (mx >= sx - 34 && mx < sx + 34 && my >= cy - 30 && my < cy + 24) {
				carouselGo(i, items);
				return true;
			}
		}
		return my >= listTop && my < listBottom;
	}

	/**
	 * Shown in the middle of the list when there is nothing to show (so it never overlaps the
	 * LAN "scanning" text at the top). Big, yellow, with a shadow, like a Minecraft title.
	 */
	private void renderEmptyHint(DrawContext ctx) {
		boolean filtered = serverList != null && serverList.size() > 0;
		int cy = listTop + (listBottom - listTop) / 2;
		if (filtered) {
			ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("bsl.empty.filtered"), width / 2, cy - 4, 0xFFA0A0A0);
			return;
		}
		Text hint = Text.translatable("bsl.empty.none");
		int tw = textRenderer.getWidth(hint);
		// 2x is pixel perfect; fall back to 1x on very small windows
		int s = tw * 2 + 20 <= width ? 2 : 1;
		Gfx.push(ctx);
		Gfx.translate(ctx, width / 2 - (tw * s) / 2, cy - (9 * s) / 2);
		Gfx.scale(ctx, s, s);
		ctx.drawTextWithShadow(textRenderer, hint, 0, 0, 0xFFFFFF55);
		Gfx.pop(ctx);
	}

	private void updateSmoothScroll() {
		long now = System.nanoTime();
		double dt = lastFrameNanos == 0 ? 0 : (now - lastFrameNanos) / 1.0E9;
		lastFrameNanos = now;
		if (!profile().smoothScroll || dt <= 0) {
			scroll = targetScroll;
			return;
		}
		double k = 1.0 - Math.pow(0.0001, Math.min(dt, 0.1));
		scroll += (targetScroll - scroll) * k;
		if (Math.abs(targetScroll - scroll) < 0.05) scroll = targetScroll;
	}

	private void renderLanHeader(DrawContext ctx, Placed pl) {
		Text title = Text.translatable("lanServer.scanning");
		int cx = pl.x() + pl.w() / 2;
		ctx.drawCenteredTextWithShadow(textRenderer, title, cx, pl.y() + 2, 0xFFFFFFFF);
		String dots = switch ((int) (Util.getMeasuringTimeMs() / 300L % 4L)) {
			case 1 -> "o O o";
			case 3 -> "o o O";
			case 2 -> "o o o";
			default -> "O o o";
		};
		ctx.drawCenteredTextWithShadow(textRenderer, dots, cx, pl.y() + 11, 0xFF808080);
	}

	private void renderScrollbar(DrawContext ctx) {
		if (maxScroll() <= 0) return;
		int[] bar = scrollbarRect();
		Gfx.scrollerBackground(ctx, bar[0], listTop, 6, listBottom - listTop);
		Gfx.sprite(ctx, SCROLLER, bar[0], bar[1], 6, bar[2]);
	}

	/** {x, thumbY, thumbHeight} in GUI units. */
	private int[] scrollbarRect() {
		int x = Math.min(width - 7, (int) ((listX + listW) * scale) + 4);
		int view = listBottom - listTop;
		double contentGui = contentHeight * scale;
		int thumb = (int) Math.max(32, view * view / Math.max(1, contentGui));
		thumb = Math.min(thumb, view - 8);
		int y = listTop + (int) (scroll / Math.max(1, maxScroll()) * (view - thumb));
		return new int[]{x, y, thumb};
	}

	// ------------------------------------------------------------------ moving with the arrows

	/** Manual order is only shown (and changeable) when no search or favorites view is active. */
	private boolean canReorder() {
		Profile p = profile();
		return p.sort == SortMode.MANUAL && p.filter == ListFilter.ALL && (search == null || search.isBlank())
			&& ServerCardRenderer.view(p) != Density.CAROUSEL && ServerCardRenderer.view(p) != Density.BLOCKS;
	}

	private List<Placed> serversInColumn(int col) {
		List<Placed> list = new ArrayList<>();
		for (Placed pl : placed) if (!pl.header() && !pl.card().isLan() && pl.column() == col) list.add(pl);
		return list;
	}

	private int moveFlags(Placed pl) {
		if (pl.header() || pl.card().isLan() || !canReorder()) return 0;
		List<Placed> col = serversInColumn(pl.column());
		int idx = col.indexOf(pl);
		int flags = 0;
		if (idx > 0) flags |= ServerCardRenderer.CAN_MOVE_UP;
		if (idx >= 0 && idx < col.size() - 1) flags |= ServerCardRenderer.CAN_MOVE_DOWN;
		return flags;
	}

	/** Moves a server one place up (-1) or down (+1) inside its column. */
	private void moveInColumn(ServerCard card, int dir) {
		if (card == null || card.isLan() || !canReorder()) return;
		layout();
		Placed cur = placedOf(card);
		if (cur == null) return;
		List<Placed> col = serversInColumn(cur.column());
		int idx = col.indexOf(cur);
		int other = idx + dir;
		if (idx < 0 || other < 0 || other >= col.size()) return;
		preserveKeys(() -> serverList.swapEntries(card.index, col.get(other).card().index));
		serverList.saveFile();
		layout();
		Placed moved = placedOf(card);
		if (moved != null) ensureVisible(moved);
	}

	// ------------------------------------------------------------------ drag & drop

	private boolean canDrag(ServerCard card) {
		return card != null && !card.isLan() && canReorder();
	}

	/** Cards of one column in display order, without the dragged card. */
	private List<Placed> columnCards(int col) {
		List<Placed> list = new ArrayList<>();
		for (Placed pl : placed) {
			if (!pl.header() && !pl.card().isLan() && pl.column() == col && pl.card() != pressCard) list.add(pl);
		}
		return list;
	}

	private void updateDropTarget() {
		double ux = toListX(lastMouseX);
		double uy = toListY(lastMouseY);
		int col = (int) Math.floor((ux - listX) / (cardW + ServerCardRenderer.GAP_X));
		dropColumn = Math.max(0, Math.min(columns - 1, col));
		List<Placed> list = columnCards(dropColumn);
		dropIndex = list.size();
		for (int i = 0; i < list.size(); i++) {
			Placed pl = list.get(i);
			if (uy < pl.y() + pl.h() / 2.0) {
				dropIndex = i;
				break;
			}
		}
	}

	private void renderDropIndicator(DrawContext ctx, Profile p) {
		List<Placed> list = columnCards(dropColumn);
		int y;
		if (dropIndex < list.size()) {
			y = list.get(dropIndex).y() - 2;
		} else if (!list.isEmpty()) {
			Placed last = list.get(list.size() - 1);
			y = last.y() + last.h();
		} else {
			y = 1;
		}
		int x = columnX(dropColumn);
		int w = columnWidth(dropColumn);
		ctx.fill(x, y, x + w, y + 2, p.theme.selected);
		ctx.fill(x, y - 2, x + 1, y + 4, p.theme.selected);
		ctx.fill(x + w - 1, y - 2, x + w, y + 4, p.theme.selected);
	}

	private void autoScrollWhileDragging() {
		double edge = 16;
		if (lastMouseY < listTop + edge) {
			setScrollInstant(scroll - 4);
		} else if (lastMouseY > listBottom - edge) {
			setScrollInstant(scroll + 4);
		}
		updateDropTarget();
	}

	private void drop() {
		ServerCard card = pressCard;
		if (card == null || card.isLan()) return;
		updateDropTarget();
		List<Placed> list = columnCards(dropColumn);
		int from = card.index;
		int to;
		if (dropIndex < list.size()) {
			int t = list.get(dropIndex).card().index;
			to = from < t ? t - 1 : t;
		} else if (!list.isEmpty()) {
			int t = list.get(list.size() - 1).card().index;
			to = from < t ? t : t + 1;
		} else {
			to = from;
		}
		config().serverColumns.put(key(card), dropColumn);
		config().save();
		moveServer(from, to);
		selected = card;
	}

	/** Moves a server inside servers.dat (or our own list) from one index to another. */
	private void moveServer(int from, int to) {
		if (from == to || from < 0 || to < 0 || from >= serverList.size() || to >= serverList.size()) {
			serverList.saveFile();
			return;
		}
		preserveKeys(() -> {
			if (from < to) {
				for (int i = from; i < to; i++) serverList.swapEntries(i, i + 1);
			} else {
				for (int i = from; i > to; i--) serverList.swapEntries(i, i - 1);
			}
		});
		serverList.saveFile();
	}

	// ------------------------------------------------------------------ input

	@Override
	public void mouseMoved(double mouseX, double mouseY) {
		lastMouseX = mouseX;
		lastMouseY = mouseY;
		super.mouseMoved(mouseX, mouseY);
	}

	//#if MC>=12109
	@Override
	public boolean mouseClicked(net.minecraft.client.gui.Click click, boolean doubled) {
		return handleClick(click.button(), doubled, () -> super.mouseClicked(click, doubled), w -> w.mouseClicked(click, doubled));
	}
	//#else
	//$$ private long lastClickTime;
	//$$ private int lastClickButton = -1;
	//$$
	//$$ @Override
	//$$ public boolean mouseClicked(double mouseX, double mouseY, int button) {
	//$$ 	lastMouseX = mouseX;
	//$$ 	lastMouseY = mouseY;
	//$$ 	long now = Util.getMeasuringTimeMs();
	//$$ 	boolean doubled = button == lastClickButton && now - lastClickTime < 250;
	//$$ 	lastClickTime = now;
	//$$ 	lastClickButton = button;
	//$$ 	return handleClick(button, doubled, () -> super.mouseClicked(mouseX, mouseY, button), w -> w.mouseClicked(mouseX, mouseY, button));
	//$$ }
	//#endif

	/** Clicks the given widget with the current mouse event. */
	private interface WidgetClick { boolean click(ClickableWidget widget); }

	private boolean handleClick(int button, boolean doubled, java.util.function.BooleanSupplier superClick, WidgetClick widgetClick) {
		double mx = lastMouseX;
		double my = lastMouseY;
		if (tutorialClose != null) {
			if (tutorialClose.isMouseOver(mx, my)) return widgetClick.click(tutorialClose);
			return true;
		}
		if (dialogField != null) {
			// only the popup reacts while it is open
			for (ClickableWidget wdg : dialogWidgets()) {
				if (wdg.isMouseOver(mx, my)) {
					setFocused(wdg);
					return widgetClick.click(wdg);
				}
			}
			return true;
		}
		if (menu != null) {
			ContextMenu open = menu;
			menu = null;
			if (open.click(mx, my) == ContextMenu.Result.KEEP_OPEN) menu = open;
			return true;
		}
		if (editField != null) {
			if (editField.visible && mx >= editField.getX() && mx < editField.getX() + editField.getWidth()
				&& my >= editField.getY() && my < editField.getY() + editField.getHeight()) {
				return superClick.getAsBoolean();
			}
			commitEdit();
		}
		if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && viewSwitcherClick(mx, my)) return true;
		if (superClick.getAsBoolean()) return true;
		if (ServerCardRenderer.view(profile()) == Density.CAROUSEL) return carouselClick(button, mx, my, doubled);
		layout();

		if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && maxScroll() > 0) {
			int[] bar = scrollbarRect();
			if (mx >= bar[0] && mx < bar[0] + 6 && my >= listTop && my < listBottom) {
				draggingScrollbar = true;
				if (my < bar[1] || my > bar[1] + bar[2]) {
					setScrollInstant((my - listTop - bar[2] / 2.0) / (listBottom - listTop - bar[2]) * maxScroll());
				}
				return true;
			}
		}
		if (my < listTop || my >= listBottom) return false;

		Placed hit = cardAt(mx, my);
		if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
			if (hit != null) {
				selected = hit.card();
				updateButtons();
				openCardMenu(hit.card(), (int) mx, (int) my);
			} else {
				openListMenu((int) mx, (int) my);
			}
			return true;
		}
		if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) return false;
		if (hit == null) {
			selected = null;
			updateButtons();
			return true;
		}

		Profile p = profile();
		ServerCard card = hit.card();
		double ux = toListX(mx);
		double uy = toListY(my);
		if (!card.isLan()) {
			int[] star = ServerCardRenderer.starRect(p, hit.x(), hit.y(), hit.w(), hit.h());
			if (ServerCardRenderer.inside(ux, uy, star[0], star[1], star[2], star[3])) {
				config().toggleFavorite(key(card));
				return true;
			}
		}
		selected = card;
		updateButtons();
		int[] icon = ServerCardRenderer.iconRect(p, hit.x(), hit.y(), hit.w(), hit.h());
		boolean onIcon = p.showIcons && ServerCardRenderer.inside(ux, uy, icon[0], icon[1], icon[2], icon[2]);
		if (onIcon) {
			// vanilla behaviour: left half = move arrows, right half = join
			int flags = moveFlags(hit);
			int half = icon[2] / 2;
			if (flags != 0 && ux - icon[0] < half) {
				if (uy - icon[1] < half) {
					if ((flags & ServerCardRenderer.CAN_MOVE_UP) != 0) moveInColumn(card, -1);
				} else if ((flags & ServerCardRenderer.CAN_MOVE_DOWN) != 0) {
					moveInColumn(card, 1);
				}
				return true;
			}
			join(card);
			return true;
		}
		if (doubled) {
			join(card);
			return true;
		}
		pressCard = card;
		pressX = mx;
		pressY = my;
		grabDX = ux - hit.x();
		grabDY = uy - hit.y();
		dragging = false;
		return true;
	}

	//#if MC>=12109
	@Override
	public boolean mouseDragged(net.minecraft.client.gui.Click click, double offsetX, double offsetY) {
		return handleDrag(offsetY, () -> super.mouseDragged(click, offsetX, offsetY));
	}
	//#else
	//$$ @Override
	//$$ public boolean mouseDragged(double mouseX, double mouseY, int button, double offsetX, double offsetY) {
	//$$ 	lastMouseX = mouseX;
	//$$ 	lastMouseY = mouseY;
	//$$ 	return handleDrag(offsetY, () -> super.mouseDragged(mouseX, mouseY, button, offsetX, offsetY));
	//$$ }
	//#endif

	private boolean handleDrag(double offsetY, java.util.function.BooleanSupplier superDrag) {
		if (draggingScrollbar) {
			int[] bar = scrollbarRect();
			int track = listBottom - listTop - bar[2];
			if (track > 0) setScrollInstant(scroll + offsetY * maxScroll() / track);
			return true;
		}
		if (pressCard != null) {
			if (!dragging && canDrag(pressCard)
				&& Math.hypot(lastMouseX - pressX, lastMouseY - pressY) > DRAG_THRESHOLD) {
				dragging = true;
			}
			if (dragging) updateDropTarget();
			return true;
		}
		return superDrag.getAsBoolean();
	}

	//#if MC>=12109
	@Override
	public boolean mouseReleased(net.minecraft.client.gui.Click click) {
		return handleRelease(click.button(), () -> super.mouseReleased(click));
	}
	//#else
	//$$ @Override
	//$$ public boolean mouseReleased(double mouseX, double mouseY, int button) {
	//$$ 	return handleRelease(button, () -> super.mouseReleased(mouseX, mouseY, button));
	//$$ }
	//#endif

	private boolean handleRelease(int button, java.util.function.BooleanSupplier superRelease) {
		if (dragging) {
			layout();
			drop();
		} else if (pressCard != null && config().oneClickJoin && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			// one-click join: released on the same server without dragging it
			Placed hit = cardAt(lastMouseX, lastMouseY);
			if (hit != null && hit.card() == pressCard) {
				ServerCard card = pressCard;
				pressCard = null;
				join(card);
				return true;
			}
		}
		dragging = false;
		pressCard = null;
		draggingScrollbar = false;
		return superRelease.getAsBoolean();
	}

	//#if MC<12002
	//$$ @Override
	//$$ public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
	//$$ 	return mouseScrolled(mouseX, mouseY, 0, amount);
	//$$ }
	//#endif

	//#if MC>=12002
	@Override
	//#endif
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (menu != null || dialogField != null || tutorialClose != null) return true;
		if (ServerCardRenderer.view(profile()) == Density.CAROUSEL && mouseY >= listTop && mouseY < listBottom) {
			if (verticalAmount != 0) carouselGo(carouselIndex - (int) Math.signum(verticalAmount), carouselItems());
			return true;
		}
		if (mouseY >= listTop && mouseY < listBottom) {
			targetScroll -= verticalAmount * (cardH / 2.0 + 6);
			if (!profile().smoothScroll) scroll = targetScroll;
			clampScroll();
			return true;
		}
		//#if MC>=12002
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
		//#else
		//$$ return super.mouseScrolled(mouseX, mouseY, verticalAmount);
		//#endif
	}

	//#if MC>=12109
	@Override
	public boolean keyPressed(KeyInput input) {
		//#if MC>=12111
		boolean ctrl = input.hasCtrlOrCmd();
		//#else
		//$$ boolean ctrl = input.hasCtrl();
		//#endif
		return handleKey(new Keys(input.getKeycode(), input.hasShift(), ctrl),
			() -> super.keyPressed(input), () -> editField.keyPressed(input));
	}
	//#else
	//$$ @Override
	//$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
	//$$ 	return handleKey(Keys.of(keyCode, modifiers),
	//$$ 		() -> super.keyPressed(keyCode, scanCode, modifiers), () -> editField.keyPressed(keyCode, scanCode, modifiers));
	//$$ }
	//#endif

	private boolean handleKey(Keys input, java.util.function.BooleanSupplier superKey, Runnable editKey) {
		int key = input.key();
		if (tutorialClose != null) {
			if (input.isEscape() || input.isEnter()) closeTutorial();
			return true;
		}
		if (dialogField != null) {
			if (input.isEscape()) {
				closeDialog();
				return true;
			}
			if (input.isEnter() && getFocused() == dialogField) {
				applyDialog();
				return true;
			}
			return superKey.getAsBoolean() || true;
		}
		if (editField != null) {
			if (input.isEnter()) {
				commitEdit();
			} else if (input.isEscape()) {
				cancelEdit();
			} else {
				editKey.run();
			}
			return true;
		}
		if (menu != null) {
			if (input.isEscape()) {
				menu = null;
				return true;
			}
			return true;
		}
		boolean searchFocused = searchField != null && searchField.isFocused();

		if (key == GLFW.GLFW_KEY_F5) {
			refresh();
			return true;
		}
		if (searchField != null && input.ctrl() && key == GLFW.GLFW_KEY_F) {
			setFocused(searchField);
			return true;
		}
		if (input.isEnter()) {
			if (selected == null && searchFocused) {
				List<ServerCard> flat = flatCards();
				if (!flat.isEmpty()) selected = flat.get(0);
			}
			if (selected != null) {
				join(selected);
				return true;
			}
		}
		if (ServerCardRenderer.view(profile()) == Density.CAROUSEL
			&& (input.isUp() || input.isDown() || (!searchFocused && (input.isLeft() || input.isRight())))) {
			int dir = input.isLeft() || input.isUp() ? -1 : 1;
			carouselGo(carouselIndex + dir, carouselItems());
			return true;
		}
		if (input.isUp() || input.isDown() || (!searchFocused && (input.isLeft() || input.isRight()))) {
			if (input.shift() && (input.isUp() || input.isDown())) {
				moveSelectedInColumn(input.isUp() ? -1 : 1);
			} else {
				navigate(input.isUp() ? 0 : input.isDown() ? 1 : input.isLeft() ? 2 : 3);
			}
			return true;
		}
		if (!searchFocused && key == GLFW.GLFW_KEY_DELETE && selected != null && !selected.isLan()) {
			deleteSelected();
			return true;
		}
		return superKey.getAsBoolean();
	}

	private List<ServerCard> flatCards() {
		layout();
		List<ServerCard> list = new ArrayList<>();
		for (Placed pl : placed) if (!pl.header()) list.add(pl.card());
		return list;
	}

	/** Arrow-key navigation: 0 = up, 1 = down, 2 = left, 3 = right. */
	private void navigate(int dir) {
		layout();
		Placed cur = selected == null ? null : placedOf(selected);
		Placed best = null;
		if (cur == null) {
			for (Placed pl : placed) {
				if (!pl.header()) {
					best = pl;
					break;
				}
			}
		} else {
			double bestScore = Double.MAX_VALUE;
			for (Placed pl : placed) {
				if (pl.header() || pl == cur) continue;
				double dx = pl.x() - cur.x();
				double dy = pl.y() - cur.y();
				boolean ok = switch (dir) {
					case 0 -> dy < 0 && Math.abs(dx) < cardW / 2.0;
					case 1 -> dy > 0 && Math.abs(dx) < cardW / 2.0;
					case 2 -> dx < 0;
					default -> dx > 0;
				};
				if (!ok) continue;
				double score = dir < 2 ? Math.abs(dy) : Math.abs(dx) * 4 + Math.abs(dy);
				if (score < bestScore) {
					bestScore = score;
					best = pl;
				}
			}
		}
		if (best != null) {
			selected = best.card();
			ensureVisible(best);
			updateButtons();
		}
	}

	/** Shift + arrows: move the selected server up/down inside its column (manual sort only). */
	private void moveSelectedInColumn(int dir) {
		moveInColumn(selected, dir);
	}

	private void ensureVisible(Placed pl) {
		double view = viewHeightUnits();
		if (pl.y() < targetScroll) {
			setScrollInstant(pl.y() - 2);
		} else if (pl.y() + pl.h() > targetScroll + view) {
			setScrollInstant(pl.y() + pl.h() - view + 2);
		}
	}

	// ------------------------------------------------------------------ menus

	private void openCardMenu(ServerCard card, int x, int y) {
		ContextMenu m = new ContextMenu();
		m.add(Text.translatable("bsl.menu.join"), () -> join(card));
		if (!card.isLan()) {
			m.add(Text.translatable("bsl.menu.rename"), () -> startEdit(card, false));
			m.add(Text.translatable("bsl.menu.address"), () -> openAddressDialog(card));
			m.add(Text.translatable("bsl.menu.copy_address"), () -> client.keyboard.setClipboard(card.address()));
			m.separator();
			m.addDanger(Text.translatable("bsl.menu.delete"), () -> {
				selected = card;
				deleteSelected();
			});
			m.separator();
			boolean fav = config().isFavorite(key(card));
			m.add(Text.translatable(fav ? "bsl.menu.unfavorite" : "bsl.menu.favorite"), () -> config().toggleFavorite(key(card)));
		} else {
			m.add(Text.translatable("bsl.menu.copy_address"), () -> client.keyboard.setClipboard(card.address()));
		}
		menu = m.open(textRenderer, x, y, width, height);
	}

	private static Text resourcePackText(ServerInfo s) {
		ServerInfo.ResourcePackPolicy policy = s.getResourcePackPolicy();
		if (policy == Mc.RP_ENABLED) return Text.translatable(Mc.RESOURCE_PACK_KEY + ".enabled").formatted(Mc.GREEN);
		if (policy == Mc.RP_DISABLED) return Text.translatable(Mc.RESOURCE_PACK_KEY + ".disabled").formatted(Mc.RED);
		return Text.translatable(Mc.RESOURCE_PACK_KEY + ".prompt").formatted(Mc.YELLOW);
	}

	// ------------------------------------------------------------------ address popup

	private static final int DIALOG_W = 220;
	private static final int DIALOG_H = 112;

	private int dialogX() {
		return (width - DIALOG_W) / 2;
	}

	private int dialogY() {
		return (height - DIALOG_H) / 2;
	}

	/** Small popup on top of the server list to change the address and the resource pack setting. */
	private void openAddressDialog(ServerCard card) {
		closeDialog();
		cancelEdit();
		if (card == null || card.isLan()) return;
		dialogCard = card;
		int x = dialogX() + 10;
		int y = dialogY();
		int w = DIALOG_W - 20;
		dialogField = new TextFieldWidget(textRenderer, x + 1, y + 32, w - 2, 18, Text.translatable("addServer.enterIp"));
		dialogField.setMaxLength(256);
		dialogField.setText(card.server.address);
		Widgets.cursorToEnd(dialogField);
		dialogField.setSelectionEnd(0);
		dialogPacks = Widgets.<ServerInfo.ResourcePackPolicy>cycling(BetterServerListScreen::resourcePackValue, card.server.getResourcePackPolicy(),
				Mc.RP_PROMPT, Mc.RP_ENABLED, Mc.RP_DISABLED)
			.build(x, y + 56, w, 20, Text.translatable(Mc.RESOURCE_PACK_KEY));
		dialogDone = ButtonWidget.builder(ScreenTexts.DONE, b -> applyDialog()).dimensions(x, y + 82, (w - 4) / 2, 20).build();
		dialogCancel = ButtonWidget.builder(ScreenTexts.CANCEL, b -> closeDialog()).dimensions(x + (w + 4) / 2, y + 82, (w - 4) / 2, 20).build();
		for (ClickableWidget wdg : dialogWidgets()) addSelectableChild(wdg);
		setFocused(dialogField);
		dialogField.setFocused(true);
	}

	private List<ClickableWidget> dialogWidgets() {
		List<ClickableWidget> list = new ArrayList<>();
		if (dialogField != null) {
			list.add(dialogField);
			list.add(dialogPacks);
			list.add(dialogDone);
			list.add(dialogCancel);
		}
		return list;
	}

	private static Text resourcePackValue(ServerInfo.ResourcePackPolicy policy) {
		if (policy == Mc.RP_ENABLED) return Text.translatable(Mc.RESOURCE_PACK_KEY + ".enabled").formatted(Mc.GREEN);
		if (policy == Mc.RP_DISABLED) return Text.translatable(Mc.RESOURCE_PACK_KEY + ".disabled").formatted(Mc.RED);
		return Text.translatable(Mc.RESOURCE_PACK_KEY + ".prompt").formatted(Mc.YELLOW);
	}

	private void applyDialog() {
		if (dialogCard != null) {
			ServerInfo s = dialogCard.server;
			String text = dialogField.getText().trim();
			if (!text.isEmpty() && !text.equalsIgnoreCase(s.address)) {
				preserveKeys(() -> s.address = text);
				Mc.setStatus(s, Mc.INITIAL);
				dialogCard.destroyIcon();
			}
			s.setResourcePackPolicy(dialogPacks.getValue());
			serverList.saveFile();
		}
		closeDialog();
	}

	private void closeDialog() {
		for (ClickableWidget wdg : dialogWidgets()) remove(wdg);
		if (dialogField != null) setFocused(null);
		dialogCard = null;
		dialogField = null;
		dialogPacks = null;
		dialogDone = null;
		dialogCancel = null;
	}

	private void renderDialog(DrawContext ctx, int mouseX, int mouseY, float delta) {
		Gfx.newLayer(ctx);
		ctx.fill(0, 0, width, height, 0x70000000);
		int x = dialogX();
		int y = dialogY();
		// looks like a small vanilla screen: dark list background with the vanilla separator lines
		int px = x - 10, py = y - 4, pw = DIALOG_W + 20, ph = DIALOG_H + 8;
		ctx.fill(px, py, px + pw, py + ph, POPUP_BASE);
		Gfx.listBackground(ctx, px, py, 0.0F, 0.0F, pw, ph);
		Gfx.listBackground(ctx, px, py, 0.0F, 0.0F, pw, 26);
		Gfx.texture(ctx, HEADER_SEPARATOR, px, py + 26, 0.0F, 0.0F, pw, 2, 32, 2);
		Gfx.texture(ctx, HEADER_SEPARATOR, px, py - 2, 0.0F, 0.0F, pw, 2, 32, 2);
		Gfx.texture(ctx, FOOTER_SEPARATOR, px, py + ph, 0.0F, 0.0F, pw, 2, 32, 2);
		Text title = Text.translatable("bsl.menu.address").append(Text.literal(" - ").formatted(Mc.DARK_GRAY))
			.append(Text.literal(textRenderer.trimToWidth(dialogCard.server.name, DIALOG_W - 80)).formatted(Mc.GRAY));
		ctx.drawCenteredTextWithShadow(textRenderer, title, x + DIALOG_W / 2, y + 5, 0xFFFFFFFF);
		for (ClickableWidget wdg : dialogWidgets()) Gfx.renderWidget(ctx, wdg, mouseX, mouseY, delta);
	}

	// ------------------------------------------------------------------ welcome popup

	private static final int TUTORIAL_W = 260;
	/** Nearly solid background for popups (the vanilla texture on top is see-through). */
	private static final int POPUP_BASE = 0xF0101010;

	private List<net.minecraft.text.OrderedText> tutorialLines() {
		Text rc = Text.translatable("bsl.tutorial.right_click").formatted(Mc.GREEN);
		return new ArrayList<>(textRenderer.wrapLines(Text.translatable("bsl.tutorial.add", rc), TUTORIAL_W - 24));
	}

	private int[] tutorialRect() {
		int textH = 0;
		for (var line : tutorialLines()) textH += line == null ? 5 : 10;
		int h = 30 + textH + 10 + 20 + 10;
		return new int[]{(width - TUTORIAL_W) / 2, (height - h) / 2, TUTORIAL_W, h};
	}

	/** One-time popup that explains how to add a server. */
	private void openTutorial() {
		closeDialog();
		cancelEdit();
		menu = null;
		int[] r = tutorialRect();
		tutorialClose = ButtonWidget.builder(Text.translatable("bsl.tutorial.close"), b -> closeTutorial())
			.dimensions(r[0] + r[2] / 2 - 50, r[1] + r[3] - 28, 100, 20).build();
		addSelectableChild(tutorialClose);
	}

	private void closeTutorial() {
		if (tutorialClose != null) remove(tutorialClose);
		tutorialClose = null;
		config().tutorialShown = true;
		config().save();
	}

	private void renderTutorial(DrawContext ctx, int mouseX, int mouseY, float delta) {
		Gfx.newLayer(ctx);
		ctx.fill(0, 0, width, height, 0x70000000);
		int[] r = tutorialRect();
		int px = r[0], py = r[1], pw = r[2], ph = r[3];
		// solid dark base so the server list does not shine through
		ctx.fill(px, py, px + pw, py + ph, POPUP_BASE);
		// same look as the Address window: a small vanilla screen
		Gfx.listBackground(ctx, px, py, 0.0F, 0.0F, pw, ph);
		Gfx.listBackground(ctx, px, py, 0.0F, 0.0F, pw, 22);
		Gfx.texture(ctx, HEADER_SEPARATOR, px, py + 22, 0.0F, 0.0F, pw, 2, 32, 2);
		// clean Minecraft-style double border: black outside, grey inside
		ServerCardRenderer.fillOutline(ctx, px - 2, py - 2, pw + 4, ph + 4, 0xFF000000);
		ServerCardRenderer.fillOutline(ctx, px - 1, py - 1, pw + 2, ph + 2, 0xFF5A5A5A);
		ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("bsl.tutorial.title"), px + pw / 2, py + 7, 0xFFFFFFFF);
		int y = py + 32;
		for (var line : tutorialLines()) {
			if (line == null) {
				y += 5;
				continue;
			}
			ctx.drawCenteredTextWithShadow(textRenderer, line, px + pw / 2, y, 0xFFFFFFFF);
			y += 10;
		}
		tutorialClose.setPosition(px + pw / 2 - 50, py + ph - 28);
		Gfx.renderWidget(ctx, tutorialClose, mouseX, mouseY, delta);
	}

	// ------------------------------------------------------------------ inline editing

	/** Shows a text field on top of the server card to rename it or change its address. */
	private void startEdit(ServerCard card, boolean address) {
		cancelEdit();
		if (card == null || card.isLan()) return;
		editCard = card;
		editAddress = address;
		editField = new TextFieldWidget(textRenderer, 0, 0, 100, 12, Text.translatable(address ? "bsl.menu.address" : "bsl.menu.rename"));
		editField.setMaxLength(address ? 256 : 64);
		editField.setText(address ? card.server.address : card.server.name);
		Widgets.cursorToEnd(editField);
		editField.setSelectionEnd(0);
		addSelectableChild(editField);
		setFocused(editField);
		editField.setFocused(true);
		Placed pl = placedOf(card);
		if (pl != null) ensureVisible(pl);
	}

	private void positionEditField() {
		if (ServerCardRenderer.view(profile()) == Density.CAROUSEL) {
			int[] r = carouselRect();
			int tx = r[0] + 10 + 64 + 10;
			editField.setX(tx - 2);
			editField.setY(r[1] + 12);
			editField.setWidth(r[0] + r[2] - 10 - tx);
			editField.visible = editCard == selected;
			return;
		}
		Placed pl = editCard == null ? null : placedOf(editCard);
		if (pl == null) {
			editField.visible = false;
			return;
		}
		if (ServerCardRenderer.view(profile()) == Density.BLOCKS) {
			editField.setX(Math.round((pl.x() + 3) * scale));
			editField.setY(Math.round((float) ((pl.y() + 46 - scroll) * scale + listTop)) - 2);
			editField.setWidth(Math.max(40, Math.round((pl.w() - 6) * scale)));
			editField.visible = editField.getY() >= listTop && editField.getY() + 12 <= listBottom;
			return;
		}
		Profile p = profile();
		int textOffset = p.showIcons ? 2 + ServerCardRenderer.iconSize(p) + 3 : 4;
		int line = ServerCardRenderer.view(p) == Density.COMPACT ? (pl.h() - 8) / 2 : 3;
		int gx = Math.round((pl.x() + textOffset - 2) * scale);
		int gy = Math.round((float) ((pl.y() + line - scroll) * scale + listTop)) - 2;
		int gw = Math.max(40, Math.round((pl.w() - textOffset - 4) * scale));
		editField.setX(gx);
		editField.setY(gy);
		editField.setWidth(gw);
		editField.visible = gy >= listTop && gy + 12 <= listBottom;
	}

	private void commitEdit() {
		if (editField == null || editCard == null) {
			cancelEdit();
			return;
		}
		String text = editField.getText().trim();
		ServerInfo s = editCard.server;
		if (!text.isEmpty()) {
			if (editAddress) {
				if (!text.equalsIgnoreCase(s.address)) {
					preserveKeys(() -> s.address = text);
					Mc.setStatus(s, Mc.INITIAL);
					editCard.destroyIcon();
				}
			} else {
				s.name = text;
			}
			serverList.saveFile();
		}
		cancelEdit();
	}

	private void cancelEdit() {
		if (editField != null) {
			remove(editField);
			setFocused(null);
		}
		editField = null;
		editCard = null;
	}

	private void openListMenu(int x, int y) {
		ContextMenu m = new ContextMenu();
		m.add(Text.translatable("selectServer.add"), this::openAddServer);
		m.add(Text.translatable("selectServer.direct"), this::openDirectConnect);
		m.add(Text.translatable("selectServer.refresh"), this::refresh);
		m.separator();
		m.add(Text.translatable("bsl.settings.title"), () -> client.setScreen(new BslSettingsScreen(this)));
		menu = m.open(textRenderer, x, y, width, height);
	}

	// ------------------------------------------------------------------ actions

	private void updateButtons() {
		if (joinButton != null) joinButton.active = selected != null;
		boolean server = selected != null && !selected.isLan();
		if (editButton != null) editButton.active = server;
		if (deleteButton != null) deleteButton.active = server;
	}

	private void joinSelected() {
		if (selected != null) join(selected);
	}

	private void join(ServerCard card) {
		if (card.isLan()) {
			ServerInfo info = Mc.server(card.lan.getMotd(), card.lan.getAddressPort(), true);
			Screens.connect(this, ServerAddress.parse(card.lan.getAddressPort()), info);
		} else {
			ServerInfo s = card.server;
			Screens.connect(this, ServerAddress.parse(s.address), s);
		}
	}

	/** Cancels every running ping and starts a fresh set of ping threads. */
	private void resetPings() {
		PING_GENERATION.incrementAndGet();
		pinger.cancel();
		ExecutorService old = pingPool;
		pingPool = newPingPool();
		old.shutdownNow();
		pingStarted.clear();
	}

	/** Reloads and re-pings all servers without leaving the screen. */
	private void refresh() {
		cancelEdit();
		resetPings();
		for (ServerCard c : cards.values()) c.destroyIcon();
		cards.clear();
		selected = null;
		serverList = BslServerList.create(client);
		serverList.loadFile();
		loadedGeneration = BetterServerList.listGeneration;
		if (!config().keepScrollOnRefresh) setScrollInstant(0);
		updateButtons();
	}

	private void openDirectConnect() {
		ServerInfo info = Mc.server(I18n.translate("selectServer.defaultName"), "", false);
		client.setScreen(new DirectConnectScreen(this, confirmed -> {
			if (confirmed) {
				ServerInfo existing = serverList.get(info.address);
				if (existing == null) {
					preserveKeys(() -> serverList.add(info, true));
					serverList.saveFile();
					Screens.connect(this, ServerAddress.parse(info.address), info);
				} else {
					Screens.connect(this, ServerAddress.parse(existing.address), existing);
				}
			} else {
				client.setScreen(this);
			}
		}, info));
	}

	private void openAddServer() {
		ServerInfo info = Mc.server(I18n.translate("selectServer.defaultName"), "", false);
		client.setScreen(Screens.addServer(this, false, confirmed -> {
			if (confirmed) {
				ServerInfo unhidden = serverList.tryUnhide(info.address);
				if (unhidden != null) {
					unhidden.copyFrom(info);
				} else {
					preserveKeys(() -> serverList.add(info, false));
				}
				serverList.saveFile();
			}
			client.setScreen(this);
		}, info));
	}

	private void openEditServer() {
		if (selected == null || selected.isLan()) return;
		ServerInfo original = selected.server;
		String oldAddress = original.address;
		ServerInfo copy = Mc.server(original.name, original.address, false);
		copy.copyWithSettingsFrom(original);
		client.setScreen(Screens.addServer(this, true, confirmed -> {
			if (confirmed) {
				preserveKeys(() -> original.copyWithSettingsFrom(copy));
				serverList.saveFile();
				if (!oldAddress.equalsIgnoreCase(original.address)) {
					Mc.setStatus(original, Mc.INITIAL);
					ServerCard c = cards.get(original);
					if (c != null) c.destroyIcon();
				}
			}
			client.setScreen(this);
		}, copy));
	}

	private void deleteSelected() {
		if (selected == null || selected.isLan()) return;
		ServerInfo s = selected.server;
		Runnable doDelete = () -> {
			preserveKeys(() -> serverList.remove(s));
			serverList.saveFile();
			ServerCard c = cards.remove(s);
			if (c != null) c.destroyIcon();
			selected = null;
		};
		if (!config().confirmDelete) {
			doDelete.run();
			updateButtons();
			return;
		}
		client.setScreen(new ConfirmScreen(confirmed -> {
			if (confirmed) doDelete.run();
			client.setScreen(this);
		},
			Text.translatable("selectServer.deleteQuestion"),
			Text.translatable("selectServer.deleteWarning", s.name),
			Text.translatable("selectServer.deleteButton"),
			ScreenTexts.CANCEL));
	}
}
