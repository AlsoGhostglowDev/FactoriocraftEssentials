# Factoriocraft Essentials — Agent Project Notes

## Project
- Path: `C:\Users\ZBook\Desktop\Personalized\DANIAL\Github\FactoriocraftEssentials`
- Template: Cleanroom mod template (CleanroomGradle + Conventions 1.4.0, Cleanroom 0.7.14-alpha), Minecraft 1.12.2
- Java 25 (kept intentionally per user)
- Git: initialized (local repo, not yet committed)

## Identity (confirmed)
- Display name: **Factoriocraft Essentials**
- Mod ID: **fce**
- Root package: **com.ghostglowdev**
- Authors: GhostglowDev
- License: **MIT** (`conventions.license = free`) — modpack-friendly, most popular on Modrinth

## Status
- `gradle.properties` updated with identity + MIT license + javaMajor=25
- Source moved: `com/example/modid/ExampleMod.java` → `com/ghostglowdev/fce/FactoriocraftEssentials.java`
- MIT header applied to `FactoriocraftEssentials.java`
- `extractConventions applyLicenseHeader` NOT yet run (blocked earlier on git missing PATH; now git is available)
- `./gradlew jar` NOT yet run

## Next steps
1. `git add . && git commit -m "Initial commit: Factoriocraft Essentials mod template"`
2. `./gradlew extractConventions applyLicenseHeader`
3. `./gradlew jar` → `build/libs/fce-<version>.jar`
4. Drop jar into Forge 1.12.2 mods/ to playtest

## Future (per user)
- Fully vibe-coded essentials mod for Factoriocraft goals
- Add runnable tests
- Keep agent notes here in `.claude/notes/`

## References
- https://modrinth.com/news/article/licensing-guide/ (MIT recommended)
- https://github.com/mahghuuuls/minecraft-1.12.2-mod-agent-workflow (agent workflow)
- https://github.com/CleanroomMC/Conventions (conventions.license: free=MIT)
