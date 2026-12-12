package com.mcaminecolonies.compat;

import net.conczin.mca.entity.VillagerLike;
import net.conczin.mca.entity.ai.Genetics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Feature-based compatibility layer bridging MCA Reborn eye/face systems from 7.7.36 through 7.8.1+.
 * - Legacy (7.7.36 .. 7.8.0-beta.5): Genetics.FACE gene + FaceList
 * - Modern (7.8.0-beta.6 / 7.8.1+): VillagerLike.EYE_TEXTURE + EYE_HEIGHT + Genetics.EYES + EyeCatalog/EyeDefinition
 */
public final class McaEyeCompat {

    public static final boolean HAS_MODERN_EYE_SYSTEM;
    public static final boolean HAS_CLIENT_APPEARANCE_CATALOG;
    @Nullable
    public static final Genetics.GeneType LEGACY_FACE_GENE;

    private static boolean legacyFaceListChecked = false;
    private static Method legacyFaceListGetInstance = null;
    private static Method legacyFaceListPick = null;

    static {
        boolean modernEyes = false;
        try {
            Class.forName("net.conczin.mca.resources.EyeDefinition", false, McaEyeCompat.class.getClassLoader());
            Class.forName("net.conczin.mca.resources.EyeStyles", false, McaEyeCompat.class.getClassLoader());
            VillagerLike.class.getMethod("getEyeTexture");
            modernEyes = true;
        } catch (Throwable ignored) {
        }
        HAS_MODERN_EYE_SYSTEM = modernEyes;

        boolean hasCatalog = false;
        try {
            Class.forName("net.conczin.mca.client.resources.ClientAppearanceCatalog", false, McaEyeCompat.class.getClassLoader());
            hasCatalog = true;
        } catch (Throwable ignored) {
        }
        HAS_CLIENT_APPEARANCE_CATALOG = modernEyes && hasCatalog;

        Genetics.GeneType faceGene = null;
        try {
            Field f = Genetics.class.getField("FACE");
            Object val = f.get(null);
            if (val instanceof Genetics.GeneType gt) {
                faceGene = gt;
            }
        } catch (Throwable ignored) {
        }
        LEGACY_FACE_GENE = faceGene;
    }

    private McaEyeCompat() {
    }

    public static float getLegacyFaceGene(@Nullable Genetics genetics) {
        if (genetics == null || LEGACY_FACE_GENE == null) {
            return -1.0F;
        }
        try {
            return genetics.getGene(LEGACY_FACE_GENE);
        } catch (Throwable ignored) {
            return -1.0F;
        }
    }

    public static void setLegacyFaceGene(@Nullable Genetics genetics, float value) {
        if (genetics == null || LEGACY_FACE_GENE == null) {
            return;
        }
        try {
            genetics.setGene(LEGACY_FACE_GENE, value);
        } catch (Throwable ignored) {
        }
    }

    @Nullable
    public static ResourceLocation getEyeTexture(@Nullable VillagerLike<?> vl) {
        if (vl == null || !HAS_MODERN_EYE_SYSTEM) {
            return null;
        }
        return Mca781EyeBridge.getEyeTexture(vl);
    }

    public static void setEyeTexture(@Nullable VillagerLike<?> vl, @Nullable ResourceLocation texture) {
        if (vl == null || texture == null || !HAS_MODERN_EYE_SYSTEM) {
            return;
        }
        Mca781EyeBridge.setEyeTexture(vl, texture);
    }

    public static int getEyeHeightOffset(@Nullable VillagerLike<?> vl) {
        if (vl == null || !HAS_MODERN_EYE_SYSTEM) {
            return 0;
        }
        return Mca781EyeBridge.getEyeHeightOffset(vl);
    }

    public static void setEyeHeightOffset(@Nullable VillagerLike<?> vl, int height) {
        if (vl == null || !HAS_MODERN_EYE_SYSTEM) {
            return;
        }
        Mca781EyeBridge.setEyeHeightOffset(vl, height);
    }

    public static void initializeModernEyes(@Nullable VillagerLike<?> vl, @Nullable String savedEyeTexture, int savedEyeHeight, int faceIndex) {
        if (vl == null || !HAS_MODERN_EYE_SYSTEM) {
            return;
        }
        Mca781EyeBridge.initializeModernEyes(vl, savedEyeTexture, savedEyeHeight, faceIndex);
    }

    public static void copyModernEyes(@Nullable VillagerLike<?> source, @Nullable VillagerLike<?> target) {
        if (source == null || target == null || !HAS_MODERN_EYE_SYSTEM) {
            return;
        }
        Mca781EyeBridge.copyModernEyes(source, target);
    }

    @Nullable
    public static CompoundTag getEyePayload(@Nullable Genetics genetics) {
        if (genetics == null || !HAS_MODERN_EYE_SYSTEM) {
            return null;
        }
        return Mca781EyeBridge.getEyePayload(genetics);
    }

    public static void setEyePayload(@Nullable Genetics genetics, @Nullable CompoundTag payload) {
        if (genetics == null || payload == null || payload.isEmpty() || !HAS_MODERN_EYE_SYSTEM) {
            return;
        }
        Mca781EyeBridge.setEyePayload(genetics, payload);
    }

    /**
     * Resolves a face texture on legacy MCA (7.7.36 .. 7.8.0-beta.5) via FaceList reflection,
     * or returns the modern EyeTexture / numbered fallback texture on 7.8.1+.
     */
    public static ResourceLocation resolveFaceTexture(@Nullable VillagerLike<?> vl, String variant, int fallbackFaceIndex) {
        if (vl != null && HAS_MODERN_EYE_SYSTEM) {
            ResourceLocation modern = Mca781EyeBridge.getEyeTexture(vl);
            if (modern != null) {
                return modern;
            }
        }
        if (vl != null && vl.getGenetics() != null && LEGACY_FACE_GENE != null) {
            float gene = getLegacyFaceGene(vl.getGenetics());
            if (gene >= 0.0F) {
                ResourceLocation picked = pickFromLegacyFaceList(variant != null ? variant : "normal", gene);
                if (picked != null && !picked.getPath().contains("blink")) {
                    return picked;
                }
                int faceIdx = Math.min(10, Math.max(0, (int) (gene * 11.0F)));
                return ResourceLocation.fromNamespaceAndPath("mca", "skins/face/normal/" + faceIdx + ".png");
            }
        }
        int faceIdx = (fallbackFaceIndex % 11 + 11) % 11;
        return ResourceLocation.fromNamespaceAndPath("mca", "skins/face/normal/" + faceIdx + ".png");
    }

    @Nullable
    private static ResourceLocation pickFromLegacyFaceList(String variant, float gene) {
        if (!legacyFaceListChecked) {
            legacyFaceListChecked = true;
            try {
                Class<?> faceListClass = Class.forName("net.conczin.mca.resources.FaceList");
                legacyFaceListGetInstance = faceListClass.getMethod("getInstance");
                legacyFaceListPick = faceListClass.getMethod("pick", String.class, float.class);
            } catch (Throwable ignored) {
            }
        }
        if (legacyFaceListGetInstance != null && legacyFaceListPick != null) {
            try {
                Object inst = legacyFaceListGetInstance.invoke(null);
                if (inst != null) {
                    Object res = legacyFaceListPick.invoke(inst, variant, gene);
                    if (res instanceof ResourceLocation loc) {
                        return loc;
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    public static ResourceLocation legacyIndexToEyeTexture(int faceIndex) {
        int faceIdx = (faceIndex % 11 + 11) % 11;
        return ResourceLocation.fromNamespaceAndPath("mca", "skins/face/normal/" + faceIdx + ".png");
    }
}
