# Architecture

Bye Stutter targets Minecraft Java 1.21.11 and runs entirely on the client.
It has no networking, server content, settings UI or changes to saved game options.

## Native buffers

`ByteBufferBuilderMixin` reduces the seed size of the automatically growing
one-argument constructor to at most 256 KiB. Explicit two-argument constructors
and `exactlySized` buffers retain their original contracts.

`RetentionWindow` records use across 30-second windows. An oversized allocation
can shrink only at an existing discard/compaction point with no live batches or
unbuilt bytes. The target retains at least the initial capacity, 256 KiB and
twice the observed peak. Failed optional reallocation preserves the old pointer.

`SectionBufferBuilderPoolMixin` derives a startup budget from physical memory
and maximum heap size, clamped to 32–256 MiB. It budgets against vanilla’s full
pack size rather than the reduced seed size. Missing memory metrics preserve
the original requested pool count. A smaller count can lower peak throughput.

## Block lighting

Vanilla allocates `CommonRenderStorage` or `AmbientOcclusionRenderStorage` for
each tessellated block. `ModelBlockRendererMixin` borrows storage from separate
per-thread pools and runs the original tessellation methods.

`LightingScratch` resets positions, flags, tint caches, brightness, lightmap and
shape arrays to their constructor defaults. `ReentrantScratchPool` keeps four
nesting levels; deeper calls allocate without increasing retained storage.
`finally` restores the previous depth, including when rendering throws or another
wrapper returns early. Storage contains no world or model references.

The access widener exposes only the storage classes, constructor and shape array
needed by this patch. Mixin injections are required; failures are not suppressed.

## Source sets

| Directory | Purpose | Player JAR |
| --- | --- | --- |
| `src/main` | Allocation policy, metadata and shared helpers | Included |
| `src/client` | Client entrypoint, rendering helpers and mixins | Included |
| `src/test` | JUnit invariants | Excluded |
| `src/smoke` | Packaged-client assertions and test-only accessors | Excluded |

`runClient` includes the smoke mod. `runProductionSmoke` loads the remapped player
and smoke JARs in `test-instance`. `runProductionClient` loads the player JAR
alone. Neither task changes a normal launcher profile.

## Toolchain

Minecraft 1.21.11 uses Mojang official mappings, Fabric Loader 0.20.1, Loom
1.14.10, Gradle 9.2.1 and Java 21. The wrapper distribution checksum is pinned.
Fabric API is not required. MixinExtras is supplied by Fabric Loader.

Version references:

- [Fabric’s 1.21.11 development notes](https://fabricmc.net/2025/12/05/12111.html)
- [Official Fabric example project](https://github.com/FabricMC/fabric-example-mod/tree/1.21.11)
- [Fabric Loader metadata](https://meta.fabricmc.net/v2/versions/loader/1.21.11)
- [Loom Maven metadata](https://maven.fabricmc.net/net/fabricmc/fabric-loom/maven-metadata.xml)

## Release identity

The display name and archive name changed from iGPU Smooth to Bye Stutter in
0.2.0. The `igpu_smooth` ID, package names and asset namespace remain stable so
Fabric treats it as an upgrade. No save-format migration is required.
