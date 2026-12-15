# Bye Stutter 0.2.0 verification

Target: Minecraft Java 1.21.11, Fabric Loader 0.20.1, Java 21.
Toolchain: Temurin 21.0.12.1, Loom 1.14.10, Gradle 9.2.1.

## Build and unit checks

`build remapSmokeJar verifyRelease` succeeded locally on Windows with the official
Gradle 9.2.1 wrapper. Access-widener validation passed. Archive checks verify
metadata, required resources, intermediary mappings and test-code exclusion.
Five JUnit tests pass: allocation/retention policy (150,012 internal assertions),
nesting/reuse, deep recursion bounds, failed construction, and scope restoration.

## Packaged runtime checks

runProductionSmoke loaded the actual remapped player JAR and a separate test-only
verification JAR in a disposable instance. The following executed and passed:

- Native buffer seeds, growth with byte preservation, multiple live results,
  delayed trimming, reuse after trim, unbuilt-byte compaction, fixed-size maximum,
  and close semantics.
- Chunk-pack capacities: vanilla 9,176,576 bytes; modified 787,968 bytes.
- Both AO and flat-lighting tessellation hooks executed repeatedly.
- Lighting storage identity reuse and reset of tint, position, flags, brightness,
  lightmap and shape data.
- A deliberately throwing model input unwound the scratch scope correctly.

Both runs emitted LIGHTING SCRATCH CHECKS PASSED and NATIVE BUFFER CHECKS PASSED.
All smoke code is excluded from the player JAR.

## Gameplay and performance limits

After the assertions, client asset loading exhausted Windows system commit.
The JVM reported native mapping failure (error 1455).
Retrying with a smaller Gradle heap passed the assertions again, then failed a
native allocation during asset loading. No OS settings or other apps were changed.

The GitHub workflow is configured to build and run unit/archive checks on Linux
and Windows. It has not run on GitHub yet and does not exercise a graphical client.

World entry, full visual comparison, save/reload, multiplayer, Sodium/Iris and
separate dedicated-GPU hardware testing remain unverified. No measured FPS gain,
Chrome stress result or universal crash-prevention claim is made. The new code
reduces scratch allocations on vanilla block-building paths without changing
its lighting or geometry algorithms; total gameplay benefit remains to be measured.

## Distribution

Name: Bye Stutter. Version: 0.2.0. Author: CpsTaper.
The supplied logo is included unchanged as the mod icon. Internal igpu_smooth ID
is retained for upgrade identity. Replace the previous JAR; do not install both.
