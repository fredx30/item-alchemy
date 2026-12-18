package net.pitan76.itemalchemy.util;

import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.pitan76.mcpitanlib.api.item.v2.CompatibleItemSettings;
import net.pitan76.mcpitanlib.api.util.CompatIdentifier;

public class ChargeItemSettings extends CompatibleItemSettings {
    public ChargeItemSettings(CompatIdentifier id) {
        super(id);
        maxDamage(16);
        // The tool materials still give these tools a max damage, and overriding isDamageableOnDefault() does not
        // stop vanilla from wearing them down. Their item bar shows the charge instead of durability, so they broke
        // without warning after a few hits. Unbreakable keeps them, and the component set here survives sword() and
        // tool(), which only add durability and the weapon and tool components.
        settings.component(DataComponents.UNBREAKABLE, Unit.INSTANCE);
    }

    public static ChargeItemSettings of(CompatIdentifier id) {
        return new ChargeItemSettings(id);
    }
}
