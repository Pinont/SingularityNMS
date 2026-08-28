package com.github.pinont.singularitynms;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link ServerVersion}.
 *
 * <p>These are pure tests: the {@link ServerVersion#compareRelease(String, String)} logic
 * is package-visible static and needs no server, so it is exercised directly. The
 * {@code capture()} factory needs a live {@link org.bukkit.Bukkit} and is therefore not
 * tested here.</p>
 */
class ServerVersionTest {

    // ------------------------------------------------------------------
    // compareRelease — dotted numeric ordering
    // ------------------------------------------------------------------

    @Test
    void compareRelease_ordersMinorDigitsNumerically() {
        // "26.10" must NOT sort before "26.2" (string compare would flip this)
        assertTrue(ServerVersion.compareRelease("26.10", "26.2") > 0);
        assertTrue(ServerVersion.compareRelease("26.2", "26.10") < 0);
        assertTrue(ServerVersion.compareRelease("26.2", "26.2") == 0);
    }

    @Test
    void compareRelease_ordersMajorVersions() {
        assertTrue(ServerVersion.compareRelease("27.0", "26.2") > 0);
        assertTrue(ServerVersion.compareRelease("26.0", "26.2") < 0);
        assertTrue(ServerVersion.compareRelease("1.20.5", "1.21") < 0);
    }

    @Test
    void compareRelease_treatsMissingTrailingSegmentsAsZero() {
        // "26" == "26.0" == "26.0.0"
        assertEquals(0, ServerVersion.compareRelease("26", "26.0"));
        assertEquals(0, ServerVersion.compareRelease("26", "26.0.0"));
        assertTrue(ServerVersion.compareRelease("26.2.1", "26.2") > 0);
        assertTrue(ServerVersion.compareRelease("26.2", "26.2.1") < 0);
    }

    @Test
    void compareRelease_treatsTripleDottedVersions() {
        assertTrue(ServerVersion.compareRelease("26.2.3", "26.2.10") < 0);
        assertTrue(ServerVersion.compareRelease("26.2.10", "26.2.3") > 0);
        assertEquals(0, ServerVersion.compareRelease("26.2.3", "26.2.3"));
    }

    @Test
    void compareRelease_isSymmetric() {
        String[][] pairs = {{"26.2", "26.10"}, {"1.21.4", "1.21"}, {"25", "26.0"}};
        for (String[] pair : pairs) {
            int forward = ServerVersion.compareRelease(pair[0], pair[1]);
            int backward = ServerVersion.compareRelease(pair[1], pair[0]);
            assertEquals(-forward, backward, "antisymmetry for " + pair[0] + " vs " + pair[1]);
        }
    }

    // ------------------------------------------------------------------
    // atLeast — the version gate used by call sites
    // ------------------------------------------------------------------

    @Test
    void atLeast_acceptsEqualAndNewer() {
        ServerVersion current = new ServerVersion("26.2", 4321);
        assertTrue(current.atLeast("26.2"));
        assertTrue(current.atLeast("26.1"));
        assertTrue(current.atLeast("25.0"));
        assertTrue(current.atLeast("26"));
    }

    @Test
    void atLeast_rejectsNewerReleases() {
        ServerVersion current = new ServerVersion("26.2", 4321);
        assertFalse(current.atLeast("26.3"));
        assertFalse(current.atLeast("26.10"));
        assertFalse(current.atLeast("27.0"));
    }

    @Test
    void atLeast_isNumericNotLexicographic() {
        // "26.10" is newer than "26.2" even though lexicographically "26.10" < "26.2"
        ServerVersion current = new ServerVersion("26.10", 9999);
        assertTrue(current.atLeast("26.2"));
        assertFalse(new ServerVersion("26.2", 4321).atLeast("26.10"));
    }

    // ------------------------------------------------------------------
    // record behavior
    // ------------------------------------------------------------------

    @Test
    void record_holdsReleaseAndDataVersion() {
        ServerVersion v = new ServerVersion("26.2", 4321);
        assertEquals("26.2", v.release());
        assertEquals(4321, v.dataVersion());
    }

    @Test
    void record_toString_isReadable() {
        assertEquals("MC 26.2 (data 4321)", new ServerVersion("26.2", 4321).toString());
    }
}