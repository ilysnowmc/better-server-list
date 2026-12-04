package nl.ilysnow.betterserverlist.compat;

import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.ChatFormatting;

/**
 * Minecraft enum values looked up by name instead of by field. The field names of these
 * enums are obfuscated in production (field_xxxx), but Enum.valueOf always works because
 * the enum names themselves are preserved.
 */
public final class Mc {
	private Mc() {
	}

	public static final ChatFormatting GRAY = Enum.valueOf(ChatFormatting.class, "GRAY");
	public static final ChatFormatting DARK_GRAY = Enum.valueOf(ChatFormatting.class, "DARK_GRAY");
	public static final ChatFormatting RED = Enum.valueOf(ChatFormatting.class, "RED");
	public static final ChatFormatting DARK_RED = Enum.valueOf(ChatFormatting.class, "DARK_RED");
	public static final ChatFormatting YELLOW = Enum.valueOf(ChatFormatting.class, "YELLOW");
	public static final ChatFormatting GOLD = Enum.valueOf(ChatFormatting.class, "GOLD");
	public static final ChatFormatting AQUA = Enum.valueOf(ChatFormatting.class, "AQUA");
	public static final ChatFormatting GREEN = Enum.valueOf(ChatFormatting.class, "GREEN");

	public static final ServerData.State INITIAL = Enum.valueOf(ServerData.State.class, "INITIAL");
	public static final ServerData.State PINGING = Enum.valueOf(ServerData.State.class, "PINGING");
	public static final ServerData.State UNREACHABLE = Enum.valueOf(ServerData.State.class, "UNREACHABLE");
	public static final ServerData.State INCOMPATIBLE = Enum.valueOf(ServerData.State.class, "INCOMPATIBLE");
	public static final ServerData.State SUCCESSFUL = Enum.valueOf(ServerData.State.class, "SUCCESSFUL");

	public static final ServerData.Type LAN = Enum.valueOf(ServerData.Type.class, "LAN");
	public static final ServerData.Type OTHER = Enum.valueOf(ServerData.Type.class, "OTHER");

	public static final ServerData.ServerPackStatus RP_ENABLED = Enum.valueOf(ServerData.ServerPackStatus.class, "ENABLED");
	public static final ServerData.ServerPackStatus RP_DISABLED = Enum.valueOf(ServerData.ServerPackStatus.class, "DISABLED");
	public static final ServerData.ServerPackStatus RP_PROMPT = Enum.valueOf(ServerData.ServerPackStatus.class, "PROMPT");
}
