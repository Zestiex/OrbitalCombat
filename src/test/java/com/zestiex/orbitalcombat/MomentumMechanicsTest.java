package com.zestiex.orbitalcombat;

import com.zestiex.orbitalcombat.combat.MomentumMechanics;
import com.zestiex.orbitalcombat.combat.MomentumMechanics.MomentumState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MomentumMechanicsTest {
	@Test
	void bonusesAreFifteenPercent() {
		assertEquals(4, MomentumMechanics.COMBO_THRESHOLD);
		assertEquals(0.15, MomentumMechanics.STRENGTH_BONUS, 1e-6);
		assertEquals(0.15, MomentumMechanics.SPEED_BONUS, 1e-6);
	}

	@Test
	void activatesOnFourthComboHitAndPersistsUntilReset() {
		MomentumState state = new MomentumState();

		assertFalse(state.recordSwordHit(100L));
		assertEquals(1, state.getComboHits());
		assertFalse(state.isActive());

		assertFalse(state.recordSwordHit(110L));
		assertFalse(state.recordSwordHit(120L));
		assertEquals(3, state.getComboHits());
		assertFalse(state.isActive());

		// 4th hit activates Momentum/Heat.
		assertTrue(state.recordSwordHit(130L));
		assertEquals(4, state.getComboHits());
		assertTrue(state.isActive());

		// Additional hits do not re-trigger activation notification.
		assertFalse(state.recordSwordHit(140L));
		assertTrue(state.isActive());

		// Once active, Momentum persists past the buildup timeout until the player is hit (reset).
		state.expireBuildupIfStale(1000L);
		assertTrue(state.isActive());

		state.reset();
		assertFalse(state.isActive());
		assertEquals(0, state.getComboHits());
	}

	@Test
	void preActivationBuildupExpiresAfterTimeout() {
		MomentumState state = new MomentumState();
		state.recordSwordHit(100L);
		state.recordSwordHit(120L);
		assertEquals(2, state.getComboHits());

		state.expireBuildupIfStale(120L + MomentumMechanics.COMBO_BUILDUP_TIMEOUT_TICKS + 1L);
		assertEquals(0, state.getComboHits());
		assertFalse(state.isActive());
	}
}
