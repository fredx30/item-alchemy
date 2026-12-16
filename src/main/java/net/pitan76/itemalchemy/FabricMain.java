package net.pitan76.itemalchemy;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.pitan76.itemalchemy.compat.TransferApiCompat;
import net.pitan76.mcpitanlib.api.event.v0.EventRegistry;

public class FabricMain implements ModInitializer {
    /**
     * Runs the mod initializer.
     */
    @Override
    public void onInitialize() {
        new ItemAlchemy();
        if (FabricLoader.getInstance().isModLoaded("fabric-transfer-api-v1"))
            EventRegistry.ServerLifecycle.serverStarting(server -> TransferApiCompat.register());
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            ItemAlchemyClient.init();
        }
    }
}
