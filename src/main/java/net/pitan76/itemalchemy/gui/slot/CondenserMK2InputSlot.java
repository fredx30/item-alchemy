package net.pitan76.itemalchemy.gui.slot;

import net.minecraft.world.Container;
import net.pitan76.mcpitanlib.midohra.item.ItemStack;

public class CondenserMK2InputSlot extends CondenserStorageSlot {
    public CondenserMK2InputSlot(Container inventory, int index, int x, int y) {
        super(inventory, index, x, y);
    }

    @Override
    public boolean canInsert(ItemStack stack) {
        return super.canInsert(stack);
    }
}
