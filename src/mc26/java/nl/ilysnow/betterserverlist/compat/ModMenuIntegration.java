package nl.ilysnow.betterserverlist.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import nl.ilysnow.betterserverlist.screen.BslSettingsScreen;

/**
 * Lets Mod Menu open the Better Server List settings. Only loaded when Mod Menu is installed.
 */
public class ModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> new BslSettingsScreen(parent);
	}
}
