package catgirlclaude.slayersim.combat;

import catgirlclaude.slayersim.ui.SkyblockIcons;
import com.mojang.math.Transformation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Spawns and expires Hypixel SkyBlock style floating damage numbers using server-side
 * {@link Display.TextDisplay} entities styled like classic Armor Stand nametags.
 */
public final class DamageNumbers {

    public static final byte NAMETAG_FLAGS =
            (byte) (Display.TextDisplay.FLAG_USE_DEFAULT_BACKGROUND | Display.TextDisplay.FLAG_SEE_THROUGH);
    public static final float NAMETAG_SCALE = 1.0f;

    private static final int LIFETIME_TICKS = 20;
    private static final ChatFormatting[] CRIT_COLORS = {
            ChatFormatting.WHITE,
            ChatFormatting.YELLOW,
            ChatFormatting.GOLD,
            ChatFormatting.RED
    };

    private record ActiveHologram(Display.TextDisplay entity, long expiresAtTick) {
    }

    private static final List<ActiveHologram> ACTIVE = new LinkedList<>();

    private DamageNumbers() {
    }

    public static void spawn(LivingEntity target, DamageResult result) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        double offsetX = (rng.nextDouble() - 0.5) * 0.8;
        double offsetY = target.getBbHeight() * 0.65 + rng.nextDouble() * 0.45;
        double offsetZ = (rng.nextDouble() - 0.5) * 0.8;

        Display.TextDisplay display = new Display.TextDisplay(EntityTypes.TEXT_DISPLAY, level);
        display.setPos(target.getX() + offsetX, target.getY() + offsetY, target.getZ() + offsetZ);
        display.setText(formatNumber(result.finalDamage(), result.type(), result.critical()));
        display.setBillboardConstraints(Display.BillboardConstraints.CENTER);
        display.setFlags(NAMETAG_FLAGS);
        display.setBrightnessOverride(Brightness.FULL_BRIGHT);
        display.setTextOpacity((byte) -1);
        display.setTransformation(new Transformation(
                null,
                null,
                new Vector3f(NAMETAG_SCALE, NAMETAG_SCALE, NAMETAG_SCALE),
                null
        ));
        display.setViewRange(0.75f);

        if (level.addFreshEntity(display)) {
            long expiresAt = level.getServer().getTickCount() + LIFETIME_TICKS;
            ACTIVE.add(new ActiveHologram(display, expiresAt));
        }
    }

    public static Component formatNumber(double damage, DamageType type, boolean critical) {
        String text = String.format(Locale.ROOT, "%,.0f", Math.max(0.0, Math.round(damage)));

        if (type == DamageType.FEROCITY) {
            return Component.literal(SkyblockIcons.FEROCITY + " " + text).withStyle(ChatFormatting.RED);
        }
        if (type == DamageType.ABILITY) {
            return Component.literal(text).withStyle(ChatFormatting.DARK_AQUA);
        }
        if (type == DamageType.TRUE_DAMAGE) {
            return Component.literal(SkyblockIcons.TRUE_DAMAGE + text).withStyle(ChatFormatting.WHITE);
        }
        if (!critical) {
            return Component.literal(text).withStyle(ChatFormatting.GRAY);
        }

        MutableComponent out = Component.literal(SkyblockIcons.CRIT_STAR).withStyle(ChatFormatting.WHITE);
        for (int i = 0; i < text.length(); i++) {
            ChatFormatting color = CRIT_COLORS[i % CRIT_COLORS.length];
            out.append(Component.literal(String.valueOf(text.charAt(i))).withStyle(color));
        }
        out.append(Component.literal(SkyblockIcons.CRIT_STAR).withStyle(ChatFormatting.WHITE));
        return out;
    }

    public static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        long now = server.getTickCount();
        Iterator<ActiveHologram> it = ACTIVE.iterator();
        while (it.hasNext()) {
            ActiveHologram entry = it.next();
            if (now >= entry.expiresAtTick() || entry.entity().isRemoved()) {
                if (!entry.entity().isRemoved()) {
                    entry.entity().discard();
                }
                it.remove();
            }
        }
    }

    public static void clearAll() {
        for (ActiveHologram entry : ACTIVE) {
            if (!entry.entity().isRemoved()) {
                entry.entity().discard();
            }
        }
        ACTIVE.clear();
    }
}
