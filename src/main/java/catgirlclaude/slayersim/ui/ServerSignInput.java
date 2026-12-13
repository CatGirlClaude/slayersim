package catgirlclaude.slayersim.ui;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundOpenSignEditorPacket;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Hypixel-style server-side virtual sign prompt using native MC 26.2 packets.
 *
 * <p>Sends a client-only virtual oak sign block + sign editor open packet without modifying
 * real world blocks, then restores the client's block state and dispatches line 0 on submit.</p>
 */
public final class ServerSignInput {

    private record PendingSession(
            BlockPos pos,
            ResourceKey<Level> dimension,
            Consumer<String> onSubmit
    ) {
    }

    private static final Map<UUID, PendingSession> SESSIONS = new ConcurrentHashMap<>();

    private ServerSignInput() {
    }

    public static void open(
            ServerPlayer player,
            String line0,
            String line1,
            String line2,
            String line3,
            Consumer<String> onSubmit
    ) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(onSubmit, "onSubmit");

        PendingSession previous = SESSIONS.remove(player.getUUID());
        if (previous != null) {
            restoreClientBlock(player, previous);
        }

        player.closeContainer();

        ServerLevel level = player.level();
        int minY = level.getMinY();
        int maxY = level.getMaxY() - 1;
        int y = Math.clamp(player.getBlockY() + 4, minY, maxY);
        if (y == player.getBlockY()) {
            y = Math.clamp(player.getBlockY() - 4, minY, maxY);
        }
        BlockPos pos = new BlockPos(player.getBlockX(), y, player.getBlockZ());

        SESSIONS.put(player.getUUID(), new PendingSession(pos, level.dimension(), onSubmit));

        player.connection.send(new ClientboundBlockUpdatePacket(pos, Blocks.OAK_SIGN.defaultBlockState()));

        // Do NOT call fakeSign.setText(...) after setLevel(level): SignBlockEntity.setText calls
        // ServerLevel.sendBlockUpdated(), which flags the chunk position dirty and overwrites the
        // client's virtual sign at tick end, closing AbstractSignEditScreen immediately.
        SignBlockEntity fakeSign = new SignBlockEntity(pos, Blocks.OAK_SIGN.defaultBlockState());
        fakeSign.setLevel(level);
        player.connection.send(ClientboundBlockEntityDataPacket.create(
                fakeSign,
                (be, registries) -> buildSignUpdateTag(registries, line0, line1, line2, line3)
        ));
        player.connection.send(new ClientboundOpenSignEditorPacket(pos, true));
    }

    /**
     * Builds the clientbound {@link SignBlockEntity} update NBT directly without mutating any
     * {@link ServerLevel}-attached block entity.
     */
    public static CompoundTag buildSignUpdateTag(
            HolderLookup.Provider registries,
            String line0,
            String line1,
            String line2,
            String line3
    ) {
        SignText front = new SignText()
                .setMessage(0, Component.literal(line0 == null ? "" : line0))
                .setMessage(1, Component.literal(line1 == null ? "" : line1))
                .setMessage(2, Component.literal(line2 == null ? "" : line2))
                .setMessage(3, Component.literal(line3 == null ? "" : line3));
        SignText back = new SignText();

        CompoundTag tag = new CompoundTag();
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        SignText.DIRECT_CODEC.encodeStart(ops, front).result().ifPresent(encoded -> tag.put("front_text", encoded));
        SignText.DIRECT_CODEC.encodeStart(ops, back).result().ifPresent(encoded -> tag.put("back_text", encoded));
        tag.putBoolean("is_waxed", false);
        return tag;
    }

    public static boolean hasPending(UUID playerId) {
        return playerId != null && SESSIONS.containsKey(playerId);
    }

    public static void complete(ServerPlayer player, ServerboundSignUpdatePacket packet) {
        if (player == null || packet == null) {
            return;
        }
        PendingSession session = SESSIONS.remove(player.getUUID());
        if (session == null) {
            return;
        }
        restoreClientBlock(player, session);

        String[] lines = packet.getLines();
        String input = lines.length > 0 && lines[0] != null ? lines[0].trim() : "";
        session.onSubmit().accept(input);
    }

    public static void clear(UUID playerId) {
        if (playerId != null) {
            SESSIONS.remove(playerId);
        }
    }

    private static void restoreClientBlock(ServerPlayer player, PendingSession session) {
        ServerLevel level = player.level();
        if (!level.dimension().equals(session.dimension())) {
            return;
        }
        BlockPos pos = session.pos();
        player.connection.send(new ClientboundBlockUpdatePacket(level, pos));
        BlockEntity realEntity = level.getBlockEntity(pos);
        if (realEntity != null) {
            Packet<?> updatePacket = realEntity.getUpdatePacket();
            if (updatePacket != null) {
                player.connection.send(updatePacket);
            }
        }
    }
}
