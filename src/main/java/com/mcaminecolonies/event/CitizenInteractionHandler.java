package com.mcaminecolonies.event;

import com.mcaminecolonies.client.appearance.CitizenAgeState;
import com.mcaminecolonies.client.gui.CitizenClientScreens;
import com.mcaminecolonies.data.CitizenMCAData;
import com.mcaminecolonies.data.CitizenMCAManager;
import com.mcaminecolonies.entity.CitizenRelationshipHelper;
import com.mcaminecolonies.entity.ColonyAdoptionHelper;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.conczin.mca.entity.ai.relationship.RelationshipState;
import net.conczin.mca.server.world.data.PlayerSaveData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Handles customizing citizens using MCA items (Villager Editor, Dressing Mirror, Family Tree,
 * Engagement/Wedding Rings, Divorce Papers, Dyes, Comb, Needle, Potions, and Growth Food),
 * as well as colony adoption of MCA infants/children.
 */
@EventBusSubscriber(modid = "mcaminecolonies")
public class CitizenInteractionHandler {

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || event.getLevel().isClientSide()) return;
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) return;
        if (event.getEntity() instanceof VillagerEntityMCA mcaVillager && !(event.getEntity() instanceof AbstractEntityCitizen)) {
            if (mcaVillager.isRemoved()) return;
            if (mcaVillager.isBaby() || mcaVillager.getAgeState() != net.conczin.mca.entity.ai.relationship.AgeState.ADULT) {
                var colony = com.minecolonies.api.IMinecoloniesAPI.getInstance().getColonyManager().getIColony(serverLevel, mcaVillager.blockPosition());
                if (colony != null) {
                    ColonyAdoptionHelper.convertMCAChildToCitizen(mcaVillager, colony, serverLevel, null);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        // Allow adopting existing MCA child villagers into the colony via Shift-Right Click
        if (event.getTarget() instanceof VillagerEntityMCA mcaVillager && !(event.getTarget() instanceof AbstractEntityCitizen)) {
            if (mcaVillager.isBaby() || mcaVillager.getAgeState() != net.conczin.mca.entity.ai.relationship.AgeState.ADULT) {
                if (event.getEntity() instanceof ServerPlayer sp && sp.isShiftKeyDown()) {
                    var colony = com.minecolonies.api.IMinecoloniesAPI.getInstance().getColonyManager().getIColony(sp.serverLevel(), mcaVillager.blockPosition());
                    if (colony == null) {
                        colony = com.minecolonies.api.IMinecoloniesAPI.getInstance().getColonyManager().getIColonyByOwner(sp.serverLevel(), sp);
                    }
                    if (colony != null && (sp.getUUID().equals(colony.getPermissions().getOwner()) || colony.getPermissions().hasPermission(sp, com.minecolonies.api.colony.permissions.Action.MANAGE_HUTS))) {
                        boolean ok = ColonyAdoptionHelper.convertMCAChildToCitizen(mcaVillager, colony, sp.serverLevel(), sp);
                        if (ok) {
                            event.setCanceled(true);
                            event.setCancellationResult(InteractionResult.SUCCESS);
                            return;
                        }
                    }
                }
            }
            return;
        }

        if (!(event.getTarget() instanceof AbstractEntityCitizen citizen)) return;

        // Do not intercept interactions on visitors (they must strictly show the MineColonies recruit interface)
        if (citizen instanceof com.minecolonies.core.entity.visitor.VisitorCitizen
                || citizen.getClass().getName().contains("Visitor")) {
            return;
        }
        if (citizen.getCitizenData() != null && citizen.getCitizenData().getClass().getName().contains("Visitor")) {
            return;
        }

        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        InteractionHand hand = event.getHand();

        if (held.isEmpty()) return;

        Item item = held.getItem();
        String itemId = BuiltInRegistries.ITEM.getKey(item).toString().toLowerCase();

        CitizenMCAData data = CitizenMCAManager.getData(citizen);
        boolean modified = false;

        // 1. Villager Editor -> Open Full MCA Villager Editor GUI
        if (itemId.contains("villager_editor")) {
            if (event.getLevel().isClientSide()) {
                CitizenClientScreens.openVillagerEditor(citizen, player);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
            return;
        }

        // 2. Dressing Mirror -> Open MCA Limited Villager Editor GUI (appearance only)
        if (itemId.contains("mirror")) {
            if (event.getLevel().isClientSide()) {
                CitizenClientScreens.openLimitedEditor(citizen, player);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
            return;
        }

        // 3. Family Tree -> Open MCA Family Tree GUI
        if (itemId.contains("family_tree") || itemId.contains("book_family")) {
            if (event.getLevel().isClientSide()) {
                CitizenClientScreens.openFamilyTree(citizen);
            } else if (event.getLevel() instanceof ServerLevel serverLevel) {
                CitizenRelationshipHelper.syncColonyFamilyTree(citizen, serverLevel);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
            return;
        }

        // 4. Relationship Items (Bouquet, Engagement Ring, Wedding Ring, Divorce Papers)
        if (CitizenRelationshipHelper.isRelationshipItem(held)) {
            if (!event.getLevel().isClientSide() && player instanceof ServerPlayer serverPlayer) {
                CitizenRelationshipHelper.handleRelationshipItem(serverPlayer, held, citizen);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
            return;
        }

        // 7. Dye Items -> Change Hair Color
        if (item instanceof DyeItem dyeItem) {
            int color = getDyeRgb(dyeItem.getDyeColor());
            data.setHairColor(color);
            data.setCustomized(true);
            if (citizen instanceof net.conczin.mca.entity.VillagerLike<?> vl) {
                vl.setHairDye(color);
            }
            modified = true;

            if (!player.isCreative()) {
                held.shrink(1);
            }

            playEffect(citizen, SoundEvents.DYE_USE, ParticleTypes.GLOW);
            player.displayClientMessage(Component.translatable("message.mcaminecolonies.hair_dyed"), true);
        }
        // 8. Comb / Shears -> Cycle Hairstyle
        else if (itemId.contains("comb") || item == Items.SHEARS) {
            data.setHairIndex(data.getHairIndex() + 1);
            data.setCustomHair(null);
            data.setCustomized(true);
            try {
                net.conczin.mca.resources.HairStyleList hsl = net.conczin.mca.resources.HairStyleList.getInstance();
                if (hsl != null) {
                    net.conczin.mca.entity.ai.relationship.Gender mcaGender = data.isFemale()
                            ? net.conczin.mca.entity.ai.relationship.Gender.FEMALE
                            : net.conczin.mca.entity.ai.relationship.Gender.MALE;
                    java.util.List<net.conczin.mca.resources.data.skin.HairStyle> styles = hsl.getStyles(mcaGender);
                    if (styles != null && !styles.isEmpty()) {
                        net.conczin.mca.resources.data.skin.HairStyle next = styles.get(Math.abs(data.getHairIndex()) % styles.size());
                        data.setHairStyle(next.getIdentifier());
                        if (citizen instanceof net.conczin.mca.entity.VillagerLike<?> vl) {
                            vl.setHairStyle(next);
                        }
                    }
                }
            } catch (Exception ignored) {
            }
            if (citizen instanceof net.conczin.mca.entity.VillagerLike<?> vl) {
                String genderDir = data.isFemale() ? "female" : "male";
                vl.setHair("mca:skins/hair/" + genderDir + "/" + (data.getHairIndex() % 40) + ".png");
            }
            modified = true;

            playEffect(citizen, SoundEvents.SHEEP_SHEAR, ParticleTypes.CRIT);
            player.displayClientMessage(Component.literal("Hairstyle: #" + (data.getHairIndex() + 1)), true);
        }
        // 9. Needle & Thread -> Open MCA Wardrobe GUI / Shift-click to toggle Clothing Lock
        else if (itemId.contains("needle") || itemId.contains("sewing")) {
            if (player.isShiftKeyDown()) {
                boolean locked = !data.isClothingLocked();
                data.setClothingLocked(locked);
                if (citizen instanceof net.conczin.mca.entity.VillagerLike<?> vl) {
                    vl.setClothingLocked(locked);
                }
                modified = true;
                playEffect(citizen, SoundEvents.UI_BUTTON_CLICK.value(), ParticleTypes.ENCHANT);
                player.displayClientMessage(Component.literal(locked ? "§aClothing locked! (Will not change with jobs)" : "§eClothing unlocked! (Follows job uniforms)"), true);
            } else {
                if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
                    net.conczin.mca.network.Network.sendToPlayer(
                            new net.conczin.mca.network.s2c.OpenGuiRequest(net.conczin.mca.network.s2c.OpenGuiRequest.Type.NEEDLE_AND_THREAD, citizen),
                            sp
                    );
                }
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
                return;
            }
        }
        // 10. Potion of Femininity -> Set Female
        else if (itemId.contains("potion_of_femininity") || itemId.contains("feminine")) {
            citizen.setFemale(true);
            if (citizen.getCitizenData() != null) {
                citizen.getCitizenData().setGender(true);
            }
            if (citizen instanceof net.conczin.mca.entity.VillagerLike<?> vl && vl.getGenetics() != null) {
                vl.getGenetics().setGender(net.conczin.mca.entity.ai.relationship.Gender.FEMALE);
            }
            data.setFemale(true);
            data.setCustomized(true);
            modified = true;

            if (!player.isCreative()) {
                held.shrink(1);
                player.getInventory().add(new ItemStack(Items.GLASS_BOTTLE));
            }

            playEffect(citizen, SoundEvents.BREWING_STAND_BREW, ParticleTypes.HEART);
            player.displayClientMessage(Component.translatable("message.mcaminecolonies.gender_female"), true);
        }
        // 11. Potion of Masculinity -> Set Male
        else if (itemId.contains("potion_of_masculinity") || itemId.contains("masculine")) {
            citizen.setFemale(false);
            if (citizen.getCitizenData() != null) {
                citizen.getCitizenData().setGender(false);
            }
            if (citizen instanceof net.conczin.mca.entity.VillagerLike<?> vl && vl.getGenetics() != null) {
                vl.getGenetics().setGender(net.conczin.mca.entity.ai.relationship.Gender.MALE);
            }
            data.setFemale(false);
            data.setCustomized(true);
            modified = true;

            if (!player.isCreative()) {
                held.shrink(1);
                player.getInventory().add(new ItemStack(Items.GLASS_BOTTLE));
            }

            playEffect(citizen, SoundEvents.BREWING_STAND_BREW, ParticleTypes.HEART);
            player.displayClientMessage(Component.translatable("message.mcaminecolonies.gender_male"), true);
        }
        // 12. Food for growth (Golden Apple, Cake, Apple, Cookie) when citizen is a child
        else if (citizen.isBaby() && (
                item == Items.GOLDEN_APPLE || item == Items.ENCHANTED_GOLDEN_APPLE ||
                item == Items.CAKE || item == Items.APPLE || item == Items.COOKIE || itemId.contains("baby_food")
        )) {
            int growthBonus = (item == Items.GOLDEN_APPLE || item == Items.ENCHANTED_GOLDEN_APPLE) ? 6000 : 2000;
            data.addAge(growthBonus);
            modified = true;

            if (!player.isCreative()) {
                held.shrink(1);
            }

            playEffect(citizen, SoundEvents.GENERIC_EAT, ParticleTypes.HAPPY_VILLAGER);

            if (data.getAge() >= CitizenAgeState.ADULT.getMinAge()) {
                citizen.setIsChild(false);
                citizen.getEntityData().set(AbstractEntityCitizen.DATA_IS_CHILD, false);
                if (citizen.getCitizenData() != null) {
                    citizen.getCitizenData().setIsChild(false);
                }
                if (citizen instanceof net.conczin.mca.entity.VillagerLike<?> vl) {
                    vl.setTrackedValue(net.conczin.mca.entity.VillagerLike.AGE_STATE, net.conczin.mca.entity.ai.relationship.AgeState.ADULT);
                }
                data.setAge(CitizenAgeState.ADULT.getMinAge());
                citizen.refreshDimensions();
                player.displayClientMessage(Component.literal("§aThe child has fully grown into an adult citizen!"), true);
            } else {
                CitizenAgeState newState = data.getAgeState(citizen.isBaby());
                if (citizen instanceof net.conczin.mca.entity.VillagerLike<?> vl) {
                    net.conczin.mca.entity.ai.relationship.AgeState mcaStage = switch (newState) {
                        case BABY -> net.conczin.mca.entity.ai.relationship.AgeState.BABY;
                        case TODDLER -> net.conczin.mca.entity.ai.relationship.AgeState.TODDLER;
                        case CHILD -> net.conczin.mca.entity.ai.relationship.AgeState.CHILD;
                        case TEEN -> net.conczin.mca.entity.ai.relationship.AgeState.TEEN;
                        case ADULT -> net.conczin.mca.entity.ai.relationship.AgeState.ADULT;
                    };
                    vl.setTrackedValue(net.conczin.mca.entity.VillagerLike.AGE_STATE, mcaStage);
                }
                citizen.refreshDimensions();
                player.displayClientMessage(Component.literal("§eGrowth accelerated! Current stage: " + newState.getDisplayName()), true);
            }
        }

        if (modified) {
            CitizenMCAManager.saveData(citizen, data);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
        }
    }

    private static void playEffect(AbstractEntityCitizen citizen, net.minecraft.sounds.SoundEvent sound, net.minecraft.core.particles.ParticleOptions particle) {
        if (citizen.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, citizen.getX(), citizen.getY(), citizen.getZ(),
                    sound, SoundSource.PLAYERS, 1.0F, 1.0F);
            serverLevel.sendParticles(particle,
                    citizen.getX(), citizen.getY() + 1.0, citizen.getZ(),
                    8, 0.3, 0.3, 0.3, 0.05);
        }
    }

    private static int getDyeRgb(DyeColor color) {
        return switch (color) {
            case WHITE -> 0xFFF0F0F0;
            case ORANGE -> 0xFFD87F33;
            case MAGENTA -> 0xFFB24CD8;
            case LIGHT_BLUE -> 0xFF6689D3;
            case YELLOW -> 0xFFE6C280; // Blonde
            case LIME -> 0xFF7FCC19;
            case PINK -> 0xFFF27FA5;
            case GRAY -> 0xFF4D4D4D;
            case LIGHT_GRAY -> 0xFF9E8774;
            case CYAN -> 0xFF169C9C;
            case PURPLE -> 0xFF7B2FBE;
            case BLUE -> 0xFF2C42A5;
            case BROWN -> 0xFF593A22;
            case GREEN -> 0xFF3B5919;
            case RED -> 0xFFB04A26; // Ginger / Auburn
            case BLACK -> 0xFF1E1B1B;
        };
    }
}
