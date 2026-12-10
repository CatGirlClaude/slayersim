package catgirlclaude.slayersim.slayer;

import catgirlclaude.slayersim.data.SlayerStorage;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

/**
 * Slayer boss drop tables, Magic Find scaling, and RNG Meter guarantee / multiplier math.
 */
public final class SlayerDropTable {

    public enum DropCategory {
        COMMON("Common", ChatFormatting.GREEN, null),
        RARE("Rare", ChatFormatting.AQUA, "RARE DROP!"),
        EXTRAORDINARY("Extraordinary", ChatFormatting.DARK_PURPLE, "VERY RARE DROP!"),
        PRAY_RNGESUS("Pray RNGesus", ChatFormatting.LIGHT_PURPLE, "CRAZY RARE DROP!"),
        RNGESUS_INCARNATE("RNGesus Incarnate", ChatFormatting.RED, "INSANE DROP!");

        private final String label;
        private final ChatFormatting color;
        private final String announcePrefix;

        DropCategory(String label, ChatFormatting color, String announcePrefix) {
            this.label = label;
            this.color = color;
            this.announcePrefix = announcePrefix;
        }

        public String getLabel() {
            return label;
        }

        public ChatFormatting getColor() {
            return color;
        }

        public String getAnnouncePrefix() {
            return announcePrefix;
        }
    }

    public record AmountRange(int min, int max) {
        public String format() {
            return min == max ? Integer.toString(min) : min + " to " + max;
        }

        public int roll(DoubleSupplier rng01) {
            if (min >= max) {
                return min;
            }
            int span = (max - min) + 1;
            int offset = Math.min(span - 1, Math.max(0, (int) (rng01.getAsDouble() * span)));
            return min + offset;
        }
    }

    public record DropDef(
            String id,
            String skyblockId,
            String displayName,
            ChatFormatting nameColor,
            Rarity tooltipRarity,
            Supplier<Item> iconSupplier,
            String itemModelId,
            String skullTextureHash,
            boolean glint,
            int minTier,
            int requiredSlayerLevel,
            DropCategory category,
            double baseChance,
            long rngMeterXpRequired,
            AmountRange[] tierAmounts
    ) {
        public Item icon() {
            return iconSupplier.get();
        }

        public AmountRange amountForTier(int tier) {
            int idx = tier - 1;
            if (idx < 0 || idx >= tierAmounts.length) {
                return null;
            }
            return tierAmounts[idx];
        }

        public boolean isInRngMeter() {
            return rngMeterXpRequired > 0L;
        }

        public String formatBaseOddsPercent() {
            double pct = baseChance * 100.0;
            if (pct >= 1.0 && Math.abs(pct - Math.rint(pct)) < 1e-6) {
                return String.format(Locale.ROOT, "%.0f%%", pct);
            }
            String s = String.format(Locale.ROOT, "%.4f", pct);
            while (s.contains(".") && (s.endsWith("0") || s.endsWith("."))) {
                s = s.substring(0, s.length() - 1);
            }
            return s + "%";
        }

        public String formatChancePercent(double chance) {
            double pct = Math.min(100.0, Math.max(0.0, chance * 100.0));
            String s = String.format(Locale.ROOT, "%.4f", pct);
            while (s.contains(".") && (s.endsWith("0") || s.endsWith("."))) {
                s = s.substring(0, s.length() - 1);
            }
            return s + "%";
        }
    }

    public record RolledDrop(DropDef drop, int amount, double effectiveChance, boolean fromRngMeter) {
    }

    public record RollOutcome(List<RolledDrop> drops, boolean rngMeterTriggered) {
    }

    private static final List<DropDef> ENDERMAN_DROPS = List.of(
            new DropDef("DYE_BYZANTIUM", "DYE_BYZANTIUM", "Byzantium Dye", ChatFormatting.DARK_PURPLE, Rarity.LEGENDARY,
                    () -> Items.PLAYER_HEAD, null, "9f18c05e12cfa4108ce0d9aaf9332ac3e27c883e8f4ed238349fe7fcd0ba5971", false,
                    1, 0, DropCategory.RNGESUS_INCARNATE, 0.000004, 25_000_000L,
                    new AmountRange[]{new AmountRange(1, 1), new AmountRange(1, 1), new AmountRange(1, 1), new AmountRange(1, 1)}),
            new DropDef("NULL_SPHERE", "NULL_SPHERE", "Null Sphere", ChatFormatting.GREEN, Rarity.UNCOMMON,
                    () -> Items.PAPER, "hypixel_skyblock:item/slayer/enderman/null_sphere", null, true,
                    1, 0, DropCategory.COMMON, 1.0, 0L,
                    new AmountRange[]{new AmountRange(2, 4), new AmountRange(8, 16), new AmountRange(16, 32), new AmountRange(32, 64)}),
            new DropDef("TWILIGHT_ARROW_POISON", "TWILIGHT_ARROW_POISON", "Twilight Arrow Poison", ChatFormatting.GREEN, Rarity.UNCOMMON,
                    () -> Items.DYE.purple(), "hypixel_skyblock:item/slayer/enderman/twilight_arrow_poison", null, false,
                    2, 1, DropCategory.RARE, 0.05, 10_000L,
                    new AmountRange[]{null, new AmountRange(16, 16), new AmountRange(32, 32), new AmountRange(64, 64)}),
            new DropDef("SUMMONING_EYE", "SUMMONING_EYE", "Summoning Eye", ChatFormatting.DARK_PURPLE, Rarity.EPIC,
                    () -> Items.PAPER, "hypixel_skyblock:item/uncategorized/summoning_eye", null, false,
                    2, 2, DropCategory.EXTRAORDINARY, 0.01, 50_000L,
                    new AmountRange[]{null, new AmountRange(1, 1), new AmountRange(1, 1), new AmountRange(1, 1)}),
            new DropDef("RUNE_ENDERSNAKE_1", "RUNE", "◆ Endersnake Rune I", ChatFormatting.DARK_PURPLE, Rarity.LEGENDARY,
                    () -> Items.PLAYER_HEAD, null, "c3a9acbb7d3d49b1d54d26111104d0da57d8b4ab37885b4bbd240ac71074cad2", true,
                    2, 2, DropCategory.PRAY_RNGESUS, 0.0025, 200_000L,
                    new AmountRange[]{null, new AmountRange(1, 1), new AmountRange(1, 1), new AmountRange(1, 1)}),
            new DropDef("ENCHANTED_BOOK_MANA_STEAL_1", "ENCHANTED_BOOK", "Enchanted Book (Mana Steal I)", ChatFormatting.WHITE, Rarity.COMMON,
                    () -> Items.ENCHANTED_BOOK, null, null, false,
                    3, 2, DropCategory.EXTRAORDINARY, 0.025, 20_000L,
                    new AmountRange[]{null, null, new AmountRange(1, 1), new AmountRange(1, 1)}),
            new DropDef("TRANSMISSION_TUNER", "TRANSMISSION_TUNER", "Transmission Tuner", ChatFormatting.DARK_PURPLE, Rarity.EPIC,
                    () -> Items.PLAYER_HEAD, null, "52626178b84dbd394cf2409467210282e521032176db21b281fdc8ae9cbe2b2f", false,
                    3, 3, DropCategory.EXTRAORDINARY, 0.025, 20_000L,
                    new AmountRange[]{null, null, new AmountRange(1, 1), new AmountRange(1, 1)}),
            new DropDef("HAZMAT_ENDERMAN", "HAZMAT_ENDERMAN", "Hazmat Enderman", ChatFormatting.GOLD, Rarity.LEGENDARY,
                    () -> Items.PAPER, "hypixel_skyblock:item/power_stones/hazmat_enderman", null, false,
                    3, 4, DropCategory.EXTRAORDINARY, 0.01, 50_000L,
                    new AmountRange[]{null, null, new AmountRange(1, 1), new AmountRange(1, 1)}),
            new DropDef("NULL_ATOM", "NULL_ATOM", "Null Atom", ChatFormatting.BLUE, Rarity.RARE,
                    () -> Items.PAPER, "hypixel_skyblock:item/slayer/enderman/crafts/null_atom", null, true,
                    3, 4, DropCategory.RARE, 0.05, 10_000L,
                    new AmountRange[]{null, null, new AmountRange(1, 1), new AmountRange(1, 1)}),
            new DropDef("POCKET_ESPRESSO_MACHINE", "POCKET_ESPRESSO_MACHINE", "Pocket Espresso Machine", ChatFormatting.WHITE, Rarity.COMMON,
                    () -> Items.PLAYER_HEAD, null, "666070ce03a545ee4d263bcf27f36338d249d7cb7a2376f92c1673ae134e04b6", false,
                    4, 4, DropCategory.PRAY_RNGESUS, 0.005, 100_000L,
                    new AmountRange[]{null, null, null, new AmountRange(1, 1)}),
            new DropDef("PARAGON_SHARD", "PARAGON_SHARD", "Paragon Shard", ChatFormatting.GOLD, Rarity.LEGENDARY,
                    () -> Items.PLAYER_HEAD, null, "75b449420f3c1891bf663c0623f1210bbbe066866cdc4c8da1cd1f9cbfa1eee", false,
                    4, 5, DropCategory.PRAY_RNGESUS, 0.001, 500_000L,
                    new AmountRange[]{null, null, null, new AmountRange(1, 1)}),
            new DropDef("ENCHANTED_BOOK_SMARTY_PANTS_1", "ENCHANTED_BOOK", "Enchanted Book (Smarty Pants I)", ChatFormatting.WHITE, Rarity.COMMON,
                    () -> Items.ENCHANTED_BOOK, null, null, false,
                    4, 5, DropCategory.EXTRAORDINARY, 0.02, 25_000L,
                    new AmountRange[]{null, null, null, new AmountRange(1, 1)}),
            new DropDef("RUNE_END_1", "RUNE", "◆ End Rune I", ChatFormatting.DARK_PURPLE, Rarity.EPIC,
                    () -> Items.PLAYER_HEAD, null, "3b11fb90db7f57beb435954013b1c7ef776c6bd96cbf3308aa8ebac29591ebbd", true,
                    4, 5, DropCategory.PRAY_RNGESUS, 0.005, 100_000L,
                    new AmountRange[]{null, null, null, new AmountRange(1, 1)}),
            new DropDef("HANDY_BLOOD_CHALICE", "HANDY_BLOOD_CHALICE", "Handy Blood Chalice", ChatFormatting.WHITE, Rarity.COMMON,
                    () -> Items.PLAYER_HEAD, null, "431cd7ed4e4bf07c3dfd9ba498708e730e69d807335affabc12d87ff542f6a88", false,
                    4, 5, DropCategory.PRAY_RNGESUS, 0.0025, 200_000L,
                    new AmountRange[]{null, null, null, new AmountRange(1, 1)}),
            new DropDef("SINFUL_DICE", "SINFUL_DICE", "Sinful Dice", ChatFormatting.DARK_PURPLE, Rarity.EPIC,
                    () -> Items.PLAYER_HEAD, null, "2035d9c770c4281ee08a1c990e75ca1092bf692e7e440d52a0f73537be2fe940", false,
                    4, 6, DropCategory.PRAY_RNGESUS, 0.0025, 200_000L,
                    new AmountRange[]{null, null, null, new AmountRange(1, 1)}),
            new DropDef("EXCEEDINGLY_RARE_ENDER_ARTIFACT_UPGRADER", "EXCEEDINGLY_RARE_ENDER_ARTIFACT_UPGRADER",
                    "Exceedingly Rare Ender Artifact Upgrade", ChatFormatting.GOLD, Rarity.LEGENDARY,
                    () -> Items.PLAYER_HEAD, null, "1259231a946987ea53141789a09496f098d6ecac412a01e0a24c906a99fdbd9a", false,
                    4, 6, DropCategory.PRAY_RNGESUS, 0.0005, 1_000_000L,
                    new AmountRange[]{null, null, null, new AmountRange(1, 1)}),
            new DropDef("ETHERWARP_MERGER", "ETHERWARP_MERGER", "Etherwarp Merger", ChatFormatting.DARK_PURPLE, Rarity.EPIC,
                    () -> Items.PLAYER_HEAD, null, "3e5314f4919691ccbf807743dae47ae45ac2e3ff08f79eecdd452fe602eff7f6", false,
                    4, 7, DropCategory.PRAY_RNGESUS, 0.005, 100_000L,
                    new AmountRange[]{null, null, null, new AmountRange(1, 1)}),
            new DropDef("PET_SKIN_ENDERMAN_SLAYER", "PET_SKIN_ENDERMAN_SLAYER", "Void Conqueror Enderman Skin", ChatFormatting.DARK_PURPLE, Rarity.EPIC,
                    () -> Items.PLAYER_HEAD, null, "8fff41e1afc597b14f77b8e44e2a134dabe161a1526ade80e6290f2df331dc11", false,
                    4, 7, DropCategory.PRAY_RNGESUS, 0.0025, 200_000L,
                    new AmountRange[]{null, null, null, new AmountRange(1, 1)}),
            new DropDef("RUNE_ENCHANT_1", "RUNE", "◆ Enchant Rune I", ChatFormatting.GRAY, Rarity.LEGENDARY,
                    () -> Items.PLAYER_HEAD, null, "59ffacec6ee5a23d9cb24a2fe9dc15b24488f5f71006924560bf12148421ae6d", true,
                    4, 7, DropCategory.PRAY_RNGESUS, 0.00075, 666_666L,
                    new AmountRange[]{null, null, null, new AmountRange(1, 1)}),
            new DropDef("ENDSTONE_IDOL", "ENDSTONE_IDOL", "End Stone Idol", ChatFormatting.GOLD, Rarity.LEGENDARY,
                    () -> Items.PLAYER_HEAD, null, "c24d46459b70b9ad641506f97b8d93349d8705d0935ebbf16012fad3aca32cb4", true,
                    4, 7, DropCategory.PRAY_RNGESUS, 0.00075, 666_666L,
                    new AmountRange[]{null, null, null, new AmountRange(1, 1)}),
            new DropDef("JUDGEMENT_CORE", "JUDGEMENT_CORE", "Judgement Core", ChatFormatting.GOLD, Rarity.LEGENDARY,
                    () -> Items.PLAYER_HEAD, null, "95f3726f6bfbc81f07025f1d6cbec7f8f7fa7abdf3a0a86b8197e092214860ba", false,
                    4, 7, DropCategory.PRAY_RNGESUS, 0.00075, 666_666L,
                    new AmountRange[]{null, null, null, new AmountRange(1, 1)})
    );

    private static final List<DropDef> BLAZE_DROPS = List.of(
            new DropDef("DERELICT_ASHE", "DERELICT_ASHE", "Derelict Ashe", ChatFormatting.GREEN, Rarity.UNCOMMON,
                    () -> Items.GUNPOWDER, null, null, true,
                    1, 0, DropCategory.COMMON, 1.0, 0L,
                    new AmountRange[]{new AmountRange(2, 4), new AmountRange(8, 16), new AmountRange(16, 32), new AmountRange(32, 64)}),
            new DropDef("WILSON_ENGINEERING_PLANS", "WILSON_ENGINEERING_PLANS", "Wilson's Engineering Plans", ChatFormatting.DARK_PURPLE, Rarity.EPIC,
                    () -> Items.PAPER, null, null, true,
                    4, 6, DropCategory.PRAY_RNGESUS, 0.001, 500_000L,
                    new AmountRange[]{null, null, null, new AmountRange(1, 1)}),
            new DropDef("SUBZERO_INVERTER", "SUBZERO_INVERTER", "Subzero Inverter", ChatFormatting.GOLD, Rarity.LEGENDARY,
                    () -> Items.ICE, null, null, true,
                    4, 7, DropCategory.PRAY_RNGESUS, 0.00075, 666_666L,
                    new AmountRange[]{null, null, null, new AmountRange(1, 1)})
    );

    private SlayerDropTable() {
    }

    public static List<DropDef> getDrops(SlayerType type) {
        if (type == SlayerType.ENDERMAN) {
            return ENDERMAN_DROPS;
        }
        if (type == SlayerType.BLAZE) {
            return BLAZE_DROPS;
        }
        return List.of();
    }

    public static List<DropDef> getRngMeterDrops(SlayerType type) {
        return getDrops(type).stream().filter(DropDef::isInRngMeter).toList();
    }

    public static DropDef getDrop(SlayerType type, String dropId) {
        if (dropId == null || dropId.isBlank()) {
            return null;
        }
        String normalized = dropId.trim().toUpperCase(Locale.ROOT);
        for (DropDef drop : getDrops(type)) {
            if (drop.id().equals(normalized) || drop.skyblockId().equals(normalized)) {
                return drop;
            }
        }
        return null;
    }

    /**
     * Hypixel SkyBlock RNG Meter chance multiplier: {@code 1 + min(2, 2 * storedXp / requiredXp)}.
     */
    public static double computeRngMeterMultiplier(long storedXp, long requiredXp) {
        if (requiredXp <= 0L) {
            return 1.0;
        }
        double ratio = Math.max(0L, storedXp) / (double) requiredXp;
        return 1.0 + Math.min(2.0, 2.0 * ratio);
    }

    public static boolean isGuaranteedByRngMeter(long storedXp, long requiredXp) {
        return requiredXp > 0L && storedXp >= requiredXp;
    }

    /**
     * Applies Magic Find {@code (1 + MagicFind / 100)} to drops with {@code baseChance <= 0.05}
     * (excluding 100% common drops), then scales by the RNG Meter multiplier.
     */
    public static double computeEffectiveChance(DropDef drop, double magicFind, double rngMultiplier) {
        if (drop == null) {
            return 0.0;
        }
        double mfMultiplier = (drop.category() != DropCategory.COMMON && drop.baseChance() <= 0.05)
                ? (1.0 + Math.max(0.0, magicFind) / 100.0)
                : 1.0;
        double effective = drop.baseChance() * mfMultiplier * Math.max(1.0, rngMultiplier);
        return Math.clamp(effective, 0.0, 1.0);
    }

    /**
     * Rolls all eligible drops for defeating a Slayer boss of {@code tier}, honoring
     * required Slayer level, Magic Find, and RNG Meter guarantee / reset rules.
     */
    public static RollOutcome rollDrops(
            SlayerType type,
            int tier,
            int slayerLevel,
            double magicFind,
            SlayerStorage storage,
            DoubleSupplier rng01
    ) {
        List<RolledDrop> rolled = new ArrayList<>();
        String selectedId = storage != null ? storage.getSelectedRngDrop(type) : "";
        long storedXp = storage != null ? storage.getRngMeterXp(type) : 0L;
        boolean meterTriggered = false;

        for (DropDef drop : getDrops(type)) {
            if (tier < drop.minTier() || slayerLevel < drop.requiredSlayerLevel()) {
                continue;
            }
            AmountRange range = drop.amountForTier(tier);
            if (range == null) {
                continue;
            }

            boolean isSelected = drop.isInRngMeter() && drop.id().equalsIgnoreCase(selectedId);
            double rngMult = isSelected ? computeRngMeterMultiplier(storedXp, drop.rngMeterXpRequired()) : 1.0;
            boolean guaranteed = isSelected && isGuaranteedByRngMeter(storedXp, drop.rngMeterXpRequired());
            double effectiveChance = computeEffectiveChance(drop, magicFind, rngMult);

            boolean won = guaranteed || (effectiveChance >= 1.0) || (rng01.getAsDouble() < effectiveChance);
            if (won) {
                int qty = range.roll(rng01);
                rolled.add(new RolledDrop(drop, qty, effectiveChance, guaranteed));
                if (isSelected && storage != null) {
                    long nextXp = guaranteed ? Math.max(0L, storedXp - drop.rngMeterXpRequired()) : 0L;
                    storage.setRngMeterXp(type, nextXp);
                    meterTriggered = guaranteed;
                }
            }
        }
        return new RollOutcome(List.copyOf(rolled), meterTriggered);
    }

    /**
     * Builds an inventory-ready {@link ItemStack} for a dropped item, delegating to {@link ItemRegistry}
     * when the item is registered there (e.g. {@code HAZMAT_ENDERMAN}) or constructing a 1:1 SkyBlock drop stack.
     */
    public static ItemStack createDropStack(DropDef drop, int count) {
        if (drop == null || count <= 0) {
            return ItemStack.EMPTY;
        }
        if (ItemRegistry.get(drop.skyblockId()) != null) {
            ItemStack registered = ItemRegistry.createStack(drop.skyblockId());
            if (!registered.isEmpty()) {
                registered.setCount(Math.clamp(count, 1, 64));
                return registered;
            }
        }
        List<Component> lore = List.of(
                MenuIcons.plain("Slayer Drop", ChatFormatting.DARK_GRAY),
                Component.empty(),
                MenuIcons.bold(drop.tooltipRarity().name() + " DROP", drop.nameColor())
        );
        ItemStack stack;
        if (drop.skullTextureHash() != null) {
            stack = MenuIcons.texturedHead(
                    drop.skullTextureHash(),
                    Math.clamp(count, 1, 64),
                    MenuIcons.plain(drop.displayName(), drop.nameColor()),
                    lore,
                    drop.glint()
            );
        } else {
            stack = MenuIcons.button(
                    drop.icon(),
                    Math.clamp(count, 1, 64),
                    MenuIcons.plain(drop.displayName(), drop.nameColor()),
                    lore,
                    drop.glint()
            );
        }
        if (drop.itemModelId() != null) {
            MenuIcons.withItemModel(stack, drop.itemModelId());
        }
        stack.set(DataComponents.TOOLTIP_STYLE, drop.tooltipRarity().getTooltipStyleId());
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> {
            CompoundTag sub = new CompoundTag();
            sub.putString("id", drop.skyblockId());
            root.put(ItemData.ROOT_KEY, sub);
        });
        return stack;
    }
}
