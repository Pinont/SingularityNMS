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
./gradlew test         # JUnit 5 unit tests (see Testing below)
./gradlew publish      # GitHub Packages (io.github.pinont:singularitynms)
```
Local toolchain on this machine: `~/dev-tools/jdk-*` + `~/dev-tools/gradle-9.7.1` (wrapper preferred).
Set `JAVA_HOME` to the JDK 25 dir when running gradle commands manually.

## Testing
Pure JUnit 5 unit tests run against the REAL Mojang-mapped `net.minecraft.*` classes from the
dev bundle — no server, no MockBukkit.
- `NbtCompoundTest` (29) — wrapper round-trips via the public `empty()`/`wrap(CompoundTag)` seams.
- `ServerVersionTest` (10) — `compareRelease` ordering + `atLeast` gates (package-private static, same-package test).
- Why NOT MockBukkit / headless server (both verified, both dead ends, 2026-02-06):
  1. MockBukkit jar ships ZERO `org.bukkit.craftbukkit.*` internals (only `org.mockbukkit.*` mocks), so it
     can't construct real NMS ItemStacks; `MockBukkit.mock()` also dies with
     `RegistryKeyImpl[key=minecraft:attribute] ... not available yet` on this classpath.
  2. `Bootstrap.bootStrap()` in a plain test JVM dies with `IllegalStateException: Game version not set`
     (needs the server's own `SharedConstants.setGameVersion` bootstrap path).
  Reproduce with `-Dsingularitynms.mockbukkit.probe=true` / `-Dsingularitynms.headless.enabled=true`
  (both suites are Assumptions-skipped by default; `ItemNbtRoundTripTest` holds the factory/applyTo
  coverage and should be flipped on if a headless bootstrap ever works).

## Code layout
`io.github.pinont.singularitynms` (package root):
- `ServerVersion.java` — record of `{release, dataVersion}` via `Bukkit.getMinecraftVersion()` +
  `getDataVersion()`; dotted-numeric compare. Never parse package names (dead since 1.20.5).
- `SingularityNMS.java` — static facade: `version()`, `handle(Player)`, `sendPacket(Player, Packet)`,
  `broadcastTracked(Entity, Packet)`, `nbt(ItemStack)` / `nbt(Entity)` / `nbt()`.
- `nbt/NbtCompound.java` — typed view over `net.minecraft.nbt.CompoundTag`. Items read/write the
  `minecraft:custom_data` component (`CustomData.copyTag()` / `CustomData.of()`); item writes MUST go
  back through `applyTo(ItemStack)` (Bukkit stacks are value copies). Entities serialize via
  `Entity.save(ValueOutput)` into `TagValueOutput.createWithContext(collector, entity.registryAccess())`;
  passengers return empty (vanilla saves them on their vehicle). MC 26.x has NO plain
  `ItemStack.save(CompoundTag)` anymore — codec/ValueInput-Output pipeline only.

## Hard rules
1. Zero `net.minecraft.*` / CraftBukkit imports outside this repo.
2. API-first: internals only where Paper API genuinely can't do it; note the API gap in Javadoc.
3. Folia-safe: facade methods assume the caller scheduled work onto the owning region/entity thread.
4. Latest-only: target current stable line; every MC release = review/bump THIS repo first,
   then dependents. Breakage here is expected and contained.
5. No code from kangarko/Foundation (license-incompatible with MIT); architecture inspiration only.

## Known state / next steps
- Facade + NBT layer compile green on Paper 26.2 dev bundle (verified 2026-02-06).
- Publishing: GitHub Packages wired (`maven-publish` → maven.pkg.github.com/Pinont/SingularityNMS,
  creds from GITHUB_ACTOR/GITHUB_TOKEN env with findProperty fallback); CI publishes on push to main
  and `v*` tags (.github/workflows/build.yml `publish` job). GH Packages allows re-publishing
  `-SNAPSHOT` versions but NOT release versions — bump `version` before tagging.
- Next capabilities queued: pre-spawn entity construction, packet listener hooks, ListTag helpers.
- Integration contract with SingularityLib TBD once lib v2 lands (bootstrap plugin model).
- Known-fixed bug (2026-02-06): `getOrCreateCompound` used to delegate to
  `CompoundTag.getCompoundOrEmpty`, which returns a DETACHED fresh tag — writes through the returned
  view were silently lost. Now attaches explicitly; regression-tested.
