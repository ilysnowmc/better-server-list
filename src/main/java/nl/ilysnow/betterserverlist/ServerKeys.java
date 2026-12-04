package nl.ilysnow.betterserverlist;

import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;
import nl.ilysnow.betterserverlist.config.BslConfig;

import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Columns and favorites are stored per server under a key. The key is the address, and for the
 * second, third, ... server with the same address "#2", "#3", ... is added, so servers that share
 * an address are still independent of each other.
 */
public final class ServerKeys {
	private ServerKeys() {}

	public static String key(ServerList list, ServerInfo server) {
		String base = BslConfig.key(server.address);
		if (list == null) return base;
		int n = 0;
		for (int i = 0; i < list.size(); i++) {
			ServerInfo s = list.get(i);
			if (s == server) break;
			if (BslConfig.key(s.address).equals(base)) n++;
		}
		return n == 0 ? base : base + "#" + (n + 1);
	}

	private static String base(String key) {
		return key.replaceFirst("#\\d+$", "");
	}

	/**
	 * Runs a change to the server list (moving, adding, removing, changing an address) and
	 * keeps every server's column and favorite, even when its key changes because of it.
	 */
	public static void preserve(ServerList list, BslConfig cfg, Runnable change) {
		Map<ServerInfo, Integer> columns = new IdentityHashMap<>();
		Set<ServerInfo> favorites = Collections.newSetFromMap(new IdentityHashMap<>());
		Set<String> bases = new HashSet<>();
		for (int i = 0; i < list.size(); i++) {
			ServerInfo s = list.get(i);
			String k = key(list, s);
			Integer col = cfg.serverColumns.get(k);
			if (col != null) columns.put(s, col);
			if (cfg.favorites.contains(k)) favorites.add(s);
			bases.add(BslConfig.key(s.address));
		}
		change.run();
		for (int i = 0; i < list.size(); i++) bases.add(BslConfig.key(list.get(i).address));
		cfg.serverColumns.keySet().removeIf(k -> bases.contains(base(k)));
		cfg.favorites.removeIf(k -> bases.contains(base(k)));
		for (int i = 0; i < list.size(); i++) {
			ServerInfo s = list.get(i);
			String k = key(list, s);
			Integer col = columns.get(s);
			if (col != null) cfg.serverColumns.put(k, col);
			if (favorites.contains(s)) cfg.favorites.add(k);
		}
		cfg.save();
	}
}
