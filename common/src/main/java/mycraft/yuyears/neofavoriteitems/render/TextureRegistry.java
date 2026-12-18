package mycraft.yuyears.neofavoriteitems.render;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import java.awt.image.BufferedImage;

import mycraft.yuyears.neofavoriteitems.DebugLogger;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.resources.IResourceManager;

/** Caches resource dimensions once per client resource-manager generation. */
public final class TextureRegistry {
    public static final int MAX_TEXTURE_DIMENSION = 1_024;
    public static final int MAX_TEXTURE_PIXELS = 1_024 * 1_024;
    private static final TextureMetadata DEFAULT = new TextureMetadata(16, 16);

    private final Map<ResourceLocation, TextureMetadata> metadataByTexture = new HashMap<>();
    private IResourceManager resourceManager;

    public TextureMetadata get(ResourceLocation texture) {
        var customManager = mycraft.yuyears.neofavoriteitems.PlatformFavoriteSupport.getCustomTextureManager();
        TextureMetadata custom = customManager == null ? null : customManager.metadata(texture);
        if (custom != null) return custom;
        IResourceManager currentResourceManager = Minecraft.getMinecraft().getResourceManager();
        if (resourceManager != currentResourceManager) {
            resourceManager = currentResourceManager;
            metadataByTexture.clear();
        }
        return metadataByTexture.computeIfAbsent(texture, this::readMetadata);
    }

    public void clear() {
        metadataByTexture.clear();
        resourceManager = null;
    }

    private TextureMetadata readMetadata(ResourceLocation texture) {
        try (var resource = Minecraft.getMinecraft().getResourceManager().getResource(texture);
             var stream = resource.getInputStream()) {
            BufferedImage image = decode(stream);
            return new TextureMetadata(image.getWidth(), image.getHeight());
        } catch (IOException | RuntimeException e) {
            DebugLogger.debug("Overlay texture metadata lookup failed: texture={} error={}", texture, e.toString());
            return DEFAULT;
        }
    }

    // Read geometry before allocating a raster. The byte limit alone does not bound a compressed PNG.
    static BufferedImage decode(java.io.InputStream stream) throws IOException {
        try (var input = new javax.imageio.stream.MemoryCacheImageInputStream(stream)) {
            var readers = javax.imageio.ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IOException("Unsupported image format");
            var reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > MAX_TEXTURE_DIMENSION || height > MAX_TEXTURE_DIMENSION
                    || (long) width * height > MAX_TEXTURE_PIXELS) {
                    throw new IOException("Invalid overlay dimensions " + width + "x" + height);
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    public record TextureMetadata(int width, int height) {
        public TextureMetadata {
            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException("Texture dimensions must be positive");
            }
        }
    }
}
