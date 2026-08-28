package com.github.pinont.singularitynms.probe;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Deterministic probe: does MockBukkit work on THIS classpath (paperweight dev
 * bundle supplying the real Mojang-mapped server jar)?
 *
 * <p><b>Verified outcome (2026-02-06): NO.</b> {@code MockBukkit.mock()} dies with
 * {@code IllegalArgumentException: RegistryKeyImpl[key=minecraft:attribute] points
 * to a registry that is not available yet} — its {@code ServerMock} boot hooks into a
 * {@code PaperRegistryAccess} that is incompatible with the real mapped server's
 * registry lifecycle, and MockBukkit ships no {@code org.bukkit.craftbukkit.*}
 * internals at all (its jar contains only {@code org.mockbukkit.*} + io.papermc mocks),
 * so it cannot construct real NMS {@code ItemStack}s on this classpath either.</p>
 *
 * <p>This probe is skipped by default. Re-run it with
 * {@code -Dsingularitynms.mockbukkit.probe=true} to reproduce the failure.</p>
 *
 * <p>Consequence: the NBT suites use real {@code net.minecraft.nbt.*} classes from the
 * dev bundle directly (pure unit tests via {@code NbtCompound.wrap(CompoundTag)}), no
 * server required — see {@code NbtCompoundTest} and {@code ServerVersionTest}.</p>
 */
class MockBukkitProbeTest {

    @Test
    void mockBukkitCannotBootAgainstDevBundle() {
        Assumptions.assumeTrue(
                Boolean.getBoolean("singularitynms.mockbukkit.probe"),
                "probe disabled by default; pass -Dsingularitynms.mockbukkit.probe=true to run"
        );
        MockBukkit.mock();
        assertNotNull(MockBukkit.createMockPlugin());
    }
}