package com.zestiex.orbitalcombat;

import com.zestiex.orbitalcombat.config.Feature;
import com.zestiex.orbitalcombat.config.OrbitalCombatConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrbitalCombatConfigTest {
	@TempDir
	Path tempDir;

	@Test
	void createsDefaultConfigWhenMissing() {
		Path configFile = tempDir.resolve("orbital_combat.json");
		OrbitalCombatConfig config = new OrbitalCombatConfig(configFile);
		config.load();

		assertTrue(Files.exists(configFile));
		assertTrue(config.isEnabled(Feature.TRIDENT_SWORD_COOLDOWN));
		assertTrue(config.isEnabled(Feature.TRIDENT_MELEE_LIGHTNING));
		assertFalse(config.isEnabled(Feature.TRIDENT_MELEE_LIGHTNING_DAMAGE));
	}

	@Test
	void persistsTogglesAndReloadsFromDisk() {
		Path configFile = tempDir.resolve("orbital_combat.json");
		OrbitalCombatConfig config = new OrbitalCombatConfig(configFile);
		config.load();

		config.setEnabled(Feature.TRIDENT_SWORD_COOLDOWN, false);
		boolean toggledDamage = config.toggle(Feature.TRIDENT_MELEE_LIGHTNING_DAMAGE);
		assertTrue(toggledDamage);

		OrbitalCombatConfig reloaded = new OrbitalCombatConfig(configFile);
		reloaded.load();

		assertFalse(reloaded.isEnabled(Feature.TRIDENT_SWORD_COOLDOWN));
		assertTrue(reloaded.isEnabled(Feature.TRIDENT_MELEE_LIGHTNING));
		assertTrue(reloaded.isEnabled(Feature.TRIDENT_MELEE_LIGHTNING_DAMAGE));

		reloaded.resetDefaults();
		assertTrue(reloaded.isEnabled(Feature.TRIDENT_SWORD_COOLDOWN));
		assertTrue(reloaded.isEnabled(Feature.TRIDENT_MELEE_LIGHTNING));
		assertFalse(reloaded.isEnabled(Feature.TRIDENT_MELEE_LIGHTNING_DAMAGE));
	}

	@Test
	void mergesMissingKeysFromPartialConfig() throws IOException {
		Path configFile = tempDir.resolve("orbital_combat.json");
		Files.writeString(configFile, """
				{
				  "features": {
				    "trident_sword_cooldown": false
				  }
				}
				""", StandardCharsets.UTF_8);

		OrbitalCombatConfig config = new OrbitalCombatConfig(configFile);
		config.load();

		assertFalse(config.isEnabled(Feature.TRIDENT_SWORD_COOLDOWN));
		assertTrue(config.isEnabled(Feature.TRIDENT_MELEE_LIGHTNING));
		assertFalse(config.isEnabled(Feature.TRIDENT_MELEE_LIGHTNING_DAMAGE));

		String saved = Files.readString(configFile, StandardCharsets.UTF_8);
		assertTrue(saved.contains("trident_melee_lightning"));
		assertTrue(saved.contains("trident_melee_lightning_damage"));
	}

	@Test
	void fallsBackToDefaultsOnMalformedJson() throws IOException {
		Path configFile = tempDir.resolve("orbital_combat.json");
		Files.writeString(configFile, "{ not valid json", StandardCharsets.UTF_8);

		OrbitalCombatConfig config = new OrbitalCombatConfig(configFile);
		config.load();

		assertEquals(Feature.TRIDENT_SWORD_COOLDOWN.isDefaultEnabled(), config.isEnabled(Feature.TRIDENT_SWORD_COOLDOWN));
		assertEquals(Feature.TRIDENT_MELEE_LIGHTNING.isDefaultEnabled(), config.isEnabled(Feature.TRIDENT_MELEE_LIGHTNING));
		assertEquals(Feature.TRIDENT_MELEE_LIGHTNING_DAMAGE.isDefaultEnabled(), config.isEnabled(Feature.TRIDENT_MELEE_LIGHTNING_DAMAGE));
	}

	@Test
	void resolvesFeatureIdsCaseInsensitively() {
		assertEquals(Feature.TRIDENT_SWORD_COOLDOWN, Feature.fromId("TRIDENT_SWORD_COOLDOWN").orElseThrow());
		assertEquals(Feature.TRIDENT_MELEE_LIGHTNING, Feature.fromId(" trident_melee_lightning ").orElseThrow());
		assertTrue(Feature.fromId("nonexistent").isEmpty());
	}
}
