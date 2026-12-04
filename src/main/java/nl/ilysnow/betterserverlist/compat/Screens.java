package nl.ilysnow.betterserverlist.compat;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.screen.Screen;
//#if MC>=12003
import net.minecraft.client.gui.screen.multiplayer.AddServerScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
//#else
//$$ import net.minecraft.client.gui.screen.AddServerScreen;
//$$ import net.minecraft.client.gui.screen.ConnectScreen;
//#endif
import net.minecraft.client.network.ServerInfo;
//#if MC>=12109
import net.minecraft.text.Text;
//#endif

/** Version independent screen constructors. */
public final class Screens {
	private Screens() {}

	/** The vanilla add ({@code edit} false) or edit server screen (the title parameter was added in 1.21.9). */
	public static Screen addServer(Screen parent, boolean edit, BooleanConsumer callback, ServerInfo info) {
		//#if MC>=12109
		Text title = edit ? Text.translatableWithFallback("manageServer.edit.title", "Edit Server Info")
			: Text.translatableWithFallback("manageServer.add.title", "Add Server Info");
		return new AddServerScreen(parent, title, callback, info);
		//#else
		//$$ return new AddServerScreen(parent, callback, info);
		//#endif
	}

	/** Joins a server (the cookie storage parameter was added in 1.20.5). */
	public static void connect(Screen parent, net.minecraft.client.network.ServerAddress address, ServerInfo info) {
		net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
		//#if MC>=12005
		ConnectScreen.connect(parent, client, address, info, false, null);
		//#elseif MC>=12000
		//$$ ConnectScreen.connect(parent, client, address, info, false);
		//#else
		//$$ ConnectScreen.connect(parent, client, address, info);
		//#endif
	}
}
