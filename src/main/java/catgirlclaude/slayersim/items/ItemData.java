package catgirlclaude.slayersim.items;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Structured per-instance SkyBlock item metadata stored inside {@link DataComponents#CUSTOM_DATA}
 * under the {@code slayersim} root compound tag.
 *
 * <p>Lore is generated unidirectionally from {@link ItemDef}; stats are never parsed from lore text.</p>
 */
public final class ItemData {

    public static final String ROOT_KEY = "slayersim";

    public record AppliedGemstone(int slotIndex, GemstoneType type, GemstoneQuality quality) {
    }

    private final String id;
    private final String reforge;
    private final boolean recombobulated;
    private final Map<String, Integer> enchants;
    private final int potatoBooks;
    private final boolean artOfWar;
    private final List<AppliedGemstone> gemstones;
    private final long kills;
    private final Attunement attunement;
    private final int stars;
    private final int dungeonStatBoost;
    private final DungeonFloor dungeonFloor;
    private final String uuid;

    private ItemData(Builder builder) {
        this.id = Objects.requireNonNull(builder.id, "id");
        this.reforge = builder.reforge;
        this.recombobulated = builder.recombobulated;
        this.enchants = Collections.unmodifiableMap(new LinkedHashMap<>(builder.enchants));
        this.potatoBooks = Math.clamp(builder.potatoBooks, 0, Upgrade.MAX_TOTAL_POTATO_BOOKS);
        this.artOfWar = builder.artOfWar;
        this.gemstones = List.copyOf(builder.gemstones);
        this.kills = Math.max(0L, builder.kills);
        this.attunement = builder.attunement;
        this.stars = Math.max(0, builder.stars);
        this.dungeonStatBoost = Math.clamp(builder.dungeonStatBoost, 0, 50);
        this.dungeonFloor = builder.dungeonFloor;
        this.uuid = builder.uuid;
    }

    public static Builder builder(String id) {
        return new Builder(id);
    }

    public Builder toBuilder() {
        return new Builder(this);
    }

    public String id() {
        return id;
    }

    public String reforge() {
        return reforge;
    }

    public boolean recombobulated() {
        return recombobulated;
    }

    public Map<String, Integer> enchants() {
        return enchants;
    }

    public int getEnchantLevel(Enchant enchant) {
        return enchants.getOrDefault(enchant.getId(), 0);
    }

    public int potatoBooks() {
        return potatoBooks;
    }

    public boolean artOfWar() {
        return artOfWar;
    }

    public List<AppliedGemstone> gemstones() {
        return gemstones;
    }

    public long kills() {
        return kills;
    }

    public Attunement attunement() {
        return attunement;
    }

    public int stars() {
        return stars;
    }

    public int dungeonStatBoost() {
        return dungeonStatBoost;
    }

    public DungeonFloor dungeonFloor() {
        return dungeonFloor;
    }

    public String uuid() {
        return uuid;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        if (reforge != null && !reforge.isEmpty()) {
            tag.putString("reforge", reforge);
        }
        if (recombobulated) {
            tag.putBoolean("recombobulated", true);
        }
        if (!enchants.isEmpty()) {
            CompoundTag enchTag = new CompoundTag();
            enchants.forEach(enchTag::putInt);
            tag.put("enchants", enchTag);
        }
        if (potatoBooks > 0) {
            tag.putInt("hpb", potatoBooks);
        }
        if (artOfWar) {
            tag.putBoolean("art_of_war", true);
        }
        if (!gemstones.isEmpty()) {
            ListTag gemList = new ListTag();
            for (AppliedGemstone gem : gemstones) {
                CompoundTag gemTag = new CompoundTag();
                gemTag.putInt("slot", gem.slotIndex());
                gemTag.putString("type", gem.type().name());
                gemTag.putString("quality", gem.quality().name());
                gemList.add(gemTag);
            }
            tag.put("gemstones", gemList);
        }
        if (kills > 0L) {
            tag.putLong("kills", kills);
        }
        if (attunement != null) {
            tag.putString("attunement", attunement.getId());
        }
        if (stars > 0) {
            tag.putInt("stars", stars);
        }
        if (dungeonStatBoost > 0) {
            tag.putInt("dungeon_stat_boost", dungeonStatBoost);
        }
        if (dungeonFloor != null) {
            tag.putString("dungeon_floor", dungeonFloor.getCode());
        }
        if (uuid != null && !uuid.isEmpty()) {
            tag.putString("uuid", uuid);
        }
        return tag;
    }

    public static ItemData fromTag(CompoundTag tag) {
        if (tag == null) {
            return null;
        }
        String id = tag.getStringOr("id", "");
        if (id.isEmpty()) {
            return null;
        }
        Builder builder = builder(id);

        String reforge = tag.getStringOr("reforge", "");
        if (!reforge.isEmpty()) {
            builder.reforge(reforge);
        }
        builder.recombobulated(tag.getBooleanOr("recombobulated", false));

        CompoundTag enchTag = tag.getCompoundOrEmpty("enchants");
        for (String key : enchTag.keySet()) {
            int lvl = enchTag.getIntOr(key, 0);
            if (lvl > 0) {
                builder.enchant(key, lvl);
            }
        }

        builder.potatoBooks(tag.getIntOr("hpb", 0));
        builder.artOfWar(tag.getBooleanOr("art_of_war", false));

        ListTag gemList = tag.getListOrEmpty("gemstones");
        for (int i = 0; i < gemList.size(); i++) {
            Tag element = gemList.get(i);
            if (element instanceof CompoundTag gemTag) {
                int slot = gemTag.getIntOr("slot", -1);
                GemstoneType type = GemstoneType.fromName(gemTag.getStringOr("type", ""));
                GemstoneQuality quality = GemstoneQuality.fromName(gemTag.getStringOr("quality", ""));
                if (slot >= 0 && type != null && quality != null) {
                    builder.gemstone(slot, type, quality);
                }
            }
        }

        builder.kills(tag.getLongOr("kills", 0L));
        String attId = tag.getStringOr("attunement", "");
        if (!attId.isEmpty()) {
            builder.attunement(Attunement.fromId(attId));
        }
        builder.stars(tag.getIntOr("stars", 0));
        builder.dungeonStatBoost(tag.getIntOr("dungeon_stat_boost", 0));
        String floorCode = tag.getStringOr("dungeon_floor", "");
        if (!floorCode.isEmpty()) {
            builder.dungeonFloor(DungeonFloor.fromCode(floorCode));
        }

        String uuid = tag.getStringOr("uuid", "");
        if (!uuid.isEmpty()) {
            builder.uuid(uuid);
        }
        return builder.build();
    }

    public static ItemData readFrom(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return null;
        }
        CompoundTag root = customData.copyTag();
        if (!root.contains(ROOT_KEY)) {
            return null;
        }
        return fromTag(root.getCompoundOrEmpty(ROOT_KEY));
    }

    public static void writeTo(ItemStack stack, ItemData data) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.put(ROOT_KEY, data.toTag()));
    }

    public static final class Builder {
        private final String id;
        private String reforge;
        private boolean recombobulated;
        private final Map<String, Integer> enchants = new LinkedHashMap<>();
        private int potatoBooks;
        private boolean artOfWar;
        private final List<AppliedGemstone> gemstones = new ArrayList<>();
        private long kills;
        private Attunement attunement;
        private int stars;
        private int dungeonStatBoost;
        private DungeonFloor dungeonFloor;
        private String uuid;

        private Builder(String id) {
            this.id = id;
        }

        private Builder(ItemData existing) {
            this.id = existing.id;
            this.reforge = existing.reforge;
            this.recombobulated = existing.recombobulated;
            this.enchants.putAll(existing.enchants);
            this.potatoBooks = existing.potatoBooks;
            this.artOfWar = existing.artOfWar;
            this.gemstones.addAll(existing.gemstones);
            this.kills = existing.kills;
            this.attunement = existing.attunement;
            this.stars = existing.stars;
            this.dungeonStatBoost = existing.dungeonStatBoost;
            this.dungeonFloor = existing.dungeonFloor;
            this.uuid = existing.uuid;
        }

        public Builder reforge(String reforge) {
            this.reforge = reforge;
            return this;
        }

        public Builder reforge(Reforge reforge) {
            this.reforge = reforge == null ? null : reforge.getId();
            return this;
        }

        public Builder recombobulated(boolean recombobulated) {
            this.recombobulated = recombobulated;
            return this;
        }

        public Builder enchant(String id, int level) {
            if (level <= 0) {
                this.enchants.remove(id);
            } else {
                this.enchants.put(id, level);
            }
            return this;
        }

        public Builder enchant(Enchant enchant, int level) {
            if (enchant == null) {
                return this;
            }
            if (enchant.isUltimate() && level > 0) {
                // Only one Ultimate Enchantment may exist on an item at a time.
                this.enchants.keySet().removeIf(k -> {
                    Enchant existing = Enchant.fromId(k);
                    return existing != null && existing.isUltimate() && existing != enchant;
                });
            }
            return enchant(enchant.getId(), enchant.clampLevel(level));
        }

        public Builder potatoBooks(int count) {
            this.potatoBooks = Math.clamp(count, 0, Upgrade.MAX_TOTAL_POTATO_BOOKS);
            return this;
        }

        public Builder artOfWar(boolean artOfWar) {
            this.artOfWar = artOfWar;
            return this;
        }

        public Builder gemstone(int slotIndex, GemstoneType type, GemstoneQuality quality) {
            this.gemstones.removeIf(g -> g.slotIndex() == slotIndex);
            if (type != null && quality != null) {
                this.gemstones.add(new AppliedGemstone(slotIndex, type, quality));
            }
            return this;
        }

        public Builder kills(long kills) {
            this.kills = Math.max(0L, kills);
            return this;
        }

        public Builder attunement(Attunement attunement) {
            this.attunement = attunement;
            return this;
        }

        public Builder stars(int stars) {
            this.stars = Math.max(0, stars);
            return this;
        }

        public Builder dungeonStatBoost(int dungeonStatBoost) {
            this.dungeonStatBoost = Math.clamp(dungeonStatBoost, 0, 50);
            return this;
        }

        public Builder dungeonFloor(DungeonFloor dungeonFloor) {
            this.dungeonFloor = dungeonFloor;
            return this;
        }

        public Builder uuid(String uuid) {
            this.uuid = uuid;
            return this;
        }

        public Builder randomUuidIfAbsent() {
            if (this.uuid == null || this.uuid.isEmpty()) {
                this.uuid = UUID.randomUUID().toString();
            }
            return this;
        }

        public ItemData build() {
            return new ItemData(this);
        }
    }
}
