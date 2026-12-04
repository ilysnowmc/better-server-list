package nl.ilysnow.betterserverlist.compat;

import com.mojang.blaze3d.platform.InputConstants;

/**
 * Version independent key press (Minecraft changed its key input API in 1.21.9).
 */
public record Keys(int key, boolean shift, boolean ctrl) {

	public static Keys of(int key, int modifiers) {
		return new Keys(key, (modifiers & InputConstants.MOD_SHIFT) != 0,
			(modifiers & (InputConstants.MOD_CONTROL | InputConstants.MOD_SUPER)) != 0);
	}

	public boolean isEscape() { return key == InputConstants.KEY_ESCAPE; }
	public boolean isEnter() { return key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER; }
	public boolean isUp() { return key == InputConstants.KEY_UP; }
	public boolean isDown() { return key == InputConstants.KEY_DOWN; }
	public boolean isLeft() { return key == InputConstants.KEY_LEFT; }
	public boolean isRight() { return key == InputConstants.KEY_RIGHT; }
}
