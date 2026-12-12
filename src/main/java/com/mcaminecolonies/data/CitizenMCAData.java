package com.mcaminecolonies.data;

import com.mcaminecolonies.client.appearance.CitizenAgeState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Stores MCA-related state, appearance attributes, and growth data for a MineColonies citizen.
 */
public class CitizenMCAData {

    private int age;
    private boolean isFemale;
    private int skinIndex;
    private int hairIndex;
    private int faceIndex;
    private int hairColor;
    private int clothingIndex;
    private String customSkin;
    private int skinDye = -16777216;
    private float melanin = 0.18F;
    private float hemoglobin = 0.15F;
    private String customClothes;
    private String customHair;
    private String hairStyle;
    private boolean clothingLocked;
    private int eyeColor = -1;
    private int eyeColorLeft = -1;
    private String eyeTexture;
    private int eyeHeight;
    private float breast = 0.5F;
    private float size = 0.5F;
    private float width = 0.5F;
    private float eyeBrightness = 0.5F;
    private int mood;
    private boolean armorWear = true;
    private String hairBase;
    private String hairBangs;
    private String hairBack;
    private String hairFront;
    private String hairExtra;
    private final Set<String> traits = new HashSet<>();
    private String personality;
    private int hearts;
    private int fatigue;
    private boolean isCustomized;
    private UUID followTarget;
    private String moveState = "MOVE";
    private boolean inherited;

    public static final int DEFAULT_HAIR_COLOR = 0xFF4A2A18; // Natural Brown
    public static final int[] NATURAL_HAIR_COLORS = {
        0xFF1A1A1A, // Pitch Black
        0xFF2B201A, // Espresso / Soft Black
        0xFF3E2718, // Deep Dark Brown
        0xFF593A22, // Medium Chestnut Brown
        0xFF734D2E, // Warm Walnut Brown
        0xFF8A5A36, // Caramel Brown
        0xFF8C462E, // Auburn / Russet
        0xFFB04A26, // Ginger / Classic Red
        0xFFC65D3B, // Copper Red
        0xFFD48A54, // Strawberry Blonde
        0xFFD8A050, // Golden Honey Blonde
        0xFFE5C158, // Sunny Blonde
        0xFFF0DA8A, // Light Blonde
        0xFFF5EEDB, // Platinum / Nordic Blonde
        0xFF9E8774, // Ash Brown / Taupe
        0xFFBDBDBD  // Silver / Grey
    };

    public static final int[] NATURAL_EYE_COLORS = {
        0xFF2B5279, // Deep Ocean Blue
        0xFF3E82C2, // Bright Sky Blue
        0xFF4A9B86, // Aqua / Sea Green
        0xFF2E7D32, // Emerald Green
        0xFF558B2F, // Forest Olive Green
        0xFF8D6E63, // Hazel / Amber
        0xFFC18D3C, // Golden Amber
        0xFF5D4037, // Warm Brown
        0xFF3E2723, // Deep Chocolate Brown
        0xFF261D1A, // Dark Espresso / Black
        0xFF607D8B, // Slate Grey / Ice
        0xFF7E57C2  // Violet (Rare)
    };

    public CitizenMCAData() {
        this.age = CitizenAgeState.ADULT.getMinAge();
        this.isFemale = false;
        this.skinIndex = 0;
        this.hairIndex = 0;
        this.faceIndex = 0;
        this.hairColor = DEFAULT_HAIR_COLOR;
        this.clothingIndex = 0;
        this.personality = "friendly";
        this.hearts = 0;
        this.isCustomized = false;
    }

    public static CitizenMCAData createDefault(UUID uuid, boolean isFemale, boolean isChild) {
        return createDefault(uuid, 0, 0, isFemale, isChild, null, null);
    }

    public static CitizenMCAData createDefault(UUID uuid, int colonyId, int citizenId, boolean isFemale, boolean isChild) {
        return createDefault(uuid, colonyId, citizenId, isFemale, isChild, null, null);
    }

    public static CitizenMCAData createDefault(UUID uuid, int colonyId, int citizenId, boolean isFemale, boolean isChild, Float biomeTemp, Float altitudeMod) {
        CitizenMCAData data = new CitizenMCAData();
        data.setFemale(isFemale);

        long lsb = uuid != null ? uuid.getLeastSignificantBits() : 0L;
        long msb = uuid != null ? uuid.getMostSignificantBits() : 0L;
        int seed1;
        int seed2;
        if (lsb != 0L || msb != 0L) {
            seed1 = (int) Math.abs(lsb % 1000000007L);
            seed2 = (int) Math.abs(msb % 1000000009L);
        } else if (citizenId > 0) {
            long seed = ((long) colonyId * 31L + (long) citizenId) * 0x5DEECE66DL + 0xBL;
            seed1 = (int) Math.abs((seed ^ (seed >>> 16)) % 1000000007L);
            seed2 = (int) Math.abs((seed ^ (seed >>> 32)) % 1000000009L);
        } else {
            seed1 = 0;
            seed2 = 0;
        }

        data.setSkinIndex(seed1 % 5);
        data.setFaceIndex(seed2 % 11);
        data.setHairIndex((seed1 / 7) % 40);
        data.setHairColor(NATURAL_HAIR_COLORS[(seed2 / 13) % NATURAL_HAIR_COLORS.length]);
        data.setClothingIndex((seed2 / 11) % 10);

        // Roll diverse natural eye colors
        int eyeIdx = Math.abs((seed1 / 19) % NATURAL_EYE_COLORS.length);
        int eyeColor = NATURAL_EYE_COLORS[eyeIdx];
        data.setEyeColor(eyeColor);
        data.setEyeColorLeft(eyeColor);

        // Deterministic initial hairstyle selection from MCA HairStyleList
        try {
            net.conczin.mca.resources.HairStyleList hsl = net.conczin.mca.resources.HairStyleList.getInstance();
            if (hsl != null) {
                net.conczin.mca.entity.ai.relationship.Gender mcaGender = isFemale
                        ? net.conczin.mca.entity.ai.relationship.Gender.FEMALE
                        : net.conczin.mca.entity.ai.relationship.Gender.MALE;
                java.util.List<net.conczin.mca.resources.data.skin.HairStyle> styles = hsl.getStyles(mcaGender);
                if (styles != null && !styles.isEmpty()) {
                    int sIdx = Math.abs((seed1 / 7) % styles.size());
                    data.setHairStyle(styles.get(sIdx).getIdentifier());
                }
            }
        } catch (Exception ignored) {
        }

        // Baseline genetics
        data.breast = 0.30F + ((seed1 % 40) / 100.0F); // 0.30 - 0.70
        data.size = 0.40F + ((seed2 % 25) / 100.0F);  // 0.40 - 0.65
        data.width = 0.40F + ((seed1 % 25) / 100.0F); // 0.40 - 0.65
        data.eyeBrightness = 0.35F + ((seed2 % 35) / 100.0F);

        // Rare trait rolls (deterministic from seed)
        if (seed1 % 100 == 0) {
            data.traits.add("mca:albinism");
            data.setEyeColor(0xFFE8A0A0); // Pink/Red albino eyes
            data.setEyeColorLeft(0xFFE8A0A0);
        } else if (seed2 % 50 == 0) {
            data.traits.add("mca:heterochromia");
            int leftEyeIdx = Math.abs((seed2 / 23) % NATURAL_EYE_COLORS.length);
            if (leftEyeIdx == eyeIdx) {
                leftEyeIdx = (eyeIdx + 1) % NATURAL_EYE_COLORS.length;
            }
            data.setEyeColorLeft(NATURAL_EYE_COLORS[leftEyeIdx]);
        }

        // Generate melanin and hemoglobin adapted to biome temperature & altitude matching authentic MCA genetics
        float naturalMelanin;
        float naturalHemoglobin;
        if (biomeTemp != null) {
            float temp = biomeTemp;
            // Authentic MCA immigrant chance (~15%): travellers from diverse climates spawn across all colonies
            if ((seed1 % 100) < 15) {
                temp = ((seed2 % 100) / 100.0F) * 2.0F - 0.5F;
            }
            // MCA temperatureBaseRandom: (random - 0.5) * 0.35 + temp * 0.4 + 0.1
            float rnd1 = (((seed1 / 7) % 100) / 100.0F - 0.5F) * 0.35F;
            float base = rnd1 + temp * 0.4F + 0.1F;
            float alt = altitudeMod != null ? altitudeMod : 0.0F;

            naturalMelanin = Math.clamp(base - alt * 0.2F, 0.05F, 0.88F);
            naturalHemoglobin = Math.clamp(base * 0.5F + alt * 0.5F, 0.10F, 0.45F);
        } else {
            // Seed-based diverse human distribution fallback when biome is not available
            int melRoll = Math.abs((seed1 / 3) % 100);
            if (melRoll < 35) {
                // Fair / Ivory / Light (35% chance)
                naturalMelanin = 0.05F + (melRoll / 35.0F) * 0.20F; // 0.05 - 0.25
            } else if (melRoll < 65) {
                // Warm Tan / Olive / Golden (30% chance)
                naturalMelanin = 0.25F + ((melRoll - 35) / 30.0F) * 0.25F; // 0.25 - 0.50
            } else if (melRoll < 85) {
                // Bronze / Caramel / Warm Brown (20% chance)
                naturalMelanin = 0.50F + ((melRoll - 65) / 20.0F) * 0.20F; // 0.50 - 0.70
            } else {
                // Deep Brown / Dark Espresso (15% chance)
                naturalMelanin = 0.70F + ((melRoll - 85) / 15.0F) * 0.18F; // 0.70 - 0.88
            }
            int heRoll = Math.abs((seed2 / 3) % 100);
            naturalHemoglobin = 0.10F + (heRoll / 100.0F) * 0.35F; // 0.10 to 0.45
        }
        data.setMelanin(naturalMelanin);
        data.setHemoglobin(naturalHemoglobin);

        String[] personalities = {"friendly", "playful", "serious", "shy", "flirty", "brave"};
        data.setPersonality(personalities[(seed1 / 17) % personalities.length]);
        data.setHearts(0);

        if (isChild) {
            data.setAge(0); // newborn baby
        } else {
            data.setAge(CitizenAgeState.ADULT.getMinAge());
        }

        return data;
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Age", this.age);
        tag.putBoolean("IsFemale", this.isFemale);
        tag.putInt("SkinIndex", this.skinIndex);
        tag.putInt("HairIndex", this.hairIndex);
        tag.putInt("FaceIndex", this.faceIndex);
        tag.putInt("HairColor", this.hairColor);
        tag.putInt("ClothingIndex", this.clothingIndex);
        if (this.customSkin != null) tag.putString("CustomSkin", this.customSkin);
        tag.putInt("SkinDye", this.skinDye);
        tag.putFloat("Melanin", this.melanin);
        tag.putFloat("Hemoglobin", this.hemoglobin);
        if (this.customClothes != null) tag.putString("CustomClothes", this.customClothes);
        if (this.customHair != null) tag.putString("CustomHair", this.customHair);
        if (this.hairStyle != null) tag.putString("HairStyle", this.hairStyle);
        tag.putBoolean("ClothingLocked", this.clothingLocked);
        tag.putInt("EyeColor", this.eyeColor);
        tag.putInt("EyeColorLeft", this.eyeColorLeft);
        if (this.eyeTexture != null && !this.eyeTexture.isBlank()) {
            tag.putString("EyeTexture", this.eyeTexture);
        }
        tag.putInt("EyeHeight", this.eyeHeight);
        tag.putFloat("Breast", this.breast);
        tag.putFloat("Size", this.size);
        tag.putFloat("Width", this.width);
        tag.putFloat("EyeBrightness", this.eyeBrightness);
        tag.putInt("Mood", this.mood);
        tag.putBoolean("ArmorWear", this.armorWear);
        if (this.hairBase != null) tag.putString("HairBase", this.hairBase);
        if (this.hairBangs != null) tag.putString("HairBangs", this.hairBangs);
        if (this.hairBack != null) tag.putString("HairBack", this.hairBack);
        if (this.hairFront != null) tag.putString("HairFront", this.hairFront);
        if (this.hairExtra != null) tag.putString("HairExtra", this.hairExtra);
        if (!this.traits.isEmpty()) {
            ListTag list = new ListTag();
            for (String t : this.traits) {
                list.add(StringTag.valueOf(t));
            }
            tag.put("Traits", list);
        }
        tag.putString("Personality", this.personality);
        tag.putInt("Hearts", this.hearts);
        tag.putInt("Fatigue", this.fatigue);
        tag.putBoolean("IsCustomized", this.isCustomized);
        tag.putBoolean("Inherited", this.inherited);
        if (this.followTarget != null) tag.putUUID("FollowTarget", this.followTarget);
        if (this.moveState != null) tag.putString("MoveState", this.moveState);
        return tag;
    }

    public static CitizenMCAData fromNbt(CompoundTag tag, UUID fallbackUuid, boolean fallbackFemale, boolean fallbackChild) {
        if (tag == null || tag.isEmpty()) {
            return createDefault(fallbackUuid, fallbackFemale, fallbackChild);
        }
        CitizenMCAData data = new CitizenMCAData();
        data.age = tag.contains("Age") ? tag.getInt("Age") : (fallbackChild ? 0 : CitizenAgeState.ADULT.getMinAge());
        data.isFemale = tag.contains("IsFemale") ? tag.getBoolean("IsFemale") : fallbackFemale;
        data.skinIndex = tag.getInt("SkinIndex");
        data.hairIndex = tag.getInt("HairIndex");
        data.faceIndex = tag.getInt("FaceIndex");
        data.hairColor = tag.contains("HairColor") ? tag.getInt("HairColor") : DEFAULT_HAIR_COLOR;
        data.clothingIndex = tag.getInt("ClothingIndex");
        if (tag.contains("CustomSkin")) {
            data.customSkin = tag.getString("CustomSkin");
        } else if (tag.contains("Skin", 8)) {
            String s = tag.getString("Skin");
            if (s.startsWith("immersive_library:") || s.contains("/skin/")) {
                data.customSkin = s;
            }
        }
        if (tag.contains("SkinDye")) data.skinDye = tag.getInt("SkinDye");
        if (tag.contains("HairStyle")) data.hairStyle = tag.getString("HairStyle");
        if (tag.contains("ClothingLocked")) data.clothingLocked = tag.getBoolean("ClothingLocked");
        if (tag.contains("EyeColor", 99)) {
            data.eyeColor = tag.getInt("EyeColor");
        } else {
            long lsb = fallbackUuid != null ? fallbackUuid.getLeastSignificantBits() : 0L;
            int seed1 = (int) Math.abs(lsb % 1000000007L);
            data.eyeColor = NATURAL_EYE_COLORS[Math.abs((seed1 / 19) % NATURAL_EYE_COLORS.length)];
        }
        if (tag.contains("EyeColorLeft", 99)) {
            data.eyeColorLeft = tag.getInt("EyeColorLeft");
        } else {
            data.eyeColorLeft = data.eyeColor;
        }
        if (tag.contains("EyeTexture", 8)) {
            data.eyeTexture = tag.getString("EyeTexture");
        }
        if (tag.contains("EyeHeight", 99)) {
            data.eyeHeight = tag.getInt("EyeHeight");
        }
        if (tag.contains("Breast", 99)) data.breast = tag.getFloat("Breast");
        if (tag.contains("Size", 99)) data.size = tag.getFloat("Size");
        if (tag.contains("Width", 99)) data.width = tag.getFloat("Width");
        if (tag.contains("EyeBrightness", 99)) data.eyeBrightness = tag.getFloat("EyeBrightness");
        if (tag.contains("Mood", 99)) data.mood = tag.getInt("Mood");
        if (tag.contains("ArmorWear")) data.armorWear = tag.getBoolean("ArmorWear");
        if (tag.contains("HairBase")) data.hairBase = tag.getString("HairBase");
        if (tag.contains("HairBangs")) data.hairBangs = tag.getString("HairBangs");
        if (tag.contains("HairBack")) data.hairBack = tag.getString("HairBack");
        if (tag.contains("HairFront")) data.hairFront = tag.getString("HairFront");
        if (tag.contains("HairExtra")) data.hairExtra = tag.getString("HairExtra");
        if (tag.contains("Traits", 9)) {
            ListTag list = tag.getList("Traits", 8);
            for (int i = 0; i < list.size(); i++) {
                data.traits.add(list.getString(i));
            }
        }
        if (tag.contains("Melanin")) data.melanin = tag.getFloat("Melanin");
        if (tag.contains("Hemoglobin")) data.hemoglobin = tag.getFloat("Hemoglobin");

        // Legacy auto-upgrade: if citizen was saved with the old buggy 0.5F defaults and is not customized,
        // upgrade to natural seed-based genetics so citizens do not render with dark muddy skin
        if (!data.isCustomized && Math.abs(data.melanin - 0.5F) < 0.001F && Math.abs(data.hemoglobin - 0.5F) < 0.001F) {
            long lsb = fallbackUuid.getLeastSignificantBits();
            long msb = fallbackUuid.getMostSignificantBits();
            int seed1 = (int) Math.abs(lsb % 1000000007L);
            int seed2 = (int) Math.abs(msb % 1000000009L);
            data.melanin = 0.12F + ((seed1 % 100) / 100.0F) * 0.15F;
            data.hemoglobin = 0.10F + ((seed2 % 100) / 100.0F) * 0.12F;
        }
        if (tag.contains("CustomClothes")) {
            data.customClothes = tag.getString("CustomClothes");
        } else if (tag.contains("Clothes") && (tag.getString("Clothes").contains("/clothing/") || tag.getString("Clothes").startsWith("immersive_library:"))) {
            data.customClothes = tag.getString("Clothes");
        }
        if (tag.contains("CustomHair")) {
            data.customHair = tag.getString("CustomHair");
        } else if (tag.contains("Hair", 8)) {
            String h = tag.getString("Hair");
            if (h.startsWith("immersive_library:") || h.contains("/hair/")) {
                data.customHair = h;
            }
        }
        data.personality = tag.contains("Personality") ? tag.getString("Personality") : "friendly";
        data.hearts = tag.contains("Hearts") ? tag.getInt("Hearts") : 0;
        data.fatigue = tag.contains("Fatigue") ? tag.getInt("Fatigue") : 0;
        data.inherited = tag.contains("Inherited") && tag.getBoolean("Inherited");
        data.isCustomized = tag.getBoolean("IsCustomized");
        if (tag.hasUUID("FollowTarget")) data.followTarget = tag.getUUID("FollowTarget");
        data.moveState = tag.contains("MoveState") ? tag.getString("MoveState") : "MOVE";
        return data;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = Math.max(0, age);
    }

    public void addAge(int ticks) {
        this.age = Math.max(0, this.age + ticks);
    }

    public boolean isFemale() {
        return isFemale;
    }

    public void setFemale(boolean female) {
        this.isFemale = female;
    }

    public int getSkinIndex() {
        return skinIndex;
    }

    public void setSkinIndex(int skinIndex) {
        this.skinIndex = (skinIndex % 5 + 5) % 5;
    }

    public int getHairIndex() {
        return hairIndex;
    }

    public void setHairIndex(int hairIndex) {
        this.hairIndex = (hairIndex % 40 + 40) % 40;
    }

    public int getFaceIndex() {
        return faceIndex;
    }

    public void setFaceIndex(int faceIndex) {
        this.faceIndex = (faceIndex % 11 + 11) % 11;
    }

    public float getMelanin() {
        return melanin;
    }

    public void setMelanin(float melanin) {
        this.melanin = Math.clamp(melanin, 0.0F, 1.0F);
    }

    public float getHemoglobin() {
        return hemoglobin;
    }

    public void setHemoglobin(float hemoglobin) {
        this.hemoglobin = Math.clamp(hemoglobin, 0.0F, 1.0F);
    }

    public int getHairColor() {
        return hairColor;
    }

    public void setHairColor(int hairColor) {
        this.hairColor = hairColor;
    }

    public int getClothingIndex() {
        return clothingIndex;
    }

    public void setClothingIndex(int clothingIndex) {
        this.clothingIndex = (clothingIndex % 10 + 10) % 10;
    }

    public String getCustomSkin() {
        return customSkin;
    }

    public void setCustomSkin(String customSkin) {
        this.customSkin = customSkin;
    }

    public int getSkinDye() {
        return skinDye;
    }

    public void setSkinDye(int skinDye) {
        this.skinDye = skinDye;
    }

    public String getCustomClothes() {
        return customClothes;
    }

    public void setCustomClothes(String customClothes) {
        this.customClothes = customClothes;
    }

    public String getCustomHair() {
        return customHair;
    }

    public void setCustomHair(String customHair) {
        this.customHair = customHair;
    }

    public String getHairStyle() {
        return hairStyle;
    }

    public void setHairStyle(String hairStyle) {
        this.hairStyle = hairStyle;
    }

    public String resolveHairStyle(boolean isFemale) {
        if (this.hairStyle != null && !this.hairStyle.isEmpty()) {
            return this.hairStyle;
        }
        try {
            net.conczin.mca.resources.HairStyleList hsl = net.conczin.mca.resources.HairStyleList.getInstance();
            if (hsl != null) {
                net.conczin.mca.entity.ai.relationship.Gender mcaGender = isFemale
                        ? net.conczin.mca.entity.ai.relationship.Gender.FEMALE
                        : net.conczin.mca.entity.ai.relationship.Gender.MALE;
                java.util.List<net.conczin.mca.resources.data.skin.HairStyle> styles = hsl.getStyles(mcaGender);
                if (styles != null && !styles.isEmpty()) {
                    int sIdx = Math.abs(this.hairIndex % styles.size());
                    this.hairStyle = styles.get(sIdx).getIdentifier();
                    return this.hairStyle;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public String getPersonality() {
        return personality;
    }

    public void setPersonality(String personality) {
        this.personality = personality;
    }

    public int getHearts() {
        return hearts;
    }

    public void setHearts(int hearts) {
        this.hearts = Math.max(-100, Math.min(1000, hearts));
    }

    public void addHearts(int delta) {
        setHearts(this.hearts + delta);
    }

    public int getFatigue() {
        return fatigue;
    }

    public void setFatigue(int fatigue) {
        this.fatigue = Math.max(0, fatigue);
    }

    public void modFatigue(int delta) {
        setFatigue(this.fatigue + delta);
    }

    public boolean isCustomized() {
        return isCustomized;
    }

    public void setCustomized(boolean customized) {
        this.isCustomized = customized;
    }

    public UUID getFollowTarget() {
        return followTarget;
    }

    public void setFollowTarget(UUID followTarget) {
        this.followTarget = followTarget;
    }

    public String getMoveState() {
        return moveState != null ? moveState : "MOVE";
    }

    public void setMoveState(String moveState) {
        this.moveState = moveState != null ? moveState : "MOVE";
    }

    public net.conczin.mca.entity.ai.relationship.Personality getMCAPersonality() {
        if (this.personality == null) {
            return net.conczin.mca.entity.ai.relationship.Personality.FRIENDLY;
        }
        return switch (this.personality.toLowerCase()) {
            case "playful" -> net.conczin.mca.entity.ai.relationship.Personality.PLAYFUL;
            case "serious" -> net.conczin.mca.entity.ai.relationship.Personality.RELAXED;
            case "shy" -> net.conczin.mca.entity.ai.relationship.Personality.INTROVERTED;
            case "flirty" -> net.conczin.mca.entity.ai.relationship.Personality.FLIRTY;
            case "brave" -> net.conczin.mca.entity.ai.relationship.Personality.UPBEAT;
            case "gloomy" -> net.conczin.mca.entity.ai.relationship.Personality.GLOOMY;
            case "sensitive" -> net.conczin.mca.entity.ai.relationship.Personality.SENSITIVE;
            case "greedy" -> net.conczin.mca.entity.ai.relationship.Personality.GREEDY;
            case "crabby" -> net.conczin.mca.entity.ai.relationship.Personality.CRABBY;
            case "extroverted" -> net.conczin.mca.entity.ai.relationship.Personality.EXTROVERTED;
            default -> net.conczin.mca.entity.ai.relationship.Personality.FRIENDLY;
        };
    }

    public CitizenAgeState getAgeState(boolean isMinecoloniesChild) {
        return CitizenAgeState.fromAge(this.age, isMinecoloniesChild);
    }

    public boolean isClothingLocked() {
        return clothingLocked;
    }

    public void setClothingLocked(boolean clothingLocked) {
        this.clothingLocked = clothingLocked;
    }

    public int getEyeColor() {
        return eyeColor;
    }

    public void setEyeColor(int eyeColor) {
        this.eyeColor = eyeColor;
    }

    public int getEyeColorLeft() {
        return eyeColorLeft;
    }

    public void setEyeColorLeft(int eyeColorLeft) {
        this.eyeColorLeft = eyeColorLeft;
    }

    public String getEyeTexture() {
        return eyeTexture;
    }

    public void setEyeTexture(String eyeTexture) {
        this.eyeTexture = eyeTexture;
    }

    public int getEyeHeight() {
        return eyeHeight;
    }

    public void setEyeHeight(int eyeHeight) {
        this.eyeHeight = Math.max(-1, Math.min(1, eyeHeight));
    }

    public float getBreast() {
        return breast;
    }

    public void setBreast(float breast) {
        this.breast = Math.max(0.0F, Math.min(1.0F, breast));
    }

    public float getSize() {
        return size;
    }

    public void setSize(float size) {
        this.size = Math.max(0.0F, Math.min(1.0F, size));
    }

    public float getWidth() {
        return width;
    }

    public void setWidth(float width) {
        this.width = Math.max(0.0F, Math.min(1.0F, width));
    }

    public float getEyeBrightness() {
        return eyeBrightness;
    }

    public void setEyeBrightness(float eyeBrightness) {
        this.eyeBrightness = Math.max(0.0F, Math.min(1.0F, eyeBrightness));
    }

    public int getMood() {
        return mood;
    }

    public void setMood(int mood) {
        this.mood = Math.max(-100, Math.min(100, mood));
    }

    public boolean isArmorWear() {
        return armorWear;
    }

    public void setArmorWear(boolean armorWear) {
        this.armorWear = armorWear;
    }

    public String getHairBase() {
        return hairBase;
    }

    public void setHairBase(String hairBase) {
        this.hairBase = hairBase;
    }

    public String getHairBangs() {
        return hairBangs;
    }

    public void setHairBangs(String hairBangs) {
        this.hairBangs = hairBangs;
    }

    public String getHairBack() {
        return hairBack;
    }

    public void setHairBack(String hairBack) {
        this.hairBack = hairBack;
    }

    public String getHairFront() {
        return hairFront;
    }

    public void setHairFront(String hairFront) {
        this.hairFront = hairFront;
    }

    public String getHairExtra() {
        return hairExtra;
    }

    public void setHairExtra(String hairExtra) {
        this.hairExtra = hairExtra;
    }

    public Set<String> getTraits() {
        return traits;
    }

    public void addTrait(String trait) {
        if (trait != null && !trait.isBlank()) {
            this.traits.add(trait);
        }
    }

    public void removeTrait(String trait) {
        this.traits.remove(trait);
    }

    public boolean hasTrait(String trait) {
        return this.traits.contains(trait);
    }

    public void setTraits(Set<String> newTraits) {
        this.traits.clear();
        if (newTraits != null) {
            this.traits.addAll(newTraits);
        }
    }

    public boolean isInherited() {
        return inherited;
    }

    public void setInherited(boolean inherited) {
        this.inherited = inherited;
    }
}

