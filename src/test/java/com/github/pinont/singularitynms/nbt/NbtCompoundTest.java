package com.github.pinont.singularitynms.nbt;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the {@link NbtCompound} typed wrapper.
 *
 * <p>Deliberately <b>no server</b>: these exercise the wrapper over a raw
 * {@link CompoundTag} created through the public {@link NbtCompound#empty()} and
 * {@link NbtCompound#wrap(CompoundTag)} seams. The item/entity factories
 * ({@code ofItemStack}/{@code ofEntity}) and {@code applyTo} need a live
 * CraftBukkit server and are covered separately (or not at all) — see
 * {@code ItemNbtRoundTripTest} when a headless server exists.</p>
 */
class NbtCompoundTest {

    // ------------------------------------------------------------------
    // String round-trip
    // ------------------------------------------------------------------

    @Test
    void string_roundTrips() {
        NbtCompound tag = NbtCompound.empty();
        tag.putString("name", "Pinont");
        assertEquals("Pinont", tag.getString("name"));
        assertEquals("Pinont", tag.getString("name", "fallback"));
        assertTrue(tag.contains("name"));
        assertEquals(1, tag.size());
    }

    @Test
    void string_missingKeyReturnsEmptyOrFallback() {
        NbtCompound tag = NbtCompound.empty();
        assertEquals("", tag.getString("missing"));
        assertEquals("dflt", tag.getString("missing", "dflt"));
        assertFalse(tag.contains("missing"));
        assertTrue(tag.isEmpty());
        assertEquals(0, tag.size());
    }

    // ------------------------------------------------------------------
    // primitive round-trips
    // ------------------------------------------------------------------

    @Test
    void int_roundTrips() {
        NbtCompound tag = NbtCompound.empty();
        tag.putInt("level", 42);
        assertEquals(42, tag.getInt("level"));
        assertEquals(42, tag.getInt("level", 1));
    }

    @Test
    void int_missingKeyReturnsZeroOrFallback() {
        NbtCompound tag = NbtCompound.empty();
        assertEquals(0, tag.getInt("missing"));
        assertEquals(-7, tag.getInt("missing", -7));
    }

    @Test
    void long_roundTrips() {
        NbtCompound tag = NbtCompound.empty();
        tag.putLong("ticks", 9_000_000_000L);
        assertEquals(9_000_000_000L, tag.getLong("ticks"));
        assertEquals(9_000_000_000L, tag.getLong("ticks", 1L));
    }

    @Test
    void long_missingKeyReturnsZeroOrFallback() {
        NbtCompound tag = NbtCompound.empty();
        assertEquals(0L, tag.getLong("missing"));
        assertEquals(123L, tag.getLong("missing", 123L));
    }

    @Test
    void double_roundTrips() {
        NbtCompound tag = NbtCompound.empty();
        tag.putDouble("health", 19.5);
        assertEquals(19.5, tag.getDouble("health"), 1e-9);
        assertEquals(19.5, tag.getDouble("health", 1.0), 1e-9);
    }

    @Test
    void double_missingKeyReturnsZeroOrFallback() {
        NbtCompound tag = NbtCompound.empty();
        assertEquals(0.0, tag.getDouble("missing"), 1e-9);
        assertEquals(2.5, tag.getDouble("missing", 2.5), 1e-9);
    }

    // ------------------------------------------------------------------
    // boolean — byte-backed, vanilla semantics
    // ------------------------------------------------------------------

    @Test
    void boolean_roundTrips() {
        NbtCompound tag = NbtCompound.empty();
        tag.putBoolean("enabled", true);
        assertTrue(tag.getBoolean("enabled"));
        assertTrue(tag.getBoolean("enabled", false));

        tag.putBoolean("disabled", false);
        assertFalse(tag.getBoolean("disabled"));
        assertFalse(tag.getBoolean("disabled", true));
    }

    @Test
    void boolean_missingKeyReturnsFalseOrFallback() {
        NbtCompound tag = NbtCompound.empty();
        assertFalse(tag.getBoolean("missing"));
        assertTrue(tag.getBoolean("missing", true));
    }

    @Test
    void boolean_isStoredAsByte() {
        // NBT has no boolean type — verify the vanilla byte-backed storage
        NbtCompound tag = NbtCompound.empty();
        tag.putBoolean("flag", true);
        assertEquals((byte) 1, tag.raw().getByte("flag").orElseThrow());
    }

    // ------------------------------------------------------------------
    // byte array
    // ------------------------------------------------------------------

    @Test
    void byteArray_roundTrips() {
        NbtCompound tag = NbtCompound.empty();
        byte[] data = {1, 2, 3, -1, 127};
        tag.putByteArray("payload", data);
        assertArrayEquals(data, tag.getByteArray("payload"));
        assertArrayEquals(data, tag.getByteArray("payload", new byte[] {9}));
    }

    @Test
    void byteArray_missingKeyReturnsEmptyOrFallback() {
        NbtCompound tag = NbtCompound.empty();
        assertArrayEquals(new byte[0], tag.getByteArray("missing"));
        assertArrayEquals(new byte[] {9, 8}, tag.getByteArray("missing", new byte[] {9, 8}));
    }

    @Test
    void byteArray_longerThan254BytesRoundTrips() {
        // vanilla's old 254-byte cap is long gone; ensure larger payloads work.
        NbtCompound tag = NbtCompound.empty();
        byte[] data = new byte[512];
        for (int i = 0; i < data.length; i++) {
            data[i] = (byte) i;
        }
        tag.putByteArray("payload", data);
        assertArrayEquals(data, tag.getByteArray("payload"));
    }

    // ------------------------------------------------------------------
    // nested compounds
    // ------------------------------------------------------------------

    @Test
    void compound_putAndGet() {
        NbtCompound tag = NbtCompound.empty();
        NbtCompound child = NbtCompound.empty();
        child.putString("inner", "value");

        tag.putCompound("child", child);
        NbtCompound readBack = tag.getCompound("child");
        assertEquals("value", readBack.getString("inner"));
        assertTrue(tag.contains("child"));
    }

    @Test
    void compound_putCopiesChildNotAliases() {
        NbtCompound tag = NbtCompound.empty();
        NbtCompound child = NbtCompound.empty();
        child.putString("k", "v1");

        tag.putCompound("child", child);
        assertNotSame(child.raw(), tag.getCompound("child").raw());

        // mutating the original child after put must NOT affect the stored copy
        child.putString("k", "v2");
        assertEquals("v1", tag.getCompound("child").getString("k"));
    }

    @Test
    void compound_getMissingReturnsNull() {
        NbtCompound tag = NbtCompound.empty();
        assertNull(tag.getCompound("missing"));
    }

    @Test
    void compound_getOrCreateAttachesEmptyCompound() {
        NbtCompound tag = NbtCompound.empty();
        NbtCompound child = tag.getOrCreateCompound("child");
        child.putInt("x", 5);

        // the created compound is persisted within the parent (regression guard:
        // CompoundTag.getCompoundOrEmpty returns a DETACHED tag — this used to lose writes)
        assertEquals(5, tag.getCompound("child").getInt("x"));
        assertTrue(tag.contains("child"));
    }

    @Test
    void compound_getOrCreateReplacesNonCompoundValue() {
        NbtCompound tag = NbtCompound.empty();
        tag.putString("child", "not a compound");
        NbtCompound child = tag.getOrCreateCompound("child");
        child.putInt("x", 5);
        assertEquals(5, tag.getCompound("child").getInt("x"));
    }

    // ------------------------------------------------------------------
    // removal
    // ------------------------------------------------------------------

    @Test
    void remove_deletesKey() {
        NbtCompound tag = NbtCompound.empty();
        tag.putString("name", "Pinont");
        tag.remove("name");
        assertFalse(tag.contains("name"));
        assertTrue(tag.isEmpty());
    }

    @Test
    void remove_absentKeyIsNoOp() {
        NbtCompound tag = NbtCompound.empty();
        tag.putInt("keep", 1);
        tag.remove("missing");
        assertTrue(tag.contains("keep"));
        assertEquals(1, tag.size());
    }

    // ------------------------------------------------------------------
    // key set / emptiness
    // ------------------------------------------------------------------

    @Test
    void keySet_reflectsWrittenKeys() {
        NbtCompound tag = NbtCompound.empty();
        tag.putString("a", "1");
        tag.putInt("b", 2);
        tag.putDouble("c", 3.0);
        assertEquals(Set.of("a", "b", "c"), tag.keySet());
    }

    @Test
    void isEmpty_and_size_trackState() {
        NbtCompound tag = NbtCompound.empty();
        assertTrue(tag.isEmpty());
        assertEquals(0, tag.size());

        tag.putInt("x", 1);
        assertFalse(tag.isEmpty());
        assertEquals(1, tag.size());

        tag.remove("x");
        assertTrue(tag.isEmpty());
    }

    // ------------------------------------------------------------------
    // wrap seam + deep copy + escapes
    // ------------------------------------------------------------------

    @Test
    void wrap_operatesOnTheSameUnderlyingTag() {
        CompoundTag raw = new CompoundTag();
        raw.putString("name", "raw");
        NbtCompound tag = NbtCompound.wrap(raw);
        assertEquals("raw", tag.getString("name"));
        tag.putInt("extra", 1);
        // same instance: mutation is visible on the raw tag
        assertTrue(raw.contains("extra"));
    }

    @Test
    void deepCopy_producesIndependentTag() {
        NbtCompound tag = NbtCompound.empty();
        tag.putString("name", "original");

        NbtCompound copy = tag.deepCopy();
        assertNotSame(tag.raw(), copy.raw());
        assertEquals(tag, copy);

        copy.putString("name", "changed");
        assertEquals("original", tag.getString("name"));
        assertEquals("changed", copy.getString("name"));
    }

    @Test
    void asSnbt_rendersCompoundSyntax() {
        NbtCompound tag = NbtCompound.empty();
        tag.putString("name", "Pinont");
        tag.putInt("level", 42);
        String snbt = tag.asSnbt();
        assertTrue(snbt.startsWith("{"), snbt);
        assertTrue(snbt.endsWith("}"), snbt);
        assertTrue(snbt.contains("name"), snbt);
        assertTrue(snbt.contains("42"), snbt);
    }

    @Test
    void equality_isContentBased() {
        NbtCompound a = NbtCompound.empty();
        NbtCompound b = NbtCompound.empty();
        a.putInt("x", 1);
        b.putInt("x", 1);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());

        b.putInt("x", 2);
        assertFalse(a.equals(b));
    }

    // ------------------------------------------------------------------
    // defensive behavior
    // ------------------------------------------------------------------

    @Test
    void putCompound_nullChildThrows() {
        NbtCompound tag = NbtCompound.empty();
        assertThrows(NullPointerException.class, () -> tag.putCompound("child", null));
    }

    @Test
    void getString_doesNotCoerceWrongType() {
        // getStringOr on a non-string key returns the default (no type coercion)
        NbtCompound tag = NbtCompound.empty();
        tag.putInt("level", 42);
        assertEquals("", tag.getString("level"));
        assertEquals("nope", tag.getString("level", "nope"));
    }
}