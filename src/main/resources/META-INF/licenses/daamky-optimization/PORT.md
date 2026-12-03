# Daamky Optimization: Fabric Minecraft 26.3

Adapted from the supplied `zakoopt-1.0.2+26.2.jar`, version 1.0.2, author Zako.
Original project contact: https://t.me/StarikZako
License: LGPL-3.0-only. See COPYING, COPYING.LESSER and NOTICE alongside this file.
The adapted source is included in daamky-optimization-sources.zip in this directory;
the complete client source archive is also produced by Gradle's sourcesJar task.

## Implemented systems

- Bounded visual-order and prepared-text caches; font reload invalidation.
- Item bounds and thin-item LOD; optional single-copy dropped stacks.
- Distant entity/player layer LOD and optional once-per-tick animation capture.
- Parallel vanilla model geometry preparation with captured poses and native pages.
- Parallel vanilla particle extraction, particle lighting/fluid caches, distance LOD
  and optional simplified collision physics.
- Spawner display culling, tick caching and replay with camera-relative corrections.
- Block entity validity, distance, light and chest-neighbor caches.
- Monitor-rate animated GUI items and an adaptive vanilla HUD texture cache.
- Shared skin atlas and Sodium vertex writer / thread-local stack caches.
- OpenGL frame fence batching, framebuffer binding, depth FBO reuse and texture
  buffer attachment caching. These backend-specific hooks do not run on Vulkan.

## 26.3 adaptation and integration

All behavior flags are controlled by Daamky's Optimization module; the module
remains disabled by default. Options are stored in the existing client config.
Independent ZakoOpt screens, updater and external config files are not installed.

RenderPearl replaces the 26.2 rendering API. Skin uploads honor COPY_SRC/COPY_DST
permissions and fall back to original rendering for unsupported skin textures.
Vanilla DynamicTexture skins without COPY_SRC use their retained pixels.
Native/GPU caches are released on module disable, world reset, resource reload
and renderer close. Worker completion precedes native page release.

Daamky's animated/glass HUD renders against the current world outside the cached
vanilla HUD layer. Opening the dropdown suspends HUD caching. The original adaptive
threshold retains normal rendering when the frame rate is too low to benefit.

Parallel preparation requires at least four logical processors. Active Iris shader
packs retain normal model preparation. Custom model cubes (including Daamky emote
joints), unfamiliar UV mappings and modded particle classes keep their regular
render path. Geometry snapshots refresh when model cube lists change.

Mutable component text uses immutable resolved text/style keys, avoiding stale
names and values. Bubble fluid lookups distinguish client worlds even at the same
game time. Shared OpenGL depth clears are limited to single-layer non-cube textures.

## Original flags without an implementation in this JAR

The supplied configuration mentions immediate rings, entity/item sort suppression
and moving-block caches, but their implementation classes/mixins are absent from
the supplied binary. No nonfunctional switches were added for those flags.

The original LevelRendererOutlineMixin addresses methods removed in 26.3.
Minecraft 26.3 already gates outline rendering and clearing on whether the current
frame has outlines, so that redundant 26.2 hook was replaced by the engine's path.

## Verification scope

Compile and packaged-JAR Fabric production-mode checks cover mixin target
transformation, module/option gating, mutable text, worker execution, native model
geometry against vanilla, custom emote fallback, native page cleanup and mocked
RenderPearl skin resource usage/lifetime. These checks are not an in-game FPS
benchmark or a live OpenGL/Vulkan driver compatibility test.

## Mixin registration

Optimization mixins are part of the shared daamky.mixins.json configuration under
`klodovka.klaifmvp.mixin.optimization`. Optional Sodium and ImmediatelyFast mixins use
`@Pseudo` and named targets so missing integrations are skipped without a
companion plugin during early Mixin loading. Runtime helpers remain under
`klodovka.klaifmvp.optimization`; the source archive includes both package trees.

## Entity interface metadata

Animation and name caches use registered accessor mixins under
`klodovka.klaifmvp.mixin.optimization.entity`. Their fields remain on Entity, without
plain optimization interfaces added to its class hierarchy. This keeps interface
metadata visible to MixinExtras when launchers define protected helper classes
without exposing their class resources.
