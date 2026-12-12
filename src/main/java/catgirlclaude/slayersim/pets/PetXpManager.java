package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.stats.SkillLevelUpNotifier;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatPipeline;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.List;
import java.util.Optional;

/**
 * Distributes Pet XP to the active pet and Exp Share pets using 0.28 Pet Growth scaling,
 * notifies on pet level-ups (including Golden Dragon hatching), and awards Taming Skill XP.
 */
public final class PetXpManager {

    private PetXpManager() {
    }

    public static void awardPetXp(ServerPlayer player, SkillType sourceSkill, double rawSkillXp) {
        if (player == null || rawSkillXp <= 0.0 || !PetLeveling.isPetLevelableSkill(sourceSkill)) {
            return;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        double playerPetGrowth = StatPipeline.getStats(player).get(Stat.PET_GROWTH);
        int tamingLevel = profile.getSkillLevel(SkillType.TAMING);

        double totalPetXpGranted = 0.0;
        double activeSkillXpBasis = 0.0;

        // 1. Active pet
        Optional<PetStorage.PetRecord> activeOpt = storage.getActivePet();
        if (activeOpt.isPresent()) {
            PetStorage.PetRecord active = activeOpt.get();
            PetType type = PetRegistry.get(active.petTypeId());
            if (type != null) {
                double itemSkillGrowth = getHeldItemSkillGrowth(active, sourceSkill);
                double gained = PetLeveling.computePetXpGain(
                        rawSkillXp,
                        type.favoriteSkill(),
                        sourceSkill,
                        playerPetGrowth,
                        itemSkillGrowth
                );
                activeSkillXpBasis = gained;
                if (!isAtMaxLevel(type, active)) {
                    totalPetXpGranted += applyXpToPet(player, profile, storage, active, type, gained);
                }
            }
        }

        // 2. Exp Share pets (even if active pet is max level, compute share basis from active or raw)
        List<String> sharedIds = List.copyOf(storage.getExpSharePetIds());
        if (!sharedIds.isEmpty()) {
            String activeId = storage.getActivePetId().orElse("");
            double shareBasis = activeSkillXpBasis > 0.0
                    ? activeSkillXpBasis
                    : rawSkillXp * (1.0 + Math.max(0.0, playerPetGrowth) / 100.0);

            for (String sharedId : sharedIds) {
                if (sharedId.equals(activeId)) {
                    continue;
                }
                Optional<PetStorage.PetRecord> sharedOpt = storage.findPet(sharedId);
                if (sharedOpt.isEmpty()) {
                    continue;
                }
                PetStorage.PetRecord shared = sharedOpt.get();
                PetType type = PetRegistry.get(shared.petTypeId());
                if (type == null || isAtMaxLevel(type, shared)) {
                    continue;
                }
                boolean hasExpShareItem = shared.heldItemId()
                        .map(PetItemRegistry::get)
                        .map(PetItemType::isExpShareBonus)
                        .orElse(false);
                double rate = PetLeveling.computeExpShareRate(tamingLevel, hasExpShareItem);
                double sharedGained = shareBasis * rate;
                totalPetXpGranted += applyXpToPet(player, profile, storage, shared, type, sharedGained);
            }
        }

        // 3. Award 25% of total Pet XP granted to Taming Skill
        double tamingXp = PetLeveling.computeTamingXpFromPetXp(totalPetXpGranted);
        if (tamingXp > 0.0) {
            int oldTaming = profile.getSkillLevel(SkillType.TAMING);
            profile.addSkillXp(SkillType.TAMING, tamingXp);
            int newTaming = profile.getSkillLevel(SkillType.TAMING);
            if (newTaming > oldTaming) {
                SkillLevelUpNotifier.onSkillLevelUp(player, profile, SkillType.TAMING, oldTaming, newTaming);
            }
            StatPipeline.invalidate(player.getUUID());
        }
    }

    public static double getHeldItemSkillGrowth(PetStorage.PetRecord record, SkillType sourceSkill) {
        if (record == null || sourceSkill == null) {
            return 0.0;
        }
        PetItemType held = record.heldItemId().map(PetItemRegistry::get).orElse(null);
        if (held != null && held.skillGrowthSkill() == sourceSkill) {
            return held.skillGrowthAmount();
        }
        return 0.0;
    }

    private static boolean isAtMaxLevel(PetType type, PetStorage.PetRecord record) {
        Rarity baseRarity = Optional.ofNullable(Rarity.fromName(record.rarity())).orElse(type.lowestRarity());
        return PetLeveling.isMaxLevel(type, baseRarity, record.xp());
    }

    private static double applyXpToPet(
            ServerPlayer player,
            SkyblockProfile profile,
            PetStorage storage,
            PetStorage.PetRecord record,
            PetType type,
            double gainedXp
    ) {
        if (gainedXp <= 0.0) {
            return 0.0;
        }
        Rarity baseRarity = Optional.ofNullable(Rarity.fromName(record.rarity())).orElse(type.lowestRarity());
        Rarity effectiveRarity = PetStatCalculator.computeEffectiveRarity(record);
        int oldLevel = PetLeveling.getLevelForXp(type, baseRarity, record.xp());
        double newXp = record.xp() + gainedXp;
        int newLevel = PetLeveling.getLevelForXp(type, baseRarity, newXp);

        storage.addOrReplacePet(record.withXp(newXp));
        profile.markDirty();

        if (newLevel > oldLevel) {
            StatPipeline.invalidate(player.getUUID());
            player.level().playSound(
                    null,
                    player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS,
                    0.7f, 1.4f
            );
            player.sendSystemMessage(Component.literal("Your ")
                    .withStyle(ChatFormatting.GREEN)
                    .append(Component.literal(type.displayName()).withStyle(effectiveRarity.getColor()))
                    .append(Component.literal(" leveled up to level ").withStyle(ChatFormatting.GREEN))
                    .append(Component.literal(Integer.toString(newLevel)).withStyle(ChatFormatting.BLUE))
                    .append(Component.literal("!").withStyle(ChatFormatting.GREEN)));
            if ("GOLDEN_DRAGON".equals(type.id()) && oldLevel <= 100 && newLevel >= 101) {
                player.sendSystemMessage(Component.literal("Your ")
                        .withStyle(ChatFormatting.GOLD)
                        .append(Component.literal("Golden Dragon Egg").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                        .append(Component.literal(" hatched!").withStyle(ChatFormatting.GOLD)));
            }
        }
        return gainedXp;
    }
}
