package nl.ilysnow.betterserverlist.screen;

import nl.ilysnow.betterserverlist.compat.Ids;
import net.minecraft.client.MinecraftClient;
//#if MC>=12000
import net.minecraft.client.gui.screen.world.WorldIcon;
//#else
//$$ import nl.ilysnow.betterserverlist.compat.WorldIcon;
//#endif
import net.minecraft.client.network.LanServerInfo;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import nl.ilysnow.betterserverlist.BetterServerList;

import java.util.Arrays;

/**
 * One card in the list: a saved server or a LAN world.
 */
public final class ServerCard {
	/** Vanilla "unknown server" image (follows resource packs). */
	public static final Identifier UNKNOWN_SERVER = Ids.vanilla("textures/misc/unknown_server.png");

	public final ServerInfo server;
	public final LanServerInfo lan;
	/** Index in the server list (manual order). */
	public int index;

	private WorldIcon icon;
	private byte[] loadedFavicon;
	private boolean iconReady;

	public ServerCard(ServerInfo server) {
		this.server = server;
		this.lan = null;
	}

	public ServerCard(LanServerInfo lan) {
		this.server = null;
		this.lan = lan;
	}

	public boolean isLan() {
		return lan != null;
	}

	public String address() {
		return server != null ? server.address : lan.getAddressPort();
	}

	/**
	 * Returns the server icon texture, (re)loading it when the server sent a new favicon.
	 * Must be called on the render thread.
	 */
	public Identifier iconTexture(MinecraftClient client) {
		if (server == null) return UNKNOWN_SERVER;
		byte[] favicon = server.getFavicon();
		if (favicon == null) return UNKNOWN_SERVER;
		if (icon == null) {
			icon = WorldIcon.forServer(client.getTextureManager(), server.address);
			loadedFavicon = null;
			iconReady = false;
		}
		if (!Arrays.equals(favicon, loadedFavicon)) {
			loadedFavicon = favicon;
			try {
				icon.load(NativeImage.read(favicon));
				iconReady = true;
			} catch (Throwable t) {
				BetterServerList.LOGGER.warn("Invalid server icon for {}", server.name, t);
				iconReady = false;
			}
		}
		return iconReady ? icon.getTextureId() : UNKNOWN_SERVER;
	}

	public void destroyIcon() {
		if (icon != null) {
			try {
				icon.destroy();
			} catch (Throwable ignored) {
			}
			icon = null;
		}
		loadedFavicon = null;
		iconReady = false;
	}
}
