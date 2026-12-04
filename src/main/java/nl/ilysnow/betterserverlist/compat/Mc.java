package nl.ilysnow.betterserverlist.compat;

import net.minecraft.client.network.ServerInfo;
import net.minecraft.util.Formatting;

/**
 * Minecraft enum values looked up by name instead of by field. The field names of these
 * enums are obfuscated in production (field_xxxx), but Enum.valueOf always works because
 * the enum names themselves are preserved.
 */
public final class Mc {
	private Mc() {
	}

	public static final Formatting GRAY = Enum.valueOf(Formatting.class, "GRAY");
	public static final Formatting DARK_GRAY = Enum.valueOf(Formatting.class, "DARK_GRAY");
	public static final Formatting RED = Enum.valueOf(Formatting.class, "RED");
	public static final Formatting DARK_RED = Enum.valueOf(Formatting.class, "DARK_RED");
	public static final Formatting YELLOW = Enum.valueOf(Formatting.class, "YELLOW");
	public static final Formatting GOLD = Enum.valueOf(Formatting.class, "GOLD");
	public static final Formatting AQUA = Enum.valueOf(Formatting.class, "AQUA");
	public static final Formatting GREEN = Enum.valueOf(Formatting.class, "GREEN");

	/** Ping state of a server (ServerInfo.Status only exists since 1.20.5). */
	public enum Ping { INITIAL, PINGING, UNREACHABLE, INCOMPATIBLE, SUCCESSFUL }

	public static final Ping INITIAL = Ping.INITIAL;
	public static final Ping PINGING = Ping.PINGING;
	public static final Ping UNREACHABLE = Ping.UNREACHABLE;
	public static final Ping INCOMPATIBLE = Ping.INCOMPATIBLE;
	public static final Ping SUCCESSFUL = Ping.SUCCESSFUL;

	public static Ping status(ServerInfo s) {
		//#if MC>=12005
		return Ping.valueOf(s.getStatus().name());
		//#else
		//$$ // before 1.20.5 vanilla keeps the state in "online" and "ping" (-2 = pinging, -1 = failed)
		//$$ if (!s.online) return Ping.INITIAL;
		//$$ if (s.ping == -2L) return Ping.PINGING;
		//$$ if (s.ping < 0L) {
		//$$ 	// the pinger sets ping to -1 and the label to "Pinging..." until the server answers
		//$$ 	boolean waiting = s.label != null && s.label.getString().equals(net.minecraft.client.resource.language.I18n.translate("multiplayer.status.pinging"));
		//$$ 	return waiting ? Ping.PINGING : Ping.UNREACHABLE;
		//$$ }
		//$$ return s.protocolVersion == net.minecraft.SharedConstants.getProtocolVersion() ? Ping.SUCCESSFUL : Ping.INCOMPATIBLE;
		//#endif
	}

	public static void setStatus(ServerInfo s, Ping state) {
		//#if MC>=12005
		s.setStatus(Enum.valueOf(ServerInfo.Status.class, state.name()));
		//#else
		//$$ switch (state) {
		//$$ 	case INITIAL -> s.online = false;
		//$$ 	case PINGING -> { s.online = true; s.ping = -2L; }
		//$$ 	case UNREACHABLE -> { s.online = true; s.ping = -1L; }
		//$$ 	default -> s.online = true;
		//$$ }
		//#endif
	}

	/** A new server entry (before 1.20.2 the server type was just a "local" flag). */
	public static ServerInfo server(String name, String address, boolean lan) {
		//#if MC>=12002
		return new ServerInfo(name, address, Enum.valueOf(ServerInfo.ServerType.class, lan ? "LAN" : "OTHER"));
		//#else
		//$$ return new ServerInfo(name, address, lan);
		//#endif
	}

	/** Translation key of the resource pack option ("addServer.resourcePack" before 1.21.9). */
	//#if MC>=12109
	public static final String RESOURCE_PACK_KEY = "manageServer.resourcePack";
	//#else
	//$$ public static final String RESOURCE_PACK_KEY = "addServer.resourcePack";
	//#endif

	public static final ServerInfo.ResourcePackPolicy RP_ENABLED = Enum.valueOf(ServerInfo.ResourcePackPolicy.class, "ENABLED");
	public static final ServerInfo.ResourcePackPolicy RP_DISABLED = Enum.valueOf(ServerInfo.ResourcePackPolicy.class, "DISABLED");
	public static final ServerInfo.ResourcePackPolicy RP_PROMPT = Enum.valueOf(ServerInfo.ResourcePackPolicy.class, "PROMPT");
}
