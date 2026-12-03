# Spheres source

The effect is adapted from the user-supplied ghost-trails sources
(Призраки / self ghost trails), including the resampled movement history,
three body orbits, layered glow sprites, color pulse and private_glow shader.

Adaptation: Daamky feature settings/events and Minecraft 26.3 RenderPearl;
orbit sampling independent of player movement to keep long tails while standing,
bounded reusable movement histories, explicit pipeline registration, shader
fallback for protected resource streams, and world/resource/disable cleanup.

The original source notice is retained in SOURCE-LICENSE.txt.
