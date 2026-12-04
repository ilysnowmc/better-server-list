package nl.ilysnow.betterserverlist.compat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.ClickableWidget;

/** The vanilla button click sound. */
public final class Sounds {
	private Sounds() {}

	//#if MC<12102
	//$$ /** Before 1.21.2 the click sound can only be played through a widget. */
	//$$ private static ClickableWidget soundSource;
	//#endif

	public static void click() {
		MinecraftClient client = MinecraftClient.getInstance();
		//#if MC>=12102
		ClickableWidget.playClickSound(client.getSoundManager());
		//#else
		//$$ if (soundSource == null) soundSource = net.minecraft.client.gui.widget.ButtonWidget.builder(net.minecraft.text.Text.empty(), b -> {}).build();
		//$$ soundSource.playDownSound(client.getSoundManager());
		//#endif
	}
}
