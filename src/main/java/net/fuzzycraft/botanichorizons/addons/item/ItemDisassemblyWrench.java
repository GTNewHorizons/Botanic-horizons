package net.fuzzycraft.botanichorizons.addons.item;

import net.fuzzycraft.botanichorizons.util.Disassembly;
import net.fuzzycraft.botanichorizons.util.structurelib.HoloExtractor;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;

import java.util.List;

public class ItemDisassemblyWrench extends ItemSuperchargedWrench {
    public static final String ITEM_ID = "terrasteelDisassemblyWrench";
    public static final int TOOL_MINING_LEVEL = 4;

    //      D  C  B  A   S    SS
    public static final int[] DISASSEMBLY_PARALLELS = new int[] {
            1, 1, 5, 25, 125, 625
    };
    public static final int DISASSEMBLY_MANA = 150;

    public ItemDisassemblyWrench(ToolMaterial toolMaterial) {
        this(toolMaterial, TOOL_MINING_LEVEL, ITEM_ID);
    }

    protected ItemDisassemblyWrench(ToolMaterial material, int level, String name) {
        super(material, level, name);
    }

    @Override
    public void addInformation(ItemStack heldItem, EntityPlayer player, List<String> tooltips, boolean par4) {
        super.addInformation(heldItem, player, tooltips, par4);
        tooltips.add(I18n.format("botanichorizons.tooltip.disassembly.rightClick"));
    }

    @Override
    public boolean onItemUseFirst(ItemStack heldItem, EntityPlayer player, World world, int blockX, int blockY, int blockZ, int side, float hitX, float hitY, float hitZ) {
        return disassemble(heldItem, player, world, blockX, blockY, blockZ, side, null);
    }

    protected boolean disassemble(ItemStack held, EntityPlayer player, World world, int x, int y, int z, int side, ItemStack filter) {
        TileEntity controller = world.getTileEntity(x, y, z);
        if (!HoloExtractor.isProbablyConstructable(controller)) {
            player.addChatMessage(new ChatComponentTranslation("botanichorizons.chat.disassembly.missingConstruct"));
            return true;
        }
        if (world.isRemote) return false;

        int removed = Disassembly.remove(player, controller, side, filter, DISASSEMBLY_PARALLELS[getLevel(held)]);
        if (removed > 0) {
            damageOrConsumeMana(held, player, removed, DISASSEMBLY_MANA);
            player.addChatMessage(new ChatComponentTranslation("botanichorizons.chat.disassembly.amount", removed));
        }
        return true;
    }
}
