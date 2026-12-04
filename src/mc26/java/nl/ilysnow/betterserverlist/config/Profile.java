package nl.ilysnow.betterserverlist.config;

/**
 * A profile is a complete set of look-and-feel settings. You can create several
 * profiles (e.g. "Compact", "PvP", "Streaming") and switch between them quickly.
 */
public class Profile {
	public String name = "Default";
	public int columns = 2;
	/** Server list scale: 0 = same as the GUI scale, otherwise a fixed pixel-perfect scale. */
	public int scale = 0;
	public boolean smoothScroll = false;
	public Theme theme = Theme.VANILLA;
	public Density density = Density.NORMAL;
	public PingDisplay ping = PingDisplay.BARS;
	public SortMode sort = SortMode.MANUAL;
	public ListFilter filter = ListFilter.ALL;
	public boolean favoritesFirst = false;
	public boolean showSearch = true;
	public boolean showLan = true;
	public boolean showPlayers = true;
	public boolean showMotd = true;
	public boolean showIcons = true;
	public boolean showAddress = false;
	/** Column count the server assignments were made for (0 = unknown, e.g. after an update). */
	public int lastColumns = 0;

	public Profile() {
	}

	public Profile(String name) {
		this.name = name;
	}

	public Profile copy(String newName) {
		Profile p = new Profile(newName);
		p.columns = columns;
		p.scale = scale;
		p.smoothScroll = smoothScroll;
		p.theme = theme;
		p.density = density;
		p.ping = ping;
		p.sort = sort;
		p.filter = filter;
		p.favoritesFirst = favoritesFirst;
		p.showSearch = showSearch;
		p.showLan = showLan;
		p.showPlayers = showPlayers;
		p.showMotd = showMotd;
		p.showIcons = showIcons;
		p.showAddress = showAddress;
		p.lastColumns = lastColumns;
		return p;
	}

	public void sanitize() {
		if (name == null || name.isBlank()) name = "Profile";
		if (name.length() > 24) name = name.substring(0, 24);
		if (columns < 1) columns = 1;
		if (columns > 3) columns = 3;
		if (scale < 0) scale = 0;
		if (theme == null) theme = Theme.VANILLA;
		if (density == null) density = Density.NORMAL;
		if (ping == null) ping = PingDisplay.BARS;
		if (sort == null) sort = SortMode.MANUAL;
		if (filter == null) filter = ListFilter.ALL;
		// these are no longer configurable: the list always works this way
		sort = SortMode.MANUAL;
		favoritesFirst = false;
		showSearch = true;
		showLan = true;
		showIcons = true;
		showMotd = true;
	}
}
