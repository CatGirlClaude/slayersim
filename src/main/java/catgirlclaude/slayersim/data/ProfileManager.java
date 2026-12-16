package catgirlclaude.slayersim.data;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.logging.SlayerSimLogger;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * World-level persistent storage for all {@link PlayerProfiles} instances,
 * backed by the Overworld's {@code SavedDataStorage} using Mojang Codecs.
 */
public final class ProfileManager extends SavedData {

    public static final Codec<ProfileManager> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, PlayerProfiles.CODEC)
                    .optionalFieldOf("accounts", Map.of())
                    .forGetter(manager -> manager.accounts),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, SkyblockProfile.CODEC)
                    .optionalFieldOf("profiles", Map.of())
                    .forGetter(manager -> Map.of())
    ).apply(instance, ProfileManager::new));

    public static final SavedDataType<ProfileManager> TYPE = new SavedDataType<>(
            Slayersim.id("profiles"),
            ProfileManager::new,
            CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private final Map<UUID, PlayerProfiles> accounts;

    public ProfileManager() {
        this(Map.of(), Map.of());
    }

    private ProfileManager(Map<UUID, PlayerProfiles> loadedAccounts, Map<UUID, SkyblockProfile> legacyProfiles) {
        this.accounts = new HashMap<>(loadedAccounts);
        boolean migratedLegacy = false;
        if (legacyProfiles != null && !legacyProfiles.isEmpty()) {
            long now = System.currentTimeMillis();
            for (Map.Entry<UUID, SkyblockProfile> entry : legacyProfiles.entrySet()) {
                UUID playerId = entry.getKey();
                SkyblockProfile legacy = entry.getValue();
                if (playerId != null && legacy != null && !this.accounts.containsKey(playerId)) {
                    PlayerProfiles wrapped = PlayerProfiles.fromLegacyProfile(
                            legacy,
                            ThreadLocalRandom.current(),
                            now
                    );
                    this.accounts.put(playerId, wrapped);
                    migratedLegacy = true;
                }
            }
        }
        for (PlayerProfiles playerProfiles : this.accounts.values()) {
            playerProfiles.attachDirtyCallback(this::setDirty);
        }
        if (migratedLegacy) {
            setDirty();
        }
    }

    public static ProfileManager get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static SkyblockProfile getProfile(ServerPlayer player) {
        return getAccounts(player).getActiveProfile();
    }

    public static PlayerProfiles getAccounts(ServerPlayer player) {
        return get(player.level().getServer()).getOrCreateAccounts(player.getUUID());
    }

    public static void saveActiveInventorySnapshot(ServerPlayer player) {
        if (player == null) {
            return;
        }
        SkyblockProfile active = getProfile(player);
        active.setInventorySnapshot(ProfileInventorySnapshot.captureFrom(player));
    }

    public SkyblockProfile getOrCreateProfile(UUID playerId) {
        return getOrCreateAccounts(playerId).getActiveProfile();
    }

    public PlayerProfiles getOrCreateAccounts(UUID playerId) {
        PlayerProfiles existing = accounts.get(playerId);
        if (existing != null) {
            return existing;
        }
        PlayerProfiles created = PlayerProfiles.createDefault();
        created.attachDirtyCallback(this::setDirty);
        accounts.put(playerId, created);
        setDirty();
        SlayerSimLogger.verbose(SlayerSimLogger.Category.PROFILE,
                "Created new SkyBlock profile (" + created.getActiveProfile().getProfileName() + ") for " + playerId);
        return created;
    }

    public Map<UUID, PlayerProfiles> getAccountsView() {
        return Collections.unmodifiableMap(accounts);
    }
}
