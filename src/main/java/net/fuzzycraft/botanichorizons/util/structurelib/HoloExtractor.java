package net.fuzzycraft.botanichorizons.util.structurelib;

import com.gtnewhorizon.structurelib.alignment.constructable.IConstructable;
import com.gtnewhorizon.structurelib.alignment.constructable.IConstructableProvider;
import com.gtnewhorizon.structurelib.alignment.constructable.IMultiblockInfoContainer;
import com.gtnewhorizon.structurelib.util.Vec3Impl;
import cpw.mods.fml.common.FMLLog;
import net.fuzzycraft.botanichorizons.util.structurelib.extraction.InMemoryWorld;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import org.apache.logging.log4j.Level;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Set;

/** StructureLib fallback for non-GT controllers. Only construct in the temporary world. */
public final class HoloExtractor {
    private HoloExtractor() {}

    public static boolean isProbablyConstructable(TileEntity tile) {
        return tile instanceof IConstructable || tile instanceof IConstructableProvider
                || tile != null && IMultiblockInfoContainer.get(tile.getClass()) != null;
    }

    public static Set<Vec3Impl> scanTileEntity(TileEntity controller, int side) {
        int x = controller.xCoord, y = controller.yCoord, z = controller.zCoord;
        try {
            World world = controller.getWorldObj();
            World shadow = new InMemoryWorld();
            shadow.isRemote = true;
            shadow.setBlock(x, y, z, world.getBlock(x, y, z), world.getBlockMetadata(x, y, z), 0);
            TileEntity copy = shadow.getTileEntity(x, y, z);
            if (copy == null) return Collections.emptySet();
            NBTTagCompound data = new NBTTagCompound();
            controller.writeToNBT(data);
            copy.readFromNBT(data);

            IConstructable constructable = getConstructable(copy, side);
            if (constructable == null) return Collections.emptySet();
            return new HoloScanner(constructable, shadow).multiblockLocations;
        } catch (Exception e) {
            FMLLog.log(Level.WARN, e, "Could not scan %s at %d, %d, %d", controller.getClass().getName(), x, y, z);
            return Collections.emptySet();
        }
    }

    @Nullable
    private static IConstructable getConstructable(TileEntity tile, int side) {
        if (tile instanceof IConstructable constructable) return constructable;
        if (tile instanceof IConstructableProvider provider) return provider.getConstructable();
        IMultiblockInfoContainer<Object> container = IMultiblockInfoContainer.get(tile.getClass());
        if (container == null) return null;
        return container.toConstructable(tile, HoloProjectorSupport.getExtendedFacingFromItemUse(tile, side));
    }
}
