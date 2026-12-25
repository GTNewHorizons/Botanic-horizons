package net.fuzzycraft.botanichorizons.util.structurelib;

import com.gtnewhorizon.structurelib.StructureEvent;
import com.gtnewhorizon.structurelib.StructureLibAPI;
import com.gtnewhorizon.structurelib.alignment.constructable.IConstructable;
import com.gtnewhorizon.structurelib.structure.StructureUtility;
import com.gtnewhorizon.structurelib.util.Vec3Impl;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import java.util.LinkedHashSet;
import java.util.Set;

public class HoloScanner {
    private static final String TRACKING_IDENTIFIER = "BotanicHorizonsMultiblockScanner";

    public final Set<Vec3Impl> multiblockLocations = new LinkedHashSet<>();
    private final World world;

    public HoloScanner(IConstructable constructable, World attachedWorld) {
        world = attachedWorld;
        MinecraftForge.EVENT_BUS.register(this);
        StructureLibAPI.enableInstrument(TRACKING_IDENTIFIER);
        try {
            constructable.construct(new ItemStack(StructureLibAPI.getDefaultHologramItem()), false);
        } finally {
            StructureLibAPI.disableInstrument();
            MinecraftForge.EVENT_BUS.unregister(this);
        }
    }

    @SubscribeEvent
    public void onStructureEvent(StructureEvent.StructureElementVisitedEvent event) {
        if (event.getWorld() == world && TRACKING_IDENTIFIER.equals(event.getInstrumentIdentifier())
                && event.getElement() != StructureUtility.isAir()) {
            multiblockLocations.add(new Vec3Impl(event.getX(), event.getY(), event.getZ()));
        }
    }
}
