package nl.ilysnow.betterserverlist.compat;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ManageServerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;

/** Version independent screen constructors. */
public final class Screens {
	private Screens() {}

	/** The vanilla add/edit server screen (the title parameter was added in 1.21.9). */
	public static Screen addServer(Screen parent, Component title, BooleanConsumer callback, ServerData info) {
		return new ManageServerScreen(parent, title, callback, info);
	}
}
