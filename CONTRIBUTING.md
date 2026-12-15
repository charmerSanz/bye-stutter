# Contributing

Use JDK 21 and the checked-in Gradle wrapper. Keep changes scoped to Minecraft
1.21.11 and preserve game options, visual output and client-only placement.

## Checks

```sh
bash ./gradlew build remapSmokeJar verifyRelease
```

On Windows, use `./gradlew.bat` from PowerShell instead of `bash ./gradlew`.
CI runs the build and unit tests on Linux and Windows. It does not launch a
graphical client or establish gameplay compatibility.

For allocator or rendering changes, also run:

```sh
bash ./gradlew runProductionSmoke
bash ./gradlew runProductionClient
```

Use disposable worlds in the generated test instance. Check visual output,
world unload/reload and relevant mod combinations. Keep the original allocator
ownership and result-lifetime rules intact. Do not suppress failed injections
or tests to make a build pass.

## Performance changes

Explain which work the change removes and why behavior is preserved. Compare
repeated runs with identical settings, scene, route, heap, power conditions and
background workload. Include frame-time percentiles and variation, not just
average FPS. An allocation count alone is not an FPS benchmark.

## Reports and pull requests

Use the issue templates for bugs and performance reports. Include the first
relevant exception and exact dependency versions. Redact tokens, account details,
server addresses and personal paths. For a security issue, use private reporting
if the repository owner has enabled it; do not post exploit details publicly.

Keep pull requests focused. Describe behavior and evidence, and update the
changelog when a change affects players. Contributions are under the project’s
MIT license. Keep third-party notices intact.
