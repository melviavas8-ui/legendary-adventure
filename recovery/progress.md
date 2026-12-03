# Daamky source recovery — final delivery

Restored source project: `daamky src by t.me/pasterplace`.
Input: `research/artifacts/daamky 26.3 by @pasterplace.jar`, SHA-256
`2bd4a3fd718e71464404e7b720145c10ebddcbf6004d7b2e0316afab24e1e268`.

## Recovered code and structure

- Modules and dependency closure were recovered first: 155 concrete module types, 1315 original dependency classes; exactly 129 original module registrations preserved.
- All 1704 original client classes are present under their recovered names. Seven obsolete protection-loader/annotation classes were removed; one development-profile class was added. Final JAR: 1705 classes / 15398 methods.
- All 1126 Java source files have semantic type names and subsystem packages. The root klodovka.klaifmvp package contains DaamkyClient; implementation is organized into 47 populated top-level subsystem directories.
- Applied 336 + 349 + 441 class/package operations through resolved javac symbols, with import organization and only the public-access changes required across new package boundaries.
- Preserved all 222 mixin source files and the exact original set of 197 configured mixins. Updated Fabric entrypoints, reflection-sensitive exact type strings and metadata.
- Restored 20118 parameter/local rename operations in this continuation, plus earlier reviewed bindings; repaired 307 method/field names. Maps/evidence are in rename-plan.tsv, class-renames.json and source-symbol-renames.json.
- Removed 224 unreferenced private compile-time constants left by decompilation. They had no resolved source reads, annotations or executable initialization side effects.
- Formatting of 1121 sources was checked by executable AST equality, including wrapping long call chains/conditions. Five Java 25 flexible-constructor sources retain their readable formatting because JavaParser 3.27.1 does not support that syntax; javac compiles all five.

## Native recovery

All 57 client business native declarations have Java implementations. The obsolete native dispatcher and its loading infrastructure were removed. Final bytecode inspection finds zero native declarations and zero protection-loader/transport references.

Friends/profile/lifecycle/command/module registry, movement, AntiBot, TargetPearl, Aura and rotation ports have separate native/Java differential evidence in the included JSON reports. The final FunTime comparison contains 74460 observations; AirStuck tick contains 81200. Those fixtures substitute named constructors/dependency sensors and do not by themselves prove full game runtime.

## Final verification

- Gradle `build` passed on Corretto JDK 25.0.4.1 and Wrapper 9.7.1.
- Verified 743 original enum name/ordinal pairs across 113 enums, 1734 static first-write positions across 453 owners, seven exact Minecraft access rules, two Fabric entrypoints and 14 nested libraries.
- Restored static initialization order in 140 owners, fixing the observed Atmosphere pipeline startup failure.
- Compared executable bytecode of all 1705 classes / 15398 methods before and after member/local/layout refactors, mapping the reviewed symbol renames: zero differences.
- Compared final class inventory and configured mixin set with the original input: all client classes and exactly the original active mixins are present.
- Final isolated `runClient` reached `klodovka.klaifmvp.screen.menu.MainMenuScreen`. The game snapshot records OpenGL, loaded resources and active HUD/HitEffect; startup loaded/saved features.json and autobuy.json.
- Earlier isolated runtime reached a local integrated world, rendered chunks, opened module UI and saved the world. The user confirmed everything worked in game before the final naming passes.
- The user stopped final Computer Use inventory with Escape; no further UI input was issued. The original frozen client was not changed or resumed.

## Naming limits and reproducibility

Names are evidence-based semantic reconstructions, not a claim of exact original source names. Ambiguous scalar locals remain unchanged rather than receiving invented roles; see name-audit.json. Its method2 candidate is a local java.lang.reflect.Method variable in BaritoneNavigator, not an obfuscated method declaration. All 1633 named source declarations have a naming/structure review status in batches.md.

Build: set JAVA_HOME to JDK 25, then run `gradlew.bat build`.
Launch: `gradlew.bat runClient -PassetsDir=<launcher assets directory>`.
Archive: `gradlew.bat sourceZip` produces `dist/daamky src by t.me_pasterplace.zip`.
The slash is replaced because Windows forbids it in a filename.

The deliverable includes source/resources, Wrapper, pinned local libraries and recovery maps/evidence. Game runtime state, credentials, memory/key material, research DLLs, fixture binaries, caches and rollback archives are excluded. The normal game/LWJGL/Discord third-party native libraries are preserved; no protected client DLL is required.

Machine-readable final evidence: verification.json. Final archive contents and CRC are inspected after packaging.
