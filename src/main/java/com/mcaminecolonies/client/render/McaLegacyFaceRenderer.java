package com.mcaminecolonies.client.render;

import com.mcaminecolonies.MCAMinecolonies;
import com.mcaminecolonies.client.appearance.CitizenAppearance;
import com.mcaminecolonies.client.model.CitizenMCAModel;
import com.mcaminecolonies.compat.McaEyeCompat;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.conczin.mca.client.resources.EyeTextureLayers;
import net.conczin.mca.entity.VillagerLike;
import net.conczin.mca.entity.ai.Genetics;
import net.conczin.mca.entity.ai.Traits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reflection-backed face/eye renderer for legacy MCA Reborn (7.7.36 .. 7.8.0-beta.5),
 * preserving exact 3-layer (SCLERA -> IRIS -> DETAILS) rendering without extending MCA's FaceLayer.
 */
final class McaLegacyFaceRenderer {

    private static final ResourceLocation BLINK_SKIN = ResourceLocation.fromNamespaceAndPath("mca", "skins/face/normal/blink.png");
    private static final int DETAILS_TINT = 0xFF808080;

    private static final Map<String, ResourceLocation> LEGACY_EYE_CACHE = new ConcurrentHashMap<>();

    private static boolean reflectionInitialized = false;
    private static Object layerSclera;
    private static Object layerIris;
    private static Object layerDetails;
    private static Method isInSideMethod;
    private static Method isPixelForLayerMethod;

    private McaLegacyFaceRenderer() {
    }

    private static void ensureReflection() {
        if (reflectionInitialized) {
            return;
        }
        reflectionInitialized = true;
        try {
            Class<?> layerEnum = Class.forName("net.conczin.mca.client.resources.EyeTextureLayers$Layer");
            Object[] constants = layerEnum.getEnumConstants();
            if (constants != null) {
                for (Object c : constants) {
                    String name = ((Enum<?>) c).name();
                    if ("SCLERA".equals(name)) layerSclera = c;
                    else if ("IRIS".equals(name)) layerIris = c;
                    else if ("DETAILS".equals(name)) layerDetails = c;
                }
            }
            isInSideMethod = EyeTextureLayers.class.getMethod("isInSide", int.class, int.class, EyeTextureLayers.Side.class);
            isPixelForLayerMethod = EyeTextureLayers.class.getMethod("isPixelForLayer", layerEnum, int.class, int.class, int.class, int.class);
        } catch (Throwable ignored) {
        }
    }

    static void render(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            AbstractEntityCitizen entity,
            CitizenMCAModel model,
            CitizenAppearance appearance,
            float partialTicks
    ) {
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);

        if (CitizenFaceLayer.isBlinking(entity)) {
            if (CitizenMCARenderer.textureExists(BLINK_SKIN)) {
                renderHeadTexture(poseStack, buffer, packedLight, model, 0xFFFFFFFF, BLINK_SKIN, overlay);
                return;
            }
        }

        ResourceLocation faceSkin = (entity instanceof VillagerLike<?> vl)
                ? McaEyeCompat.resolveFaceTexture(vl, "normal", appearance.getFaceIndex())
                : appearance.getFaceTexture(entity);

        if (faceSkin == null || !CitizenMCARenderer.textureExists(faceSkin)) {
            return;
        }

        if (!(entity instanceof VillagerLike<?> villager)) {
            renderHeadTexture(poseStack, buffer, packedLight, model, 0xFFFFFFFF, faceSkin, overlay);
            return;
        }

        ensureReflection();
        if (layerSclera == null || layerIris == null || layerDetails == null || isInSideMethod == null || isPixelForLayerMethod == null) {
            renderHeadTexture(poseStack, buffer, packedLight, model, 0xFFFFFFFF, faceSkin, overlay);
            return;
        }

        try {
            ResourceLocation scleraLoc = getOrGenerateLayer(faceSkin, layerSclera, "sclera", EyeTextureLayers.Side.FULL);
            ResourceLocation detailsLoc = getOrGenerateLayer(faceSkin, layerDetails, "details", EyeTextureLayers.Side.FULL);

            // PASS 1: SCLERA
            if (scleraLoc != null) {
                renderHeadTexture(poseStack, buffer, packedLight, model, 0xFFFFFFFF, scleraLoc, overlay);
            }

            // PASS 2: IRIS
            float brightness = 0.5F;
            if (villager.getGenetics() != null) {
                float eb = villager.getGenetics().getGene(Genetics.EYE_BRIGHTNESS);
                if (eb > 0.0F) {
                    brightness = eb;
                }
            }
            boolean rainbowEyes = villager.getTraits() != null && villager.getTraits().hasTrait(Traits.RAINBOW_EYES);
            boolean heterochromia = villager.getTraits() != null && villager.getTraits().hasTrait(Traits.HETEROCHROMIA);

            if (heterochromia) {
                int leftBase = rainbowEyes
                        ? CitizenFaceLayer.rainbowColor(entity, 200, partialTicks)
                        : EyeTextureLayers.getStaticEyeColor(villager, true);
                int rightBase = rainbowEyes
                        ? CitizenFaceLayer.rainbowColor(entity, 0, partialTicks)
                        : EyeTextureLayers.getStaticEyeColor(villager, false);
                int leftColor = applyBrightness(leftBase, brightness);
                int rightColor = applyBrightness(rightBase, brightness);
                ResourceLocation leftIris = getOrGenerateLayer(faceSkin, layerIris, "iris", EyeTextureLayers.Side.LEFT);
                ResourceLocation rightIris = getOrGenerateLayer(faceSkin, layerIris, "iris", EyeTextureLayers.Side.RIGHT);
                if (leftIris != null) {
                    renderHeadTexture(poseStack, buffer, packedLight, model, leftColor, leftIris, overlay);
                }
                if (rightIris != null) {
                    renderHeadTexture(poseStack, buffer, packedLight, model, rightColor, rightIris, overlay);
                }
            } else {
                int baseColor = rainbowEyes
                        ? CitizenFaceLayer.rainbowColor(entity, 0, partialTicks)
                        : EyeTextureLayers.getStaticEyeColor(villager, false);
                int eyeColor = applyBrightness(baseColor, brightness);
                ResourceLocation irisLoc = getOrGenerateLayer(faceSkin, layerIris, "iris", EyeTextureLayers.Side.FULL);
                if (irisLoc != null) {
                    renderHeadTexture(poseStack, buffer, packedLight, model, eyeColor, irisLoc, overlay);
                }
            }

            // PASS 3: DETAILS
            if (detailsLoc != null) {
                renderHeadTexture(poseStack, buffer, packedLight, model, DETAILS_TINT, detailsLoc, overlay);
            }
        } catch (Throwable t) {
            renderHeadTexture(poseStack, buffer, packedLight, model, 0xFFFFFFFF, faceSkin, overlay);
        }
    }

    private static ResourceLocation getOrGenerateLayer(
            ResourceLocation texture,
            Object layerEnumVal,
            String layerName,
            EyeTextureLayers.Side side
    ) {
        String cacheKey = texture + "|" + layerName + "|" + side.name();
        return LEGACY_EYE_CACHE.computeIfAbsent(cacheKey, k -> generateLayer(texture, layerEnumVal, layerName, side));
    }

    private static ResourceLocation generateLayer(
            ResourceLocation texture,
            Object layerEnumVal,
            String layerName,
            EyeTextureLayers.Side side
    ) {
        try {
            Optional<net.minecraft.server.packs.resources.Resource> resOpt =
                    Minecraft.getInstance().getResourceManager().getResource(texture);
            if (resOpt.isEmpty()) {
                return texture;
            }
            try (InputStream stream = resOpt.get().open(); NativeImage source = NativeImage.read(stream)) {
                int width = source.getWidth();
                int height = source.getHeight();
                EyeTextureLayers.Bounds bounds = EyeTextureLayers.findBounds(source);
                int splitX = bounds.minX() + bounds.width() / 2;

                NativeImage out = new NativeImage(width, height, true);
                boolean registered = false;
                try {
                    for (int x = 0; x < width; x++) {
                        for (int y = 0; y < height; y++) {
                            int pixel = source.getPixelRGBA(x, y);
                            int alpha = FastColor.ABGR32.alpha(pixel);
                            if (alpha == 0) {
                                continue;
                            }
                            boolean inSide = (Boolean) isInSideMethod.invoke(null, x, splitX, side);
                            if (!inSide) {
                                continue;
                            }
                            int r = FastColor.ABGR32.red(pixel);
                            int g = FastColor.ABGR32.green(pixel);
                            int b = FastColor.ABGR32.blue(pixel);
                            boolean match = (Boolean) isPixelForLayerMethod.invoke(null, layerEnumVal, alpha, r, g, b);
                            if (match) {
                                out.setPixelRGBA(x, y, pixel);
                            }
                        }
                    }
                    ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                            MCAMinecolonies.MOD_ID,
                            "dynamic/legacy_eye/" + side.name().toLowerCase(Locale.ROOT) + "/" + layerName + "/"
                                    + texture.getNamespace() + "/" + texture.getPath().replace('/', '_')
                    );
                    Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(out));
                    registered = true;
                    return id;
                } finally {
                    if (!registered) {
                        out.close();
                    }
                }
            }
        } catch (Throwable t) {
            return texture;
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

    static int applyBrightness(int argb, float brightness) {
        float factor = 0.5F + Mth.clamp(brightness, 0.0F, 1.0F);
        int alpha = (argb >>> 24) & 0xFF;
        int red = Mth.clamp(Math.round(((argb >>> 16) & 0xFF) * factor), 0, 255);
        int green = Mth.clamp(Math.round(((argb >>> 8) & 0xFF) * factor), 0, 255);
        int blue = Mth.clamp(Math.round((argb & 0xFF) * factor), 0, 255);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }
}
