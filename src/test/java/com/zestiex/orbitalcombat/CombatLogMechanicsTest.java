package com.zestiex.orbitalcombat;

import com.zestiex.orbitalcombat.combat.CombatLogMechanics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatLogMechanicsTest {
	@Test
	void durationIsTwentySeconds() {
		assertEquals(20, CombatLogMechanics.COMBAT_DURATION_SECONDS);
		assertEquals(400, CombatLogMechanics.COMBAT_DURATION_TICKS);
	}

	@Test
	void segmentsDrainFromRightToLeft() {
		assertEquals(20, CombatLogMechanics.calculateFilledSegments(400, 400, 20));
		assertEquals(15, CombatLogMechanics.calculateFilledSegments(300, 400, 20));
		assertEquals(10, CombatLogMechanics.calculateFilledSegments(200, 400, 20));
		assertEquals(1, CombatLogMechanics.calculateFilledSegments(1, 400, 20));
		assertEquals(0, CombatLogMechanics.calculateFilledSegments(0, 400, 20));
	}

	@Test
	void actionBarShowsPurpleThenGraySegmentsAndOptionalMomentumSuffix() {
		MutableComponent midFight = CombatLogMechanics.buildActionBar(200, true, true, 4);
		String plain = midFight.getString();
		assertTrue(plain.contains("Combat ["));
		assertTrue(plain.contains("10.0s"));
		assertTrue(plain.contains("HEAT +15%"));

		List<Component> siblings = midFight.getSiblings();
		// Sibling 0: "[", Sibling 1: purple segments (10), Sibling 2: gray segments (10)
		assertEquals(TextColor.fromRgb(CombatLogMechanics.PURPLE_RGB), siblings.get(1).getStyle().getColor());
		assertEquals(10, siblings.get(1).getString().length());
		assertEquals(TextColor.fromRgb(CombatLogMechanics.GRAY_RGB), siblings.get(2).getStyle().getColor());
		assertEquals(10, siblings.get(2).getString().length());

		MutableComponent buildup = CombatLogMechanics.buildActionBar(300, true, false, 3);
		assertTrue(buildup.getString().contains("Combo 3/4"));
		assertTrue(buildup.getString().contains("15.0s"));
	}
}
