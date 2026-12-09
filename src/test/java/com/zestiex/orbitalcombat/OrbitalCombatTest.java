package com.zestiex.orbitalcombat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class OrbitalCombatTest {
	@Test
	void modIdIsConfigured() {
		assertFalse(OrbitalCombat.MOD_ID.isBlank());
		assertEquals("orbital_combat", OrbitalCombat.MOD_ID);
	}
}
