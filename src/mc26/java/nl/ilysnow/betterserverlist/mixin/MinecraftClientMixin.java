package nl.ilysnow.betterserverlist.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import nl.ilysnow.betterserverlist.BetterServerList;
import nl.ilysnow.betterserverlist.screen.BetterServerListScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Whenever Minecraft opens the multiplayer screen (title screen, after a disconnect, ...)
 * it is replaced by the Better Server List screen.
 * Screens are opened through Minecraft before 26.2 and through Gui from 26.2 on.
 */
//#if MC>=260200
@Mixin(net.minecraft.client.gui.Gui.class)
//#else
//$$ @Mixin(net.minecraft.client.Minecraft.class)
//#endif
public abstract class MinecraftClientMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen bsl$replaceMultiplayerScreen(Screen screen) {
		if (screen instanceof JoinMultiplayerScreen multiplayer && BetterServerList.config().enabled) {
			try {
				return new BetterServerListScreen(((MultiplayerScreenAccessor) multiplayer).bsl$getParent());
			} catch (Throwable t) {
				// Safety net: better the vanilla screen than nothing at all.
				BetterServerList.LOGGER.error("Better Server List could not open, falling back to the vanilla screen", t);
				return screen;
			}
		}
		return screen;
	}
}
