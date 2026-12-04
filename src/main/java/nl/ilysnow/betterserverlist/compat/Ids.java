package nl.ilysnow.betterserverlist.compat;

import net.minecraft.util.Identifier;

/** Identifier factories (Identifier.of and Identifier.ofVanilla were added in 1.21). */
public final class Ids {
	private Ids() {}

	public static Identifier vanilla(String path) {
		//#if MC>=12100
		return Identifier.ofVanilla(path);
		//#else
		//$$ return new Identifier("minecraft", path);
		//#endif
	}

	public static Identifier of(String namespace, String path) {
		//#if MC>=12100
		return Identifier.of(namespace, path);
		//#else
		//$$ return new Identifier(namespace, path);
		//#endif
	}
}
