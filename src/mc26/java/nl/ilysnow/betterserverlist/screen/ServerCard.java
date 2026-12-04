package nl.ilysnow.betterserverlist.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.server.LanServer;
import net.minecraft.client.multiplayer.ServerData;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;
import nl.ilysnow.betterserverlist.BetterServerList;

import java.util.Arrays;

/**
 * One card in the list: a saved server or a LAN world.
 */
public final class ServerCard {
	/** Vanilla "unknown server" image (follows resource packs). */
	public static final Identifier UNKNOWN_SERVER = Identifier.withDefaultNamespace("textures/misc/unknown_server.png");

	public final ServerData server;
	public final LanServer lan;
	/** Index in the server list (manual order). */
	public int index;

	private FaviconTexture icon;
	private byte[] loadedFavicon;
	private boolean iconReady;

	public ServerCard(ServerData server) {
		this.server = server;
		this.lan = null;
	}

	public ServerCard(LanServer lan) {
		this.server = null;
		this.lan = lan;
	}

	public boolean isLan() {
		return lan != null;
	}

	public String ip() {
		return server != null ? server.ip : lan.getAddress();
	}

	/**
	 * Returns the server icon texture, (re)loading it when the server sent a new favicon.
	 * Must be called on the render thread.
	 */
	public Identifier iconTexture(Minecraft minecraft) {
		if (server == null) return UNKNOWN_SERVER;
		byte[] favicon = server.getIconBytes();
		if (favicon == null) return UNKNOWN_SERVER;
		if (icon == null) {
			icon = FaviconTexture.forServer(minecraft.getTextureManager(), server.ip);
			loadedFavicon = null;
			iconReady = false;
		}
		if (!Arrays.equals(favicon, loadedFavicon)) {
			loadedFavicon = favicon;
			try {
				icon.upload(NativeImage.read(favicon));
				iconReady = true;
			} catch (Throwable t) {
				BetterServerList.LOGGER.warn("Invalid server icon for {}", server.name, t);
				iconReady = false;
			}
		}
		return iconReady ? icon.textureLocation() : UNKNOWN_SERVER;
	}

	public void destroyIcon() {
		if (icon != null) {
			try {
				icon.close();
			} catch (Throwable ignored) {
			}
			icon = null;
		}
		loadedFavicon = null;
		iconReady = false;
	}
}
