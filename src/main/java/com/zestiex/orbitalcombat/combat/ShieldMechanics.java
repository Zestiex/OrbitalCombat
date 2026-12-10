package com.zestiex.orbitalcombat.combat;

import com.zestiex.orbitalcombat.config.Feature;
import com.zestiex.orbitalcombat.config.OrbitalCombatConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Server-side shield mitigation mechanic: reduces incoming damage by 22.5% (within the 20-25%
 * target range) while the player's shield is disabled on cooldown.
 */
public final class ShieldMechanics {
	public static final float DAMAGE_REDUCTION_FRACTION = 0.225f;

	private ShieldMechanics() {
	}

	/**
	 * Applies the 22.5% incoming damage reduction when {@code shouldReduce} is true and
	 * {@code incomingDamage} is positive.
	 */
	public static float applyDamageReduction(float incomingDamage, boolean shouldReduce) {
		if (!shouldReduce || incomingDamage <= 0.0f) {
			return incomingDamage;
		}
		return incomingDamage * (1.0f - DAMAGE_REDUCTION_FRACTION);
	}

	/**
	 * Returns true if the player's shield cooldown group is currently active.
	 */
	public static boolean isShieldDisabled(ServerPlayer player) {
		ItemCooldowns cooldowns = player.getCooldowns();
		ItemStack mainHand = player.getMainHandItem();
		if (mainHand.is(Items.SHIELD) && cooldowns.isOnCooldown(mainHand)) {
			return true;
		}
		ItemStack offHand = player.getOffhandItem();
		if (offHand.is(Items.SHIELD) && cooldowns.isOnCooldown(offHand)) {
			return true;
		}
		return cooldowns.isOnCooldown(Items.SHIELD.getDefaultInstance());
	}

	/**
	 * Scales incoming damage down when {@link Feature#SHIELD_DISABLED_DAMAGE_REDUCTION} is enabled
	 * and the victim's shield is disabled.
	 */
	public static float modifyIncomingDamage(
			ServerPlayer player,
			DamageSource damageSource,
			float amount,
			OrbitalCombatConfig config
	) {
		if (config == null
				|| !config.isEnabled(Feature.SHIELD_DISABLED_DAMAGE_REDUCTION)
				|| amount <= 0.0f
				|| damageSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				|| !isShieldDisabled(player)) {
			return amount;
		}
		return applyDamageReduction(amount, true);
	}
}
