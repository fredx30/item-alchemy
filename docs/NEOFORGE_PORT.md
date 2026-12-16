# Item Alchemy on NeoForge 26.3: port plan

Goal: one source tree that builds Item Alchemy for **NeoForge 26.3** (for the Copperline modpack)
and still for **Fabric 26.3**, while upstream changes from
[Pitan76/item-alchemy](https://github.com/Pitan76/item-alchemy) keep merging in.

Branches in this fork:

| Branch | Base | Contents | PR |
|---|---|---|---|
| `fork-fixes` | `main` (= upstream `591b7d2`) | Bug fixes collected from other forks | #1 |
| `neoforge-26.3` | `fork-fixes` | This port | #2 (draft) |

## Why it is more than a loader swap

Upstream ships **one Fabric jar** for Minecraft 1.18 through 26.3. It is compiled against
1.18.2 with Yarn (Fabric) names, and runs on 26.x only because MCPitanLib's Fabric build bundles
`littleintermediaryfallback`, which resolves the old Fabric intermediary names at runtime.
MCPitanLib's NeoForge build has no such shim (it bundles `littleoldnamedfallback` instead), so on
NeoForge the code has to be compiled against 26.3 with Mojang names.

What makes it tractable:

- Almost everything goes through **MCPitanLib** (about 1,040 imports), which has NeoForge 26.3
  builds with the same API. `ItemAlchemy` already extends MCPitanLib's `CommonModInitializer`.
- Direct Minecraft use is small: 21 classes, in 59 of 133 files.
- Direct Fabric use is small: `FabricMain`, `@Environment` in `ModState`, and
  `compat/TransferApiCompat` (Fabric Transfer API).
- No mixins and no access wideners.

## Approach

1. **Architectury multi-loader build**, copied from MCPitanLib's own `1.26.3` branch
   (`architectury-plugin`, `dev.architectury.loom-no-remap`): modules `common`, `fabric`,
   `neoforge`.
2. **Sources stay in `src/`.** `common` reads `src/main/java` and `src/main/resources` from there
   (minus `FabricMain` and `fabric.mod.json`, which only the `fabric` module ships). Upstream
   commits then keep touching the same paths, and merges stay ordinary merges.
3. **Mojang names for Minecraft classes**, applied with `tools/yarn2moj.py`.
4. **Loader-specific code** goes into the `fabric` and `neoforge` modules. `@Environment` stays:
   Architectury turns it into `@OnlyIn` on NeoForge.

Versions: Minecraft 26.3, Java 25, NeoForge 26.3.0.119 (what Copperline runs), Fabric Loader
0.19.5, Fabric API 0.161.0+26.3, MCPitanLib 4.0.9 from Modrinth's Maven
(`maven.modrinth:mcpitanlibarch`); `maven.pitan76.net` answers automated clients with 403.

## Phases

### 1. Build setup: done
- [x] Root `build.gradle`, `settings.gradle`, `gradle.properties` for the three modules
- [x] `common`, `fabric`, `neoforge` build files
- [x] `neoforge/.../NeoForgeMain.java` (`@Mod`, mirrors `FabricMain`) and `neoforge.mods.toml`
- [x] The build resolves Minecraft 26.3, NeoForge and MCPitanLib and reaches the compiler

### 2. Minecraft class names: done
- [x] `tools/yarn2moj.py` renames the 21 Yarn classes to Mojang 26.3 names in 67 files, each name
      checked against the 26.3 jar (`ItemStack`, `Text` → `Component`,
      `ScreenHandler` → `AbstractContainerMenu`, `ScreenHandlerType` → `MenuType`,
      `PlayerInventory` → `Inventory`, `Inventory` → `Container`, `World` → `Level`,
      `NbtCompound` → `CompoundTag`, `PacketByteBuf` → `FriendlyByteBuf`, ...)
- [x] Where MCPitanLib has a class of the same simple name (`World`, `NbtCompound`,
      `PacketByteBuf`, `Player`), the file keeps it, or uses the fully qualified Mojang name
- Result: `:common:compileJava` went from 583 errors to 45 errors in 16 files

### 3. Remaining compile errors: about half a day

| Errors | Where | Fix |
|---|---|---|
| Container methods under Yarn names: `getStack`, `setStack`, `removeStack`, `size`, `canPlayerUse`, `clear` | `tile/AEGUTile` (implements `Container` itself), `gui/inventory/ExtractInventory`, `gui/inventory/RegisterInventory`, `tile/EMCCollectorTile`, `tile/EMCCondenserTile`, `tile/EMCExporterTile`, `block/EMCCollector`, `block/EMCCondenser`, `item/RepairTalisman` | Mojang names: `getItem`, `setItem`, `removeItem`, `removeItemNoUpdate`, `getContainerSize`, `stillValid`, `clearContent`. Prefer MCPitanLib's wrappers where they exist, so the code stays loader- and version-neutral. |
| Slot overrides that no longer override anything (`canInsert`, ...) | `gui/slot/CondenserMK2InputSlot`, `CondenserMK2OutputSlot`, `FilterSlot`, `RegisterSlot`, `item/PhilosopherStone` | MCPitanLib's 26.3 slot API: override its compat methods (some now take MCPitanLib's own `midohra.item.ItemStack`). |
| `net.minecraft.recipe.Ingredient` | `EMCManager:206` | `net.minecraft.world.item.crafting.Ingredient`, or go through MCPitanLib's `Ingredient` wrapper only. |
| Fabric Transfer API | `compat/TransferApiCompat` (from the EMC Exporter pipe fix in #1) | Move to the `fabric` module. Add a NeoForge counterpart that registers an empty item handler capability for the EMC Exporter, so pipes cannot extract without paying EMC. Call it through an Architectury `@ExpectPlatform` or a small platform interface. |

Then build both jars: `./gradlew :fabric:build :neoforge:build`.

### 4. Testing in game: 1 to 2 days
Run the NeoForge jar in the Copperline pack, and the Fabric jar on Fabric 26.3 as a regression
check.

- [ ] Starts on a dedicated server and a client; no missing classes, no `@OnlyIn` crashes
- [ ] Every block and item registers, with models and textures
- [ ] Every GUI opens and works: Alchemy Table, Alchemy Chest, condensers, collector, battery,
      importer and exporter, AEGU
- [ ] EMC: learning items, transmuting, EMC values from recipes (the `EMCManager` recipe scan)
- [ ] Networking between client and server (EMC sync, table search)
- [ ] EMC, teams and block storage survive a restart
- [ ] The fixes from #1 behave as described there, e.g. pipes and hoppers on the EMC Exporter
- [ ] Philosopher's Stone, matter tools and armor, pedestal
- [ ] No conflicts with the other Copperline mods (Powah, RFTools Power, Energized Power)

### 5. Into Copperline
- [ ] Copperline's `build-mrpack.ps1` only downloads mods from Modrinth, so it needs a way to
      include this locally built jar plus MCPitanLib (on Modrinth as `mcpitanlibarch`)
- [ ] Pin the `mods-src/item-alchemy` submodule in Copperline to the tested commit

## Upstream merges

1. `git fetch upstream`, merge `upstream/main` into `main`, then into `fork-fixes` and
   `neoforge-26.3`.
2. New upstream code still uses Yarn names. Run `python tools/yarn2moj.py src` and compile; add
   any new class to the script's `MAP`, with its name checked against the 26.3 jar.
3. Changes to upstream's build files conflict with ours; keep ours, and carry version bumps over
   by hand.

## Risks

- **MCPitanLib behaves differently on NeoForge** at runtime (registries, networking, screens).
  It is the library's whole purpose, but Item Alchemy has only ever run on its Fabric side.
- **Pitan's Maven is unreachable for builds.** If MCPitanLib stops publishing to Modrinth, the
  build has nowhere to get it.
- **Diverging from upstream**: the rename touches 67 files, so upstream changes to those lines
  conflict on every merge. The script makes them mechanical to resolve.

## Building

Gradle 9.4 fails on JDK 27. Use JDK 25:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Microsoft\jdk-25.0.5.21-hotspot'
.\gradlew.bat :common:compileJava
```
