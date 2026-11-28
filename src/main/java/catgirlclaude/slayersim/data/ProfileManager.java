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

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * World-level persistent storage for all {@link SkyblockProfile} instances,
 * backed by the Overworld's {@code SavedDataStorage} using Mojang Codecs.
 */
public final class ProfileManager extends SavedData {

    private static final Codec<ProfileManager> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, SkyblockProfile.CODEC)
                    .optionalFieldOf("profiles", Map.of())
                    .forGetter(manager -> manager.profiles)
    ).apply(instance, ProfileManager::new));

    public static final SavedDataType<ProfileManager> TYPE = new SavedDataType<>(
            Slayersim.id("profiles"),
            ProfileManager::new,
            CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private final Map<UUID, SkyblockProfile> profiles;

    public ProfileManager() {
        this(Map.of());
    }

    private ProfileManager(Map<UUID, SkyblockProfile> loaded) {
        this.profiles = new HashMap<>(loaded);
        for (SkyblockProfile profile : this.profiles.values()) {
            profile.attachDirtyCallback(this::setDirty);
        }
    }

    public static ProfileManager get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static SkyblockProfile getProfile(ServerPlayer player) {
        return get(player.level().getServer()).getOrCreateProfile(player.getUUID());
    }

    public SkyblockProfile getOrCreateProfile(UUID playerId) {
        SkyblockProfile existing = profiles.get(playerId);
        if (existing != null) {
            return existing;
        }
        SkyblockProfile created = SkyblockProfile.createDefault();
        created.attachDirtyCallback(this::setDirty);
        profiles.put(playerId, created);
        setDirty();
        SlayerSimLogger.verbose(SlayerSimLogger.Category.PROFILE, "Created new SkyBlock profile for " + playerId);
        return created;
    }
}
