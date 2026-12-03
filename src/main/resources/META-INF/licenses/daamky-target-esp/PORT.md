# TargetESP source

The crystal orbit style from the user-provided
Aura renderer, Class_oV1nLcU0paHSE9Oj, Class_uYlA2bjVcAq54Bqy,
and Class_8j6qxz5hlVm3X7m2. Surface light clustering/shading and voxel
occlusion are adapted from Class_vjVj7yuYZq5AqDPM / Class_LZTkG1T4zZZZA7yi.

Original textures: icons/world_render/bloom.png, images/targetesp/glow.png,
images/particles/bloom.png and textures/nightix/particles_1.png.
Original crystal, surface-light and blur/composite fragment shaders
are retained with the Daamky RenderPearl interface names and depth convention.

Daamky adaptation: standalone TargetESP modes, Minecraft 26.3 RenderPearl
pipelines, reusable native/GPU storage, quad-to-triangle conversion and pixel
line expansion, preserved world depth, local clock/pause, explicit resource
cleanup and protected-shader fallback. The original source notice is retained
in SOURCE-LICENSE.txt.
