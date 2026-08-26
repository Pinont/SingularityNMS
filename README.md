# SingularityNMS

The NMS (net.minecraft.server) module of the **Singularity Project** — the only place allowed to
import `net.minecraft.*` directly. Built with **Gradle + paperweight-userdev** (the rest of
Singularity stays Maven).

## Why this exists

Bukkit/Paper API can't do everything: raw protocol packets, advanced NBT, pre-spawn entity
construction, handle access. This module wraps those internals behind a tiny facade
(`SingularityNMS`) so no other Singularity code ever touches internals.

Because Singularity is **latest-only** (MC 26.2+ today), we compile directly against Mojang-mapped
internals — no version matrix, no reflection gymnastics, and since MC 26.1 the server is fully
unobfuscated anyway.

## Build

```bash
./gradlew build          # requires JDK 25 (toolchain auto-provisions)
./gradlew publish        # GitHub Packages
```

First run downloads/patches a dev bundle of the Paper server — expect a few minutes.

## Rules

1. `net.minecraft.*` / `org.bukkit.craftbukkit.*` imports live ONLY in this project.
2. API-first: internals only where Bukkit/Paper API genuinely can't do it.
3. Folia-safe: callers schedule on the owning region/entity thread before invoking facade methods.
4. Every Minecraft release: review + bump here first; breakage is contained in this module.

## Integration

Consumers get this via the bootstrap plugin model: SingularityLib depends on SingularityNMS,
everything else goes through SingularityLib's API. Publishing target: GitHub Packages
(`com.github.pinont:singularitynms`).
