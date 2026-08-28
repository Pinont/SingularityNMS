package com.github.pinont.singularitynms.nbt;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.TagValueOutput;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.inventory.ItemStack;

import java.util.Set;

/**
 * Thin typed view over {@link CompoundTag} (Mojang-mapped NMS NBT).
 *
 * <p><b>Why not PersistentDataContainer?</b> PDC is a Bukkit-only namespace that vanilla,
 * datapacks, loot tables, vanilla commands (/give item predicates, /summon, advancement
 * item criteria) and any non-Bukkit consumer cannot see or produce. This layer speaks real
 * entity/item NBT: it round-trips with the vanilla save format, datapack selectors and
 * cross-plugin tooling that inspects raw NBT. PDC remains the right choice for purely
 * plugin-internal bookkeeping.</p>
 *
 * <p><b>Folia-safe:</b> like everything in this module, callers must run on the region/
 * entity thread that owns the target ({@code entity.getScheduler()}, SingularityLib Scheduler
 * facade, ...). The underlying {@link CompoundTag} is NOT thread-safe.</p>
 *
 * <p><b>Item write-back:</b> Bukkit {@link ItemStack}s are value copies. Reads go through
 * {@link CraftItemStack#asNMSCopy}; writes MUST go back through
 * {@link #applyTo(ItemStack)} (which re-wraps via {@link CraftItemStack#asBukkitCopy}) and
 * the returned stack must be placed back into the inventory/equipment slot. Mutating this
 * view alone never affects the world.</p>
 */
public final class NbtCompound {

    private final CompoundTag handle;

    private NbtCompound(CompoundTag handle) {
        this.handle = handle;
    }

    // ------------------------------------------------------------------
    // Factories
    // ------------------------------------------------------------------

    /** Fresh, empty tag. */
    public static NbtCompound empty() {
        return new NbtCompound(new CompoundTag());
    }

    /** Wraps an existing raw NMS tag. Escape hatch for advanced users of this module. */
    public static NbtCompound wrap(CompoundTag raw) {
        return new NbtCompound(raw);
    }

    /**
     * Exposes the underlying raw NMS tag for advanced consumers (e.g. this module's
     * entity facade which loads tags onto entities). Mutations through the returned
     * handle are visible to this view.
     */
    public CompoundTag raw() {
        return handle;
    }

    /**
     * View over an item's {@code minecraft:custom_data} component.
     * Air stacks yield an empty (writable) view.
     */
    public static NbtCompound ofItemStack(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return empty();
        }
        net.minecraft.world.item.ItemStack nms = CraftItemStack.asNMSCopy(item);
        if (nms.isEmpty()) {
            return empty();
        }
        CustomData custom = nms.get(DataComponents.CUSTOM_DATA);
        return custom == null ? empty() : new NbtCompound(custom.copyTag());
    }

    /**
     * Full vanilla serialization of a living entity ({@code Entity.save(ValueOutput)}),
     * identical shape to what chunk region files store (id, Pos, Rotation, Health, ...).
     * Passengers return an empty tag — vanilla saves them attached to their vehicle;
     * serialize the vehicle instead.
     */
    public static NbtCompound ofEntity(org.bukkit.entity.Entity entity) {
        var nms = ((CraftEntity) entity).getHandle();
        ProblemReporter.Collector problems = new ProblemReporter.Collector();
        TagValueOutput output = TagValueOutput.createWithContext(problems, nms.registryAccess());
        return nms.save(output) ? new NbtCompound(output.buildResult()) : empty();
    }

    // ------------------------------------------------------------------
    // Writes
    // ------------------------------------------------------------------

    public void putString(String key, String value) {
        handle.putString(key, value);
    }

    public void putInt(String key, int value) {
        handle.putInt(key, value);
    }

    public void putLong(String key, long value) {
        handle.putLong(key, value);
    }

    public void putDouble(String key, double value) {
        handle.putDouble(key, value);
    }

    /** NBT has no boolean — stored byte-backed (0/1) exactly like vanilla does. */
    public void putBoolean(String key, boolean value) {
        handle.putBoolean(key, value);
    }

    public void putByteArray(String key, byte[] value) {
        handle.putByteArray(key, value);
    }

    /** Replaces (or creates) a nested compound. The child is copied, not aliased. */
    public void putCompound(String key, NbtCompound child) {
        handle.put(key, child.handle.copy());
    }

    /** Removes a key; no-op when absent. */
    public void remove(String key) {
        handle.remove(key);
    }

    // ------------------------------------------------------------------
    // Reads
    // ------------------------------------------------------------------

    public String getString(String key) {
        return handle.getStringOr(key, "");
    }

    public String getString(String key, String fallback) {
        return handle.getStringOr(key, fallback);
    }

    public int getInt(String key) {
        return handle.getIntOr(key, 0);
    }

    public int getInt(String key, int fallback) {
        return handle.getIntOr(key, fallback);
    }

    public long getLong(String key) {
        return handle.getLongOr(key, 0L);
    }

    public long getLong(String key, long fallback) {
        return handle.getLongOr(key, fallback);
    }

    public double getDouble(String key) {
        return handle.getDoubleOr(key, 0.0D);
    }

    public double getDouble(String key, double fallback) {
        return handle.getDoubleOr(key, fallback);
    }

    public boolean getBoolean(String key) {
        return handle.getBooleanOr(key, false);
    }

    public boolean getBoolean(String key, boolean fallback) {
        return handle.getBooleanOr(key, fallback);
    }

    public byte[] getByteArray(String key) {
        return handle.getByteArray(key).orElse(new byte[0]);
    }

    public byte[] getByteArray(String key, byte[] fallback) {
        return handle.getByteArray(key).orElse(fallback);
    }

    /** Nested compound view, or {@code null} when absent/not-a-compound. */
    public NbtCompound getCompound(String key) {
        return handle.getCompound(key).map(NbtCompound::new).orElse(null);
    }

    /**
     * Nested compound view; creates and attaches an empty one when absent
     * (or when the stored value is not a compound).
     *
     * <p>Note: {@link CompoundTag#getCompoundOrEmpty(String)} returns a detached
     * fresh tag without attaching it, which would silently drop every mutation done
     * through the returned view. This implementation attaches explicitly instead.</p>
     */
    public NbtCompound getOrCreateCompound(String key) {
        CompoundTag existing = handle.get(key) instanceof CompoundTag compound ? compound : null;
        if (existing == null) {
            existing = new CompoundTag();
            handle.put(key, existing);
        }
        return new NbtCompound(existing);
    }

    public boolean contains(String key) {
        return handle.contains(key);
    }

    public Set<String> keySet() {
        return handle.keySet();
    }

    public boolean isEmpty() {
        return handle.isEmpty();
    }

    public int size() {
        return handle.size();
    }

    /**
     * Deep copy of this view (independent underlying tag).
     */
    public NbtCompound deepCopy() {
        return new NbtCompound(handle.copy());
    }

    // ------------------------------------------------------------------
    // Item write-back + escapes
    // ------------------------------------------------------------------

    /**
     * Writes this tag back onto a Bukkit item as its {@code minecraft:custom_data}
     * component. Because Bukkit items are immutable value copies, this returns a NEW
     * stack — put it back yourself, e.g. {@code player.getInventory().setItem(slot, result)}
     * or {@code player.getEquipment().setItemInMainHand(result)}.
     *
     * @param target the source item (read as an NMS copy; never mutated)
     * @return a new Bukkit stack carrying this tag
     */
    public ItemStack applyTo(ItemStack target) {
        net.minecraft.world.item.ItemStack nms =
                (target == null || target.getType().isAir())
                        ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.AIR)
                        : CraftItemStack.asNMSCopy(target);
        nms.set(DataComponents.CUSTOM_DATA, CustomData.of(this.handle.copy()));
        return CraftItemStack.asBukkitCopy(nms);
    }
    /** SNBT representation (debugging, logs, /data-style inspection). */
    public String asSnbt() {
        return handle.toString();
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof NbtCompound other && handle.equals(other.handle);
    }

    @Override
    public int hashCode() {
        return handle.hashCode();
    }

    @Override
    public String toString() {
        return "NbtCompound" + handle;
    }
}
