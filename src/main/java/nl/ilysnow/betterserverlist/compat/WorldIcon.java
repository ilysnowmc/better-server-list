//#if MC<12000
//$$ package nl.ilysnow.betterserverlist.compat;
//$$
//$$ import net.minecraft.client.texture.NativeImage;
//$$ import net.minecraft.client.texture.NativeImageBackedTexture;
//$$ import net.minecraft.client.texture.TextureManager;
//$$ import net.minecraft.util.Identifier;
//$$
//$$ /** Before 1.20 there was no WorldIcon: this does the same with a plain dynamic texture. */
//$$ public final class WorldIcon {
//$$ 	private static int counter;
//$$ 	private final TextureManager textures;
//$$ 	private final Identifier id;
//$$ 	private NativeImageBackedTexture texture;
//$$
//$$ 	private WorldIcon(TextureManager textures, Identifier id) {
//$$ 		this.textures = textures;
//$$ 		this.id = id;
//$$ 	}
//$$
//$$ 	public static WorldIcon forServer(TextureManager textures, String address) {
//$$ 		return new WorldIcon(textures, Ids.of("betterserverlist", "server_icon/" + (counter++)));
//$$ 	}
//$$
//$$ 	public void load(NativeImage image) {
//$$ 		if (image.getWidth() != 64 || image.getHeight() != 64) {
//$$ 			throw new IllegalArgumentException("Server icon must be 64x64");
//$$ 		}
//$$ 		if (texture == null) {
//$$ 			texture = new NativeImageBackedTexture(image);
//$$ 			textures.registerTexture(id, texture);
//$$ 		} else {
//$$ 			texture.setImage(image);
//$$ 			texture.upload();
//$$ 		}
//$$ 	}
//$$
//$$ 	public Identifier getTextureId() {
//$$ 		return id;
//$$ 	}
//$$
//$$ 	public void destroy() {
//$$ 		if (texture != null) {
//$$ 			textures.destroyTexture(id);
//$$ 			texture = null;
//$$ 		}
//$$ 	}
//$$ }
//#endif
