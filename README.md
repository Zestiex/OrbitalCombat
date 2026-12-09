# Orbital Combat

A **server-side and single-player** Fabric mod for **Minecraft 26.3** (version `0.1.1`).

Orbital Combat runs cleanly on dedicated servers without requiring clients to install the mod, and also works directly in single-player worlds and Open to LAN sessions.

## Compatibility

- **Dedicated Servers**: Install on the server only — vanilla clients can join without installing the mod.
- **Single-Player / Open to LAN**: Install in your client's `mods/` folder along with Fabric API to play solo or host LAN worlds.

## Stack

- **Minecraft**: `26.3`
- **Java**: `25` (auto-provisioned via Gradle Foojay toolchain resolver)
- **Fabric Loader**: `0.20.1`
- **Fabric Loom**: `1.19-SNAPSHOT`
- **Fabric API**: `0.169.0+26.3`
- **Gradle**: `9.8.2`
- **Testing**: JUnit 5 (`5.11.4`)

## Installation

1. Install [Fabric Loader](https://fabricmc.net/) (`>=0.20.1`) for Minecraft `26.3`.
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) (`0.169.0+26.3` or compatible) and place it in `mods/`.
3. Build or place `orbital_combat-0.1.1.jar` in your server or client `mods/` folder.

## Commands

- `/orbitalcombat` — Confirms that Orbital Combat is loaded and active on the server or single-player world.

## Development Commands

```bash
# Compile, run JUnit tests, and assemble the mod jar
./gradlew build

# Run unit tests only
./gradlew test

# Launch a local Fabric dedicated server for testing
./gradlew runServer

# Launch a Minecraft client for single-player testing
./gradlew runClient
```

The compiled mod jar is output to `build/libs/orbital_combat-<version>.jar`.

## Releases

GitHub Releases are automated via [`.github/workflows/release.yml`](.github/workflows/release.yml), which builds the mod, runs the JUnit test suite, validates the release tag (`v[0-9]*`), and attaches `orbital_combat-<version>.jar` and `orbital_combat-<version>-sources.jar`.

- **Tag Push (automatic)**: Push a version tag matching `v*` (for example, `v0.1.1`) after updating `version` in `gradle.properties`:
  ```bash
  git tag v0.1.1
  git push origin v0.1.1
  ```
- **Manual Workflow Dispatch**: Go to **Actions → Release → Run workflow** on GitHub:
  - `tag` *(optional)*: Override the release tag (defaults to `v<version>` from `gradle.properties`).
  - `prerelease` *(optional, default `false`)*: Mark the created GitHub Release as a prerelease.

## Server-Side & Single-Player Architecture

- `src/main/resources/fabric.mod.json`: Uses `"environment": "*"` and the `"main"` entrypoint (`ModInitializer`) so the mod initializes on both dedicated servers and single-player integrated servers.
- `src/main/resources/orbital_combat.mixins.json`: Uses the common `"mixins"` array so server-logic mixins apply in both dedicated and integrated servers.
- **Server-safe APIs**: Code avoids `net.minecraft.client.*` imports so the same jar runs safely on headless dedicated servers and requires no client-side mod installation when joining a multiplayer server.

## License

MIT — see [LICENSE](LICENSE).
