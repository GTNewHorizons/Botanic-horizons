package net.fuzzycraft.botanichorizons.addons.item;

import net.fuzzycraft.botanichorizons.util.BlockBreakHelper;
import net.minecraft.block.Block;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;
import vazkii.botania.common.core.helper.ItemNBTHelper;

import java.util.List;

public class ItemSelectiveWrench extends ItemDisassemblyWrench {
    public static final String ITEM_ID = "elvenDisassemblyWrench";
    public static final int TOOL_MINING_LEVEL = 3;

    public static final String TAG_BLOCK = "block";

    public ItemSelectiveWrench(ToolMaterial toolMaterial) {
        super(toolMaterial, TOOL_MINING_LEVEL, ITEM_ID);
    }

    @Override
    public void addInformation(ItemStack heldItem, EntityPlayer player, List<String> tooltips, boolean par4) {
        super.addInformation(heldItem, player, tooltips, par4);
        tooltips.add(I18n.format("botanichorizons.tooltip.disassembly.shiftRightClick"));
    }

    @Override
    public boolean onItemUseFirst(ItemStack heldItem, EntityPlayer player, World world, int blockX, int blockY, int blockZ, int side, float hitX, float hitY, float hitZ) {
        if (player.isSneaking()) {
            return selectBlock(heldItem, player, world, blockX, blockY, blockZ);
        }
        NBTTagCompound tag = ItemNBTHelper.getCompound(heldItem, TAG_BLOCK, true);
        ItemStack filter = tag == null ? null : ItemStack.loadItemStackFromNBT(tag);
        if (filter == null || !(filter.getItem() instanceof ItemBlock)) return true;
        return disassemble(heldItem, player, world, blockX, blockY, blockZ, side, filter);
    }

    private boolean selectBlock(ItemStack heldItem, EntityPlayer player, World world, int blockX, int blockY, int blockZ) {
        Block selectedBlock = world.getBlock(blockX, blockY, blockZ);
        int selectedMeta = world.getBlockMetadata(blockX, blockY, blockZ);

        if (!BlockBreakHelper.canBreak(selectedBlock, selectedMeta, player)) {
            player.addChatMessage(new ChatComponentTranslation("botanichorizons.chat.disassembly.notWrenchable"));
            return true;
        }

        ItemStack selection = new ItemStack(selectedBlock, 1, selectedMeta);
        ItemNBTHelper.setCompound(heldItem, TAG_BLOCK, selection.writeToNBT(new NBTTagCompound()));
        return false;
    }
}
