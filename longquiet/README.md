# The Long Quiet - v0.1 draft (Minecraft 1.21.1, NeoForge)

Atmospheric winter horror built around Frostiful's cold. **This is an uncompiled first draft** - it was written
without access to a Gradle build, so expect to fix a few API/signature mismatches on first compile.

## Setup
1. Start from NeoForged's official **MDK for 1.21.1 (ModDevGradle)**. Delete its example sources.
2. Copy `src/` from this folder into the MDK (the mods.toml goes in `src/main/templates/META-INF/`, replacing the MDK's).
3. Merge the keys from `gradle.properties.snippet` into the MDK's `gradle.properties` (`mod_group_id` must match the
   `com.example.longquiet` package, or rename the package everywhere).
4. `./gradlew runClient`, then in a world: `/longquiet dread 1`, `/longquiet spawn 3`.

For testing with Frostiful, drop **Frostiful 2.3.x NeoForge** and **Thermoo (NeoForge, 1.21.1)** in the dev `mods` folder
and check each page's dependency list. Both NeoForge builds are currently alpha/experimental, so the draft does not
compile against them; Frostiful is only an optional runtime dependency.

## What's in v0.1
- **Dread** (client effects) = place exposure x body-cold multiplier. Warm gear lowers it to `bodyFloor` (default 0.4), never to 0.
  Exposure only exists in snow biomes under open sky (underground/indoors = none); night, storms and being alone raise it; a lit campfire cuts it.
- **Attention** (spawns Watchers) = exposure only, so gear can't hide you.
- **Effects:** creeping vignette; phantom snow footsteps that stop dead when you turn toward them; rare distant door.
- **Watcher:** player-shaped dark silhouette, groups of 1-3, freezes when *any* member is looked at, mirrors your crouch
  with a 3 s delay, silent, invulnerable, no nametag/shadow. Skin owner only picks slim vs. wide build.
- **Director:** rare spaced attempts, never spawns in front of you, optional isolation requirement.
- Everything tunable in `config/longquiet-common.toml`.

## Known gaps / next
- `BodyCold` uses vanilla frozen % as a stand-in. Wire in Frostiful's real temperature via Thermoo (see TODO in that file).
- Not yet built: wrong footprints, warmth-lure hallucinations, whiteout fog, expedition-camp structures/journals,
  gear muffling (the "warm = deaf" tradeoff), offline-player skins, a close-range payoff beat.
- Watcher walk speed (`0.12`) and the look cone are guesses - tune in playtesting.
- Both sides need the mod installed (custom entity + payload).
