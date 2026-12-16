package catgirlclaude.slayersim.data;

import catgirlclaude.slayersim.collection.CollectionDef;
import catgirlclaude.slayersim.collection.CollectionRegistry;
import catgirlclaude.slayersim.items.DungeonFloor;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.SkyblockPotionEffect;
import catgirlclaude.slayersim.world.IslandId;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Persistent per-player SkyBlock profile stored in the Overworld's {@code SavedDataStorage}.
 */
public final class SkyblockProfile {

    private record SkyblockLevelMeta(
            int bonusXp,
            boolean showLevelsInChat,
            String selectedEmblem,
            long godPotionTicks,
            List<String> disabledPotionEffects
    ) {
        static final MapCodec<SkyblockLevelMeta> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.INT.optionalFieldOf("bonus_skyblock_xp", 0).forGetter(SkyblockLevelMeta::bonusXp),
                Codec.BOOL.optionalFieldOf("show_sb_level_in_chat", true).forGetter(SkyblockLevelMeta::showLevelsInChat),
                Codec.STRING.optionalFieldOf("selected_emblem", "none").forGetter(SkyblockLevelMeta::selectedEmblem),
                Codec.LONG.optionalFieldOf("god_potion_ticks", 0L).forGetter(SkyblockLevelMeta::godPotionTicks),
                Codec.STRING.listOf().optionalFieldOf("disabled_potion_effects", List.of()).forGetter(SkyblockLevelMeta::disabledPotionEffects)
        ).apply(instance, SkyblockLevelMeta::new));
    }

    private record ProfileMeta(
            String profileId,
            String profileName,
            String profileModeId,
            long createdAtMillis,
            ProfileInventorySnapshot inventorySnapshot
    ) {
        static final MapCodec<ProfileMeta> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.STRING.optionalFieldOf("profile_id", "").forGetter(ProfileMeta::profileId),
                Codec.STRING.optionalFieldOf("profile_name", "").forGetter(ProfileMeta::profileName),
                Codec.STRING.optionalFieldOf("profile_mode", ProfileMode.CLASSIC.getId()).forGetter(ProfileMeta::profileModeId),
                Codec.LONG.optionalFieldOf("created_at_millis", 0L).forGetter(ProfileMeta::createdAtMillis),
                ProfileInventorySnapshot.CODEC.optionalFieldOf("inventory_snapshot", ProfileInventorySnapshot.empty())
                        .forGetter(ProfileMeta::inventorySnapshot)
        ).apply(instance, ProfileMeta::new));
    }

    public static final Codec<SkyblockProfile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.optionalFieldOf("combat_xp", 0.0).forGetter(SkyblockProfile::getCombatXp),
            Codec.unboundedMap(SkillType.CODEC, Codec.DOUBLE).optionalFieldOf("skill_xp", Map.of()).forGetter(SkyblockProfile::getSkillXpMap),
            Codec.unboundedMap(SlayerType.CODEC, Codec.LONG).optionalFieldOf("slayer_xp", Map.of()).forGetter(SkyblockProfile::getSlayerXpMap),
            Codec.DOUBLE.optionalFieldOf("purse", 0.0).forGetter(SkyblockProfile::getPurse),
            Codec.INT.optionalFieldOf("soulflow", 1000).forGetter(SkyblockProfile::getSoulflow),
            PetStorage.CODEC.optionalFieldOf("pets", PetStorage.empty()).forGetter(SkyblockProfile::getPetStorage),
            AccessoryBag.CODEC.optionalFieldOf("accessory_bag", AccessoryBag.empty()).forGetter(SkyblockProfile::getAccessoryBag),
            EquipmentStorage.CODEC.optionalFieldOf("equipment", EquipmentStorage.empty()).forGetter(SkyblockProfile::getEquipmentStorage),
            LoadoutStorage.CODEC.optionalFieldOf("loadouts", LoadoutStorage.empty()).forGetter(SkyblockProfile::getLoadoutStorage),
            QuiverStorage.CODEC.optionalFieldOf("quiver", QuiverStorage.empty()).forGetter(SkyblockProfile::getQuiverStorage),
            Codec.BOOL.optionalFieldOf("sandbox_mode", true).forGetter(SkyblockProfile::isSandboxMode),
            Codec.BOOL.optionalFieldOf("verbose_combat", false).forGetter(SkyblockProfile::isVerboseCombat),
            Codec.BOOL.optionalFieldOf("free_hex", true).forGetter(SkyblockProfile::isFreeHexMode),
            Codec.BOOL.optionalFieldOf("has_joined_skyblock", false).forGetter(SkyblockProfile::hasJoinedSkyblock),
            Codec.STRING.optionalFieldOf("last_island", IslandId.PRIVATE_ISLAND.getId()).forGetter(SkyblockProfile::getLastIslandId),
            Codec.mapPair(
                    CollectionStorage.CODEC.optionalFieldOf("collections", CollectionStorage.empty()),
                    Codec.mapPair(
                            Codec.STRING.listOf().optionalFieldOf("completed_dungeon_floors", List.of()),
                            Codec.mapPair(
                                    SkyblockLevelMeta.MAP_CODEC,
                                    Codec.mapPair(
                                            SlayerStorage.CODEC.optionalFieldOf("slayer_data", SlayerStorage.empty()),
                                            Codec.mapPair(
                                                    SackStorage.CODEC.optionalFieldOf("sacks", SackStorage.empty()),
                                                    Codec.mapPair(
                                                            StashStorage.CODEC.optionalFieldOf("stash", StashStorage.empty()),
                                                            ProfileMeta.MAP_CODEC
                                                    )
                                            )
                                    )
                            )
                    )
            ).forGetter(p -> Pair.of(
                    p.getCollectionStorage(),
                    Pair.of(
                            p.getCompletedDungeonFloorCodes(),
                            Pair.of(
                                    p.getSkyblockLevelMeta(),
                                    Pair.of(
                                            p.getSlayerStorage(),
                                            Pair.of(
                                                    p.getSackStorage(),
                                                    Pair.of(p.getStashStorage(), p.getProfileMeta())
                                            )
                                    )
                            )
                    )
            ))
    ).apply(instance, (combatXp, skillXp, slayerXp, purse, soulflow, petStorage, accessoryBag,
            equipmentStorage, loadoutStorage, quiverStorage, sandboxMode, verboseCombat,
            freeHexMode, hasJoinedSkyblock, lastIslandId, colFloorsAndMeta) -> {
        var lvlMeta = colFloorsAndMeta.getSecond().getSecond().getFirst();
        var slayerSacksStashProfile = colFloorsAndMeta.getSecond().getSecond().getSecond();
        var sacksStashProfile = slayerSacksStashProfile.getSecond();
        var stashAndProfileMeta = sacksStashProfile.getSecond();
        var profileMeta = stashAndProfileMeta.getSecond();
        return new SkyblockProfile(
                combatXp, skillXp, slayerXp, purse, soulflow, petStorage, accessoryBag,
                equipmentStorage, loadoutStorage, quiverStorage, sandboxMode, verboseCombat,
                freeHexMode, hasJoinedSkyblock, lastIslandId,
                colFloorsAndMeta.getFirst(),
                colFloorsAndMeta.getSecond().getFirst(),
                lvlMeta.bonusXp(),
                lvlMeta.showLevelsInChat(),
                lvlMeta.selectedEmblem(),
                lvlMeta.godPotionTicks(),
                slayerSacksStashProfile.getFirst(),
                sacksStashProfile.getFirst(),
                stashAndProfileMeta.getFirst(),
                lvlMeta.disabledPotionEffects(),
                profileMeta.profileId(),
                profileMeta.profileName(),
                ProfileMode.fromId(profileMeta.profileModeId()),
                profileMeta.createdAtMillis(),
                profileMeta.inventorySnapshot()
        );
    }));

    private double combatXp;
    private final EnumMap<SkillType, Double> skillXp;
    private final EnumMap<SlayerType, Long> slayerXp;
    private double purse;
    private int soulflow;
    private final PetStorage petStorage;
    private final AccessoryBag accessoryBag;
    private final EquipmentStorage equipmentStorage;
    private final LoadoutStorage loadoutStorage;
    private final QuiverStorage quiverStorage;
    private boolean sandboxMode;
    private boolean verboseCombat;
    private boolean freeHexMode;
    private boolean hasJoinedSkyblock;
    private String lastIslandId;
    private final CollectionStorage collectionStorage;
    private final EnumSet<DungeonFloor> completedDungeonFloors;
    private int bonusSkyblockXp;
    private boolean showSkyblockLevelsInChat;
    private String selectedEmblem;
    private final SlayerStorage slayerStorage;
    private final SackStorage sackStorage;
    private final StashStorage stashStorage;
    private long godPotionRemainingTicks;
    private final EnumSet<SkyblockPotionEffect> disabledPotionEffects;
    private final String profileId;
    private String profileName;
    private ProfileMode profileMode;
    private long createdAtMillis;
    private ProfileInventorySnapshot inventorySnapshot;
    private transient long requirementVersion = 1L;
    private transient Runnable dirtyCallback;

    public SkyblockProfile(
            double combatXp,
            Map<SkillType, Double> skillXp,
            Map<SlayerType, Long> slayerXp,
            double purse,
            int soulflow,
            PetStorage petStorage,
            AccessoryBag accessoryBag,
            EquipmentStorage equipmentStorage,
            LoadoutStorage loadoutStorage,
            QuiverStorage quiverStorage,
            boolean sandboxMode,
            boolean verboseCombat,
            boolean freeHexMode,
            boolean hasJoinedSkyblock,
            String lastIslandId,
            CollectionStorage collectionStorage
    ) {
        this(
                combatXp,
                skillXp,
                slayerXp,
                purse,
                soulflow,
                petStorage,
                accessoryBag,
                equipmentStorage,
                loadoutStorage,
                quiverStorage,
                sandboxMode,
                verboseCombat,
                freeHexMode,
                hasJoinedSkyblock,
                lastIslandId,
                collectionStorage,
                List.of()
        );
    }

    public SkyblockProfile(
            double combatXp,
            Map<SkillType, Double> skillXp,
            Map<SlayerType, Long> slayerXp,
            double purse,
            int soulflow,
            PetStorage petStorage,
            AccessoryBag accessoryBag,
            EquipmentStorage equipmentStorage,
            LoadoutStorage loadoutStorage,
            QuiverStorage quiverStorage,
            boolean sandboxMode,
            boolean verboseCombat,
            boolean freeHexMode,
            boolean hasJoinedSkyblock,
            String lastIslandId,
            CollectionStorage collectionStorage,
            List<String> completedDungeonFloorCodes
    ) {
        this(
                combatXp,
                skillXp,
                slayerXp,
                purse,
                soulflow,
                petStorage,
                accessoryBag,
                equipmentStorage,
                loadoutStorage,
                quiverStorage,
                sandboxMode,
                verboseCombat,
                freeHexMode,
                hasJoinedSkyblock,
                lastIslandId,
                collectionStorage,
                completedDungeonFloorCodes,
                0,
                true,
                "none"
        );
    }

    public SkyblockProfile(
            double combatXp,
            Map<SkillType, Double> skillXp,
            Map<SlayerType, Long> slayerXp,
            double purse,
            int soulflow,
            PetStorage petStorage,
            AccessoryBag accessoryBag,
            EquipmentStorage equipmentStorage,
            LoadoutStorage loadoutStorage,
            QuiverStorage quiverStorage,
            boolean sandboxMode,
            boolean verboseCombat,
            boolean freeHexMode,
            boolean hasJoinedSkyblock,
            String lastIslandId,
            CollectionStorage collectionStorage,
            List<String> completedDungeonFloorCodes,
            int bonusSkyblockXp,
            boolean showSkyblockLevelsInChat,
            String selectedEmblem
    ) {
        this(
                combatXp,
                skillXp,
                slayerXp,
                purse,
                soulflow,
                petStorage,
                accessoryBag,
                equipmentStorage,
                loadoutStorage,
                quiverStorage,
                sandboxMode,
                verboseCombat,
                freeHexMode,
                hasJoinedSkyblock,
                lastIslandId,
                collectionStorage,
                completedDungeonFloorCodes,
                bonusSkyblockXp,
                showSkyblockLevelsInChat,
                selectedEmblem,
                SlayerStorage.empty()
        );
    }

    public SkyblockProfile(
            double combatXp,
            Map<SkillType, Double> skillXp,
            Map<SlayerType, Long> slayerXp,
            double purse,
            int soulflow,
            PetStorage petStorage,
            AccessoryBag accessoryBag,
            EquipmentStorage equipmentStorage,
            LoadoutStorage loadoutStorage,
            QuiverStorage quiverStorage,
            boolean sandboxMode,
            boolean verboseCombat,
            boolean freeHexMode,
            boolean hasJoinedSkyblock,
            String lastIslandId,
            CollectionStorage collectionStorage,
            List<String> completedDungeonFloorCodes,
            int bonusSkyblockXp,
            boolean showSkyblockLevelsInChat,
            String selectedEmblem,
            SlayerStorage slayerStorage
    ) {
        this(
                combatXp,
                skillXp,
                slayerXp,
                purse,
                soulflow,
                petStorage,
                accessoryBag,
                equipmentStorage,
                loadoutStorage,
                quiverStorage,
                sandboxMode,
                verboseCombat,
                freeHexMode,
                hasJoinedSkyblock,
                lastIslandId,
                collectionStorage,
                completedDungeonFloorCodes,
                bonusSkyblockXp,
                showSkyblockLevelsInChat,
                selectedEmblem,
                slayerStorage,
                SackStorage.empty()
        );
    }

    public SkyblockProfile(
            double combatXp,
            Map<SkillType, Double> skillXp,
            Map<SlayerType, Long> slayerXp,
            double purse,
            int soulflow,
            PetStorage petStorage,
            AccessoryBag accessoryBag,
            EquipmentStorage equipmentStorage,
            LoadoutStorage loadoutStorage,
            QuiverStorage quiverStorage,
            boolean sandboxMode,
            boolean verboseCombat,
            boolean freeHexMode,
            boolean hasJoinedSkyblock,
            String lastIslandId,
            CollectionStorage collectionStorage,
            List<String> completedDungeonFloorCodes,
            int bonusSkyblockXp,
            boolean showSkyblockLevelsInChat,
            String selectedEmblem,
            SlayerStorage slayerStorage,
            SackStorage sackStorage
    ) {
        this(
                combatXp,
                skillXp,
                slayerXp,
                purse,
                soulflow,
                petStorage,
                accessoryBag,
                equipmentStorage,
                loadoutStorage,
                quiverStorage,
                sandboxMode,
                verboseCombat,
                freeHexMode,
                hasJoinedSkyblock,
                lastIslandId,
                collectionStorage,
                completedDungeonFloorCodes,
                bonusSkyblockXp,
                showSkyblockLevelsInChat,
                selectedEmblem,
                0L,
                slayerStorage,
                sackStorage,
                StashStorage.empty()
        );
    }

    public SkyblockProfile(
            double combatXp,
            Map<SkillType, Double> skillXp,
            Map<SlayerType, Long> slayerXp,
            double purse,
            int soulflow,
            PetStorage petStorage,
            AccessoryBag accessoryBag,
            EquipmentStorage equipmentStorage,
            LoadoutStorage loadoutStorage,
            QuiverStorage quiverStorage,
            boolean sandboxMode,
            boolean verboseCombat,
            boolean freeHexMode,
            boolean hasJoinedSkyblock,
            String lastIslandId,
            CollectionStorage collectionStorage,
            List<String> completedDungeonFloorCodes,
            int bonusSkyblockXp,
            boolean showSkyblockLevelsInChat,
            String selectedEmblem,
            long godPotionRemainingTicks,
            SlayerStorage slayerStorage,
            SackStorage sackStorage,
            StashStorage stashStorage
    ) {
        this(
                combatXp,
                skillXp,
                slayerXp,
                purse,
                soulflow,
                petStorage,
                accessoryBag,
                equipmentStorage,
                loadoutStorage,
                quiverStorage,
                sandboxMode,
                verboseCombat,
                freeHexMode,
                hasJoinedSkyblock,
                lastIslandId,
                collectionStorage,
                completedDungeonFloorCodes,
                bonusSkyblockXp,
                showSkyblockLevelsInChat,
                selectedEmblem,
                godPotionRemainingTicks,
                slayerStorage,
                sackStorage,
                stashStorage,
                List.of()
        );
    }

    public SkyblockProfile(
            double combatXp,
            Map<SkillType, Double> skillXp,
            Map<SlayerType, Long> slayerXp,
            double purse,
            int soulflow,
            PetStorage petStorage,
            AccessoryBag accessoryBag,
            EquipmentStorage equipmentStorage,
            LoadoutStorage loadoutStorage,
            QuiverStorage quiverStorage,
            boolean sandboxMode,
            boolean verboseCombat,
            boolean freeHexMode,
            boolean hasJoinedSkyblock,
            String lastIslandId,
            CollectionStorage collectionStorage,
            List<String> completedDungeonFloorCodes,
            int bonusSkyblockXp,
            boolean showSkyblockLevelsInChat,
            String selectedEmblem,
            long godPotionRemainingTicks,
            SlayerStorage slayerStorage,
            SackStorage sackStorage,
            StashStorage stashStorage,
            List<String> disabledPotionEffectIds
    ) {
        this(
                combatXp,
                skillXp,
                slayerXp,
                purse,
                soulflow,
                petStorage,
                accessoryBag,
                equipmentStorage,
                loadoutStorage,
                quiverStorage,
                sandboxMode,
                verboseCombat,
                freeHexMode,
                hasJoinedSkyblock,
                lastIslandId,
                collectionStorage,
                completedDungeonFloorCodes,
                bonusSkyblockXp,
                showSkyblockLevelsInChat,
                selectedEmblem,
                godPotionRemainingTicks,
                slayerStorage,
                sackStorage,
                stashStorage,
                disabledPotionEffectIds,
                "",
                "",
                ProfileMode.CLASSIC,
                0L,
                ProfileInventorySnapshot.empty()
        );
    }

    public SkyblockProfile(
            double combatXp,
            Map<SkillType, Double> skillXp,
            Map<SlayerType, Long> slayerXp,
            double purse,
            int soulflow,
            PetStorage petStorage,
            AccessoryBag accessoryBag,
            EquipmentStorage equipmentStorage,
            LoadoutStorage loadoutStorage,
            QuiverStorage quiverStorage,
            boolean sandboxMode,
            boolean verboseCombat,
            boolean freeHexMode,
            boolean hasJoinedSkyblock,
            String lastIslandId,
            CollectionStorage collectionStorage,
            List<String> completedDungeonFloorCodes,
            int bonusSkyblockXp,
            boolean showSkyblockLevelsInChat,
            String selectedEmblem,
            long godPotionRemainingTicks,
            SlayerStorage slayerStorage,
            SackStorage sackStorage,
            StashStorage stashStorage,
            List<String> disabledPotionEffectIds,
            String profileId,
            String profileName,
            ProfileMode profileMode,
            long createdAtMillis,
            ProfileInventorySnapshot inventorySnapshot
    ) {
        this.combatXp = Math.max(0.0, combatXp);
        this.skillXp = new EnumMap<>(SkillType.class);
        if (skillXp != null) {
            skillXp.forEach((k, v) -> {
                if (k != null && v != null) {
                    this.skillXp.put(k, Math.max(0.0, v));
                }
            });
        }
        if (this.skillXp.containsKey(SkillType.COMBAT)) {
            this.combatXp = Math.max(this.combatXp, this.skillXp.get(SkillType.COMBAT));
        }
        if (this.combatXp > 0.0) {
            this.skillXp.put(SkillType.COMBAT, this.combatXp);
        }
        this.slayerXp = new EnumMap<>(SlayerType.class);
        if (slayerXp != null) {
            this.slayerXp.putAll(slayerXp);
        }
        this.purse = Math.max(0.0, purse);
        this.soulflow = Math.max(0, soulflow);
        this.petStorage = petStorage == null ? PetStorage.empty() : petStorage;
        this.accessoryBag = accessoryBag == null ? AccessoryBag.empty() : accessoryBag;
        this.equipmentStorage = equipmentStorage == null ? EquipmentStorage.empty() : equipmentStorage;
        this.loadoutStorage = loadoutStorage == null ? LoadoutStorage.empty() : loadoutStorage;
        this.quiverStorage = quiverStorage == null ? QuiverStorage.empty() : quiverStorage;
        this.sandboxMode = sandboxMode;
        this.verboseCombat = verboseCombat;
        this.freeHexMode = freeHexMode;
        this.hasJoinedSkyblock = hasJoinedSkyblock;
        this.lastIslandId = (lastIslandId == null || lastIslandId.isBlank())
                ? IslandId.PRIVATE_ISLAND.getId()
                : lastIslandId;
        this.collectionStorage = collectionStorage == null ? CollectionStorage.empty() : collectionStorage;
        this.completedDungeonFloors = EnumSet.noneOf(DungeonFloor.class);
        if (completedDungeonFloorCodes != null) {
            for (String code : completedDungeonFloorCodes) {
                DungeonFloor floor = DungeonFloor.fromCode(code);
                if (floor != null) {
                    this.completedDungeonFloors.add(floor);
                }
            }
        }
        this.bonusSkyblockXp = Math.max(0, bonusSkyblockXp);
        this.showSkyblockLevelsInChat = showSkyblockLevelsInChat;
        this.selectedEmblem = (selectedEmblem == null || selectedEmblem.isBlank()) ? "none" : selectedEmblem;
        this.godPotionRemainingTicks = Math.max(0L, godPotionRemainingTicks);
        this.slayerStorage = slayerStorage == null ? SlayerStorage.empty() : slayerStorage;
        this.sackStorage = sackStorage == null ? SackStorage.empty() : sackStorage;
        this.stashStorage = stashStorage == null ? StashStorage.empty() : stashStorage;
        this.disabledPotionEffects = EnumSet.noneOf(SkyblockPotionEffect.class);
        if (disabledPotionEffectIds != null) {
            for (String effectId : disabledPotionEffectIds) {
                SkyblockPotionEffect parsed = SkyblockPotionEffect.fromId(effectId);
                if (parsed != null) {
                    this.disabledPotionEffects.add(parsed);
                }
            }
        }
        this.profileId = (profileId == null || profileId.isBlank()) ? UUID.randomUUID().toString() : profileId;
        this.profileName = profileName == null ? "" : profileName.trim();
        this.profileMode = profileMode == null ? ProfileMode.CLASSIC : profileMode;
        this.createdAtMillis = createdAtMillis > 0L ? createdAtMillis : System.currentTimeMillis();
        this.inventorySnapshot = inventorySnapshot == null ? ProfileInventorySnapshot.empty() : inventorySnapshot;
    }

    public static SkyblockProfile createDefault() {
        return createNew("", ProfileMode.CLASSIC, System.currentTimeMillis());
    }

    public static SkyblockProfile createNew(String profileName, ProfileMode mode, long createdAtMillis) {
        ProfileMode resolvedMode = mode == null ? ProfileMode.CLASSIC : mode;
        boolean classicDefaults = resolvedMode == ProfileMode.CLASSIC;
        return new SkyblockProfile(
                0.0,
                Map.of(),
                Map.of(),
                0.0,
                1000,
                PetStorage.empty(),
                AccessoryBag.empty(),
                EquipmentStorage.empty(),
                LoadoutStorage.empty(),
                QuiverStorage.empty(),
                classicDefaults,
                false,
                classicDefaults,
                false,
                IslandId.PRIVATE_ISLAND.getId(),
                CollectionStorage.empty(),
                List.of(),
                0,
                true,
                "none",
                0L,
                SlayerStorage.empty(),
                SackStorage.empty(),
                StashStorage.empty(),
                List.of(),
                UUID.randomUUID().toString(),
                profileName == null ? "" : profileName.trim(),
                resolvedMode,
                createdAtMillis > 0L ? createdAtMillis : System.currentTimeMillis(),
                ProfileInventorySnapshot.empty()
        );
    }

    void attachDirtyCallback(Runnable callback) {
        this.dirtyCallback = callback;
    }

    public void markDirty() {
        if (dirtyCallback != null) {
            dirtyCallback.run();
        }
    }

    public long getRequirementVersion() {
        return requirementVersion;
    }

    public double getCombatXp() {
        return combatXp;
    }

    public void setCombatXp(double combatXp) {
        int oldLevel = SkillType.COMBAT.getLevelForXp(this.combatXp);
        double clamped = Math.max(0.0, combatXp);
        this.combatXp = clamped;
        this.skillXp.put(SkillType.COMBAT, clamped);
        if (SkillType.COMBAT.getLevelForXp(clamped) != oldLevel) {
            requirementVersion++;
        }
        markDirty();
    }

    public void addCombatXp(double amount) {
        if (amount > 0.0) {
            int oldLevel = SkillType.COMBAT.getLevelForXp(this.combatXp);
            this.combatXp += amount;
            this.skillXp.put(SkillType.COMBAT, this.combatXp);
            if (SkillType.COMBAT.getLevelForXp(this.combatXp) != oldLevel) {
                requirementVersion++;
            }
            markDirty();
        }
    }

    public Map<SkillType, Double> getSkillXpMap() {
        return skillXp;
    }

    public double getSkillXp(SkillType skill) {
        if (skill == null) {
            return 0.0;
        }
        if (skill == SkillType.COMBAT) {
            return combatXp;
        }
        return skillXp.getOrDefault(skill, 0.0);
    }

    public void setSkillXp(SkillType skill, double xp) {
        if (skill == null) {
            return;
        }
        int oldLevel = getSkillLevel(skill);
        double clamped = Math.max(0.0, xp);
        skillXp.put(skill, clamped);
        if (skill == SkillType.COMBAT) {
            this.combatXp = clamped;
        }
        if (getSkillLevel(skill) != oldLevel) {
            requirementVersion++;
        }
        markDirty();
    }

    public void addSkillXp(SkillType skill, double delta) {
        if (skill != null && delta > 0.0) {
            setSkillXp(skill, getSkillXp(skill) + delta);
        }
    }

    public int getSkillLevel(SkillType skill) {
        return skill == null ? 0 : skill.getLevelForXp(getSkillXp(skill));
    }

    public Map<SlayerType, Long> getSlayerXpMap() {
        return slayerXp;
    }

    public long getSlayerXp(SlayerType type) {
        return slayerXp.getOrDefault(type, 0L);
    }

    public void setSlayerXp(SlayerType type, long xp) {
        int oldLevel = getSlayerLevel(type);
        slayerXp.put(type, Math.max(0L, xp));
        if (getSlayerLevel(type) != oldLevel) {
            requirementVersion++;
        }
        markDirty();
    }

    public void addSlayerXp(SlayerType type, long delta) {
        if (delta > 0L) {
            int oldLevel = getSlayerLevel(type);
            slayerXp.put(type, getSlayerXp(type) + delta);
            if (getSlayerLevel(type) != oldLevel) {
                requirementVersion++;
            }
            markDirty();
        }
    }

    public int getSlayerLevel(SlayerType type) {
        return type.getLevelForXp(getSlayerXp(type));
    }

    public double getPurse() {
        return purse;
    }

    public void setPurse(double purse) {
        this.purse = Math.max(0.0, purse);
        markDirty();
    }

    public void addPurse(double delta) {
        this.purse = Math.max(0.0, this.purse + delta);
        markDirty();
    }

    public int getSoulflow() {
        return soulflow;
    }

    public void setSoulflow(int soulflow) {
        this.soulflow = Math.max(0, soulflow);
        markDirty();
    }

    public PetStorage getPetStorage() {
        return petStorage;
    }

    public AccessoryBag getAccessoryBag() {
        return accessoryBag;
    }

    public EquipmentStorage getEquipmentStorage() {
        return equipmentStorage;
    }

    public LoadoutStorage getLoadoutStorage() {
        return loadoutStorage;
    }

    public QuiverStorage getQuiverStorage() {
        return quiverStorage;
    }

    public boolean isSandboxMode() {
        return sandboxMode;
    }

    public void setSandboxMode(boolean sandboxMode) {
        this.sandboxMode = sandboxMode;
        markDirty();
    }

    public boolean isVerboseCombat() {
        return verboseCombat;
    }

    public void setVerboseCombat(boolean verboseCombat) {
        this.verboseCombat = verboseCombat;
        markDirty();
    }

    public boolean isFreeHexMode() {
        return freeHexMode;
    }

    public void setFreeHexMode(boolean freeHexMode) {
        this.freeHexMode = freeHexMode;
        markDirty();
    }

    public boolean hasJoinedSkyblock() {
        return hasJoinedSkyblock;
    }

    public void setHasJoinedSkyblock(boolean hasJoinedSkyblock) {
        this.hasJoinedSkyblock = hasJoinedSkyblock;
        markDirty();
    }

    public String getLastIslandId() {
        return lastIslandId;
    }

    public void setLastIslandId(String lastIslandId) {
        if (lastIslandId != null && !lastIslandId.isBlank()) {
            this.lastIslandId = lastIslandId;
            markDirty();
        }
    }

    public CollectionStorage getCollectionStorage() {
        return collectionStorage;
    }

    public long getCollectionAmount(String collectionId) {
        return collectionStorage.getAmount(collectionId);
    }

    public void setCollectionAmount(String collectionId, long amount) {
        long oldAmount = collectionStorage.getAmount(collectionId);
        collectionStorage.setAmount(collectionId, amount);
        long newAmount = collectionStorage.getAmount(collectionId);
        bumpVersionIfCollectionTierChanged(collectionId, oldAmount, newAmount);
        markDirty();
    }

    public void addCollectionAmount(String collectionId, long delta) {
        if (delta > 0L) {
            long oldAmount = collectionStorage.getAmount(collectionId);
            collectionStorage.addAmount(collectionId, delta);
            long newAmount = collectionStorage.getAmount(collectionId);
            bumpVersionIfCollectionTierChanged(collectionId, oldAmount, newAmount);
            markDirty();
        }
    }

    private void bumpVersionIfCollectionTierChanged(String collectionId, long oldAmount, long newAmount) {
        if (oldAmount == newAmount) {
            return;
        }
        CollectionRegistry.loadDefaults();
        CollectionDef def = CollectionRegistry.get(collectionId);
        if (def == null || def.getTierForAmount(oldAmount) != def.getTierForAmount(newAmount)) {
            requirementVersion++;
        }
    }

    public boolean isAdvancedSupercraft() {
        return collectionStorage.isAdvancedSupercraft();
    }

    public void setAdvancedSupercraft(boolean advancedSupercraft) {
        collectionStorage.setAdvancedSupercraft(advancedSupercraft);
        markDirty();
    }

    public Set<DungeonFloor> getCompletedDungeonFloors() {
        return Collections.unmodifiableSet(completedDungeonFloors);
    }

    public List<String> getCompletedDungeonFloorCodes() {
        List<String> codes = new ArrayList<>(completedDungeonFloors.size());
        for (DungeonFloor floor : completedDungeonFloors) {
            codes.add(floor.getCode());
        }
        return codes;
    }

    public boolean hasCompletedDungeonFloor(DungeonFloor floor) {
        return floor == null || completedDungeonFloors.contains(floor);
    }

    public void setDungeonFloorCompleted(DungeonFloor floor, boolean completed) {
        if (floor == null) {
            return;
        }
        boolean changed = completed
                ? completedDungeonFloors.add(floor)
                : completedDungeonFloors.remove(floor);
        if (changed) {
            requirementVersion++;
        }
        markDirty();
    }

    public void setHighestCompletedDungeonFloor(DungeonFloor highest) {
        EnumSet<DungeonFloor> before = EnumSet.copyOf(completedDungeonFloors);
        completedDungeonFloors.clear();
        if (highest != null) {
            for (DungeonFloor floor : DungeonFloor.values()) {
                if (floor.getTier() <= highest.getTier()) {
                    completedDungeonFloors.add(floor);
                }
            }
        }
        if (!before.equals(completedDungeonFloors)) {
            requirementVersion++;
        }
        markDirty();
    }

    private SkyblockLevelMeta getSkyblockLevelMeta() {
        return new SkyblockLevelMeta(
                bonusSkyblockXp,
                showSkyblockLevelsInChat,
                selectedEmblem,
                godPotionRemainingTicks,
                getDisabledPotionEffectIds()
        );
    }

    private ProfileMeta getProfileMeta() {
        return new ProfileMeta(
                profileId,
                profileName,
                profileMode.getId(),
                createdAtMillis,
                inventorySnapshot
        );
    }

    public String getProfileId() {
        return profileId;
    }

    public String getProfileName() {
        return (profileName == null || profileName.isBlank()) ? "Apple" : profileName;
    }

    public boolean hasAssignedProfileName() {
        return profileName != null && !profileName.isBlank();
    }

    public void setProfileName(String profileName) {
        String normalized = profileName == null ? "" : profileName.trim();
        if (!normalized.equals(this.profileName)) {
            this.profileName = normalized;
            markDirty();
        }
    }

    public ProfileMode getProfileMode() {
        return profileMode;
    }

    public void setProfileMode(ProfileMode profileMode) {
        ProfileMode resolved = profileMode == null ? ProfileMode.CLASSIC : profileMode;
        if (this.profileMode != resolved) {
            this.profileMode = resolved;
            markDirty();
        }
    }

    public long getCreatedAtMillis() {
        return createdAtMillis;
    }

    public void setCreatedAtMillis(long createdAtMillis) {
        if (createdAtMillis > 0L && this.createdAtMillis != createdAtMillis) {
            this.createdAtMillis = createdAtMillis;
            markDirty();
        }
    }

    public ProfileInventorySnapshot getInventorySnapshot() {
        return inventorySnapshot;
    }

    public void setInventorySnapshot(ProfileInventorySnapshot inventorySnapshot) {
        this.inventorySnapshot = inventorySnapshot == null ? ProfileInventorySnapshot.empty() : inventorySnapshot;
        markDirty();
    }

    public String getFormattedDisplayName() {
        return profileMode.formatDisplayPrefix() + getProfileName();
    }

    public int getBonusSkyblockXp() {
        return bonusSkyblockXp;
    }

    public void setBonusSkyblockXp(int bonusSkyblockXp) {
        this.bonusSkyblockXp = Math.max(0, bonusSkyblockXp);
        markDirty();
    }

    public void addBonusSkyblockXp(int delta) {
        if (delta > 0) {
            this.bonusSkyblockXp = Math.max(0, this.bonusSkyblockXp + delta);
            markDirty();
        }
    }

    public boolean isShowSkyblockLevelsInChat() {
        return showSkyblockLevelsInChat;
    }

    public void setShowSkyblockLevelsInChat(boolean showSkyblockLevelsInChat) {
        this.showSkyblockLevelsInChat = showSkyblockLevelsInChat;
        markDirty();
    }

    public String getSelectedEmblem() {
        return selectedEmblem;
    }

    public void setSelectedEmblem(String selectedEmblem) {
        this.selectedEmblem = (selectedEmblem == null || selectedEmblem.isBlank()) ? "none" : selectedEmblem;
        markDirty();
    }

    public SlayerStorage getSlayerStorage() {
        return slayerStorage;
    }

    public SackStorage getSackStorage() {
        return sackStorage;
    }

    public StashStorage getStashStorage() {
        return stashStorage;
    }

    public long getGodPotionRemainingTicks() {
        return godPotionRemainingTicks;
    }

    public boolean hasGodPotionActive() {
        return godPotionRemainingTicks > 0L;
    }

    public void setGodPotionRemainingTicks(long ticks) {
        long clamped = Math.max(0L, ticks);
        if (this.godPotionRemainingTicks != clamped) {
            this.godPotionRemainingTicks = clamped;
            markDirty();
        }
    }

    public void addGodPotionTicks(long ticks) {
        if (ticks <= 0L) {
            return;
        }
        if (this.godPotionRemainingTicks > Long.MAX_VALUE - ticks) {
            this.godPotionRemainingTicks = Long.MAX_VALUE;
        } else {
            this.godPotionRemainingTicks += ticks;
        }
        markDirty();
    }

    public boolean tickGodPotion() {
        if (this.godPotionRemainingTicks <= 0L) {
            return false;
        }
        this.godPotionRemainingTicks--;
        if (this.godPotionRemainingTicks == 0L || (this.godPotionRemainingTicks % 200L) == 0L) {
            markDirty();
        }
        return this.godPotionRemainingTicks == 0L;
    }

    public boolean isPotionEffectDisabled(SkyblockPotionEffect effect) {
        return effect != null && disabledPotionEffects.contains(effect);
    }

    public boolean isPotionEffectEnabled(SkyblockPotionEffect effect) {
        return effect != null && !disabledPotionEffects.contains(effect);
    }

    public boolean togglePotionEffect(SkyblockPotionEffect effect) {
        if (effect == null) {
            return false;
        }
        boolean enabled;
        if (disabledPotionEffects.contains(effect)) {
            disabledPotionEffects.remove(effect);
            enabled = true;
        } else {
            disabledPotionEffects.add(effect);
            enabled = false;
        }
        markDirty();
        return enabled;
    }

    public void setPotionEffectDisabled(SkyblockPotionEffect effect, boolean disabled) {
        if (effect == null) {
            return;
        }
        boolean changed = disabled
                ? disabledPotionEffects.add(effect)
                : disabledPotionEffects.remove(effect);
        if (changed) {
            markDirty();
        }
    }

    public void setAllPotionEffectsDisabled(boolean disabled) {
        boolean changed;
        if (disabled) {
            changed = disabledPotionEffects.addAll(List.of(SkyblockPotionEffect.values()));
        } else {
            changed = !disabledPotionEffects.isEmpty();
            disabledPotionEffects.clear();
        }
        if (changed) {
            markDirty();
        }
    }

    public List<String> getDisabledPotionEffectIds() {
        if (disabledPotionEffects.isEmpty()) {
            return List.of();
        }
        List<String> ids = new ArrayList<>(disabledPotionEffects.size());
        for (SkyblockPotionEffect effect : disabledPotionEffects) {
            ids.add(effect.getId());
        }
        Collections.sort(ids);
        return List.copyOf(ids);
    }

    public int getDisabledPotionEffectCount() {
        return disabledPotionEffects.size();
    }
}
