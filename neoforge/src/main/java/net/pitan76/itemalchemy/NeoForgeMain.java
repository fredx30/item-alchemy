package net.pitan76.itemalchemy;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

/** NeoForge entrypoint; mirrors {@link FabricMain}. */
@Mod(ItemAlchemy.MOD_ID)
public class NeoForgeMain {
    public NeoForgeMain() {
        new ItemAlchemy();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ItemAlchemyClient.init();
        }
    }
}
