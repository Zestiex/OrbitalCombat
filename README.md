# Orbital Combat

A **server-side and single-player** Fabric PvP mechanics mod for **Minecraft 26.3** (version `0.2.0`).

Orbital Combat runs cleanly on dedicated servers without requiring clients to install the mod, and also works directly in single-player worlds and Open to LAN sessions.

## Compatibility

- **Dedicated Servers**: Install on the server only — vanilla clients can join without installing the mod.
- **Single-Player / Open to LAN**: Install in your client's `mods/` folder along with Fabric API to play solo or host LAN worlds.

## Features

1. **Trident Sword Cooldown (`trident_sword_cooldown`)** — Matches the trident's melee attack cooldown to a sword (`1.6` attack speed instead of vanilla `1.1`) whenever held in the main hand. Syncs directly to vanilla clients' attack cooldown indicator.
2. **Trident Melee Kill Lightning (`trident_melee_lightning`)** — When it is raining or thundering and you slay an enemy with a normal melee trident attack (instead of throwing it) under open sky, lightning is called down from the sky onto the slain enemy.
3. **Trident Lightning Real Damage (`trident_melee_lightning_damage`)** — Optional toggle (off by default) controlling whether the melee-kill lightning deals real AoE damage and ignites fire, or acts as a dramatic visual + thunder effect only.

## Configuration

Orbital Combat stores its feature toggles in `config/orbital_combat.json` (created automatically on first launch):

```json
{
  "features": {
    "trident_sword_cooldown": true,
    "trident_melee_lightning": true,
    "trident_melee_lightning_damage": false
  }
}
```

| Feature ID | Display Name | Default | Description |
| :--- | :--- | :---: | :--- |
| `trident_sword_cooldown` | Trident Sword Cooldown | `true` | Matches trident melee attack cooldown to sword speed (`1.6`). |
| `trident_melee_lightning` | Trident Melee Lightning | `true` | Summons sky lightning on melee trident kills during rain or thunder. |
| `trident_melee_lightning_damage` | Trident Lightning Real Damage | `false` | Makes summoned lightning deal real AoE damage and fire instead of visual-only. |

Missing keys in older configs are automatically populated with their defaults on load.

## In-Game Config Menu & Commands

All configuration can be managed in-game via chat — no server control panel or client mod required. Management commands require operator level 2 (`GAMEMASTERS`, or cheats enabled in single-player).

Root command: `/orbitalcombat` (alias `/oc`)

| Command | Access | Description |
| :--- | :--- | :--- |
| `/orbitalcombat` (or `/oc`) | Everyone | Shows active mod status, feature states, and a clickable `[Open Config Menu]` button for operators. |
| `/orbitalcombat config` / `/orbitalcombat menu` | OP (level 2+) | Opens the interactive chat Config Menu with clickable `[ON]` / `[OFF]` toggles, hover descriptions, `[Reload Config]`, and `[Reset Defaults]`. |
| `/orbitalcombat enable <feature>` | OP (level 2+) | Enables a feature, saves `orbital_combat.json`, and syncs online players immediately. |
| `/orbitalcombat disable <feature>` | OP (level 2+) | Disables a feature, saves `orbital_combat.json`, and syncs online players immediately. |
| `/orbitalcombat toggle <feature>` | OP (level 2+) | Toggles a feature, saves `orbital_combat.json`, syncs players, and refreshes the chat Config Menu. |
| `/orbitalcombat config status <feature>` | OP (level 2+) | Displays the state and description of a specific feature. |
| `/orbitalcombat config reload` | OP (level 2+) | Reloads `config/orbital_combat.json` from disk and re-syncs players. |
| `/orbitalcombat config reset` | OP (level 2+) | Resets all features to their default values and saves to disk. |

All `<feature>` subcommands are also available under `/orbitalcombat config <enable|disable|toggle> <feature>` and support Brigadier tab-completion.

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
3. Build or download `orbital_combat-0.2.0.jar` and place it in your server or client `mods/` folder.

## Technical Documentation

### Package Architecture

| Class | Package | Responsibility |
| :--- | :--- | :--- |
| `OrbitalCombat` | `com.zestiex.orbitalcombat` | `ModInitializer` entrypoint; loads `orbital_combat.json` and registers mechanics & commands. |
| `Feature` | `com.zestiex.orbitalcombat.config` | Central enum registry of feature IDs, display names, descriptions, and default states. |
| `OrbitalCombatConfig` | `com.zestiex.orbitalcombat.config` | Synchronized Gson-backed config store with auto-migration and safe fallback to defaults. |
| `TridentMechanics` | `com.zestiex.orbitalcombat.combat` | Implements trident sword-speed modifier syncing and melee-kill lightning strikes. |
| `OrbitalCombatCommand` | `com.zestiex.orbitalcombat.command` | Registers `/orbitalcombat` and `/oc` Brigadier trees and builds clickable chat menus. |

### Trident Sword Cooldown Internals

- Vanilla `Player` base `Attributes.ATTACK_SPEED` is `4.0`.
- Vanilla `TridentItem.createAttributes()` applies a `-2.9f` `ADD_VALUE` modifier (`4.0 - 2.9 = 1.1` attacks/sec).
- Vanilla swords (`Items.*_SWORD` via `ToolMaterial.applySwordProperties`) apply a `-2.4f` `ADD_VALUE` modifier (`4.0 - 2.4 = 1.6` attacks/sec).
- Each server tick (`ServerTickEvents.END_SERVER_TICK`), `TridentMechanics.syncAllPlayers` inspects each `ServerPlayer`'s main hand item (`Items.TRIDENT`) and `Feature.TRIDENT_SWORD_COOLDOWN`:
  - When enabled and holding a trident, a transient `AttributeModifier` (`orbital_combat:trident_sword_cooldown`, `+0.5`, `ADD_VALUE`) is added to the player's `Attributes.ATTACK_SPEED` instance.
  - When unequipped or disabled, the modifier is immediately removed.
- Because the modifier is server-side and transient:
  - Vanilla clients automatically receive `ClientboundUpdateAttributesPacket`, so their swing cooldown bar and attack cadence match a sword with no client mod installed.
  - Trident items themselves are never modified (no custom NBT/data components), avoiding item-stacking or crafting side effects and leaving zero persistent attribute data if the mod is removed.

### Trident Melee Kill Lightning Internals

- Hooks into Fabric's `ServerLivingEntityEvents.AFTER_DEATH` on the `ServerLevel`.
- Triggers only when all of the following hold:
  1. `Feature.TRIDENT_MELEE_LIGHTNING` is enabled.
  2. World weather is raining or thundering (`level.isRaining() || level.isThundering()`).
  3. The slain entity has sky access (`level.canSeeSky(...)` at feet or eye height).
  4. The lethal blow was a direct melee attack by a `LivingEntity` (`damageSource.isDirect()` and `damageSource.getDirectEntity() instanceof LivingEntity`) — thrown tridents (`ThrownTrident`) are indirect projectiles and are excluded.
  5. The weapon used (`damageSource.getWeaponItem()`, falling back to the attacker's main hand) is `Items.TRIDENT`.
- Spawns `EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED)` snapped to the victim's position, sets `cause` to the slaying `ServerPlayer` (when applicable), and sets `setVisualOnly(!config.isEnabled(Feature.TRIDENT_MELEE_LIGHTNING_DAMAGE))`.

### Extensible Config & Chat Menu Design

- Adding a new PvP mechanic only requires adding an entry to `Feature` and reading `config.isEnabled(Feature.YOUR_FEATURE)` in the mechanic handler:
  - `OrbitalCombatConfig.load()` automatically backfills new `Feature` keys into existing `orbital_combat.json` files.
  - `OrbitalCombatCommand` automatically exposes the new feature in `/orbitalcombat config`, tab-completion, `enable`/`disable`/`toggle`, and `status`.
- The interactive menu uses vanilla Minecraft text components (`ClickEvent.RunCommand` and `HoverEvent.ShowText`) gated by `Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)`, keeping it 100% compatible with vanilla clients and headless servers.

### Server-Side & Single-Player Compatibility

- `src/main/resources/fabric.mod.json` uses `"environment": "*"` and `"entrypoints": { "main": [...] }` (`ModInitializer`).
- `src/main/resources/orbital_combat.mixins.json` uses the common `"mixins"` array.
- All Java code strictly avoids `net.minecraft.client.*` imports.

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

- **Tag Push (automatic)**: Push a version tag matching `v*` (for example, `v0.2.0`) after updating `version` in `gradle.properties`:
  ```bash
  git tag v0.2.0
  git push origin v0.2.0
  ```
- **Manual Workflow Dispatch**: Go to **Actions → Release → Run workflow** on GitHub:
  - `tag` *(optional)*: Override the release tag (defaults to `v<version>` from `gradle.properties`).
  - `prerelease` *(optional, default `false`)*: Mark the created GitHub Release as a prerelease.

## License

MIT — see [LICENSE](LICENSE).
