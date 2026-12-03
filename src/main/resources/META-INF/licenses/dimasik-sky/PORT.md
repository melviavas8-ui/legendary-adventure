# Custom sky shader provenance

Source supplied by the user: dimasik-offline.jar.
SHA-256: EAEBBA6B3FC6A52956ACA485950FE4DDCF60C997A000B14EE2DD099D56FF6BC9.

The HCU1 shader resources were recovered with authenticated AES-GCM decryption.
Names were checked against the source client's current Ambience menu:

| Menu name | Source effect |
| --- | --- |
| Аврора | skyTone(skyAurora), sky_atmosphere.glsl |
| Аврора 2 | nightix_aurora.fsh |
| Грозовое небо | skyAtmosphereTone(skyStorm), sky_atmosphere.glsl |
| Перламутр | atmosphericClientSky mode 11, ambience_shader_fog.fsh |
| Облачный горизонт | atmosphericClientSky mode 12, ambience_shader_fog.fsh |
| Световой разлом | atmosphericClientSky mode 13, ambience_shader_fog.fsh |

Adaptation uses Daamky's existing SkyData uniform buffer, view-direction
reconstruction, colour controls, animation speed and brightness. Only the
selected sky renders, using the existing half-resolution sky pass. Existing
mode names and configuration keys are preserved. Source-only fixed parameters
use defaults; no extra source client Java code is loaded.

Validation: all ten imported sky programs compiled and linked on a real NVIDIA
OpenGL context; the 112-byte uniform layout and finite, spatially varying output
were verified. All six added effects were checked for animation. In-game
integration has not been visually verified.

This file records provenance and adaptations; it makes no licensing grant.
