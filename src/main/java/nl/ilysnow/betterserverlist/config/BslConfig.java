package nl.ilysnow.betterserverlist.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import nl.ilysnow.betterserverlist.BetterServerList;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * All Better Server List settings. Stored in config/betterserverlist/config.json.
 */
public class BslConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** Replaces the vanilla multiplayer screen with Better Server List. */
	public boolean enabled = true;
	/** true = use the vanilla servers.dat, false = use Better Server List's own server list. */
	public boolean syncWithVanilla = true;
	/** Whether the first-run sync question has been answered. */
	public boolean firstRunHandled = false;
	/** Whether the "how to add a server" welcome popup has been shown. */
	public boolean tutorialShown = false;
	/** Seconds between automatic refreshes (0 = off). */
	public int autoRefreshSeconds = 0;
	/** Ask for confirmation before deleting a server. */
	public boolean confirmDelete = true;
	/** Show the vanilla row of buttons (Join, Direct Connection, Add, Edit, Delete, ...) at the bottom. */
	public boolean classicButtons = false;
	/** Join a server with a single click instead of a double click. */
	public boolean oneClickJoin = false;
	/** Keep the scroll position when the server list is refreshed. */
	public boolean keepScrollOnRefresh = true;
	/** Shows the layout switcher (Normal / Compact / Blocks / Carousel) at the top left. Off = Normal only. On by default. */
	public boolean layoutSwitcher = false;
	public int activeProfile = 0;
	public List<Profile> profiles = new ArrayList<>();
	/** Favorite server addresses (lower case). */
	public Set<String> favorites = new LinkedHashSet<>();
	/** Which column each server lives in, by lower-case address. */
	public Map<String, Integer> serverColumns = new HashMap<>();

	public static final int[] AUTO_REFRESH_OPTIONS = {0, 30, 60, 120, 300};

	public Profile profile() {
		sanitize();
		return profiles.get(activeProfile);
	}

	public void sanitize() {
		if (profiles == null) profiles = new ArrayList<>();
		profiles.removeIf(p -> p == null);
		if (profiles.isEmpty()) profiles.add(new Profile());
		for (Profile p : profiles) p.sanitize();
		if (activeProfile < 0 || activeProfile >= profiles.size()) activeProfile = 0;
		if (favorites == null) favorites = new LinkedHashSet<>();
		if (serverColumns == null) serverColumns = new HashMap<>();
		if (autoRefreshSeconds < 0) autoRefreshSeconds = 0;
	}

	public static String key(String address) {
		return address == null ? "" : address.trim().toLowerCase(Locale.ROOT);
	}

	public boolean isFavorite(String address) {
		return address != null && favorites.contains(key(address));
	}

	public void toggleFavorite(String address) {
		if (address == null) return;
		String key = key(address);
		if (!favorites.remove(key)) favorites.add(key);
		save();
	}

	public void renameAddress(String oldAddress, String newAddress) {
		if (oldAddress == null || newAddress == null) return;
		String o = key(oldAddress);
		String n = key(newAddress);
		if (favorites.remove(o)) favorites.add(n);
		Integer col = serverColumns.remove(o);
		if (col != null) serverColumns.put(n, col);
		save();
	}

	public static Path dir() {
		return FabricLoader.getInstance().getConfigDir().resolve("betterserverlist");
	}

	private static Path path() {
		return dir().resolve("config.json");
	}

	public static BslConfig load() {
		Path path = path();
		BslConfig cfg = null;
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				cfg = GSON.fromJson(reader, BslConfig.class);
			} catch (Exception e) {
				BetterServerList.LOGGER.warn("Could not read config, using defaults", e);
			}
		}
		if (cfg == null) cfg = new BslConfig();
		cfg.sanitize();
		cfg.save();
		return cfg;
	}

	public void save() {
		sanitize();
		try {
			Files.createDirectories(dir());
			try (Writer writer = Files.newBufferedWriter(path(), StandardCharsets.UTF_8)) {
				GSON.toJson(this, writer);
			}
		} catch (Exception e) {
			BetterServerList.LOGGER.warn("Could not save config", e);
		}
	}
}
