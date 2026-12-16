"""Rename Yarn (Fabric) Minecraft class references to Mojang 26.3 names in a source tree."""
import re, sys, pathlib

MAP = {
    "net.minecraft.item.ItemStack": "net.minecraft.world.item.ItemStack",
    "net.minecraft.item.Item": "net.minecraft.world.item.Item",
    "net.minecraft.text.Text": "net.minecraft.network.chat.Component",
    "net.minecraft.block.entity.BlockEntityType": "net.minecraft.world.level.block.entity.BlockEntityType",
    "net.minecraft.block.entity.BlockEntity": "net.minecraft.world.level.block.entity.BlockEntity",
    "net.minecraft.screen.ScreenHandlerType": "net.minecraft.world.inventory.MenuType",
    "net.minecraft.screen.ScreenHandler": "net.minecraft.world.inventory.AbstractContainerMenu",
    "net.minecraft.screen.slot.Slot": "net.minecraft.world.inventory.Slot",
    "net.minecraft.entity.player.PlayerInventory": "net.minecraft.world.entity.player.Inventory",
    "net.minecraft.entity.player.PlayerEntity": "net.minecraft.world.entity.player.Player",
    "net.minecraft.inventory.Inventory": "net.minecraft.world.Container",
    "net.minecraft.block.BlockState": "net.minecraft.world.level.block.state.BlockState",
    "net.minecraft.block.Block": "net.minecraft.world.level.block.Block",
    "net.minecraft.world.World": "net.minecraft.world.level.Level",
    "net.minecraft.nbt.NbtCompound": "net.minecraft.nbt.CompoundTag",
    "net.minecraft.network.PacketByteBuf": "net.minecraft.network.FriendlyByteBuf",
    "net.minecraft.util.Identifier": "net.minecraft.resources.Identifier",
    "net.minecraft.util.math.BlockPos": "net.minecraft.core.BlockPos",
    "net.minecraft.util.shape.VoxelShape": "net.minecraft.world.phys.shapes.VoxelShape",
    "net.minecraft.client.gui.widget.TextFieldWidget": "net.minecraft.client.gui.components.EditBox",
    # unchanged, listed so the script knows it was considered
    "net.minecraft.server.MinecraftServer": "net.minecraft.server.MinecraftServer",
}
simple = lambda fq: fq.rsplit(".", 1)[1]
changed = 0
for p in pathlib.Path(sys.argv[1]).rglob("*.java"):
    src = p.read_text(encoding="utf-8")
    out = src
    # 1. fully qualified uses in code (not imports): longest first, word-bounded
    for old in sorted(MAP, key=len, reverse=True):
        out = re.sub(r"(?<!import )\b" + re.escape(old) + r"\b(?![.\w])", "\0" + MAP[old] + "\0", out)
    out = out.replace("\0", "")
    # 2. imports: rename the simple name file-wide if free, else switch to the FQN
    renames = {}
    for old in sorted(MAP, key=len, reverse=True):
        imp = f"import {old};"
        if imp not in out:
            continue
        new = MAP[old]
        o, n = simple(old), simple(new)
        body_wo_import = out.replace(imp, "")
        if o == n or not re.search(r"\b" + n + r"\b", body_wo_import):
            out = out.replace(imp, f"import {new};")
            if o != n:
                renames[o] = n
        else:  # target simple name taken in this file: drop import, use FQN
            out = out.replace(imp + "\n", "").replace(imp, "")
            renames[o] = new
    if renames:
        # one pass so Inventory->Container and PlayerInventory->Inventory never chain
        pat = re.compile(r"(?<![.\w\"])(" + "|".join(sorted(map(re.escape, renames), key=len, reverse=True)) + r")\b")
        lines = out.split("\n")
        for i, line in enumerate(lines):
            if line.startswith("import ") or line.startswith("package "):
                continue
            lines[i] = pat.sub(lambda m: renames[m.group(1)], line)
        out = "\n".join(lines)
    if out != src:
        p.write_text(out, encoding="utf-8", newline="")
        changed += 1
print("files changed:", changed)
