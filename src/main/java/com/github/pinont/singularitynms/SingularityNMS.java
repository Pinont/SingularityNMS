package com.github.pinont.singularitynms;

import com.github.pinont.singularitynms.nbt.NbtCompound;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;
import org.bukkit.craftbukkit.entity.CraftPlayer;

/**
 * The ONLY place in the Singularity Project allowed to touch net.minecraft.* directly.
 *
 * Scope: packet sending, handle access, advanced NBT, pre-spawn entities.
 * Rules:
 *  - API-first: use Bukkit/Paper API when it can do the job; NMS only for what API can't.
 *  - Folia-safe: entity/player operations must run on the owning region/entity thread
 *    (use SingularityLib's Scheduler facade from the caller side).
 *  - Every MC bump: review this class first; breakage is expected and contained here.
 */
public final class SingularityNMS {

    private static ServerVersion version;

    private SingularityNMS() {
    }

    public static synchronized ServerVersion version() {
        if (version == null) version = ServerVersion.capture();
        return version;
    }

    /**
     * Sends a vanilla protocol packet to a player.
     *
     * @param player recipient (CraftPlayer via bukkit Entity)
     * @param packet the NMS packet
     */
    public static void sendPacket(org.bukkit.entity.Player player, Packet<?> packet) {
        ServerPlayer handle = handle(player);
        handle.connection.send(packet);
    }

    /**
     * Returns the NMS ServerPlayer behind a Bukkit player.
     */
    public static ServerPlayer handle(org.bukkit.entity.Player player) {
        return ((CraftPlayer) player).getHandle();
    }

    // ------------------------------------------------------------------
    // NBT layer
    // ------------------------------------------------------------------

    /**
     * NBT view over an item's {@code minecraft:custom_data} component.
     * Writes require write-back: {@code item = nbt(item).applyTo(item)} — Bukkit stacks
     * are value copies, so the result must be placed back into its slot.
     */
    public static NbtCompound nbt(org.bukkit.inventory.ItemStack item) {
        return NbtCompound.ofItemStack(item);
    }

    /**
     * Full vanilla entity tag ({@code Entity.save(ValueOutput)}) — same shape chunk
     * region files store. Passengers return an empty tag (vanilla saves them on their
     * vehicle). Folia: run on the entity's owning thread.
     */
    public static NbtCompound nbt(org.bukkit.entity.Entity entity) {
        return NbtCompound.ofEntity(entity);
    }

    /** Fresh empty compound, e.g. for building tags before {@link NbtCompound#applyTo}. */
    public static NbtCompound nbt() {
        return NbtCompound.empty();
    }

    /**
     * Re-broadcasts an already-constructed packet to everyone tracking an entity.
     */
    public static void broadcastTracked(org.bukkit.entity.Entity entity, Packet<?> packet) {
        var serverLevel = ((org.bukkit.craftbukkit.CraftWorld) entity.getWorld()).getHandle();
        serverLevel.getServer().getPlayerList().broadcast(
                null,
                entity.getX(), entity.getY(), entity.getZ(),
                64.0,
                serverLevel.dimension(),
                packet
        );
    }
}
