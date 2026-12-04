package nl.ilysnow.betterserverlist;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;
import nl.ilysnow.betterserverlist.compat.Mc;
import nl.ilysnow.betterserverlist.config.BslConfig;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

/**
 * Better Server List's own server list (used when "Sync with vanilla list" is off).
 * Stored in config/betterserverlist/servers.json instead of servers.dat.
 */
public class BslServerList extends ServerList {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** JSON shape of one stored server. */
	public static class StoredServer {
		public String name;
		public String address;
		public String icon;
		public String resourcePacks;
	}

	public BslServerList(MinecraftClient client) {
		super(client);
	}

	public static Path file() {
		return BslConfig.dir().resolve("servers.json");
	}

	@Override
	public void loadFile() {
		while (size() > 0) remove(get(0));
		Path file = file();
		if (!Files.exists(file)) return;
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			StoredServer[] stored = GSON.fromJson(reader, StoredServer[].class);
			if (stored == null) return;
			for (StoredServer s : stored) {
				if (s == null || s.address == null) continue;
				ServerInfo info = Mc.server(s.name == null ? s.address : s.name, s.address, false);
				if (s.icon != null) {
					try {
						info.setFavicon(Base64.getDecoder().decode(s.icon));
					} catch (Exception ignored) {
					}
				}
				if (s.resourcePacks != null) {
					try {
						info.setResourcePackPolicy(Enum.valueOf(ServerInfo.ResourcePackPolicy.class, s.resourcePacks));
					} catch (Exception ignored) {
					}
				}
				add(info, false);
			}
		} catch (Exception e) {
			BetterServerList.LOGGER.warn("Could not read Better Server List servers", e);
		}
	}

	@Override
	public void saveFile() {
		StoredServer[] out = new StoredServer[size()];
		for (int i = 0; i < size(); i++) {
			ServerInfo info = get(i);
			StoredServer s = new StoredServer();
			s.name = info.name;
			s.address = info.address;
			byte[] icon = info.getFavicon();
			s.icon = icon == null ? null : Base64.getEncoder().encodeToString(icon);
			s.resourcePacks = info.getResourcePackPolicy() == null ? null : info.getResourcePackPolicy().name();
			out[i] = s;
		}
		try {
			Files.createDirectories(BslConfig.dir());
			try (Writer writer = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
				GSON.toJson(out, writer);
			}
		} catch (Exception e) {
			BetterServerList.LOGGER.warn("Could not save Better Server List servers", e);
		}
	}

	/** Creates the server list that Better Server List should currently use. */
	public static ServerList create(MinecraftClient client) {
		return BetterServerList.config().syncWithVanilla ? new ServerList(client) : new BslServerList(client);
	}

	/** Turns syncing on: merges our own servers into servers.dat and from now on uses servers.dat. */
	public static void enableSync(MinecraftClient client) {
		ServerList own = new BslServerList(client);
		own.loadFile();
		ServerList vanilla = new ServerList(client);
		vanilla.loadFile();
		for (int i = 0; i < own.size(); i++) {
			ServerInfo s = own.get(i);
			if (vanilla.get(s.address) == null) {
				ServerInfo copy = Mc.server(s.name, s.address, false);
				copy.copyWithSettingsFrom(s);
				vanilla.add(copy, false);
			}
		}
		vanilla.saveFile();
		BslConfig cfg = BetterServerList.config();
		cfg.syncWithVanilla = true;
		cfg.save();
		BetterServerList.listGeneration++;
	}

	/** Turns syncing off: our own list starts as a copy of the current vanilla list (or empty). */
	public static void disableSync(MinecraftClient client, boolean copyVanilla) {
		ServerList own = new BslServerList(client);
		if (copyVanilla) {
			ServerList vanilla = new ServerList(client);
			vanilla.loadFile();
			for (int i = 0; i < vanilla.size(); i++) {
				ServerInfo s = vanilla.get(i);
				ServerInfo copy = Mc.server(s.name, s.address, false);
				copy.copyWithSettingsFrom(s);
				own.add(copy, false);
			}
		}
		own.saveFile();
		BslConfig cfg = BetterServerList.config();
		cfg.syncWithVanilla = false;
		cfg.save();
		BetterServerList.listGeneration++;
	}
}
