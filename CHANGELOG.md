# Changelog

## 0.2.0

- Renamed the mod to Bye Stutter and credited CpsTaper.
- Added the supplied BS logo as the mod icon.
- Reused block-lighting scratch storage per worker thread, with separate pools
  for ambient-occlusion and flat-lighting paths.
- Added bounded nesting, constructor-state resets and exception-safe cleanup.
- Added unit and packaged-runtime checks for scratch reuse.

The implementation is independent of GPU vendor. FPS gains and dedicated-GPU
gameplay compatibility have not been measured.

## 0.1.0

Initial release as iGPU Smooth.

- Reduced initial allocations for automatically growing native buffers.
- Added delayed trimming of oversized, unused buffer capacity.
- Limited native chunk-builder pool allocation using a startup memory budget.

Both versions use the internal mod ID `igpu_smooth`; install one version only.
