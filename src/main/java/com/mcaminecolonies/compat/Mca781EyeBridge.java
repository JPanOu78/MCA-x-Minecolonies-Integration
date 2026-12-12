package com.mcaminecolonies.compat;

import net.conczin.mca.entity.VillagerLike;
import net.conczin.mca.entity.ai.EyeGenetics;
import net.conczin.mca.entity.ai.Genetics;
import net.conczin.mca.resources.EyeStyles;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Isolated bridge for MCA Reborn 7.8.1+ (EyeTexture / EyeHeight / EyeGenetics API).
 * Loaded lazily ONLY when McaEyeCompat.HAS_MODERN_EYE_SYSTEM is true.
 */
final class Mca781EyeBridge {

    private Mca781EyeBridge() {
    }

    @Nullable
    static ResourceLocation getEyeTexture(VillagerLike<?> vl) {
        try {
            return vl.getEyeTexture();
        } catch (Throwable ignored) {
            return null;
        }
    }

    static void setEyeTexture(VillagerLike<?> vl, ResourceLocation texture) {
        try {
            vl.setEyeTexture(texture);
        } catch (Throwable ignored) {
        }
    }

    static int getEyeHeightOffset(VillagerLike<?> vl) {
        try {
            return vl.getEyeHeightOffset();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    static void setEyeHeightOffset(VillagerLike<?> vl, int height) {
        try {
            vl.setEyeHeightOffset(height);
        } catch (Throwable ignored) {
        }
    }

    @Nullable
    static CompoundTag getEyePayload(Genetics genetics) {
        try {
            return genetics.getEyePayload();
        } catch (Throwable ignored) {
            return null;
        }
    }

    static void setEyePayload(Genetics genetics, CompoundTag payload) {
        try {
            genetics.setEyePayload(payload);
        } catch (Throwable ignored) {
        }
    }

    static void initializeModernEyes(VillagerLike<?> vl, @Nullable String savedEyeTexture, int savedEyeHeight, int faceIndex) {
        try {
            ResourceLocation parsed = null;
            if (savedEyeTexture != null && !savedEyeTexture.isBlank()) {
                parsed = ResourceLocation.tryParse(savedEyeTexture);
            }
            if (parsed != null) {
                vl.setEyeTexture(parsed);
            } else {
                ResourceLocation current = vl.getEyeTexture();
                if (current == null || current.equals(EyeStyles.DEFAULT)) {
                    int idx = (faceIndex % 11 + 11) % 11;
                    vl.setEyeTexture(ResourceLocation.fromNamespaceAndPath("mca", "skins/face/normal/" + idx + ".png"));
                }
            }
            vl.setEyeHeightOffset(savedEyeHeight);

            Genetics genetics = vl.getGenetics();
            if (genetics != null && vl.asEntity() != null && !vl.asEntity().level().isClientSide) {
                genetics.initializeEyesIfMissing();
                genetics.finishEyeExpression(EyeGenetics.seed(vl.asEntity().getUUID(), 0));
            }
        } catch (Throwable ignored) {
        }
    }

    static void copyModernEyes(VillagerLike<?> source, VillagerLike<?> target) {
        try {
            ResourceLocation tex = source.getEyeTexture();
            if (tex != null) {
                target.setEyeTexture(tex);
            }
            target.setEyeHeightOffset(source.getEyeHeightOffset());
            if (source.getGenetics() != null && target.getGenetics() != null) {
                CompoundTag payload = source.getGenetics().getEyePayload();
                if (payload != null && !payload.isEmpty()) {
                    target.getGenetics().setEyePayload(payload);
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
