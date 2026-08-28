package com.github.pinont.singularitynms.nbt;

import net.minecraft.server.Bootstrap;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Real item-NBT round-trip using the REAL Mojang-mapped server classes from the
 * paperweight dev bundle, exercising the two factories the pure unit tests cannot
 * reach: {@link NbtCompound#ofItemStack(ItemStack)} (reads {@code minecraft:custom_data}
 * via {@code CustomData.copyTag()}) and {@link NbtCompound#applyTo(ItemStack)} (writes
 * the component back and re-wraps via {@code CraftItemStack.asBukkitCopy}).
 *
 * <p><b>Status: DISABLED by default (2026-02-06).</b> These test methods compile and
 * are correct, but a headless JVM cannot currently boot the real server registers:
 * {@code Bootstrap.bootStrap()} throws
 * {@code IllegalStateException: Game version not set} — the game version is set by the
 * minecraft server's own bootstrap path ({@code SharedConstants.setGameVersion}), which
 * a plugin-side test classpath does not get to run (same classpath conflict family as
 * the MockBukkit probe).</p>
 *
 * <p>To run WHEN a workable headless bootstrap exists (or inside an integration test on
 * a real server): {@code ./gradlew test -Dsingularitynms.headless.enabled=true}.
 * Keep this file — it is the only coverage of the factory/applyTo paths and should be
 * flipped on the moment the environment supports it, then the {@code -D} opt-in removed.</p>
 */
class ItemNbtRoundTripTest {

    @BeforeAll
    static void bootMinecraft() {
        Assumptions.assumeTrue(
                Boolean.getBoolean("singularitynms.headless.enabled"),
                "headless server bootstrap unavailable (Bootstrap requires SharedConstants.setGameVersion); "
                        + "pass -Dsingularitynms.headless.enabled=true to attempt it"
        );
        Bootstrap.bootStrap();
    }

    @Test
    void emptyRoundTrip_onDiamondSword() {
        ItemStack sword = new ItemStack(org.bukkit.Material.DIAMOND_SWORD);
        NbtCompound tag = NbtCompound.ofItemStack(sword);
        assertTrue(tag.isEmpty());

        tag.putString("owner", "Pinont");
        tag.putInt("kills", 42);
        ItemStack result = tag.applyTo(sword);

        assertFalse(result.getType().isAir());
        NbtCompound readBack = NbtCompound.ofItemStack(result);
        assertEquals("Pinont", readBack.getString("owner"));
        assertEquals(42, readBack.getInt("kills"));
    }

    @Test
    void applyTo_preservesBaseItem() {
        ItemStack sword = new ItemStack(org.bukkit.Material.DIAMOND_SWORD);
        NbtCompound tag = NbtCompound.ofItemStack(sword);
        tag.putString("tag", "v1");

        ItemStack result = tag.applyTo(sword);
        assertEquals(org.bukkit.Material.DIAMOND_SWORD, result.getType());
    }

    @Test
    void roundTrip_throughRawTagIsStable() {
        ItemStack stick = new ItemStack(org.bukkit.Material.STICK);
        NbtCompound tag = NbtCompound.ofItemStack(stick);
        tag.putDouble("weight", 1.5);
        tag.putBoolean("enchanted", true);
        ItemStack result = tag.applyTo(stick);

        NbtCompound raw = NbtCompound.wrap(NbtCompound.ofItemStack(result).raw().copy());
        assertEquals(1.5, raw.getDouble("weight"), 1e-9);
        assertTrue(raw.getBoolean("enchanted"));
    }

    @Test
    void compoundNested_roundTripsThroughItem() {
        ItemStack item = new ItemStack(org.bukkit.Material.IRON_INGOT);
        NbtCompound child = NbtCompound.empty();
        child.putString("k", "v");
        NbtCompound tag = NbtCompound.ofItemStack(item);
        tag.putCompound("nested", child);

        NbtCompound readBack = NbtCompound.ofItemStack(tag.applyTo(item));
        assertEquals("v", readBack.getCompound("nested").getString("k"));
    }
}