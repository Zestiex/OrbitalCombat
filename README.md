# Orbital Combat

A **server-side and single-player** Fabric PvP mechanics mod for **Minecraft 26.3** (version `0.3.0`).

Orbital Combat runs cleanly on dedicated servers without requiring clients to install the mod, and also works directly in single-player worlds and Open to LAN sessions.

## Compatibility

- **Dedicated Servers**: Install on the server only — vanilla clients can join without installing the mod.
- **Single-Player / Open to LAN**: Install in your client's `mods/` folder along with Fabric API to play solo or host LAN worlds.

## Features

1. **Trident Sword Cooldown (`trident_sword_cooldown`)** — Matches the trident's melee attack cooldown to a sword (`1.6` attack speed instead of vanilla `1.1`) whenever held in the main hand. Syncs directly to vanilla clients' attack cooldown indicator.
2. **Trident Melee Kill Lightning (`trident_melee_lightning`)** — When it is raining or thundering and you slay an enemy with a normal melee trident attack (instead of throwing it) under open sky, lightning is called down from the sky onto the slain enemy.
3. **Trident Lightning Real Damage (`trident_melee_lightning_damage`)** — Optional toggle (off by default) controlling whether melee-kill lightning deals real AoE damage and ignites fire, or acts as a dramatic visual + thunder effect only.
4. **Shield Disabled Damage Reduction (`shield_disabled_damage_reduction`)** — Reduces incoming damage by `22.5%` (within the 20–25% target range) while your shield is disabled on cooldown.
5. **Momentum / Heat (`momentum_heat`)** — Landing `4` consecutive sword combo hits grants `+15%` Attack Damage and `+15%` Movement Speed, lasting until you take a hit (or die / disconnect).
6. **Combat Log Action Bar (`combat_log`)** — Displays a `20`-second combat log timer on the action bar with a 20-segment bar that drains from purple to gray (right to left) whenever you deal or take combat damage, also showing active combo / Heat status when Momentum is enabled.

## Configuration

Orbital Combat stores its feature toggles in `config/orbital_combat.json` (created automatically on first launch):

```json
{
  "features": {
    "trident_sword_cooldown": true,
    "trident_melee_lightning": true,
    "trident_melee_lightning_damage": false,
    "shield_disabled_damage_reduction": true,
    "momentum_heat": true,
    "combat_log": true
  }
}
```

| Feature ID | Display Name | Default | Description |
| :--- | :--- | :---: | :--- |
| `trident_sword_cooldown` | Trident Sword Cooldown | `true` | Matches trident melee attack cooldown to sword speed (`1.6`). |
| `trident_melee_lightning` | Trident Melee Lightning | `true` | Summons sky lightning on melee trident kills during rain or thunder. |
| `trident_melee_lightning_damage` | Trident Lightning Real Damage | `false` | Makes summoned lightning deal real AoE damage and fire instead of visual-only. |
| `shield_disabled_damage_reduction` | Shield Disabled Damage Reduction | `true` | Reduces incoming damage by `22.5%` while your shield is disabled on cooldown. |
| `momentum_heat` | Momentum / Heat | `true` | Landing 4 sword combo hits grants `+15%` damage & speed until hit. |
| `combat_log` | Combat Log Action Bar | `true` | Shows a 20s action bar combat timer draining purple to gray (right to left). |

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
3. Build or download `orbital_combat-0.3.0.jar` and place it in your server or client `mods/` folder.

## Technical Documentation

### Package & Mixin Architecture

| Class | Package | Responsibility |
| :--- | :--- | :--- |
| `OrbitalCombat` | `com.zestiex.orbitalcombat` | `ModInitializer` entrypoint; loads `orbital_combat.json` and registers all mechanics & commands. |
| `Feature` | `com.zestiex.orbitalcombat.config` | Central enum registry of feature IDs, display names, descriptions, and default states. |
| `OrbitalCombatConfig` | `com.zestiex.orbitalcombat.config` | Synchronized Gson-backed config store with auto-migration and safe fallback to defaults. |
| `TridentMechanics` | `com.zestiex.orbitalcombat.combat` | Trident sword-speed attribute modifier syncing and melee-kill lightning strikes. |
| `ShieldMechanics` | `com.zestiex.orbitalcombat.combat` | Checks shield cooldown state and computes the `22.5%` incoming damage reduction. |
| `ServerPlayerMixin` | `com.zestiex.orbitalcombat.mixin` | `@ModifyArgs` hook on `ServerPlayer.hurtServer` delegating incoming damage scaling to `ShieldMechanics`. |
| `MomentumMechanics` | `com.zestiex.orbitalcombat.combat` | Tracks per-player 4-hit sword combos, applies `+15%` attack damage & speed, and resets on incoming hit. |
| `CombatLogMechanics` | `com.zestiex.orbitalcombat.combat` | Manages the 20s per-player combat timer and renders the purple-to-gray action bar overlay. |
| `OrbitalCombatCommand` | `com.zestiex.orbitalcombat.command` | Registers `/orbitalcombat` and `/oc` Brigadier trees and interactive clickable chat menus. |

### Trident Sword Cooldown Internals

- Vanilla `Player` base `Attributes.ATTACK_SPEED` is `4.0`.
- Vanilla `TridentItem.createAttributes()` applies a `-2.9f` `ADD_VALUE` modifier (`4.0 - 2.9 = 1.1` attacks/sec).
- Vanilla swords (`Items.*_SWORD` via `ToolMaterial.applySwordProperties`) apply a `-2.4f` `ADD_VALUE` modifier (`4.0 - 2.4 = 1.6` attacks/sec).
- On `ServerTickEvents.END_SERVER_TICK`, `TridentMechanics.syncAllPlayers` checks each `ServerPlayer`'s main hand (`Items.TRIDENT`) and `Feature.TRIDENT_SWORD_COOLDOWN`:
  - Applies or removes a transient `AttributeModifier` (`orbital_combat:trident_sword_cooldown`, `+0.5`, `ADD_VALUE`) on `Attributes.ATTACK_SPEED`.
  - Vanilla clients receive `ClientboundUpdateAttributesPacket` automatically, updating their swing cooldown bar with no client mod or item NBT mutation.

### Trident Melee Kill Lightning Internals

- Hooks into Fabric's `ServerLivingEntityEvents.AFTER_DEATH` on the `ServerLevel`.
- Triggers only when:
  1. `Feature.TRIDENT_MELEE_LIGHTNING` is enabled.
  2. World weather is raining or thundering (`level.isRaining() || level.isThundering()`).
  3. The slain entity has sky access (`level.canSeeSky(...)` at feet or eye height).
  4. The lethal blow was a direct melee attack (`damageSource.isDirect()` with a `LivingEntity` direct attacker), excluding thrown `ThrownTrident` projectiles.
  5. The weapon used (`damageSource.getWeaponItem()`, falling back to the attacker's main hand) is `Items.TRIDENT`.
- Spawns `EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED)` snapped to the victim's position, sets `cause` to the slaying `ServerPlayer` when applicable, and sets `setVisualOnly(!config.isEnabled(Feature.TRIDENT_MELEE_LIGHTNING_DAMAGE))`.

### Shield Disabled Damage Reduction Internals

- `ServerPlayerMixin` (`@Mixin(ServerPlayer.class)`) uses `@ModifyArgs` on `ServerPlayer.hurtServer` at the `INVOKE` of `Player.hurtServer(ServerLevel, DamageSource, float)` to intercept incoming damage before armor, resistance, and health reduction are evaluated.
- `ShieldMechanics.modifyIncomingDamage` leaves damage untouched if the feature is disabled, `amount <= 0`, or the damage source has `DamageTypeTags.BYPASSES_INVULNERABILITY` (e.g., `/kill` or void).
- `ShieldMechanics.isShieldDisabled` checks `player.getCooldowns().isOnCooldown(...)` against mainhand/offhand shields and `Items.SHIELD.getDefaultInstance()` (covering vanilla 5-second axe shield-disable cooldowns).
- When active, incoming damage is multiplied by `1.0f - 0.225f` (`22.5%` reduction, centered in the 20–25% range).

### Momentum / Heat Internals

- Tracks per-player `MomentumState` in memory, cleared cleanly on `AFTER_DEATH`, `ServerPlayConnectionEvents.DISCONNECT`, and `ServerLifecycleEvents.SERVER_STOPPING` (preventing state leaks across single-player world switches).
- On `ServerLivingEntityEvents.AFTER_DAMAGE` (for unblocked hits with `damageTaken > 0`):
  - If the victim is a `ServerPlayer`, their `MomentumState` is immediately reset and their Momentum modifiers are removed.
  - If the attacker is a `ServerPlayer` landing a direct melee sword hit (`ItemTags.SWORDS`), `MomentumState.recordSwordHit(gameTime)` increments their combo counter (pre-activation buildup resets if more than `120` ticks / 6 seconds elapse between hits).
- Reaching `4` combo hits activates Momentum/Heat, playing `SoundEvents.EXPERIENCE_ORB_PICKUP` and applying two transient `AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL` modifiers (`+0.15`):
  - `orbital_combat:momentum_strength` on `Attributes.ATTACK_DAMAGE`
  - `orbital_combat:momentum_speed` on `Attributes.MOVEMENT_SPEED`
- Once active, Momentum remains active indefinitely until the player takes an unblocked hit, dies, disconnects, or the feature is toggled off.

### Combat Log Action Bar Internals

- Hooks into `ServerLivingEntityEvents.AFTER_DAMAGE` after `MomentumMechanics` so combo/Heat status is already up to date when the action bar renders.
- Any player who attacks or is attacked by another `LivingEntity` (including blocked hits such as shield blocks) has their timer refreshed to `400` ticks (`20` seconds).
- `ServerTickEvents.END_SERVER_TICK` counts down each tagged player's timer and sends `ServerPlayer.sendOverlayMessage(...)` every `2` ticks (`0.1s`), clearing the overlay with `Component.empty()` on expiration, death, or feature disable.
- `CombatLogMechanics.buildActionBar` renders a 20-segment bar (`█`):
  - Left segments (`ceil(remaining * 20 / 400)`) are colored purple (`#A855F7`).
  - Right segments (`20 - filled`) are colored gray (`#6B7280`), visually draining from right to left over 20 seconds alongside the `XX.Xs` countdown and optional `Combo X/4` or `HEAT +15%` indicator.

### Extensible Config & Chat Menu Design

- Adding a new PvP mechanic only requires adding an entry to `Feature` and reading `config.isEnabled(Feature.YOUR_FEATURE)`:
  - `OrbitalCombatConfig.load()` automatically backfills new `Feature` keys into existing `orbital_combat.json` files.
  - `OrbitalCombatCommand` automatically exposes the new feature in `/orbitalcombat config`, tab-completion, `enable`/`disable`/`toggle`, and `status`, and runs `syncAllMechanics` so changes take effect immediately without restarting.
- The interactive menu uses vanilla Minecraft text components (`ClickEvent.RunCommand` and `HoverEvent.ShowText`) gated by `Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)`, keeping it 100% compatible with vanilla clients and headless servers.

### Server-Side & Single-Player Compatibility

- `src/main/resources/fabric.mod.json` uses `"environment": "*"` and `"entrypoints": { "main": [...] }` (`ModInitializer`).
- `src/main/resources/orbital_combat.mixins.json` places `ServerPlayerMixin` inside the common `"mixins"` array so it loads on both dedicated and integrated servers.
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

- **Tag Push (automatic)**: Push a version tag matching `v*` (for example, `v0.3.0`) after updating `version` in `gradle.properties`:
  ```bash
  git tag v0.3.0
  git push origin v0.3.0
  ```
- **Manual Workflow Dispatch**: Go to **Actions → Release → Run workflow** on GitHub:
  - `tag` *(optional)*: Override the release tag (defaults to `v<version>` from `gradle.properties`).
  - `prerelease` *(optional, default `false`)*: Mark the created GitHub Release as a prerelease.

## License

MIT — see [LICENSE](LICENSE).
