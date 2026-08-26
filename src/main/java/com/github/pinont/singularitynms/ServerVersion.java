package com.github.pinont.singularitynms;

import org.bukkit.Bukkit;

/**
 * Immutable snapshot of the running server's Minecraft version.
 * Latest-only policy: we target the current stable line (26.2.x today)
 * and gate any version-sensitive NMS call sites behind this record.
 *
 * Never parse package names for versions — CraftBukkit is no longer
 * relocated as of 1.20.5, so that trick is dead.
 */
public record ServerVersion(String release, int dataVersion) {

    /**
     * Captures the current server version, e.g. ServerVersion.of("26.2", 4321).
     */
    public static ServerVersion capture() {
        return new ServerVersion(Bukkit.getMinecraftVersion(), Bukkit.getUnsafe().getDataVersion());
    }

    public boolean atLeast(String otherRelease) {
        return compareRelease(release, otherRelease) >= 0;
    }

    /**
     * Numeric-aware comparison of dotted releases ("26.2" vs "26.10").
     */
    static int compareRelease(String a, String b) {
        String[] pa = a.split("\\.");
        String[] pb = b.split("\\.");
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            int va = i < pa.length ? Integer.parseInt(pa[i]) : 0;
            int vb = i < pb.length ? Integer.parseInt(pb[i]) : 0;
            if (va != vb) return Integer.compare(va, vb);
        }
        return 0;
    }

    @Override
    public String toString() {
        return "MC " + release + " (data " + dataVersion + ")";
    }
}
