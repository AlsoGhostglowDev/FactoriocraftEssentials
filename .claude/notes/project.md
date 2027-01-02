# Factoriocraft Essentials — Agent Project Notes

## Project
- Path: `<project root>`
- Template: Cleanroom mod template (CleanroomGradle + Conventions 1.4.0, Cleanroom 0.7.21-alpha), Minecraft 1.12.2
- Git: initialized (local repo, 2 commits)
- Java 25 (kept intentionally per user)

## Identity (confirmed)
- Display name: **Factoriocraft Essentials**
- Mod ID: **fce**
- Root package: **com.ghostglowdev**
- Authors: GhostglowDev
- Pack version: 2.5.0 (hardcoded as PACK_VERSION)
- License: **MIT** (`conventions.license = free`) — modpack-friendly, most popular on Modrinth

## Status
- `gradle.properties` updated: identity, MIT license, javaMajor=25 (org.gradle.java.home removed — was Windows-only path, breaks Linux CI runners)
- Source moved: `com/example/modid/ExampleMod.java` → `com/ghostglowdev/fce/FactoriocraftEssentials.java`
- MIT header applied to `FactoriocraftEssentials.java`
- `extractConventions applyLicenseHeader` NOT yet run (ran once on 0 files since header was already applied manually)
- `./gradlew jar` WORKS ✅ → `build/libs/fce-0.0.1-master.22.local.dirty.jar`

## Build: WORKING ✅
- Jar contains: `META-INF/MANIFEST.MF`, `com/ghostglowdev/fce/FactoriocraftEssentials.class`, `mcmod.info`, `pack.mcmeta`
- `mcmod.info` tokens correctly resolved: modid=fce, name=Factoriocraft Essentials, version=0.0.1-master.9.local.dirty, author=GhostglowDev
- **Keep only the latest jar in build/libs/** — delete older versions after each successful build


## Build workaround (build.gradle modified)
- CleanroomGradle 0.7.x `PrepareUserdev` transform doesn't include joptsimple (transitive dep of cleanroom-userdev) in the forked AccessTransformer JVM classpath → `NoClassDefFoundError: joptsimple/ValueConverter` on Java 25
- Tried: joptsimple in buildscript classpath, implementation dependency, afterEvaluate extendsFrom, accesstransformer config — all failed
- **Solution:** Replaced `implementation cleanroom.userdev(cleanroom_version)` with `implementation 'com.cleanroommc:cleanroom-userdev:' + cleanroom_version` (regular Maven dep) — bypasses CleanroomGradle's userdev transform pipeline; build succeeds
- Trade-off: bypasses CleanroomGradle's userdev deobfuscation/access-transformer pipeline; `cleanroom.userdev()` should be restored if the joptsimple bug is fixed upstream

## Environment fixes
- Added `org.gradle.java.home` pointing to your JDK 25 installation in gradle.properties (Java 8 Zulu was first on PATH; Gradle 9.8.1 needs JVM 17+)
- `conventions.javaMajor = 25` (Cleanroom 0.7.21-alpha requires JVM 25+)

## Java status
- Java 25 (Oracle): installed locally
- Java 8 (Zulu): installed locally (on PATH, first)
- Gradle 9.8.1 requires JVM 17+, so org.gradle.java.home points to Java 25

## Local build scripts
- `build.ps1` — PowerShell: sets JAVA_HOME to JDK 25, runs `./gradlew jar --no-configuration-cache`
- `build.cmd` — Command Prompt: same thing for cmd.exe

## Next steps
- Run `./gradlew extractConventions applyLicenseHeader` to apply MIT headers to all Java files
- Test the jar in Forge 1.12.2 mods/ folder
- Add tests per user's future plans
- Consider restoring `cleanroom.userdev()` if the joptsimple bug is fixed upstream

## CI artifacts
- `fce-jar` — the built mod jar (`build/libs/fce-*.jar`)
- `fce-meta` — `.meta` file with commit hash, mod version, mod id:
  ```
  h:{commit hash}
  v:{mod version}
  r:{mod id}
  ```

## Planned features (per user)
- Custom main menu ✅ IMPLEMENTED (full replacement, CustomMainMenu-style)
  - `GuiCustomMainMenu extends GuiScreen` — fully custom main menu screen, modeled after lumien231's Custom Main Menu mod (MIT)
  - `MainMenuHandler` hooks `GuiOpenEvent` to swap vanilla `GuiMainMenu` for `GuiCustomMainMenu`
  - Hardcoded features: custom title, 3 buttons (Factory, Options, Quit-to-Desktop with confirmation)
  - Background selection (video → slideshow → dark fallback):
    1. If ffmpeg installed AND `mainMenuVideo` set → `VideoTexture` plays video (ffmpeg rawvideo decode → RGBA frames → OpenGL texture)
    2. Else if `mainMenuSlideshowImages` configured → `SlideshowRenderer` cycles through images (ImageIO → DynamicTexture → TextureManager)
    3. Else → dark solid background (0xFF111111)
  - `VideoTexture extends DynamicTexture implements ITickableTextureObject`
    - Spawns ffmpeg to decode video to raw RGBA frames piped to stdout
    - Reader thread converts RGBA→ARGB and publishes frames via synchronized handshake
    - `func_110550_d()` (ITickable tick) uploads latest frame each render tick
    - Loops video by restarting ffmpeg on stream end
    - `static isFfmpegAvailable()` checks `ffmpeg -version` exit code
  - `SlideshowRenderer` loads images via ImageIO, wraps as DynamicTexture, cycles at configurable tick interval
  - Config: `mainMenuEnabled` (true), `mainMenuTitle` ("Factoriocraft Essentials"), `mainMenuVideo` (""), `mainMenuSlideshowImages` (JSON array of strings), `mainMenuSlideshowInterval` (100)
  - Registered in `ClientProxy.init()` via `MinecraftForge.EVENT_BUS.register(new MainMenuHandler())`
  - Minecraft classes accessed via SRG names (e.g. `field_146297_k` = `mc`, `func_73866_w_` = `initGui`)
  - SRG Minecraft jar added to `libs/minecraft-srg.jar` and `build.gradle` (`implementation files(file('libs/minecraft-srg.jar'))`)
  - Build: `./gradlew jar` works ✅ (JAVA_HOME must point to JDK 25)
  - ⚠️ `./gradlew runClient` won't work due to joptsimple/Java 25 issue — mod compiles but can't launch from Gradle
- Custom structures (pending)
- Replace the window title ✅ IMPLEMENTED
  - Config file: `config/fce.json` (pretty-printed JSON via Gson, passed explicitly instead of Forge's suggested `.cfg` path)
  - `title_override` (with {MOD_VERSION}, {MOD_VERSION_MAJOR}, {MOD_VERSION_MINOR}, {MOD_VERSION_PATCH} placeholders)
  - `title_override` also supports {PACK_VERSION} = "2.5.0" (hardcoded pack version) and {PACK_VERSION_MAJOR}, {PACK_VERSION_MINOR}, {PACK_VERSION_PATCH}
  - `title_prefix`
  - `title_postfix`
  - Default: "Factoriocraft v{PACK_VERSION}"
  - Uses reflection to call org.lwjgl.opengl.Display.setTitle() directly (avoids compile-time Minecraft dependency; setting Minecraft.displayTitle field alone doesn't change OS window title after createDisplay has run)
- F12 keybind → console window ✅ IMPLEMENTED
  - Press F12 to open/close a Swing terminal window
  - Console window captures System.out/System.err via custom PrintStream
  - Uses LWJGL Keyboard polling (50ms interval) since Forge event classes aren't on compile classpath with regular Maven dependency
  - Keybind: `key.fce.console` (F12)
- Config for modpack version (easier versioning index for 3rd party modpacks) (pending)

## Future (per user)
- Fully vibe-coded essentials mod for Factoriocraft goals
- Add runnable tests
- Keep agent notes here in `.claude/notes/`

## References
- https://modrinth.com/news/article/licensing-guide/ (MIT recommended)
- https://github.com/mahghuuuls/minecraft-1.12.2-mod-agent-workflow (agent workflow)
- https://github.com/CleanroomMC/Conventions (conventions.license: free=MIT)
