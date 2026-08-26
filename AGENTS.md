# AGENTS.md — SingularityNMS

## What this is
The NMS module of the **Singularity Project** — the ONLY code in the whole project allowed to import
`net.minecraft.*` / `org.bukkit.craftbukkit.*`. Wraps server internals behind a tiny facade so
SingularityLib consumers never touch internals themselves.

| Repo | Role |
|---|---|
| `SingularityLib` | Core framework (Maven) — future consumer of this module |
| `Singularity-DevTool` | In-game debug tool |
| `SingularityPlugin` | Starter template |
| **SingularityNMS** (this repo) | Server-internals facade: packets, handles, advanced NBT, pre-spawn entities |

## Why Gradle + paperweight-userdev
The only official supported way to compile against internals. Dev bundle (`paperDevBundle("26.2.build.+")`)
includes paper-api AND mojang-mapped `net.minecraft.*` — never add a separate `paper-api` dependency.
MC 26.1+ servers are fully unobfuscated → Mojang-mapped output IS production-ready;
**do not wire `reobfJar` into assemble** (26.x dev bundles provide no reobf mappings).

## Build & publish
```bash
./gradlew build        # JDK 25 toolchain (auto-provisioned); first run patches dev bundle (~1-2 min)
./gradlew publish      # GitHub Packages (com.github.pinont:singularitynms)
```
Local toolchain on this machine: `~/dev-tools/jdk-*` + `~/dev-tools/gradle-9.7.1` (wrapper preferred).
Set `JAVA_HOME` to the JDK 25 dir when running gradle commands manually.

## Code layout
`com.github.pinont.singularitynms` (package root):
- `ServerVersion.java` — record of `{release, dataVersion}` via `Bukkit.getMinecraftVersion()` +
  `getDataVersion()`; dotted-numeric compare. Never parse package names (dead since 1.20.5).
- `SingularityNMS.java` — static facade: `version()`, `handle(Player)`, `sendPacket(Player, Packet)`,
  `broadcastTracked(Entity, Packet)`. Planned: advanced NBT read/write, pre-spawn entity builder.

## Hard rules
1. Zero `net.minecraft.*` / CraftBukkit imports outside this repo.
2. API-first: internals only where Paper API genuinely can't do it; note the API gap in Javadoc.
3. Folia-safe: facade methods assume the caller scheduled work onto the owning region/entity thread.
4. Latest-only: target current stable line; every MC release = review/bump THIS repo first,
   then dependents. Breakage here is expected and contained.
5. No code from kangarko/Foundation (license-incompatible with MIT); architecture inspiration only.

## Known state / next steps
- Facade skeleton compiles green on Paper 26.2 dev bundle (verified 2026-02-06).
- Next capabilities queued: NBT access layer, pre-spawn entity construction, packet listener hooks.
- Publishing pipeline (GitHub Packages) not yet wired into CI.
- Integration contract with SingularityLib TBD once lib v2 lands (bootstrap plugin model).
