package net.fuzzycraft.botanichorizons.util;

import ic2.api.tile.IWrenchable;
import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;

import java.util.ArrayList;

public final class BlockBreakHelper {
    private BlockBreakHelper() {}

    public static boolean canBreak(Block block, int meta, EntityPlayer player) {
        return block instanceof IWrenchable wrenchable && wrenchable.wrenchCanRemove(player)
                || block.canHarvestBlock(player, meta);
    }

    static boolean tryBreak(World world, EntityPlayer player, BlockPos pos, Block block, int meta) {
        int x = pos.x, y = pos.y, z = pos.z;
        if (block instanceof IWrenchable wrenchable && wrenchable.wrenchCanRemove(player)) {
            ItemStack drop = wrenchable.getWrenchDrop(player);
            if (!world.setBlockToAir(x, y, z)) return false;
            if (drop != null) world.spawnEntityInWorld(new EntityItem(world, player.posX, player.posY, player.posZ, drop));
            return true;
        }

        // Read tile data before removal. setBlockToAir invokes breakBlock itself.
        ArrayList<ItemStack> drops = block.getDrops(world, x, y, z, meta, 0);
        if (!world.setBlockToAir(x, y, z)) return false;
        float chance = ForgeEventFactory.fireBlockHarvesting(drops, world, block, x, y, z, meta, 0, 1.0F, false, player);
        for (ItemStack drop : drops) {
            if (world.rand.nextFloat() <= chance) {
                world.spawnEntityInWorld(new EntityItem(world, player.posX, player.posY, player.posZ, drop));
            }
        }
        return true;
    }
}
