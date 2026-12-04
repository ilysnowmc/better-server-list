package nl.ilysnow.betterserverlist.compat;

import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.text.Text;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/** Version independent widget builders. */
public final class Widgets {
	private Widgets() {}

	/** A cycling button builder with the given values that starts at {@code initial}. */
	public static <T> CyclingButtonWidget.Builder<T> cycling(Function<T, Text> toText, T initial, List<T> values) {
		//#if MC>=12111
		return CyclingButtonWidget.builder(toText, initial).values(values);
		//#else
		//$$ // before 1.21.11 the start position is looked up in the values, so they have to be set first
		//$$ return CyclingButtonWidget.builder(toText).values(values).initially(initial);
		//#endif
	}

	@SafeVarargs
	public static <T> CyclingButtonWidget.Builder<T> cycling(Function<T, Text> toText, T initial, T... values) {
		return cycling(toText, initial, Arrays.asList(values));
	}

	/** Moves the cursor of a text field to the end without selecting. */
	public static void cursorToEnd(net.minecraft.client.gui.widget.TextFieldWidget field) {
		//#if MC>=12002
		field.setCursorToEnd(false);
		//#else
		//$$ field.setCursorToEnd();
		//#endif
	}
}
