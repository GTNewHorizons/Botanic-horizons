package net.fuzzycraft.botanichorizons.util;

import com.gtnewhorizon.gtnhlib.eventbus.EventBusSubscriber;
import com.gtnewhorizon.structurelib.util.Vec3Impl;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import net.fuzzycraft.botanichorizons.util.structurelib.HoloExtractor;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.WorldEvent;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

@EventBusSubscriber
public final class Disassembly {
    // The first batch breaks formation. Keep only the unfinished work for each player.
    private static final Map<EntityPlayer, Disassembly> pending = new WeakHashMap<>();

    private final WeakReference<TileEntity> controller;
    private final ArrayDeque<Target> remaining = new ArrayDeque<>();

    @SubscribeEvent
    public static void onLogout(PlayerLoggedOutEvent event) {
        pending.remove(event.player);
    }

    // The integrated server can shut down before it processes the player's disconnect.
    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (!event.world.isRemote) pending.keySet().removeIf(player -> player.worldObj == event.world);
    }

    private Disassembly(TileEntity controller, Set<Vec3Impl> positions) {
        this.controller = new WeakReference<>(controller);
        World world = controller.getWorldObj();
        boolean projected = !(controller instanceof IGregTechTileEntity);
        for (Vec3Impl pos : positions) {
            int x = pos.get0(), y = pos.get1(), z = pos.get2();
            if (projected && (!world.blockExists(x, y, z) || world.isAirBlock(x, y, z))) continue;
            TileEntity tile = world.getTileEntity(x, y, z);
            if (tile == controller) continue;
            remaining.add(new Target(world, x, y, z, tile));
        }
    }

    private static Set<Vec3Impl> collectGTBlocks(TileEntity controller, MTEMultiBlockBase machine) {
        Set<Vec3Impl> initial = machine.getFormedStructureBlocks();
        if (!machine.mMachine) return null;
        if (initial.isEmpty()) return initial;

        World world = controller.getWorldObj();
        Set<Vec3Impl> all = new LinkedHashSet<>(initial);
        ArrayDeque<Vec3Impl> queue = new ArrayDeque<>(initial);
        Set<TileEntity> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        visited.add(controller);

        // Some structures accept module controllers as parts (e.g. Forge of Gods, Nanochip Assembly Complex).
        // Expand them before any batch breaks formation so sub-controllers and their structures dismantle together.
        while (!queue.isEmpty()) {
            Vec3Impl pos = queue.removeFirst();
            TileEntity tile = world.getTileEntity(pos.get0(), pos.get1(), pos.get2());
            if (tile instanceof IGregTechTileEntity gt && visited.add(tile)
                    && gt.getMetaTileEntity() instanceof MTEMultiBlockBase sub) {
                for (Vec3Impl subPos : sub.getFormedStructureBlocks()) {
                    if (all.add(subPos)) queue.addLast(subPos);
                }
            }
        }
        return all;
    }

    private static Disassembly startOrResume(TileEntity controller, int side, Disassembly previous) {
        if (previous != null && previous.controller.get() != controller) previous = null;
        if (controller instanceof IGregTechTileEntity gt) {
            if (!(gt.getMetaTileEntity() instanceof MTEMultiBlockBase machine)) return null;
            // A recheck distinguishes a rebuilt machine from a stale formed flag after the first batch.
            Set<Vec3Impl> positions = collectGTBlocks(controller, machine);
            return positions != null ? new Disassembly(controller, positions) : previous;
        }
        return previous != null ? previous : new Disassembly(controller, HoloExtractor.scanTileEntity(controller, side));
    }

    public static int remove(EntityPlayer player, TileEntity controller, int side, ItemStack filter, int limit) {
        Disassembly previous = pending.remove(player);
        Disassembly work = startOrResume(controller, side, previous);
        if (work == null || work.remaining.isEmpty()) {
            player.addChatMessage(new ChatComponentTranslation("botanichorizons.chat.disassembly.missingConstruct"));
            return 0;
        }

        int removed = work.removeBatch(player, controller.getWorldObj(), filter, limit);
        if (!work.remaining.isEmpty() && (removed > 0 || work == previous)) pending.put(player, work);
        return removed;
    }

    private int removeBatch(EntityPlayer player, World world, ItemStack filter, int limit) {
        Block selected = filter == null ? null : Block.getBlockFromItem(filter.getItem());
        int removed = 0;
        boolean obstructed = false;
        // Visit each target at most once. Keep skipped and protected blocks for later clicks.
        for (int left = remaining.size(); left > 0 && removed < limit; left--) {
            Target target = remaining.removeFirst();
            if (filter == null || (selected == target.block && filter.getItemDamage() == target.meta)) {
                if (!target.isPresent(world)) continue;
                if (target.remove(world, player)) {
                    removed++;
                    continue;
                }
                obstructed = true;
            }
            remaining.addLast(target);
        }
        if (removed == 0) {
            player.addChatMessage(new ChatComponentTranslation(obstructed
                    ? "botanichorizons.chat.disassembly.obstructed" : "botanichorizons.chat.disassembly.complete"));
        }
        return removed;
    }

    private static final class Target extends BlockPos {
        final Block block;
        final int meta;
        final WeakReference<TileEntity> tile;

        Target(World world, int x, int y, int z, TileEntity te) {
            super(x, y, z);
            block = world.getBlock(x, y, z);
            meta = world.getBlockMetadata(x, y, z);
            tile = te == null ? null : new WeakReference<>(te);
        }

        boolean isPresent(World world) {
            if (!world.blockExists(x, y, z) || world.getBlock(x, y, z) != block
                    || world.getBlockMetadata(x, y, z) != meta) return false;
            TileEntity current = world.getTileEntity(x, y, z);
            return tile == null ? current == null : current != null && tile.get() == current;
        }

        boolean remove(World world, EntityPlayer player) {
            if (block.getBlockHardness(world, x, y, z) < 0 || !world.canMineBlock(player, x, y, z)
                    || !player.canPlayerEdit(x, y, z, 1, player.getHeldItem())
                    || !BlockBreakHelper.canBreak(block, meta, player)
                    || MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(x, y, z, world, block, meta, player))
                    || !isPresent(world)) return false;
            return BlockBreakHelper.tryBreak(world, player, this, block, meta);
        }
    }
}
