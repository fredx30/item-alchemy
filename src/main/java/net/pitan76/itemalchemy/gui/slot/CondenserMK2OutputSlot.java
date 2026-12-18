package net.pitan76.itemalchemy.gui.slot;

import net.minecraft.world.Container;
import net.pitan76.mcpitanlib.midohra.item.ItemStack;
import net.pitan76.mcpitanlib.api.gui.slot.CompatibleSlot;

public class CondenserMK2OutputSlot extends CompatibleSlot {
    public CondenserMK2OutputSlot(Container inventory, int index, int x, int y) {
        super(inventory, index, x, y);
    }

    @Override
    public boolean canInsert(ItemStack stack) {
        return false;
    }
}
