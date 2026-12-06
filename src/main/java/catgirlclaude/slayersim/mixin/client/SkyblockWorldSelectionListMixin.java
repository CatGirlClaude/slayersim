package catgirlclaude.slayersim.mixin.client;

import catgirlclaude.slayersim.client.SkyblockWorldDividerEntry;
import catgirlclaude.slayersim.client.SkyblockWorldListHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Pins SkyBlock worlds at the top of the Singleplayer {@link WorldSelectionList} and inserts
 * a non-selectable visual divider between pinned SkyBlock worlds and normal worlds.
 */
@Mixin(WorldSelectionList.class)
public abstract class SkyblockWorldSelectionListMixin extends ObjectSelectionList<WorldSelectionList.Entry> {

    @Shadow
    @Final
    private WorldSelectionList.EntryType entryType;

    @Shadow
    private boolean filterAccepts(String filter, LevelSummary summary) {
        return false;
    }

    @Shadow
    private void notifyListUpdated() {
    }

    @Shadow
    public abstract Optional<WorldSelectionList.WorldListEntry> getSelectedOpt();

    @Shadow
    public abstract void setSelected(WorldSelectionList.Entry entry);

    protected SkyblockWorldSelectionListMixin(
            Minecraft minecraft,
            int width,
            int height,
            int y,
            int itemHeight
    ) {
        super(minecraft, width, height, y, itemHeight);
    }

    @Inject(method = "fillLevels", at = @At("HEAD"), cancellable = true)
    private void slayersim$pinSkyblockWorlds(String filter, List<LevelSummary> levels, CallbackInfo ci) {
        if (this.entryType != WorldSelectionList.EntryType.SINGLEPLAYER) {
            return;
        }

        String selectedId = this.getSelectedOpt()
                .map(entry -> entry.getLevelSummary().getLevelId())
                .orElse(null);

        String lowerFilter = filter == null ? "" : filter.toLowerCase(Locale.ROOT);
        List<LevelSummary> filtered = levels.stream()
                .filter(summary -> this.filterAccepts(lowerFilter, summary)
                        || SkyblockWorldListHelper.matchesExtraFilter(
                                lowerFilter,
                                summary.getLevelId(),
                                summary.getLevelName(),
                                SkyblockWorldListHelper.isSkyblockWorld(summary)))
                .toList();

        SkyblockWorldListHelper.PartitionedWorlds<LevelSummary> partitioned =
                SkyblockWorldListHelper.partitionWorlds(
                        filtered,
                        SkyblockWorldListHelper::isSkyblockWorld,
                        SkyblockWorldListHelper::isDedicatedSkyblockWorld
                );

        this.clearEntries();
        WorldSelectionList self = (WorldSelectionList) (Object) this;
        WorldSelectionList.WorldListEntry toSelect = null;

        for (LevelSummary summary : partitioned.pinned()) {
            WorldSelectionList.WorldListEntry entry = self.new WorldListEntry(self, summary);
            this.addEntry(entry);
            if (selectedId != null && selectedId.equals(summary.getLevelId())) {
                toSelect = entry;
            }
        }

        if (partitioned.hasDivider()) {
            this.addEntry(
                    new SkyblockWorldDividerEntry(this.minecraft),
                    SkyblockWorldListHelper.DIVIDER_HEIGHT
            );
        }

        for (LevelSummary summary : partitioned.normal()) {
            WorldSelectionList.WorldListEntry entry = self.new WorldListEntry(self, summary);
            this.addEntry(entry);
            if (selectedId != null && selectedId.equals(summary.getLevelId())) {
                toSelect = entry;
            }
        }

        this.setSelected(toSelect);
        this.notifyListUpdated();
        ci.cancel();
    }

    @Inject(
            method = "setSelected(Lnet/minecraft/client/gui/screens/worldselection/WorldSelectionList$Entry;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void slayersim$preventSelectingDivider(WorldSelectionList.Entry entry, CallbackInfo ci) {
        if (entry instanceof SkyblockWorldDividerEntry) {
            ci.cancel();
        }
    }
}
