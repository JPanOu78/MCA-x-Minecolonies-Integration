package com.mcaminecolonies.mixin.entity;

import com.mcaminecolonies.client.appearance.CitizenAgeState;
import com.mcaminecolonies.compat.McaEyeCompat;
import com.mcaminecolonies.data.CitizenMCAData;
import com.mcaminecolonies.data.CitizenMCAManager;
import com.mcaminecolonies.data.IMCAEntityCitizen;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import com.minecolonies.core.entity.citizen.EntityCitizen;
import net.conczin.mca.entity.VillagerLike;
import net.conczin.mca.entity.ai.Genetics;
import net.conczin.mca.entity.ai.relationship.AgeState;
import net.conczin.mca.entity.ai.relationship.Gender;
import net.conczin.mca.resources.data.skin.LayeredHair;
import net.conczin.mca.util.network.datasync.CDataManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin on EntityCitizen to persist MCA data across world saves and serialize
 * root tags for MCA VillagerEditor and network synchronization.
 */
@Mixin(value = EntityCitizen.class, remap = false)
public abstract class EntityCitizenMixin {

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void mcaminecolonies$saveMCAData(CompoundTag tag, CallbackInfo ci) {
        if ((Object) this instanceof IMCAEntityCitizen duck) {
            CompoundTag mcaTag = duck.mcaminecolonies$getMCAData();
            if (mcaTag != null && !mcaTag.isEmpty()) {
                tag.put("MCAData", mcaTag);
                tag.put("MCAColoniesData", mcaTag);
            }
        }
        if ((Object) this instanceof VillagerLike vl && (Object) this instanceof Entity ent) {
            CDataManager dataManager = vl.getTypeDataManager();
            if (dataManager != null) {
                // Save directly to root tag so GetVillagerRequest and VillagerEditorScreen load Clothes, Hair, Genetics
                dataManager.save(ent, tag);
            }
            if (vl.getGenetics() != null && vl.getGenetics().getGender() != null) {
                tag.putString("Gender", vl.getGenetics().getGender().name());
            }
            if (vl.getAgeState() != null) {
                tag.putInt("AgeState", vl.getAgeState().ordinal());
            }
            if (ent instanceof AbstractEntityCitizen cit) {
                CitizenMCAData citData = CitizenMCAManager.getData(cit);
                if (citData != null) {
                    int mcaAge = cit.isBaby()
                            ? (int) (((float) citData.getAge() / (float) CitizenAgeState.ADULT.getMinAge() - 1.0F) * AgeState.getMaxAge())
                            : 0;
                    tag.putInt("Age", mcaAge);
                }
            }
            if (ent instanceof AbstractEntityCitizen cit && cit.getCustomName() != null) {
                try {
                    // Modern MCA syncFamilyTree parses CustomName as JSON Component
                    tag.putString("CustomName", Component.Serializer.toJson(cit.getCustomName(), ent.registryAccess()));
                } catch (Exception e) {
                    tag.putString("CustomName", cit.getCustomName().getString());
                }
            }

            // Explicitly sync root visual tags for MCA GetVillagerResponse
            if (vl.getSkin() != null && !vl.getSkin().isEmpty()) {
                tag.putString("Skin", vl.getSkin());
            }
            AbstractEntityCitizen cit = (ent instanceof AbstractEntityCitizen c) ? c : null;
            CitizenMCAData cData = (cit != null) ? CitizenMCAManager.getData(cit) : null;

            boolean locked = vl.isClothingLocked() || (cData != null && cData.isClothingLocked());
            tag.putBoolean("ClothingLocked", locked);
            if (cData != null) {
                tag.putInt("ClothingIndex", cData.getClothingIndex());
            }

            if (cData != null && cData.getCustomClothes() != null && !cData.getCustomClothes().isEmpty()) {
                tag.putString("Clothes", cData.getCustomClothes());
                tag.putString("CustomClothes", cData.getCustomClothes());
            } else if (vl.getClothes() != null && !vl.getClothes().isEmpty()) {
                tag.putString("Clothes", vl.getClothes());
            }
            if (vl.getHair() != null && !vl.getHair().isEmpty()) {
                tag.putString("Hair", vl.getHair());
            }
            String hStyle = vl.getHairStyleId();
            if ((hStyle == null || hStyle.isEmpty()) && cData != null) {
                hStyle = cData.getHairStyle();
            }
            if (hStyle != null && !hStyle.isEmpty()) {
                tag.putString("HairStyle", hStyle);
            }
            tag.putInt("SkinColor", vl.getSkinDye());
            tag.putInt("SkinDye", vl.getSkinDye());

            int hColor = (cData != null && cData.getHairColor() != 0 && cData.getHairColor() != -16777216)
                    ? cData.getHairColor()
                    : (vl.getHairDye() != 0 && vl.getHairDye() != -16777216 ? vl.getHairDye() : CitizenMCAData.DEFAULT_HAIR_COLOR);
            tag.putInt("HairColor", hColor);
            tag.putInt("HairDye", hColor);
            tag.putInt("EyeColor", vl.getEyeDye());
            tag.putInt("EyeDye", vl.getEyeDye());
            tag.putInt("EyeColorLeft", vl.getEyeLeftDye());
            tag.putInt("EyeLeftDye", vl.getEyeLeftDye());
            if (McaEyeCompat.HAS_MODERN_EYE_SYSTEM) {
                net.minecraft.resources.ResourceLocation eyeTex = McaEyeCompat.getEyeTexture(vl);
                if (eyeTex != null) {
                    tag.putString("EyeTexture", eyeTex.toString());
                } else if (cData != null && cData.getEyeTexture() != null && !cData.getEyeTexture().isBlank()) {
                    tag.putString("EyeTexture", cData.getEyeTexture());
                }
                tag.putInt("EyeHeight", McaEyeCompat.getEyeHeightOffset(vl));
            }
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void mcaminecolonies$loadMCAData(CompoundTag tag, CallbackInfo ci) {
        if ((Object) this instanceof IMCAEntityCitizen duck) {
            if (tag.contains("MCAData", 10)) {
                duck.mcaminecolonies$setMCAData(tag.getCompound("MCAData"));
            } else if (tag.contains("MCAColoniesData", 10)) {
                duck.mcaminecolonies$setMCAData(tag.getCompound("MCAColoniesData"));
            }
        }
        if ((Object) this instanceof VillagerLike vl && (Object) this instanceof Entity ent) {
            CDataManager dataManager = vl.getTypeDataManager();
            if (dataManager != null) {
                if (tag.contains("MCATrackedData")) {
                    dataManager.load(ent, tag.getCompound("MCATrackedData"));
                }
                dataManager.load(ent, tag);
            }
            // Keep CitizenMCAData in sync with any changes from VillagerEditor
            if ((Object) this instanceof AbstractEntityCitizen citizen) {
                try {
                    CitizenMCAData data = CitizenMCAManager.getData(citizen);

                    if (tag.contains("Age", 99)) {
                        int ageVal = tag.getInt("Age");
                        boolean isBaby = ageVal < 0;
                        citizen.setIsChild(isBaby);
                        citizen.getEntityData().set(AbstractEntityCitizen.DATA_IS_CHILD, isBaby);
                        if (citizen.getCitizenData() != null) {
                            citizen.getCitizenData().setIsChild(isBaby);
                        }
                        if (isBaby) {
                            float progress = 1.0F + (float) ageVal / (float) AgeState.getMaxAge();
                            progress = Math.clamp(progress, 0.0F, 0.99F);
                            int citizenAge = (int) (progress * CitizenAgeState.ADULT.getMinAge());
                            data.setAge(citizenAge);
                        } else {
                            data.setAge(CitizenAgeState.ADULT.getMinAge());
                        }
                        AgeState mcaAgeState = AgeState.byCurrentAge(ageVal);
                        vl.setAgeState(mcaAgeState);
                    } else if (tag.contains("AgeState", 99)) {
                        int asIdx = tag.getInt("AgeState");
                        AgeState state = AgeState.byId(asIdx);
                        boolean isBaby = (state != AgeState.ADULT && state != AgeState.UNASSIGNED);
                        citizen.setIsChild(isBaby);
                        citizen.getEntityData().set(AbstractEntityCitizen.DATA_IS_CHILD, isBaby);
                        if (citizen.getCitizenData() != null) {
                            citizen.getCitizenData().setIsChild(isBaby);
                        }
                        if (isBaby) {
                            data.setAge(switch (state) {
                                case BABY, TODDLER -> 1000;
                                case CHILD -> 8000;
                                case TEEN -> 14000;
                                default -> 0;
                            });
                        } else {
                            data.setAge(CitizenAgeState.ADULT.getMinAge());
                        }
                        vl.setAgeState(state);
                    }

                    if (tag.contains("Skin", 8)) {
                        String skin = tag.getString("Skin");
                        vl.setSkin(skin);
                        if (skin.startsWith("immersive_library:") || skin.contains("/skin/")) {
                            data.setCustomSkin(skin);
                            data.setCustomized(true);
                        }
                    }
                    if (tag.contains("ClothingIndex", 99)) {
                        data.setClothingIndex(tag.getInt("ClothingIndex"));
                    }
                    if (tag.contains("ClothingLocked")) {
                        boolean cl = tag.getBoolean("ClothingLocked");
                        data.setClothingLocked(cl);
                        vl.setClothingLocked(cl);
                    }
                    if (tag.contains("CustomClothes", 8)) {
                        String cc = tag.getString("CustomClothes");
                        data.setCustomClothes(cc);
                        data.setClothingLocked(true);
                        vl.setClothes(cc);
                        vl.setClothingLocked(true);
                        data.setCustomized(true);
                    } else if (tag.contains("Clothes", 8)) {
                        String clothes = tag.getString("Clothes");
                        vl.setClothes(clothes);
                        if (clothes != null && !clothes.isBlank()) {
                            data.setCustomClothes(clothes);
                            data.setClothingLocked(true);
                            vl.setClothingLocked(true);
                            data.setCustomized(true);
                        }
                    }

                    if (tag.contains("Hair", 8)) {
                        String hair = tag.getString("Hair");
                        vl.setHair(hair);
                        if (hair.startsWith("immersive_library:") || hair.contains("/hair/")) {
                            data.setCustomHair(hair);
                            data.setCustomized(true);
                        }
                    }
                    if (tag.contains("HairStyle", 8)) {
                        String style = tag.getString("HairStyle");
                        data.setHairStyle(style);
                        vl.setHairStyleId(style);
                        try {
                            net.conczin.mca.resources.data.skin.HairStyle hs = net.conczin.mca.resources.HairStyleList.getInstance().get(style);
                            if (hs != null) {
                                vl.setHairStyle(hs);
                            }
                        } catch (Exception ignored) {
                        }
                        if (style.endsWith(".png") || style.startsWith("immersive_library:")) {
                            data.setCustomHair(style);
                            data.setCustomized(true);
                        }
                    }

                    if (tag.contains("SkinDye", 99)) {
                        int sc = tag.getInt("SkinDye");
                        data.setSkinDye(sc);
                        vl.setSkinDye(sc);
                    } else if (tag.contains("SkinColor", 99)) {
                        int sc = tag.getInt("SkinColor");
                        data.setSkinDye(sc);
                        vl.setSkinDye(sc);
                    }

                    if (tag.contains("HairColor", 99)) {
                        int hc = tag.getInt("HairColor");
                        if (hc != 0 && hc != -16777216) {
                            data.setHairColor(hc);
                            vl.setHairDye(hc);
                        }
                    } else if (tag.contains("HairDye", 99)) {
                        int hc = tag.getInt("HairDye");
                        if (hc != 0 && hc != -16777216) {
                            data.setHairColor(hc);
                            vl.setHairDye(hc);
                        }
                    }

                    if (tag.contains("EyeColor", 99)) {
                        int ec = tag.getInt("EyeColor");
                        data.setEyeColor(ec);
                        vl.setEyeDye(ec);
                    } else if (tag.contains("EyeDye", 99)) {
                        int ec = tag.getInt("EyeDye");
                        data.setEyeColor(ec);
                        vl.setEyeDye(ec);
                    }
                    if (tag.contains("EyeColorLeft", 99)) {
                        int ecl = tag.getInt("EyeColorLeft");
                        data.setEyeColorLeft(ecl);
                        vl.setEyeLeftDye(ecl);
                    } else if (tag.contains("EyeLeftDye", 99)) {
                        int ecl = tag.getInt("EyeLeftDye");
                        data.setEyeColorLeft(ecl);
                        vl.setEyeLeftDye(ecl);
                    }

                    if (tag.contains("ClothingLocked")) {
                        boolean cl = tag.getBoolean("ClothingLocked");
                        data.setClothingLocked(cl);
                        vl.setClothingLocked(cl);
                    }
                    if (tag.contains("Breast", 99)) {
                        float b = tag.getFloat("Breast");
                        data.setBreast(b);
                        if (vl.getGenetics() != null) vl.getGenetics().setGene(Genetics.BREAST, b);
                    }
                    if (tag.contains("Size", 99)) {
                        float s = tag.getFloat("Size");
                        data.setSize(s);
                        if (vl.getGenetics() != null) vl.getGenetics().setGene(Genetics.SIZE, s);
                    }
                    if (tag.contains("Width", 99)) {
                        float w = tag.getFloat("Width");
                        data.setWidth(w);
                        if (vl.getGenetics() != null) vl.getGenetics().setGene(Genetics.WIDTH, w);
                    }
                    if (tag.contains("EyeBrightness", 99)) {
                        float eb = tag.getFloat("EyeBrightness");
                        data.setEyeBrightness(eb);
                        if (vl.getGenetics() != null) vl.getGenetics().setGene(Genetics.EYE_BRIGHTNESS, eb);
                    }
                    if (tag.contains("Mood", 99) && vl.getVillagerBrain() != null) {
                        int md = tag.getInt("Mood");
                        data.setMood(md);
                        vl.getVillagerBrain().modifyMoodValue(md - vl.getVillagerBrain().getMoodValue());
                    }
                    if (tag.contains("ArmorWear")) {
                        boolean aw = tag.getBoolean("ArmorWear");
                        data.setArmorWear(aw);
                        if (vl.getVillagerBrain() != null) vl.getVillagerBrain().setArmorWear(aw);
                    }
                    if (tag.contains("Traits", 9) && vl.getTraits() != null) {
                        net.minecraft.nbt.ListTag list = tag.getList("Traits", 8);
                        for (int i = 0; i < list.size(); i++) {
                            String tId = list.getString(i);
                            data.addTrait(tId);
                            net.conczin.mca.entity.ai.Traits.get(tId).ifPresent(vl.getTraits()::addTrait);
                        }
                    }

                    if (tag.contains("HairBase", 8)) vl.setLayeredHair(LayeredHair.Category.BASE, tag.getString("HairBase"));
                    if (tag.contains("HairBangs", 8)) vl.setLayeredHair(LayeredHair.Category.BANGS, tag.getString("HairBangs"));
                    if (tag.contains("HairBack", 8)) vl.setLayeredHair(LayeredHair.Category.BACK, tag.getString("HairBack"));
                    if (tag.contains("HairFront", 8)) vl.setLayeredHair(LayeredHair.Category.FRONT, tag.getString("HairFront"));
                    if (tag.contains("HairExtra", 8)) vl.setLayeredHair(LayeredHair.Category.EXTRA, tag.getString("HairExtra"));

                    if (tag.contains("Gender")) {
                        Gender g = null;
                        if (tag.contains("Gender", 99)) {
                            g = Gender.byId(tag.getInt("Gender"));
                        } else if (tag.contains("Gender", 8)) {
                            g = Gender.byName(tag.getString("Gender"));
                        }
                        if (g != null && g != Gender.UNASSIGNED) {
                            boolean fem = (g == Gender.FEMALE);
                            data.setFemale(fem);
                            citizen.setFemale(fem);
                            if (citizen.getCitizenData() != null) {
                                citizen.getCitizenData().setGender(fem);
                            }
                            if (vl.getGenetics() != null) {
                                vl.getGenetics().setGender(g);
                            }
                        }
                    }

                    if (vl.getGenetics() != null) {
                        float mGene = tag.contains("GeneMelanin", 99) ? tag.getFloat("GeneMelanin") : (tag.contains("Melanin", 99) ? tag.getFloat("Melanin") : vl.getGenetics().getGene(Genetics.MELANIN));
                        if (mGene > 0.0F) {
                            data.setMelanin(mGene);
                            vl.getGenetics().setGene(Genetics.MELANIN, mGene);
                        }
                        float hGene = tag.contains("GeneHemoglobin", 99) ? tag.getFloat("GeneHemoglobin") : (tag.contains("Hemoglobin", 99) ? tag.getFloat("Hemoglobin") : vl.getGenetics().getGene(Genetics.HEMOGLOBIN));
                        if (hGene > 0.0F) {
                            data.setHemoglobin(hGene);
                            vl.getGenetics().setGene(Genetics.HEMOGLOBIN, hGene);
                        }
                        if (tag.contains("EyeTexture", 8)) {
                            String et = tag.getString("EyeTexture");
                            if (!et.isBlank()) {
                                data.setEyeTexture(et);
                                net.minecraft.resources.ResourceLocation parsed = net.minecraft.resources.ResourceLocation.tryParse(et);
                                if (parsed != null) {
                                    McaEyeCompat.setEyeTexture(vl, parsed);
                                }
                            }
                        } else if (McaEyeCompat.HAS_MODERN_EYE_SYSTEM) {
                            net.minecraft.resources.ResourceLocation curEye = McaEyeCompat.getEyeTexture(vl);
                            if (curEye != null) {
                                data.setEyeTexture(curEye.toString());
                            }
                        }
                        if (tag.contains("EyeHeight", 99)) {
                            int eh = tag.getInt("EyeHeight");
                            data.setEyeHeight(eh);
                            McaEyeCompat.setEyeHeightOffset(vl, eh);
                        } else if (McaEyeCompat.HAS_MODERN_EYE_SYSTEM) {
                            data.setEyeHeight(McaEyeCompat.getEyeHeightOffset(vl));
                        }

                        float fGene = tag.contains("GeneFace", 99)
                                ? tag.getFloat("GeneFace")
                                : (tag.contains("Face", 99) ? tag.getFloat("Face") : McaEyeCompat.getLegacyFaceGene(vl.getGenetics()));
                        if (fGene >= 0.0F) {
                            data.setFaceIndex((int) Math.min(10.0F, Math.max(0.0F, fGene * 11.0F)));
                            McaEyeCompat.setLegacyFaceGene(vl.getGenetics(), fGene);
                        }

                        float bGene = tag.contains("GeneBreast", 99) ? tag.getFloat("GeneBreast") : (tag.contains("Breast", 99) ? tag.getFloat("Breast") : vl.getGenetics().getGene(Genetics.BREAST));
                        data.setBreast(bGene);
                        vl.getGenetics().setGene(Genetics.BREAST, bGene);

                        float sGene = tag.contains("GeneSkin", 99) ? tag.getFloat("GeneSkin") : (tag.contains("Skin", 99) ? tag.getFloat("Skin") : vl.getGenetics().getGene(Genetics.SKIN));
                        if (sGene > 0.0F) {
                            data.setSkinIndex((int) Math.min(4.0F, Math.max(0.0F, sGene * 5.0F)));
                            vl.getGenetics().setGene(Genetics.SKIN, sGene);
                        }
                        if (vl.getGenetics().getGender() != null && vl.getGenetics().getGender() != net.conczin.mca.entity.ai.relationship.Gender.UNASSIGNED) {
                            boolean fem = (vl.getGenetics().getGender() == net.conczin.mca.entity.ai.relationship.Gender.FEMALE);
                            data.setFemale(fem);
                            citizen.setFemale(fem);
                            if (citizen.getCitizenData() != null) {
                                citizen.getCitizenData().setGender(fem);
                            }
                        }
                    }
                    CitizenMCAManager.saveData(citizen, data);
                } catch (Exception ignored) {
                }
            }
        }
    }
}
