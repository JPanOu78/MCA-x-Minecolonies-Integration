package com.mcaminecolonies.mixin.entity;

import com.mcaminecolonies.client.appearance.CitizenAgeState;
import com.mcaminecolonies.compat.McaEyeCompat;
import com.mcaminecolonies.data.CitizenMCAData;
import com.mcaminecolonies.data.CitizenMCAManager;
import com.mcaminecolonies.data.IMCAEntityCitizen;
import com.mcaminecolonies.entity.CitizenCommandHandler;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import net.conczin.mca.entity.VillagerLike;
import net.conczin.mca.entity.ai.Genetics;
import net.conczin.mca.entity.ai.Relationship;
import net.conczin.mca.entity.ai.Traits;
import net.conczin.mca.entity.ai.brain.VillagerBrain;
import net.conczin.mca.entity.ai.relationship.AgeState;
import net.conczin.mca.resources.HairStyleList;
import net.conczin.mca.resources.data.skin.HairStyle;
import net.conczin.mca.resources.data.skin.LayeredHair;
import net.conczin.mca.entity.ai.relationship.CompassionateEntity;
import net.conczin.mca.entity.ai.relationship.Gender;
import net.conczin.mca.entity.interaction.EntityCommandHandler;
import net.conczin.mca.util.network.datasync.CDataManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin on AbstractEntityCitizen providing MCA synched data storage, duck typing,
 * growth ticking, and implementing VillagerLike + CompassionateEntity for native MCA dialogue & interactions.
 */
@SuppressWarnings({"rawtypes", "unchecked"})
@Mixin(value = AbstractEntityCitizen.class, remap = false)
public abstract class AbstractEntityCitizenMixin extends PathfinderMob implements
        IMCAEntityCitizen,
        VillagerLike<AbstractEntityCitizenMixin>,
        CompassionateEntity<Relationship<AbstractEntityCitizenMixin>> {

    @Unique
    private static final EntityDataAccessor<CompoundTag> MCAMINECOLONIES$MCA_DATA =
            SynchedEntityData.defineId(AbstractEntityCitizen.class, EntityDataSerializers.COMPOUND_TAG);

    @Unique
    private static final CDataManager MCAMINECOLONIES$DATA_MANAGER;

    @Unique
    private static final net.minecraft.resources.ResourceLocation MCAMINECOLONIES$AGE_SPEED_ID =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mcaminecolonies", "age_speed_modifier");
    @Unique
    private static final net.minecraft.resources.ResourceLocation MCAMINECOLONIES$TRAIT_SPEED_ID =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mcaminecolonies", "trait_speed_modifier");

    static {
        // VillagerLike.createTrackedData already registers Genetics, Traits, and VillagerBrain tracked parameters
        // across both MCA 7.7.36 and 7.8.1+ (avoid duplicate EntityDataAccessor registration).
        MCAMINECOLONIES$DATA_MANAGER = VillagerLike.createTrackedData(AbstractEntityCitizen.class).build();
    }

    @Unique
    private Relationship<AbstractEntityCitizenMixin> mcaminecolonies$relations;
    @Unique
    private VillagerBrain<AbstractEntityCitizenMixin> mcaminecolonies$mcaBrain;
    @Unique
    private Genetics mcaminecolonies$genetics;
    @Unique
    private Traits mcaminecolonies$traits;
    @Unique
    private CitizenCommandHandler mcaminecolonies$interactions;
    @Unique
    private VillagerData mcaminecolonies$villagerData;

    protected AbstractEntityCitizenMixin(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Unique
    private void mcaminecolonies$initMCA() {
        if (this.mcaminecolonies$relations == null) {
            this.mcaminecolonies$relations = new Relationship<>(this);
            this.mcaminecolonies$mcaBrain = new VillagerBrain<>(this);
            this.mcaminecolonies$genetics = new Genetics(this);
            this.mcaminecolonies$traits = new Traits(this);
            this.mcaminecolonies$interactions = new CitizenCommandHandler(this);
            this.mcaminecolonies$villagerData = new VillagerData(VillagerType.PLAINS, VillagerProfession.NONE, 1);

            // 1. Randomize genetics for baseline parameters
            this.mcaminecolonies$genetics.randomize();

            // 2. Sync gender with MineColonies
            AbstractEntityCitizen citizen = (AbstractEntityCitizen) (Object) this;
            this.mcaminecolonies$genetics.setGender(citizen.isFemale() ? Gender.FEMALE : Gender.MALE);

            // 3. Sync initial skin/face index, melanin, hemoglobin, and personality from CitizenMCAData
            CitizenMCAData data = CitizenMCAManager.getData(citizen);
            if (data != null) {
                this.mcaminecolonies$genetics.setGene(Genetics.SKIN, (data.getSkinIndex() + 0.5F) / 5.0F);
                McaEyeCompat.setLegacyFaceGene(this.mcaminecolonies$genetics, (data.getFaceIndex() + 0.5F) / 11.0F);
                McaEyeCompat.initializeModernEyes(this, data.getEyeTexture(), data.getEyeHeight(), data.getFaceIndex());
                if (data.getMelanin() > 0.0F) {
                    this.mcaminecolonies$genetics.setGene(Genetics.MELANIN, data.getMelanin());
                } else if (this.mcaminecolonies$genetics.getGene(Genetics.MELANIN) > 0.0F) {
                    data.setMelanin(this.mcaminecolonies$genetics.getGene(Genetics.MELANIN));
                }
                if (data.getHemoglobin() > 0.0F) {
                    this.mcaminecolonies$genetics.setGene(Genetics.HEMOGLOBIN, data.getHemoglobin());
                } else if (this.mcaminecolonies$genetics.getGene(Genetics.HEMOGLOBIN) > 0.0F) {
                    data.setHemoglobin(this.mcaminecolonies$genetics.getGene(Genetics.HEMOGLOBIN));
                }
                this.mcaminecolonies$genetics.setGene(Genetics.BREAST, data.getBreast());
                this.mcaminecolonies$genetics.setGene(Genetics.SIZE, data.getSize());
                this.mcaminecolonies$genetics.setGene(Genetics.WIDTH, data.getWidth());
                this.mcaminecolonies$genetics.setGene(Genetics.EYE_BRIGHTNESS, data.getEyeBrightness());

                if (this.mcaminecolonies$mcaBrain != null) {
                    if (this.mcaminecolonies$mcaBrain.getPersonality() == net.conczin.mca.entity.ai.relationship.Personality.UNASSIGNED) {
                        this.mcaminecolonies$mcaBrain.setPersonality(data.getMCAPersonality());
                    }
                    if (data.getMood() != 0) {
                        this.mcaminecolonies$mcaBrain.modifyMoodValue(data.getMood() - this.mcaminecolonies$mcaBrain.getMoodValue());
                    }
                    this.mcaminecolonies$mcaBrain.setArmorWear(data.isArmorWear());
                }

                if (this.mcaminecolonies$traits != null && !data.getTraits().isEmpty()) {
                    for (String traitId : data.getTraits()) {
                        Traits.get(traitId).ifPresent(this.mcaminecolonies$traits::addTrait);
                    }
                }
            }

            // 4. Set tracked age state (walking child citizens use CHILD, adults use ADULT)
            if (this.getTrackedValue(VillagerLike.AGE_STATE) == AgeState.UNASSIGNED || this.getTrackedValue(VillagerLike.AGE_STATE) == AgeState.BABY) {
                this.setTrackedValue(VillagerLike.AGE_STATE, citizen.isBaby() ? AgeState.CHILD : AgeState.ADULT);
            }

            // 5. Initialize skin, clothes, and hair
            int skinIdx = (data != null) ? data.getSkinIndex() : 0;
            String gender = citizen.isFemale() ? "female" : "male";
            if (this.getSkin() == null || this.getSkin().isEmpty()) {
                if (data != null && data.getCustomSkin() != null && !data.getCustomSkin().isEmpty()) {
                    this.setSkin(data.getCustomSkin());
                } else {
                    this.setSkin("mca:skins/skin/" + gender + "/" + (skinIdx % 5) + ".png");
                }
            }
            if (this.getClothes() == null || this.getClothes().isEmpty() || this.getClothes().contains("/baby/")) {
                if (data != null && data.getCustomClothes() != null && !data.getCustomClothes().isEmpty()) {
                    this.setClothes(data.getCustomClothes());
                } else {
                    int cIdx = (data != null) ? data.getClothingIndex() : 0;
                    this.setClothes("mca:skins/clothing/normal/" + gender + "/none/" + (cIdx % 5) + ".png");
                }
            }
            if (this.getHair() == null || this.getHair().isEmpty()) {
                if (data != null && data.getCustomHair() != null && !data.getCustomHair().isEmpty()) {
                    this.setHair(data.getCustomHair());
                } else {
                    int hIdx = (data != null) ? data.getHairIndex() : 0;
                    this.setHair("mca:skins/hair/" + gender + "/" + (hIdx % 40) + ".png");
                }
            }

            // Sync modern hairstyle & hair dye
            if (data != null) {
                String sId = data.resolveHairStyle(citizen.isFemale());
                if (sId != null && !sId.isEmpty() && (this.getHairStyleId() == null || this.getHairStyleId().isEmpty())) {
                    this.setHairStyleId(sId);
                    try {
                        HairStyle hs = HairStyleList.getInstance().get(sId);
                        if (hs != null) {
                            this.setHairStyle(hs);
                        }
                    } catch (Exception ignored) {
                    }
                }
                if (data.getHairBase() != null) this.setLayeredHair(LayeredHair.Category.BASE, data.getHairBase());
                if (data.getHairBangs() != null) this.setLayeredHair(LayeredHair.Category.BANGS, data.getHairBangs());
                if (data.getHairBack() != null) this.setLayeredHair(LayeredHair.Category.BACK, data.getHairBack());
                if (data.getHairFront() != null) this.setLayeredHair(LayeredHair.Category.FRONT, data.getHairFront());
                if (data.getHairExtra() != null) this.setLayeredHair(LayeredHair.Category.EXTRA, data.getHairExtra());

                if (data.getHairColor() != 0 && data.getHairColor() != -16777216) {
                    this.setHairDye(data.getHairColor());
                }

                if (data.getEyeColor() != -1 && data.getEyeColor() != 0) {
                    this.setEyeDye(data.getEyeColor());
                } else if (this.getEyeDye() == 0) {
                    this.clearEyeDye();
                }

                if (data.getEyeColorLeft() != -1 && data.getEyeColorLeft() != 0) {
                    this.setEyeLeftDye(data.getEyeColorLeft());
                } else if (this.getEyeLeftDye() == 0) {
                    this.clearEyeLeftDye();
                }

                this.setClothingLocked(data.isClothingLocked());
            }

            // 6. Natural dye defaults (-1 for eyes = derive from genetics, -16777216 for skin/hair = natural)
            if (this.getSkinDye() == 0) {
                this.clearSkinDye();
            }
        }
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void mcaminecolonies$defineSynchedData(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(MCAMINECOLONIES$MCA_DATA, new CompoundTag());
        MCAMINECOLONIES$DATA_MANAGER.register(builder);
    }

    @Inject(method = "aiStep", at = @At("TAIL"))
    private void mcaminecolonies$aiStep(CallbackInfo ci) {
        CitizenMCAManager.tickCitizen((AbstractEntityCitizen) (Object) this);
        if (this.tickCount % 100 == 0) {
            this.updateAttributes();
        }
    }

    @Override
    public CDataManager getTypeDataManager() {
        return MCAMINECOLONIES$DATA_MANAGER;
    }

    @Override
    public Relationship<AbstractEntityCitizenMixin> getRelationships() {
        mcaminecolonies$initMCA();
        return this.mcaminecolonies$relations;
    }

    @Override
    public VillagerBrain<?> getVillagerBrain() {
        mcaminecolonies$initMCA();
        return this.mcaminecolonies$mcaBrain;
    }

    @Override
    public Genetics getGenetics() {
        mcaminecolonies$initMCA();
        return this.mcaminecolonies$genetics;
    }

    @Override
    public Traits getTraits() {
        mcaminecolonies$initMCA();
        return this.mcaminecolonies$traits;
    }

    @Override
    public EntityCommandHandler<?> getInteractions() {
        mcaminecolonies$initMCA();
        return this.mcaminecolonies$interactions;
    }

    @Override
    public VillagerData getVillagerData() {
        mcaminecolonies$initMCA();
        return this.mcaminecolonies$villagerData;
    }

    @Override
    public void setVillagerData(VillagerData data) {
        this.mcaminecolonies$villagerData = data;
    }

    @Override
    public AgeState getAgeState() {
        AbstractEntityCitizen citizen = (AbstractEntityCitizen) (Object) this;
        CitizenMCAData data = CitizenMCAManager.getData(citizen);
        if (data != null) {
            com.mcaminecolonies.client.appearance.CitizenAgeState state = data.getAgeState(citizen.isBaby());
            return switch (state) {
                case BABY, TODDLER -> AgeState.TODDLER;
                case CHILD -> AgeState.CHILD;
                case TEEN -> AgeState.TEEN;
                case ADULT -> AgeState.ADULT;
            };
        }
        return citizen.isBaby() ? AgeState.CHILD : AgeState.ADULT;
    }

    // MCA 7.7.36 .. 7.8.0-beta.5 hook (no @Override so it compiles against MCA 7.8.1 where it was renamed to validateAppearance)
    public void validateClothes() {
        // Prevent MCA from randomly resetting hair style or clothes on reload
    }

    // MCA 7.8.1+ hook (no @Override so it stays safe across older versions too)
    public void validateAppearance() {
        // Prevent MCA from randomly resetting hair style, skin, or clothes on reload
    }

    @Override
    public void randomizeClothes() {
        // Prevent MCA from randomly mutating citizen clothes on reload or state transition
    }

    @Override
    public void forceRandomizeClothes() {
        // Prevent MCA from randomly mutating citizen clothes on reload or state transition
    }

    @Override
    public void randomizeHair() {
        AbstractEntityCitizen citizen = (AbstractEntityCitizen) (Object) this;
        CitizenMCAData data = CitizenMCAManager.getData(citizen);
        if (data != null && data.getHairStyle() != null && !data.getHairStyle().isEmpty()) {
            this.setHairStyleId(data.getHairStyle());
            return;
        }
        try {
            net.conczin.mca.resources.HairStyleList hsl = net.conczin.mca.resources.HairStyleList.getInstance();
            if (hsl != null) {
                var style = hsl.pick(this.mcaminecolonies$genetics != null ? this.mcaminecolonies$genetics.getGender() : Gender.MALE);
                if (style != null) {
                    this.setHairStyle(style);
                    if (data != null) {
                        data.setHairStyle(style.getIdentifier());
                        CitizenMCAManager.saveData(citizen, data);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void initializeSkin(boolean force) {
        AbstractEntityCitizen citizen = (AbstractEntityCitizen) (Object) this;
        CitizenMCAData data = CitizenMCAManager.getData(citizen);
        if (data != null && (data.isCustomized() || (data.getHairStyle() != null && !data.getHairStyle().isEmpty()))) {
            return;
        }
        this.randomizeSkin();
        this.randomizeHair();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        mcaminecolonies$initMCA();
        MCAMINECOLONIES$DATA_MANAGER.save(this, tag);
        if (this.mcaminecolonies$relations != null) {
            this.mcaminecolonies$relations.writeToNbt(tag);
        }
        CitizenMCAData data = CitizenMCAManager.getData((AbstractEntityCitizen) (Object) this);
        if (data != null) {
            boolean locked = this.isClothingLocked() || data.isClothingLocked();
            data.setClothingLocked(locked);
            this.setClothingLocked(locked);
            if (this.getEyeDye() != 0) data.setEyeColor(this.getEyeDye());
            if (this.getEyeLeftDye() != 0) data.setEyeColorLeft(this.getEyeLeftDye());
            if (McaEyeCompat.HAS_MODERN_EYE_SYSTEM) {
                net.minecraft.resources.ResourceLocation curEyeTex = McaEyeCompat.getEyeTexture(this);
                if (curEyeTex != null) {
                    data.setEyeTexture(curEyeTex.toString());
                }
                data.setEyeHeight(McaEyeCompat.getEyeHeightOffset(this));
            }
            if (this.mcaminecolonies$mcaBrain != null) {
                data.setMood(this.mcaminecolonies$mcaBrain.getMoodValue());
                data.setArmorWear(this.mcaminecolonies$mcaBrain.getArmorWear());
            }
            if (this.mcaminecolonies$traits != null) {
                for (Traits.Trait t : this.mcaminecolonies$traits.getTraits()) {
                    data.addTrait(t.getId().toString());
                }
            }
            if (this.getLayeredHair(LayeredHair.Category.BASE) != null) data.setHairBase(this.getLayeredHair(LayeredHair.Category.BASE));
            if (this.getLayeredHair(LayeredHair.Category.BANGS) != null) data.setHairBangs(this.getLayeredHair(LayeredHair.Category.BANGS));
            if (this.getLayeredHair(LayeredHair.Category.BACK) != null) data.setHairBack(this.getLayeredHair(LayeredHair.Category.BACK));
            if (this.getLayeredHair(LayeredHair.Category.FRONT) != null) data.setHairFront(this.getLayeredHair(LayeredHair.Category.FRONT));
            if (this.getLayeredHair(LayeredHair.Category.EXTRA) != null) data.setHairExtra(this.getLayeredHair(LayeredHair.Category.EXTRA));

            CompoundTag nbt = data.toNbt();
            tag.put("MCAData", nbt);
            tag.put("MCAColoniesData", nbt);
            tag.putInt("ClothingIndex", data.getClothingIndex());
            tag.putBoolean("ClothingLocked", locked);
            if (data.getCustomClothes() != null && !data.getCustomClothes().isEmpty()) {
                tag.putString("Clothes", data.getCustomClothes());
                tag.putString("CustomClothes", data.getCustomClothes());
            } else if (this.getClothes() != null && !this.getClothes().isEmpty()) {
                tag.putString("Clothes", this.getClothes());
            }
            if (data.getCustomSkin() != null) tag.putString("Skin", data.getCustomSkin());
            tag.putInt("SkinDye", data.getSkinDye());
            tag.putInt("SkinColor", data.getSkinDye());
            int hairDye = (data.getHairColor() != 0 && data.getHairColor() != -16777216) ? data.getHairColor() : this.getHairDye();
            tag.putInt("HairColor", hairDye);
            tag.putInt("HairDye", hairDye);
            if (data.getHairStyle() != null) {
                tag.putString("HairStyle", data.getHairStyle());
            } else if (this.getHairStyleId() != null && !this.getHairStyleId().isEmpty()) {
                tag.putString("HairStyle", this.getHairStyleId());
            }
            tag.putInt("EyeDye", this.getEyeDye());
            tag.putInt("EyeColor", this.getEyeDye());
            tag.putInt("EyeColorLeft", this.getEyeLeftDye());
            tag.putInt("EyeLeftDye", this.getEyeLeftDye());
            if (McaEyeCompat.HAS_MODERN_EYE_SYSTEM) {
                net.minecraft.resources.ResourceLocation eyeTex = McaEyeCompat.getEyeTexture(this);
                if (eyeTex != null) {
                    tag.putString("EyeTexture", eyeTex.toString());
                } else if (data.getEyeTexture() != null && !data.getEyeTexture().isBlank()) {
                    tag.putString("EyeTexture", data.getEyeTexture());
                }
                tag.putInt("EyeHeight", McaEyeCompat.getEyeHeightOffset(this));
            }
            AbstractEntityCitizen citizen = (AbstractEntityCitizen) (Object) this;
            int mcaAge = citizen.isBaby()
                    ? (int) (((float) data.getAge() / (float) CitizenAgeState.ADULT.getMinAge() - 1.0F) * AgeState.getMaxAge())
                    : 0;
            tag.putInt("Age", mcaAge);
            tag.putInt("AgeState", this.getAgeState().ordinal());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag == null) return;
        if (tag.contains("MCAData", 10)) {
            this.mcaminecolonies$setMCAData(tag.getCompound("MCAData"));
        } else if (tag.contains("MCAColoniesData", 10)) {
            this.mcaminecolonies$setMCAData(tag.getCompound("MCAColoniesData"));
        }
        mcaminecolonies$initMCA();
        MCAMINECOLONIES$DATA_MANAGER.load(this, tag);
        if (this.mcaminecolonies$relations != null) {
            this.mcaminecolonies$relations.readFromNbt(tag);
        }

        AbstractEntityCitizen citizen = (AbstractEntityCitizen) (Object) this;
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
            this.setTrackedValue(VillagerLike.AGE_STATE, mcaAgeState);
            this.refreshDimensions();
            this.updateAttributes();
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
            this.setTrackedValue(VillagerLike.AGE_STATE, state);
            this.refreshDimensions();
            this.updateAttributes();
        } else if (tag.contains("AgeState", 8)) {
            String asStr = tag.getString("AgeState");
            try {
                AgeState state = AgeState.valueOf(asStr.toUpperCase());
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
                this.setTrackedValue(VillagerLike.AGE_STATE, state);
                this.refreshDimensions();
                this.updateAttributes();
            } catch (Exception ignored) {
            }
        }

        if (tag.contains("ClothingIndex", 99)) {
            data.setClothingIndex(tag.getInt("ClothingIndex"));
        }
        if (tag.contains("CustomClothes", 8)) {
            String cc = tag.getString("CustomClothes");
            data.setCustomClothes(cc);
            this.setClothes(cc);
        } else if (tag.contains("Clothes", 8)) {
            String clothes = tag.getString("Clothes");
            this.setClothes(clothes);
            if (data.isCustomized() || clothes.startsWith("immersive_library:") || (clothes.contains("/clothing/") && !clothes.contains("/none/"))) {
                data.setCustomClothes(clothes);
                if (clothes.startsWith("immersive_library:")) {
                    data.setCustomized(true);
                }
            }
        }
        if (tag.contains("Hair", 8)) {
            String hair = tag.getString("Hair");
            this.setHair(hair);
            if (hair.startsWith("immersive_library:") || hair.contains("/hair/")) {
                data.setCustomHair(hair);
                data.setCustomized(true);
            }
        }
        if (tag.contains("HairStyle", 8)) {
            String style = tag.getString("HairStyle");
            this.setHairStyleId(style);
            try {
                HairStyle hs = HairStyleList.getInstance().get(style);
                if (hs != null) {
                    this.setHairStyle(hs);
                }
            } catch (Exception ignored) {
            }
            if (style.endsWith(".png") || style.startsWith("immersive_library:")) {
                data.setCustomHair(style);
                data.setCustomized(true);
            } else {
                data.setCustomHair(null);
            }
            data.setHairStyle(style);
        }
        if (tag.contains("HairBase", 8)) this.setLayeredHair(LayeredHair.Category.BASE, tag.getString("HairBase"));
        if (tag.contains("HairBangs", 8)) this.setLayeredHair(LayeredHair.Category.BANGS, tag.getString("HairBangs"));
        if (tag.contains("HairBack", 8)) this.setLayeredHair(LayeredHair.Category.BACK, tag.getString("HairBack"));
        if (tag.contains("HairFront", 8)) this.setLayeredHair(LayeredHair.Category.FRONT, tag.getString("HairFront"));
        if (tag.contains("HairExtra", 8)) this.setLayeredHair(LayeredHair.Category.EXTRA, tag.getString("HairExtra"));

        if (tag.contains("Skin", 8)) {
            String skin = tag.getString("Skin");
            data.setCustomSkin(skin);
            this.setSkin(skin);
            if (skin.startsWith("immersive_library:")) {
                data.setCustomized(true);
            }
        } else if (tag.contains("Skin", 99)) {
            float skinGene = tag.getFloat("Skin");
            int sIdx = (int) Math.min(4.0F, Math.max(0.0F, skinGene * 5.0F));
            data.setSkinIndex(sIdx);
            data.setCustomSkin(null);
            if (this.mcaminecolonies$genetics != null) {
                this.mcaminecolonies$genetics.setGene(Genetics.SKIN, skinGene);
            }
        } else if (tag.contains("GeneSkin", 99)) {
            float skinGene = tag.getFloat("GeneSkin");
            int sIdx = (int) Math.min(4.0F, Math.max(0.0F, skinGene * 5.0F));
            data.setSkinIndex(sIdx);
            data.setCustomSkin(null);
            if (this.mcaminecolonies$genetics != null) {
                this.mcaminecolonies$genetics.setGene(Genetics.SKIN, skinGene);
            }
        }

        if (tag.contains("Face", 99)) {
            float faceGene = tag.getFloat("Face");
            int fIdx = (int) Math.min(10.0F, Math.max(0.0F, faceGene * 11.0F));
            data.setFaceIndex(fIdx);
            McaEyeCompat.setLegacyFaceGene(this.mcaminecolonies$genetics, (fIdx + 0.5F) / 11.0F);
        } else if (tag.contains("GeneFace", 99)) {
            float faceGene = tag.getFloat("GeneFace");
            int fIdx = (int) Math.min(10.0F, Math.max(0.0F, faceGene * 11.0F));
            data.setFaceIndex(fIdx);
            McaEyeCompat.setLegacyFaceGene(this.mcaminecolonies$genetics, (fIdx + 0.5F) / 11.0F);
        }

        if (tag.contains("EyeTexture", 8)) {
            String et = tag.getString("EyeTexture");
            if (!et.isBlank()) {
                data.setEyeTexture(et);
                net.minecraft.resources.ResourceLocation parsed = net.minecraft.resources.ResourceLocation.tryParse(et);
                if (parsed != null) {
                    McaEyeCompat.setEyeTexture(this, parsed);
                }
            }
        }
        if (tag.contains("EyeHeight", 99)) {
            int eh = tag.getInt("EyeHeight");
            data.setEyeHeight(eh);
            McaEyeCompat.setEyeHeightOffset(this, eh);
        }

        if (tag.contains("Melanin", 99)) {
            float m = tag.getFloat("Melanin");
            data.setMelanin(m);
            if (this.mcaminecolonies$genetics != null) {
                this.mcaminecolonies$genetics.setGene(Genetics.MELANIN, m);
            }
        } else if (tag.contains("GeneMelanin", 99)) {
            float m = tag.getFloat("GeneMelanin");
            data.setMelanin(m);
            if (this.mcaminecolonies$genetics != null) {
                this.mcaminecolonies$genetics.setGene(Genetics.MELANIN, m);
            }
        }

        if (tag.contains("Hemoglobin", 99)) {
            float h = tag.getFloat("Hemoglobin");
            data.setHemoglobin(h);
            if (this.mcaminecolonies$genetics != null) {
                this.mcaminecolonies$genetics.setGene(Genetics.HEMOGLOBIN, h);
            }
        } else if (tag.contains("GeneHemoglobin", 99)) {
            float h = tag.getFloat("GeneHemoglobin");
            data.setHemoglobin(h);
            if (this.mcaminecolonies$genetics != null) {
                this.mcaminecolonies$genetics.setGene(Genetics.HEMOGLOBIN, h);
            }
        }

        if (tag.contains("SkinColor", 99)) {
            int sc = tag.getInt("SkinColor");
            data.setSkinDye(sc);
            this.setSkinDye(sc);
        } else if (tag.contains("SkinDye", 99)) {
            int sc = tag.getInt("SkinDye");
            data.setSkinDye(sc);
            this.setSkinDye(sc);
        }

        if (tag.contains("HairColor", 99)) {
            int hc = tag.getInt("HairColor");
            if (hc != 0 && hc != -16777216) {
                data.setHairColor(hc);
                this.setHairDye(hc);
            }
        } else if (tag.contains("HairDye", 99)) {
            int hc = tag.getInt("HairDye");
            if (hc != 0 && hc != -16777216) {
                data.setHairColor(hc);
                this.setHairDye(hc);
            }
        } else if (tag.contains("HairColorRed", 99) && tag.contains("HairColorGreen", 99) && tag.contains("HairColorBlue", 99)) {
            float r = tag.getFloat("HairColorRed");
            float g = tag.getFloat("HairColorGreen");
            float b = tag.getFloat("HairColorBlue");
            int ir = Math.round(r * 255.0F) & 0xFF;
            int ig = Math.round(g * 255.0F) & 0xFF;
            int ib = Math.round(b * 255.0F) & 0xFF;
            int hc = 0xFF000000 | (ir << 16) | (ig << 8) | ib;
            data.setHairColor(hc);
            this.setHairDye(hc);
        }

        if (tag.contains("EyeColor", 99)) {
            int ec = tag.getInt("EyeColor");
            data.setEyeColor(ec);
            this.setEyeDye(ec);
        } else if (tag.contains("EyeDye", 99)) {
            int ec = tag.getInt("EyeDye");
            data.setEyeColor(ec);
            this.setEyeDye(ec);
        }
        if (tag.contains("EyeColorLeft", 99)) {
            int ecl = tag.getInt("EyeColorLeft");
            data.setEyeColorLeft(ecl);
            this.setEyeLeftDye(ecl);
        } else if (tag.contains("EyeLeftDye", 99)) {
            int ecl = tag.getInt("EyeLeftDye");
            data.setEyeColorLeft(ecl);
            this.setEyeLeftDye(ecl);
        }

        if (tag.contains("ClothingLocked")) {
            boolean cl = tag.getBoolean("ClothingLocked");
            data.setClothingLocked(cl);
            this.setClothingLocked(cl);
        }
        if (tag.contains("Breast", 99)) {
            float b = tag.getFloat("Breast");
            data.setBreast(b);
            if (this.mcaminecolonies$genetics != null) this.mcaminecolonies$genetics.setGene(Genetics.BREAST, b);
        }
        if (tag.contains("Size", 99)) {
            float s = tag.getFloat("Size");
            data.setSize(s);
            if (this.mcaminecolonies$genetics != null) this.mcaminecolonies$genetics.setGene(Genetics.SIZE, s);
        }
        if (tag.contains("Width", 99)) {
            float w = tag.getFloat("Width");
            data.setWidth(w);
            if (this.mcaminecolonies$genetics != null) this.mcaminecolonies$genetics.setGene(Genetics.WIDTH, w);
        }
        if (tag.contains("EyeBrightness", 99)) {
            float eb = tag.getFloat("EyeBrightness");
            data.setEyeBrightness(eb);
            if (this.mcaminecolonies$genetics != null) this.mcaminecolonies$genetics.setGene(Genetics.EYE_BRIGHTNESS, eb);
        }
        if (tag.contains("Mood", 99) && this.mcaminecolonies$mcaBrain != null) {
            int md = tag.getInt("Mood");
            data.setMood(md);
            this.mcaminecolonies$mcaBrain.modifyMoodValue(md - this.mcaminecolonies$mcaBrain.getMoodValue());
        }
        if (tag.contains("ArmorWear")) {
            boolean aw = tag.getBoolean("ArmorWear");
            data.setArmorWear(aw);
            if (this.mcaminecolonies$mcaBrain != null) this.mcaminecolonies$mcaBrain.setArmorWear(aw);
        }
        if (tag.contains("Traits", 9) && this.mcaminecolonies$traits != null) {
            ListTag list = tag.getList("Traits", 8);
            for (int i = 0; i < list.size(); i++) {
                String tId = list.getString(i);
                data.addTrait(tId);
                Traits.get(tId).ifPresent(this.mcaminecolonies$traits::addTrait);
            }
        }

        if (tag.contains("Gender", 99)) {
            boolean female = (tag.getInt("Gender") == Gender.FEMALE.ordinal());
            data.setFemale(female);
            citizen.setFemale(female);
            if (this.mcaminecolonies$genetics != null) {
                this.mcaminecolonies$genetics.setGender(female ? Gender.FEMALE : Gender.MALE);
            }
            if (citizen.getCitizenData() != null) {
                citizen.getCitizenData().setGender(female);
            }
        } else if (tag.contains("Gender", 8)) {
            boolean female = "FEMALE".equalsIgnoreCase(tag.getString("Gender"));
            data.setFemale(female);
            citizen.setFemale(female);
            if (this.mcaminecolonies$genetics != null) {
                this.mcaminecolonies$genetics.setGender(female ? Gender.FEMALE : Gender.MALE);
            }
            if (citizen.getCitizenData() != null) {
                citizen.getCitizenData().setGender(female);
            }
        }

        CitizenMCAManager.saveData(citizen, data);
    }

    public void readAdditionalSaveDataForEditor(CompoundTag tag) {
        this.readAdditionalSaveData(tag);
    }

    @Override
    public void syncFromEditor(CompoundTag tag) {
        this.readAdditionalSaveData(tag);
        AbstractEntityCitizen citizen = (AbstractEntityCitizen) (Object) this;
        CitizenMCAData data = CitizenMCAManager.getData(citizen);
        if (data != null) {
            if (tag.contains("Clothes", 8)) {
                String clothes = tag.getString("Clothes");
                data.setCustomClothes(clothes);
                this.setClothes(clothes);
            }
            if (tag.contains("Hair", 8)) {
                String hair = tag.getString("Hair");
                if (hair.endsWith(".png") || hair.startsWith("immersive_library:")) {
                    data.setCustomHair(hair);
                }
                this.setHair(hair);
            }
            if (tag.contains("Skin", 8)) {
                String skin = tag.getString("Skin");
                data.setCustomSkin(skin);
                this.setSkin(skin);
            }
            data.setCustomized(true);
            CitizenMCAManager.saveData(citizen, data);
        }
        if (tag.contains("CustomName", 8)) {
            String nameStr = tag.getString("CustomName");
            if (!nameStr.isBlank()) {
                try {
                    Component comp = Component.Serializer.fromJson(nameStr, this.registryAccess());
                    if (comp != null) {
                        this.setCustomName(comp);
                        if (citizen.getCitizenData() != null) {
                            citizen.getCitizenData().setName(comp.getString());
                        }
                    }
                } catch (Exception e) {
                    this.setCustomName(Component.literal(nameStr));
                    if (citizen.getCitizenData() != null) {
                        citizen.getCitizenData().setName(nameStr);
                    }
                }
            }
        }
    }

    @Override
    public void updateAttributes() {
        var attr = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attr != null) {
            attr.removeModifier(VillagerLike.SPEED_ID);
            attr.removeModifier(MCAMINECOLONIES$AGE_SPEED_ID);
            attr.removeModifier(MCAMINECOLONIES$TRAIT_SPEED_ID);

            AbstractEntityCitizen citizen = (AbstractEntityCitizen) (Object) this;
            CitizenMCAData data = CitizenMCAManager.getData(citizen);
            if (data != null) {
                if (citizen.isBaby()) {
                    com.mcaminecolonies.client.appearance.CitizenAgeState state = data.getAgeState(true);
                    float speedMultiplier = state.getSpeedMultiplier();
                    if (Math.abs(speedMultiplier - 1.0F) > 0.01F) {
                        attr.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                                MCAMINECOLONIES$AGE_SPEED_ID,
                                speedMultiplier - 1.0F,
                                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE
                        ));
                    }
                }
                if (data.hasTrait("mca:athletic") || data.hasTrait("athletic")) {
                    attr.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                            MCAMINECOLONIES$TRAIT_SPEED_ID,
                            0.10D,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE
                    ));
                } else if (data.hasTrait("mca:weak") || data.hasTrait("weak")) {
                    attr.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                            MCAMINECOLONIES$TRAIT_SPEED_ID,
                            -0.08D,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE
                    ));
                }
            }
        }
    }

    @Override
    public float getInfectionProgress() {
        return 0.0F;
    }

    @Override
    public void setInfectionProgress(float p) {
    }

    @Override
    public boolean isBurned() {
        return false;
    }

    @Override
    public CompoundTag mcaminecolonies$getMCAData() {
        return this.entityData.get(MCAMINECOLONIES$MCA_DATA);
    }

    @Override
    public void mcaminecolonies$setMCAData(CompoundTag tag) {
        this.entityData.set(MCAMINECOLONIES$MCA_DATA, tag);
    }

    @Override
    public boolean mcaminecolonies$hasMCAData() {
        CompoundTag tag = mcaminecolonies$getMCAData();
        return tag != null && !tag.isEmpty();
    }
}
