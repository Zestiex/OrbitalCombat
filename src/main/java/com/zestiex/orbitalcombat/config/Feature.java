package com.zestiex.orbitalcombat.config;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Registry of toggleable server-side PvP features in Orbital Combat.
 */
public enum Feature {
	TRIDENT_SWORD_COOLDOWN(
			"trident_sword_cooldown",
			"Trident Sword Cooldown",
			"Matches the trident's melee attack cooldown to a sword (1.6 attack speed instead of 1.1).",
			true
	),
	TRIDENT_MELEE_LIGHTNING(
			"trident_melee_lightning",
			"Trident Melee Lightning",
			"Calls lightning down from the sky onto enemies slain with a melee trident attack during rain or thunder.",
			true
	),
	TRIDENT_MELEE_LIGHTNING_DAMAGE(
			"trident_melee_lightning_damage",
			"Trident Lightning Real Damage",
			"Makes trident melee kill lightning deal real AoE damage and ignite fire instead of being visual + sound only.",
			false
	),
	SHIELD_DISABLED_DAMAGE_REDUCTION(
			"shield_disabled_damage_reduction",
			"Shield Disabled Damage Reduction",
			"Reduces incoming damage by 22.5% (20-25% range) while your shield is disabled on cooldown.",
			true
	),
	MOMENTUM_HEAT(
			"momentum_heat",
			"Momentum / Heat",
			"Landing 4 consecutive sword combo hits grants +15% Attack Damage and +15% Movement Speed until you get hit.",
			true
	),
	COMBAT_LOG(
			"combat_log",
			"Combat Log Action Bar",
			"Displays a 20-second combat log bar on the action bar draining from purple to gray (right to left).",
			true
	);

	private final String id;
	private final String displayName;
	private final String description;
	private final boolean defaultEnabled;

	Feature(String id, String displayName, String description, boolean defaultEnabled) {
		this.id = id;
		this.displayName = displayName;
		this.description = description;
		this.defaultEnabled = defaultEnabled;
	}

	public String getId() {
		return id;
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getDescription() {
		return description;
	}

	public boolean isDefaultEnabled() {
		return defaultEnabled;
	}

	/**
	 * Looks up a feature by its string identifier (case-insensitive).
	 */
	public static Optional<Feature> fromId(String rawId) {
		if (rawId == null) {
			return Optional.empty();
		}
		String normalized = rawId.trim().toLowerCase(Locale.ROOT);
		for (Feature feature : values()) {
			if (feature.id.equals(normalized)) {
				return Optional.of(feature);
			}
		}
		return Optional.empty();
	}

	public static List<String> allIds() {
		return Arrays.stream(values()).map(Feature::getId).toList();
	}
}
