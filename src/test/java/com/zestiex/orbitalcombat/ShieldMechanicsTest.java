package com.zestiex.orbitalcombat;

import com.zestiex.orbitalcombat.combat.ShieldMechanics;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShieldMechanicsTest {
	@Test
	void reductionFractionIsWithinExpectedRange() {
		assertTrue(ShieldMechanics.DAMAGE_REDUCTION_FRACTION >= 0.20f);
		assertTrue(ShieldMechanics.DAMAGE_REDUCTION_FRACTION <= 0.25f);
	}

	@Test
	void reducesPositiveDamageOnlyWhenEnabled() {
		assertEquals(7.75f, ShieldMechanics.applyDamageReduction(10.0f, true), 1e-5f);
		assertEquals(10.0f, ShieldMechanics.applyDamageReduction(10.0f, false), 1e-5f);
		assertEquals(0.0f, ShieldMechanics.applyDamageReduction(0.0f, true), 1e-5f);
		assertEquals(-2.0f, ShieldMechanics.applyDamageReduction(-2.0f, true), 1e-5f);
	}
}
