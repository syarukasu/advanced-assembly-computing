# Advanced Assembly Computing

Advanced Assembly Computing (AAC) is a Forge 1.20.1 add-on for Neo ECO AE
Extension `20.5.10`. Since Neo ECO 20.5 performs bulk crafting itself, AAC is
reduced to what Neo ECO does not provide:

- an upper "vector" tier of Neo ECO's crafting structure, with its own
  controller, worker and parallel core and a configurable parallelism;
- a bridge that hands AE2 Crafting Optimizer (ACO) v5 batches (contract 3) to
  Neo ECO's own fast path (`ECOFastPathFacade.prepareAllocated`).

AAC no longer contains its own batch executor, Thread sidecar, receipt ledger
or Pattern Bus/Worker/Thread Mixins. The persistent branch is `mc/1.20.1`, and
its artifact is named `aac<version>_1.20.1.jar`. The NeoForge line is
maintained independently on `mc/1.21.1`.

## Target Environment

- Minecraft `1.20.1`
- Forge `47.4.18+`
- Java `17`
- Applied Energistics 2 `15.4.10`, or the verified AE2-UELM replacement
  `15.5.0-uelm` using the `uelm` build profile
- Neo ECO AE Extension `20.5.10` (`[20.5.10,20.6.0)`)
- AE2 Crafting Optimizer `3.x` with public API v5
- Advanced Quantum Engineering `2.1.2` through `2.2.x` is optional
- Dedicated server, singleplayer, and Arclight as a normal Forge mod

AE2, Neo ECO, ACO, and AAC are required on both client and server. AQE is not a
code dependency. AAC's AQE progression recipes load only when AQE is present.

### AE2-UELM replacement profile

AE2-UELM is a replacement fork that keeps the `ae2` mod ID; it is not a second
AE2 dependency. The verified Forge 1.20.1 artifact is
`appeng:appliedenergistics2-forge:15.5.0-uelm`, resolved from the Expandium
releases repository. The default build remains pinned to upstream AE2
`15.4.10` and its local artifact checks. Select UELM explicitly:

```powershell
.\gradlew.bat clean build --no-daemon `
  -Pae2Variant=uelm `
  -PaacLocalModsDir=C:/path/to/mods `
  -PacoJar=C:/path/to/aco<version>_1.20.1.jar
```

The UELM profile does not add a second mod ID or import UELM-private classes.
AAC continues to use the AE2 public API and the Neo ECO/AAC integration path.

## Added Blocks

- `advanced_assembly_computing:vector_crafting_controller`
- `advanced_assembly_computing:vector_crafting_parallel_core`
- `advanced_assembly_computing:vector_crafting_worker`

The structure keeps Neo ECO's original casing, interface, Pattern Bus, vent,
hatches, orientation, mirroring, and size rules. An AAC controller requires AAC
workers and AAC parallel cores in the corresponding rows; mixing L9 performance
parts does not form the upper structure.

## Versioned Contracts

AAC imports only ACO's public surface: `com.syaru.ae2craftingoptimizer.api.*`,
`com.syaru.ae2craftingoptimizer.v3.api.v5.*` and the
`com.syaru.ae2craftingoptimizer.unified.AcoV5` facade; the build rejects any
other ACO import. At common setup AAC requires ACO API v5 or later and
registers `advanced_assembly_computing:neoeco_fastpath` with
`AcoV5.registerBatchTarget`.

## Platform Releases

The Forge and NeoForge lines are independent source branches:

- `mc/1.20.1` uses Java 17 and produces `aac<version>_1.20.1.jar`.
- `mc/1.21.1` uses Java 21 and produces `aac<version>_1.21.1.jar`.

New release tags are Minecraft-qualified: `aac-v<version>-mc1.20.1` and
`aac-v<version>-mc1.21.1`. The old unqualified `v1.0.3` and `v1.0.4` tags are
historical and must never be moved. Platform-dependent source and resources
are not merged between branches; shared pure logic is transferred explicitly.

## Structure

The only AAC Mixin is `NECraftingClusterCalculatorMixin` (no `@Redirect` or
`@Overwrite`):

- while Neo ECO verifies a structure for the AAC vector tier, the worker row
  check expects AAC vector workers instead of Neo ECO crafting workers;
- a non-vector controller does not accept AAC vector parallel cores.

`AACTier.supportsComponentTier` accepts only vector parallel cores for the
vector controller. The vector tier reports Neo ECO's L9 tier number for
everything else Neo ECO derives from it.

## ACO Batch Bridge

For an ACO FAST_BATCH step whose provider is a Neo ECO native fast-path
provider (for example a crafting Pattern Bus) and whose pattern has exact
inputs (one option per slot, no container remainder), AAC:

1. asks Neo ECO how many executions it accepts now with
   `ECOFastPathFacade.prepareAllocated` and reports that count to ACO;
2. prepares exactly the offered count again and refuses the whole batch if
   Neo ECO accepts a different count;
3. submits the prepared batch. ACO has already booked the inputs out of its
   CPU inventory and charges the energy itself, so the Neo ECO energy
   reservation is a no-op. Outputs return through the ME network and ACO
   waits for them as for any fast push.

Neo ECO decides which recipes qualify (`canUseFastPath`, no container items,
recipe type `NORMAL`) and caps each batch by its own arithmetic and capacity
limits.

## Configuration

`config/advanced_assembly_computing-common.toml`:

```toml
[vectorCrafting]
enableVectorExecution = true
# parallel per vector parallel core (Neo ECO L9 is 256 / 384)
crafterParallel = 1024
overclockedCrafterParallel = 1536
powerMultiplier = 1

[acoBatch]
enabled = true
maximumExecutionsPerBatch = 9223372036854775807
```

With `enableVectorExecution = false` the vector tier uses Neo ECO L9's
parallelism. The default 4x L9 values are provisional balance values.

## Optional AQE Recipes

The upper controller, worker, and parallel-core recipes use AQE endgame
components when AQE is installed. They are Forge-conditional recipes, so AAC
can load without AQE.

KubeJS may remove or replace these recipe IDs normally.

## Visuals

Blockstates and item models reference Neo ECO L9 models directly. AAC does not
copy Neo ECO textures. AAC BlockItems add the normal enchantment glint.

## Build

Pass the Forge 1.20.1 ACO contract explicitly, then choose either the default
upstream AE2 profile or the verified UELM profile:

```powershell
.\gradlew.bat clean build --no-daemon `
  -PaacLocalModsDir=C:/path/to/1.20.1/mods `
  -PacoJar=C:/path/to/aco3.0.0_1.20.1.jar
# Add -Pae2Variant=uelm to select AE2-UELM 15.5.0-uelm.
```

`aacLocalModsDir` must contain `neoecoae-20.5.10.jar`, an LDLib
`ldlib-forge-1.20.1-1.0.*.jar` within Neo ECO's range, and (for the upstream
profile) `appliedenergistics2-forge-15.4.10.jar`. If it also contains
`Registrate-MC1.20-1.3.*.jar` (Neo ECO bundles one under `META-INF/jarjar`),
that file is used instead of the Registrate Maven artifact.

The output JAR is written to `build/libs`.

## License

AAC is licensed under `GPL-3.0-only` because it directly subclasses and
integrates with GPLv3 Neo ECO classes. Dependency source, models, and textures
are not redistributed.

Report AAC issues to this project first. Do not report an AAC-only failure to
Neo ECO, AE2, ACO, or AQE until it reproduces without AAC.
