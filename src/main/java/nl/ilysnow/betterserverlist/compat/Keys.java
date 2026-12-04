package nl.ilysnow.betterserverlist.compat;

import org.lwjgl.glfw.GLFW;

/**
 * Version independent key press (Minecraft changed its key input API in 1.21.9).
 */
public record Keys(int key, boolean shift, boolean ctrl) {

	public static Keys of(int key, int modifiers) {
		return new Keys(key, (modifiers & GLFW.GLFW_MOD_SHIFT) != 0,
			(modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0);
	}

	public boolean isEscape() { return key == GLFW.GLFW_KEY_ESCAPE; }
	public boolean isEnter() { return key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER; }
	public boolean isUp() { return key == GLFW.GLFW_KEY_UP; }
	public boolean isDown() { return key == GLFW.GLFW_KEY_DOWN; }
	public boolean isLeft() { return key == GLFW.GLFW_KEY_LEFT; }
	public boolean isRight() { return key == GLFW.GLFW_KEY_RIGHT; }
}
