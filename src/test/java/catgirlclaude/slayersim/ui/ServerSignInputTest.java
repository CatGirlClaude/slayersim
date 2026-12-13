package catgirlclaude.slayersim.ui;

import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.entity.SignText;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerSignInputTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void buildSignUpdateTagEncodesFrontAndBackTextWithoutWorldMutation() {
        HolderLookup.Provider registries = VanillaRegistries.createLookup();
        CompoundTag tag = ServerSignInput.buildSignUpdateTag(
                registries,
                "",
                "^^^^^^^^^^^^^^^",
                "Enter search",
                "query above"
        );

        assertTrue(tag.contains("front_text"));
        assertTrue(tag.contains("back_text"));
        assertFalse(tag.getBooleanOr("is_waxed", true));

        SignText decodedFront = SignText.DIRECT_CODEC
                .parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("front_text"))
                .getOrThrow();
        assertEquals("", decodedFront.getMessage(0, false).getString());
        assertEquals("^^^^^^^^^^^^^^^", decodedFront.getMessage(1, false).getString());
        assertEquals("Enter search", decodedFront.getMessage(2, false).getString());
        assertEquals("query above", decodedFront.getMessage(3, false).getString());
    }
}
