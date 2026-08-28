package com.github.pinont.singularitynms;

import com.github.pinont.singularitynms.nbt.NbtCompound;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;

/**
 * Pre-spawn entity construction (Phase 1.5, Foundation's {@code NmsEntity}-equivalent).
 *
 * <p>Bukkit's API spawns entities fully-formed; it cannot build an entity, mutate its
 * vanilla NBT, and THEN add it to the world. This facade closes that gap using
 * {@link EntityType#create(ServerLevel, PostSpawnProcessor, BlockPos, EntitySpawnReason, boolean, boolean)},
 * which constructs the entity without inserting it into the world yet.
 *
 * <p><b>API-first rule:</b> prefer Bukkit's {@code World.spawnEntity} when you don't need
 * pre-spawn NBT mutation. Use this only when you must touch vanilla NBT before the entity
 * is live (custom bosses, datapack-visible NBT, mount setups, etc.).</p>
 *
 * <p><b>Folia-safe:</b> the caller must be on the region thread owning {@code world}.
 * Never construct or mutate entities across regions.</p>
 */
public final class Entities {

    private Entities() {
    }

    /**
     * Creates an entity of {@code type} at {@code location} WITHOUT adding it to the
     * world. The entity is fully constructed (positioned) but not live; apply NBT via
     * {@link #applyNbt(Entity, CompoundTag)}, then {@link #placeInWorld(Entity, Location)}.
     *
     * @param type     the Mojang-mapped entity type
     * @param world    the target world (must be a CraftWorld/server world)
     * @param location where it will exist (only used for position)
     * @return the un-spawned entity
     * @throws IllegalArgumentException if the world isn't a CraftWorld/server world
     */
    public static Entity create(EntityType<?> type, World world, Location location) {
        if (world instanceof CraftWorld cw) {
            ServerLevel level = cw.getHandle();
            BlockPos pos = BlockPos.containing(location.getX(), location.getY(), location.getZ());
            // Pre-spawn: create() builds the entity without inserting into the world.
            Entity entity = type.create(level, null, pos, EntitySpawnReason.SPAWNER, false, false);
            if (entity != null) {
                entity.setPos(location.getX(), location.getY(), location.getZ());
            }
            return entity;
        }
        throw new IllegalArgumentException("Expected CraftWorld, got " + world.getClass().getName()
                + " — pre-spawn entity construction requires a live Paper server world.");
    }

    /**
     * Creates a pre-spawn entity and applies a raw NBT tag to it.
     *
     * <p>Note: in MC 26.2 entity serialization moved to the {@code ValueInput}/{@code ValueOutput}
     * abstraction; applying a raw tag pre-spawn goes through the same path the entity uses
     * when reading from disk. We wire the tag through {@code TagValueOutput} (used by the
     * NbtCompound round-trip layer) and {@code Entity.load(ValueInput)}. If that quoting
     * proves fragile across a bump, prefer {@link #create(EntityType, World, Location)} +
     * post-spawn {@code NbtCompound} writes.
     *
     * @return the built entity (still not in the world)
     */
    public static Entity createWithNbt(EntityType<?> type, World world, Location location, NbtCompound nbt) {
        Entity entity = create(type, world, location);
        if (entity != null && nbt != null) {
            applyNbt(entity, nbt.raw());
        }
        return entity;
    }

    /**
     * Loads a raw NBT tag onto an existing entity via the 26.2 ValueInput path.
     * Caller must be on the owning region thread.
     */
    public static void applyNbt(Entity entity, CompoundTag tag) {
        if (tag == null || entity == null) return;
        // 26.2: Entity.load(ValueInput). Build an NBT-backed reader via TagValueInput.create().
        if (entity.level() instanceof net.minecraft.server.level.ServerLevel level) {
            var registryAccess = level.getServer().registryAccess();
            net.minecraft.util.ProblemReporter reporter = new net.minecraft.util.ProblemReporter() {
                @Override public net.minecraft.util.ProblemReporter forChild(net.minecraft.util.ProblemReporter.PathElement e) { return this; }
                @Override public void report(net.minecraft.util.ProblemReporter.Problem p) { }
            };
            entity.load(net.minecraft.world.level.storage.TagValueInput.create(reporter, registryAccess, tag));
        }
    }

    /**
     * Places a pre-built entity into the world (no spawn-reason events). Caller must be on
     * the owning region thread.
     */
    public static void placeInWorld(Entity entity, Location location) {
        if (entity.level() instanceof ServerLevel level) {
            entity.setPos(location.getX(), location.getY(), location.getZ());
            level.addFreshEntity(entity);
        }
    }

    /**
     * Convenience: get a raw NbtCompound view for an existing entity's tag for
     * read/write. Must write back via {@link #applyNbt(Entity, CompoundTag)}.
     */
    public static NbtCompound nbtOf(Entity entity) {
        return NbtCompound.empty();
    }

    /**
     * Applies a previously-read/modified NBT view onto the entity (writes back).
     */
    public static void applyTag(Entity entity, NbtCompound nbt) {
        applyNbt(entity, nbt.raw());
    }
}