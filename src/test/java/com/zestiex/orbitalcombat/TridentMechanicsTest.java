package com.zestiex.orbitalcombat;

import com.zestiex.orbitalcombat.combat.TridentMechanics;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TridentMechanicsTest {
	@Test
	void tridentCooldownBonusMatchesSwordAttackSpeed() {
		double basePlayerAttackSpeed = 4.0;
		double vanillaSwordSpeed = basePlayerAttackSpeed + TridentMechanics.SWORD_VANILLA_ATTACK_SPEED_MODIFIER;
		double modifiedTridentSpeed = basePlayerAttackSpeed
				+ TridentMechanics.TRIDENT_VANILLA_ATTACK_SPEED_MODIFIER
				+ TridentMechanics.TRIDENT_COOLDOWN_BONUS;

		assertEquals(1.6, vanillaSwordSpeed, 1e-6);
		assertEquals(vanillaSwordSpeed, modifiedTridentSpeed, 1e-6);
	}

	@Test
	void callsLightningOnlyWhenAllMeleeConditionsHold() {
		assertTrue(TridentMechanics.shouldCallLightning(true, true, false, true, true, true));
		assertTrue(TridentMechanics.shouldCallLightning(true, false, true, true, true, true));
		assertTrue(TridentMechanics.shouldCallLightning(true, true, true, true, true, true));

		// Feature disabled
		assertFalse(TridentMechanics.shouldCallLightning(false, true, true, true, true, true));
		// Clear weather
		assertFalse(TridentMechanics.shouldCallLightning(true, false, false, true, true, true));
		// Victim cannot see sky
		assertFalse(TridentMechanics.shouldCallLightning(true, true, true, false, true, true));
		// Thrown trident / indirect damage
		assertFalse(TridentMechanics.shouldCallLightning(true, true, true, true, false, true));
		// Non-trident weapon
		assertFalse(TridentMechanics.shouldCallLightning(true, true, true, true, true, false));
	}
}
