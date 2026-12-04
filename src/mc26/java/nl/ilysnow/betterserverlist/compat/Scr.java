package nl.ilysnow.betterserverlist.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Opening screens moved from Minecraft to Gui in 26.2. */
public final class Scr {
	private Scr() {}

	public static void set(Screen screen) {
		//#if MC>=260200
		Minecraft.getInstance().gui.setScreen(screen);
		//#else
		//$$ Minecraft.getInstance().setScreen(screen);
		//#endif
	}

	public static Screen current() {
		//#if MC>=260200
		return Minecraft.getInstance().gui.screen();
		//#else
		//$$ return Minecraft.getInstance().screen;
		//#endif
	}
}
