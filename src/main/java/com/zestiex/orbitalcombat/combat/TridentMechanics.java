package com.zestiex.orbitalcombat.combat;

import com.zestiex.orbitalcombat.OrbitalCombat;
import com.zestiex.orbitalcombat.config.Feature;
import com.zestiex.orbitalcombat.config.OrbitalCombatConfig;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Server-side trident PvP mechanics:
 * <ul>
 *     <li>Matches trident melee attack cooldown to a sword (1.6 attack speed).</li>
 *     <li>Calls lightning down onto enemies slain with a melee trident attack during rain or thunder.</li>
 * </ul>
 */
public final class TridentMechanics {
	public static final Identifier TRIDENT_COOLDOWN_MODIFIER_ID = OrbitalCombat.id("trident_sword_cooldown");

	/**
	 * Vanilla trident attack speed modifier (-2.9f -> 1.1 attacks/sec with base 4.0).
	 */
	public static final double TRIDENT_VANILLA_ATTACK_SPEED_MODIFIER = -2.9f;

	/**
	 * Vanilla sword attack speed modifier (-2.4f -> 1.6 attacks/sec with base 4.0).
	 */
	public static final double SWORD_VANILLA_ATTACK_SPEED_MODIFIER = -2.4f;

	/**
	 * Additive attack speed offset applied while holding a trident (+0.5).
	 */
	public static final double TRIDENT_COOLDOWN_BONUS =
			SWORD_VANILLA_ATTACK_SPEED_MODIFIER - TRIDENT_VANILLA_ATTACK_SPEED_MODIFIER;

	private TridentMechanics() {
	}

	public static void register(OrbitalCombatConfig config) {
		ServerTickEvents.END_SERVER_TICK.register(server -> syncAllPlayers(server, config));
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> onEntityDeath(entity, damageSource, config));
	}

	/**
	 * Synchronizes the trident sword-cooldown attribute modifier across all online players.
	 */
	public static void syncAllPlayers(MinecraftServer server, OrbitalCombatConfig config) {
		if (server == null) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			syncPlayerAttackSpeed(player, config);
		}
	}

	/**
	 * Applies or removes the transient attack-speed modifier so a held trident matches sword cooldown.
	 */
	public static void syncPlayerAttackSpeed(ServerPlayer player, OrbitalCombatConfig config) {
		AttributeInstance attackSpeed = player.getAttribute(Attributes.ATTACK_SPEED);
		if (attackSpeed == null) {
			return;
		}

		boolean shouldApply = config.isEnabled(Feature.TRIDENT_SWORD_COOLDOWN)
				&& player.getMainHandItem().is(Items.TRIDENT);
		boolean hasModifier = attackSpeed.hasModifier(TRIDENT_COOLDOWN_MODIFIER_ID);

		if (shouldApply && !hasModifier) {
			attackSpeed.addTransientModifier(new AttributeModifier(
					TRIDENT_COOLDOWN_MODIFIER_ID,
					TRIDENT_COOLDOWN_BONUS,
					AttributeModifier.Operation.ADD_VALUE
			));
		} else if (!shouldApply && hasModifier) {
			attackSpeed.removeModifier(TRIDENT_COOLDOWN_MODIFIER_ID);
		}
	}

	private static void onEntityDeath(LivingEntity victim, DamageSource damageSource, OrbitalCombatConfig config) {
		if (!(victim.level() instanceof ServerLevel level)) {
			return;
		}

		boolean directAttack = damageSource.isDirect() && damageSource.getDirectEntity() instanceof LivingEntity;
		LivingEntity attacker = directAttack ? (LivingEntity) damageSource.getDirectEntity() : null;
		boolean usedTrident = isTridentWeapon(damageSource, attacker);
		boolean canSeeSky = level.canSeeSky(victim.blockPosition())
				|| level.canSeeSky(BlockPos.containing(victim.getX(), victim.getEyeY(), victim.getZ()));

		if (!shouldCallLightning(
				config.isEnabled(Feature.TRIDENT_MELEE_LIGHTNING),
				level.isRaining(),
				level.isThundering(),
				canSeeSky,
				directAttack,
				usedTrident
		)) {
			return;
		}

		LightningBolt lightning = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
		if (lightning == null) {
			return;
		}

		lightning.snapTo(victim.getX(), victim.getY(), victim.getZ());
		lightning.setVisualOnly(!config.isEnabled(Feature.TRIDENT_MELEE_LIGHTNING_DAMAGE));
		if (attacker instanceof ServerPlayer serverPlayer) {
			lightning.setCause(serverPlayer);
		}
		level.addFreshEntity(lightning);
	}

	private static boolean isTridentWeapon(DamageSource damageSource, LivingEntity attacker) {
		if (attacker == null) {
			return false;
		}
		ItemStack weapon = damageSource.getWeaponItem();
		if (weapon != null && !weapon.isEmpty()) {
			return weapon.is(Items.TRIDENT);
		}
		return attacker.getMainHandItem().is(Items.TRIDENT);
	}

	/**
	 * Evaluates whether a melee kill should summon lightning from the sky.
	 */
	public static boolean shouldCallLightning(
			boolean featureEnabled,
			boolean raining,
			boolean thundering,
			boolean canSeeSky,
			boolean directAttack,
			boolean usedTrident
	) {
		return featureEnabled && (raining || thundering) && canSeeSky && directAttack && usedTrident;
	}
}
