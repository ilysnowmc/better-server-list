package nl.ilysnow.betterserverlist;

import nl.ilysnow.betterserverlist.compat.Ids;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import nl.ilysnow.betterserverlist.config.BslConfig;
import nl.ilysnow.betterserverlist.screen.BslSettingsScreen;
import nl.ilysnow.betterserverlist.screen.IconButtons;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BetterServerList implements ClientModInitializer {
	public static final String MOD_ID = "betterserverlist";
	public static final String AUTHOR = "ilysnow";
	public static final Logger LOGGER = LoggerFactory.getLogger("Better Server List");

	/** Bumped whenever the server list source changes, so open screens reload it. */
	public static int listGeneration = 0;

	private static BslConfig config;
	private static String version;

	@Override
	public void onInitializeClient() {
		config();
		LOGGER.info("Better Server List v{} by {} loaded", version(), AUTHOR);

		// When the mod is disabled the vanilla screen still gets the gear button,
		// so it can always be turned back on.
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (screen instanceof MultiplayerScreen && !config().enabled) {
				Screens.getButtons(screen).add(IconButtons.create(8, scaledHeight - 28, "settings",
					Text.translatable("bsl.settings.title"),
					() -> MinecraftClient.getInstance().setScreen(new BslSettingsScreen(screen))));
			}
		});
	}

	public static BslConfig config() {
		if (config == null) {
			config = BslConfig.load();
		}
		return config;
	}

	public static void resetConfig() {
		BslConfig old = config();
		BslConfig fresh = new BslConfig();
		fresh.favorites.addAll(old.favorites);
		fresh.serverColumns.putAll(old.serverColumns);
		fresh.syncWithVanilla = old.syncWithVanilla;
		fresh.firstRunHandled = old.firstRunHandled;
		fresh.tutorialShown = old.tutorialShown;
		fresh.sanitize();
		config = fresh;
		config.save();
	}

	public static String version() {
		if (version == null) {
			version = FabricLoader.getInstance().getModContainer(MOD_ID)
				.map(c -> c.getMetadata().getVersion().getFriendlyString())
				.orElse("?");
		}
		return version;
	}

	public static Identifier id(String path) {
		return Ids.of(MOD_ID, path);
	}
}
