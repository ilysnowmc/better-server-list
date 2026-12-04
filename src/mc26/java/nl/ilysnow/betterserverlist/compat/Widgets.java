package nl.ilysnow.betterserverlist.compat;

import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/** Version independent widget builders. */
public final class Widgets {
	private Widgets() {}

	/** A cycling button builder with the given values that starts at {@code initial}. */
	public static <T> CycleButton.Builder<T> cycling(Function<T, Component> toText, T initial, List<T> values) {
		return CycleButton.builder(toText, initial).withValues(values);
	}

	@SafeVarargs
	public static <T> CycleButton.Builder<T> cycling(Function<T, Component> toText, T initial, T... values) {
		return cycling(toText, initial, Arrays.asList(values));
	}
}
