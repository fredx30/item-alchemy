package net.pitan76.itemalchemy.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.pitan76.itemalchemy.ItemAlchemy;
import net.pitan76.itemalchemy.ItemAlchemyClient;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.pitan76.itemalchemy.item.Items;
import net.pitan76.mcpitanlib.api.client.event.neoforge.ItemTooltipRegistryImpl;
import net.pitan76.mcpitanlib.core.registry.neoforge.FuelRegistryImpl;

/** NeoForge entrypoint; mirrors {@code FabricMain}. */
@Mod(ItemAlchemy.MOD_ID)
public class NeoForgeMain {
    public NeoForgeMain() {
        new ItemAlchemy() {
            @Override
            protected void registerFuels() {
                // MCPitanLib 4.0.9 calls its NeoForge side with the wrong Supplier type, so call that side directly
                FuelRegistryImpl.register(200 * 16, () -> Items.ALCHEMICAL_FUEL.get());
                FuelRegistryImpl.register(200 * 64, () -> Items.MOBIUS_FUEL.get());
                FuelRegistryImpl.register(200 * 128, () -> Items.AETERNALIS_FUEL.get());
            }
        };
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            ItemAlchemyClient.init();
            // MCPitanLib 4.0.9 stores tooltip listeners but never subscribes its handler to the event bus,
            // so the EMC tooltip never appeared. Remove this once MCPitanLib registers it itself, or lines repeat.
            NeoForge.EVENT_BUS.addListener(ItemTooltipEvent.class, ItemTooltipRegistryImpl::onItemTooltip);
        }
    }
}
