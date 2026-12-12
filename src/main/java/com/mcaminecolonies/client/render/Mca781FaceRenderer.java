package com.mcaminecolonies.client.render;

import com.mcaminecolonies.MCAMinecolonies;
import com.mcaminecolonies.client.model.CitizenMCAModel;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.conczin.mca.client.resources.ClientAppearanceCatalog;
import net.conczin.mca.client.resources.EyeTextureLayers;
import net.conczin.mca.entity.VillagerLike;
import net.conczin.mca.entity.ai.Genetics;
import net.conczin.mca.entity.ai.Traits;
import net.conczin.mca.resources.EyeDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * Isolated face/eye renderer for MCA Reborn 7.8.1+ (new EyeDefinition / 3-tone / EyeHeight system).
 * Uses only public MCA 7.8.1 APIs and is loaded lazily only when ClientAppearanceCatalog is present.
 */
final class Mca781FaceRenderer {

    private static final int OPAQUE_WHITE = 0xFFFFFFFF;
    private static final Map<EyeLayerKey, EyeLayerTextures> EYE_TEXTURE_CACHE = new ConcurrentHashMap<>();
    private static final Map<Integer, ResourceLocation> BLINK_TEXTURE_CACHE = new ConcurrentHashMap<>();

    private Mca781FaceRenderer() {
    }

    static void render(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            AbstractEntityCitizen entity,
            CitizenMCAModel model,
            float partialTicks
    ) {
        if (!(entity instanceof VillagerLike<?> villagerLike)) {
            return;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
        ResourceLocation skin = EyeTextureLayers.resolveTexture(villagerLike);
        EyeDefinition definition = ClientAppearanceCatalog.eyeDefinition(skin);
        int height = EyeTextureLayers.effectiveHeight(skin, definition, villagerLike);

        if (CitizenFaceLayer.isBlinking(entity)) {
            ResourceLocation blink = getBlinkSkin(height);
            if (blink != null && CitizenMCARenderer.textureExists(blink)) {
                renderHeadTexture(poseStack, buffer, packedLight, model, OPAQUE_WHITE, blink, overlay);
            }
            return;
        }

        if (skin == null || !CitizenMCARenderer.textureExists(skin)) {
            return;
        }

        if (definition == null) {
            renderHeadTexture(poseStack, buffer, packedLight, model, OPAQUE_WHITE, skin, overlay);
            return;
        }

        EyeLayerTextures layers = getOrGenerateEyeLayers(skin, height);
        boolean heterochromia = villagerLike.getTraits() != null && villagerLike.getTraits().hasTrait(Traits.HETEROCHROMIA);
        if (heterochromia) {
            renderTones(poseStack, buffer, packedLight, model, overlay, layers,
                    EyeTextureLayers.resolveTones(definition, villagerLike, true, partialTicks), EyeTextureLayers.Side.LEFT);
            renderTones(poseStack, buffer, packedLight, model, overlay, layers,
                    EyeTextureLayers.resolveTones(definition, villagerLike, false, partialTicks), EyeTextureLayers.Side.RIGHT);
        } else {
            renderTones(poseStack, buffer, packedLight, model, overlay, layers,
                    EyeTextureLayers.resolveTones(definition, villagerLike, false, partialTicks), EyeTextureLayers.Side.FULL);
        }
        if (layers.fixed() != null) {
            renderHeadTexture(poseStack, buffer, packedLight, model, OPAQUE_WHITE, layers.fixed(), overlay);
        }
    }

    private static void renderTones(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            CitizenMCAModel model,
            int overlay,
            EyeLayerTextures layers,
            EyeDefinition.Tones tones,
            EyeTextureLayers.Side side
    ) {
        if (layers.shadow(side) != null) {
            renderHeadTexture(poseStack, buffer, packedLight, model, tones.shadow(), layers.shadow(side), overlay);
        }
        if (layers.primary(side) != null) {
            renderHeadTexture(poseStack, buffer, packedLight, model, tones.primary(), layers.primary(side), overlay);
        }
        if (layers.highlight(side) != null) {
            renderHeadTexture(poseStack, buffer, packedLight, model, tones.highlight(), layers.highlight(side), overlay);
        }
    }

    private static void renderHeadTexture(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            CitizenMCAModel model,
            int color,
            ResourceLocation texture,
            int overlay
    ) {
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(texture));
        model.renderToBuffer(poseStack, consumer, packedLight, overlay, color);
    }

    private static ResourceLocation getBlinkSkin(int height) {
        ResourceLocation blink = EyeTextureLayers.BLINK_TEXTURE;
        if (height == 0 || !CitizenMCARenderer.textureExists(blink)) {
            return blink;
        }
        return BLINK_TEXTURE_CACHE.computeIfAbsent(height, offset -> generateBlink(blink, offset));
    }

    private static ResourceLocation generateBlink(ResourceLocation id, int height) {
        List<NativeImage> images = new ArrayList<>();
        List<ResourceLocation> registered = new ArrayList<>();
        try {
            var resource = Minecraft.getInstance().getResourceManager().getResource(id).orElseThrow();
            try (InputStream stream = resource.open(); NativeImage source = NativeImage.read(stream)) {
                NativeImage shifted = EyeTextureLayers.translate(source, height);
                images.add(shifted);
                return register(new EyeLayerKey(id, height), "blink", EyeTextureLayers.Side.FULL, shifted, images, registered);
            }
        } catch (Exception e) {
            registered.forEach(Minecraft.getInstance().getTextureManager()::release);
            MCAMinecolonies.LOGGER.warn("Failed to generate blink texture for {} at height {}", id, height, e);
            return id;
        } finally {
            images.forEach(NativeImage::close);
        }
    }

    private static EyeLayerTextures getOrGenerateEyeLayers(ResourceLocation id, int height) {
        return EYE_TEXTURE_CACHE.computeIfAbsent(new EyeLayerKey(id, height), Mca781FaceRenderer::generateEyeLayers);
    }

    private static EyeLayerTextures generateEyeLayers(EyeLayerKey key) {
        try {
            ResourceLocation id = key.id();
            var resource = Minecraft.getInstance().getResourceManager().getResource(id)
                    .orElseThrow(() -> new IllegalStateException("Missing eye texture " + id));
            try (InputStream stream = resource.open(); NativeImage image = NativeImage.read(stream)) {
                EyeTextureLayers.Bounds bounds = EyeTextureLayers.findBounds(image);
                if (key.height() == 0) {
                    return generateLayers(key, image, bounds);
                }
                try (NativeImage shifted = EyeTextureLayers.translate(image, key.height())) {
                    return generateLayers(key, shifted, bounds);
                }
            }
        } catch (Exception e) {
            MCAMinecolonies.LOGGER.warn("Failed to generate 7.8.1 eye layers for {}", key, e);
            return EyeLayerTextures.invalid();
        }
    }

    private static EyeLayerTextures generateLayers(EyeLayerKey key, NativeImage source, EyeTextureLayers.Bounds bounds) {
        List<NativeImage> images = new ArrayList<>();
        List<ResourceLocation> registered = new ArrayList<>();
        try {
            int width = source.getWidth();
            int height = source.getHeight();
            int splitX = bounds.minX() + bounds.width() / 2;
            NativeImage fixed = newImage(images, width, height);
            NativeImage[] full = {newImage(images, width, height), newImage(images, width, height), newImage(images, width, height)};
            NativeImage[] left = {newImage(images, width, height), newImage(images, width, height), newImage(images, width, height)};
            NativeImage[] right = {newImage(images, width, height), newImage(images, width, height), newImage(images, width, height)};

            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    EyeTextureLayers.DecodedPixel decoded = EyeTextureLayers.decodePixel(source.getPixelRGBA(x, y));
                    if (decoded == null) {
                        continue;
                    }
                    if (decoded.kind() == EyeTextureLayers.PixelKind.FIXED) {
                        fixed.setPixelRGBA(x, y, decoded.pixel());
                        continue;
                    }
                    int tone = decoded.tone().ordinal();
                    full[tone].setPixelRGBA(x, y, decoded.pixel());
                    (x >= splitX ? left[tone] : right[tone]).setPixelRGBA(x, y, decoded.pixel());
                }
            }

            ResourceLocation fixedId = registerIfVisible(key, "fixed", EyeTextureLayers.Side.FULL, fixed, images, registered);
            return new EyeLayerTextures(
                    fixedId,
                    registerIfVisible(key, "shadow", EyeTextureLayers.Side.FULL, full[0], images, registered),
                    registerIfVisible(key, "primary", EyeTextureLayers.Side.FULL, full[1], images, registered),
                    registerIfVisible(key, "highlight", EyeTextureLayers.Side.FULL, full[2], images, registered),
                    registerIfVisible(key, "shadow", EyeTextureLayers.Side.LEFT, left[0], images, registered),
                    registerIfVisible(key, "primary", EyeTextureLayers.Side.LEFT, left[1], images, registered),
                    registerIfVisible(key, "highlight", EyeTextureLayers.Side.LEFT, left[2], images, registered),
                    registerIfVisible(key, "shadow", EyeTextureLayers.Side.RIGHT, right[0], images, registered),
                    registerIfVisible(key, "primary", EyeTextureLayers.Side.RIGHT, right[1], images, registered),
                    registerIfVisible(key, "highlight", EyeTextureLayers.Side.RIGHT, right[2], images, registered)
            );
        } catch (RuntimeException e) {
            registered.forEach(Minecraft.getInstance().getTextureManager()::release);
            throw e;
        } finally {
            images.forEach(NativeImage::close);
        }
    }

    private static NativeImage newImage(List<NativeImage> images, int width, int height) {
        NativeImage image = new NativeImage(width, height, true);
        images.add(image);
        return image;
    }

    private static ResourceLocation registerIfVisible(
            EyeLayerKey key,
            String material,
            EyeTextureLayers.Side side,
            NativeImage image,
            List<NativeImage> pending,
            List<ResourceLocation> registered
    ) {
        for (int x = 0; x < image.getWidth(); x++) {
            for (int y = 0; y < image.getHeight(); y++) {
                if (FastColor.ABGR32.alpha(image.getPixelRGBA(x, y)) != 0) {
                    return register(key, material, side, image, pending, registered);
                }
            }
        }
        return null;
    }

    private static ResourceLocation register(
            EyeLayerKey key,
            String material,
            EyeTextureLayers.Side side,
            NativeImage image,
            List<NativeImage> pending,
            List<ResourceLocation> registered
    ) {
        String variant = key.height() == 0 ? "" : "height/" + key.height() + "/";
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                MCAMinecolonies.MOD_ID,
                "dynamic/eye/" + variant + side.name().toLowerCase(Locale.ROOT) + "/" + material + "/"
                        + key.id().getNamespace() + "/" + key.id().getPath()
        );
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
        pending.remove(image);
        registered.add(id);
        return id;
    }

    private record EyeLayerKey(ResourceLocation id, int height) {
    }

    private record EyeLayerTextures(
            ResourceLocation fixed,
            ResourceLocation shadowFull,
            ResourceLocation primaryFull,
            ResourceLocation highlightFull,
            ResourceLocation shadowLeft,
            ResourceLocation primaryLeft,
            ResourceLocation highlightLeft,
            ResourceLocation shadowRight,
            ResourceLocation primaryRight,
            ResourceLocation highlightRight
    ) {
        ResourceLocation shadow(EyeTextureLayers.Side side) {
            return switch (side) {
                case FULL -> shadowFull;
                case LEFT -> shadowLeft;
                case RIGHT -> shadowRight;
            };
        }

        ResourceLocation primary(EyeTextureLayers.Side side) {
            return switch (side) {
                case FULL -> primaryFull;
                case LEFT -> primaryLeft;
                case RIGHT -> primaryRight;
            };
        }

        ResourceLocation highlight(EyeTextureLayers.Side side) {
            return switch (side) {
                case FULL -> highlightFull;
                case LEFT -> highlightLeft;
                case RIGHT -> highlightRight;
            };
        }

        Stream<ResourceLocation> ids() {
            return Stream.of(fixed, shadowFull, primaryFull, highlightFull, shadowLeft, primaryLeft, highlightLeft, shadowRight, primaryRight, highlightRight)
                    .filter(Objects::nonNull);
        }

        static EyeLayerTextures invalid() {
            return new EyeLayerTextures(null, null, null, null, null, null, null, null, null, null);
        }
    }
}
