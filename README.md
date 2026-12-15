# Bye Stutter

<img src="src/main/resources/assets/igpu_smooth/icon.png" alt="Bye Stutter logo" width="160">

A client-side Fabric mod by **CpsTaper** that reduces native-buffer overhead and
temporary block-rendering allocations. Designed for integrated and dedicated
GPUs, with no graphics-setting changes or configuration screen.

**Status: experimental.** Allocation and rendering-hook checks pass. FPS gains
and full gameplay compatibility have not been established.

## Requirements

| Component | Version |
| --- | --- |
| Minecraft Java Edition | 1.21.11 |
| Fabric Loader | 0.20.1 or newer |
| Java | 21 |
| Installation | Client only |

Fabric API is not required. Sodium, Iris and modpack compatibility remain
untested. Replacement renderers may bypass some optimized vanilla paths.

## Installation

1. Install Fabric for Minecraft 1.21.11.
2. Place `bye-stutter-0.2.0.jar` in the instance’s `mods` folder.
3. Launch the game. The log identifies the mod as `Bye Stutter 0.2.0 by CpsTaper`.

Replace any older Bye Stutter or iGPU Smooth JAR. Both use the internal ID
`igpu_smooth`, so install only one. Source and smoke-test JARs are not player
downloads. Remove the player JAR to uninstall.

## Optimizations

- Smaller initial allocations for automatically growing native buffers.
- Delayed trimming of oversized buffers when no live results or unbuilt bytes remain.
- A startup memory budget for the native chunk-builder pool.
- Per-thread reuse of ambient-occlusion and flat-lighting scratch data, with
  resets, bounded nesting and exception-safe cleanup.

The existing lighting and geometry algorithms run unchanged. Textures, effects,
render distance and simulation distance are preserved. The pool budget can reduce
parallel chunk compilation on memory-constrained systems.

Runtime checks measured **787,968 bytes of initial capacity per chunk-builder
pack**, compared with vanilla’s **9,176,576 bytes**. Buffers still grow as needed;
this comparison does not measure total memory use or FPS.

The mod cannot prevent every crash or fix driver faults, server lag or exhausted
system memory. See [verification results](VERIFICATION.md) for the tested scope
and remaining limits.

## Build

Use JDK 21 and the included wrapper:

```sh
# Linux / macOS
bash ./gradlew build remapSmokeJar verifyRelease
```

```powershell
# Windows
.\gradlew.bat build remapSmokeJar verifyRelease
```

The player JAR is written to `build/libs/bye-stutter-0.2.0.jar`. The CI workflow
targets Linux and Windows; graphical runtime checks are separate.

## Development

- [Architecture and toolchain](docs/architecture.md)
- [Contributing and runtime checks](CONTRIBUTING.md)
- [Verification results](VERIFICATION.md)
- [Changelog](CHANGELOG.md)

## License

[MIT](LICENSE). Third-party components retain their original licenses; see
[third-party notices](THIRD_PARTY_NOTICES.md).
