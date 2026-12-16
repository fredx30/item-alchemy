package net.pitan76.itemalchemy.client.screen;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;
import net.pitan76.itemalchemy.gui.screen.EMCCondenserScreenHandler;
import net.pitan76.mcpitanlib.api.util.CompatIdentifier;

import static net.pitan76.itemalchemy.ItemAlchemy._id;

public class EMCCondenserMK2Screen extends EMCCondenserScreen {

    public EMCCondenserMK2Screen(EMCCondenserScreenHandler handler, Inventory inventory, Component title) {
        super(handler, inventory, title);
    }

    @Override
    public CompatIdentifier getCompatTexture() {
        return _id("textures/gui/emc_condenser_mk2.png");
    }
}
