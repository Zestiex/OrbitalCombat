package com.zestiex.orbitalcombat.combat;

import com.zestiex.orbitalcombat.OrbitalCombat;
import com.zestiex.orbitalcombat.config.Feature;
import com.zestiex.orbitalcombat.config.OrbitalCombatConfig;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side Momentum / Heat mechanic:
 * <ul>
 *     <li>Landing 4 consecutive sword combo hits grants +15% attack damage and +15% movement speed.</li>
 *     <li>Once active, the buff persists until the player gets hit, dies, disconnects, or the feature is disabled.</li>
 * </ul>
 */
public final class MomentumMechanics {
	public static final int COMBO_THRESHOLD = 4;
	public static final double STRENGTH_BONUS = 0.15;
	public static final double SPEED_BONUS = 0.15;
	public static final long COMBO_BUILDUP_TIMEOUT_TICKS = 120L;

	public static final Identifier STRENGTH_MODIFIER_ID = OrbitalCombat.id("momentum_strength");
	public static final Identifier SPEED_MODIFIER_ID = OrbitalCombat.id("momentum_speed");

	private static final Map<UUID, MomentumState> STATES = new ConcurrentHashMap<>();

	private MomentumMechanics() {
	}

	public static void register(OrbitalCombatConfig config) {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, damageSource, baseDamageTaken, damageTaken, blocked) ->
				onAfterDamage(entity, damageSource, damageTaken, blocked, config)
		);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
			if (entity instanceof ServerPlayer deadPlayer) {
				resetPlayer(deadPlayer);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			STATES.remove(handler.player.getUUID());
			removeModifiers(handler.player);
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> syncAllPlayers(server, config));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> STATES.clear());
	}

	public static boolean isMomentumActive(UUID playerId) {
		MomentumState state = STATES.get(playerId);
		return state != null && state.isActive();
	}

	public static int getComboHits(UUID playerId) {
		MomentumState state = STATES.get(playerId);
		return state != null ? state.getComboHits() : 0;
	}

	/**
	 * Expires stale pre-activation combo counters and synchronizes Momentum attribute modifiers
	 * across all online players.
	 */
	public static void syncAllPlayers(MinecraftServer server, OrbitalCombatConfig config) {
		if (server == null) {
			return;
		}
		boolean enabled = config != null && config.isEnabled(Feature.MOMENTUM_HEAT);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!enabled) {
				STATES.remove(player.getUUID());
				removeModifiers(player);
				continue;
			}

			MomentumState state = STATES.get(player.getUUID());
			if (state != null) {
				state.expireBuildupIfStale(player.level().getGameTime());
				if (state.getComboHits() == 0 && !state.isActive()) {
					STATES.remove(player.getUUID(), state);
				}
			}
			syncPlayerModifiers(player, true);
		}
	}

	private static void onAfterDamage(
			LivingEntity victim,
			DamageSource damageSource,
			float damageTaken,
			boolean blocked,
			OrbitalCombatConfig config
	) {
		if (damageTaken <= 0.0f || blocked) {
			return;
		}

		// Getting hit ends Momentum (and resets any in-progress combo) for the victim.
		if (victim instanceof ServerPlayer victimPlayer) {
			resetPlayer(victimPlayer);
		}

		if (config == null || !config.isEnabled(Feature.MOMENTUM_HEAT)) {
			return;
		}

		if (!damageSource.isDirect() || !(damageSource.getDirectEntity() instanceof ServerPlayer attacker)) {
			return;
		}
		if (attacker == victim || !isSwordAttack(damageSource, attacker)) {
			return;
		}

		long gameTime = attacker.level().getGameTime();
		MomentumState state = STATES.computeIfAbsent(attacker.getUUID(), ignored -> new MomentumState());
		boolean newlyActivated = state.recordSwordHit(gameTime);
		syncPlayerModifiers(attacker, true);

		if (newlyActivated && attacker.level() instanceof ServerLevel serverLevel) {
			serverLevel.playSound(
					null,
					attacker.getX(),
					attacker.getY(),
					attacker.getZ(),
					SoundEvents.EXPERIENCE_ORB_PICKUP,
					SoundSource.PLAYERS,
					0.8f,
					1.35f
			);
		}
	}

	private static boolean isSwordAttack(DamageSource damageSource, ServerPlayer attacker) {
		ItemStack weapon = damageSource.getWeaponItem();
		if (weapon != null && !weapon.isEmpty()) {
			return weapon.is(ItemTags.SWORDS);
		}
		return attacker.getMainHandItem().is(ItemTags.SWORDS);
	}

	private static void resetPlayer(ServerPlayer player) {
		STATES.remove(player.getUUID());
		removeModifiers(player);
	}

	private static void syncPlayerModifiers(ServerPlayer player, boolean featureEnabled) {
		boolean shouldApply = featureEnabled && isMomentumActive(player.getUUID());
		syncModifier(player.getAttribute(Attributes.ATTACK_DAMAGE), STRENGTH_MODIFIER_ID, STRENGTH_BONUS, shouldApply);
		syncModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_MODIFIER_ID, SPEED_BONUS, shouldApply);
	}

	private static void removeModifiers(ServerPlayer player) {
		syncModifier(player.getAttribute(Attributes.ATTACK_DAMAGE), STRENGTH_MODIFIER_ID, STRENGTH_BONUS, false);
		syncModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_MODIFIER_ID, SPEED_BONUS, false);
	}

	private static void syncModifier(
			AttributeInstance attribute,
			Identifier modifierId,
			double bonus,
			boolean shouldApply
	) {
		if (attribute == null) {
			return;
		}
		boolean hasModifier = attribute.hasModifier(modifierId);
		if (shouldApply && !hasModifier) {
			attribute.addTransientModifier(new AttributeModifier(
					modifierId,
					bonus,
					AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
			));
		} else if (!shouldApply && hasModifier) {
			attribute.removeModifier(modifierId);
		}
	}

	/**
	 * Tracks a player's sword combo buildup and active Momentum/Heat state.
	 */
	public static final class MomentumState {
		private int comboHits;
		private long lastHitTick = -1L;
		private boolean active;

		/**
		 * Records a landed sword hit at {@code currentTick}.
		 *
		 * @return {@code true} only on the hit that newly activates Momentum/Heat.
		 */
		public boolean recordSwordHit(long currentTick) {
			expireBuildupIfStale(currentTick);
			lastHitTick = currentTick;
			if (active) {
				return false;
			}
			comboHits = Math.min(COMBO_THRESHOLD, comboHits + 1);
			if (comboHits >= COMBO_THRESHOLD) {
				active = true;
				return true;
			}
			return false;
		}

		/**
		 * Clears pre-activation combo progress if too many ticks elapsed since the last hit.
		 * Once active, Momentum remains until {@link #reset()} is called.
		 */
		public void expireBuildupIfStale(long currentTick) {
			if (!active && comboHits > 0 && lastHitTick >= 0L
					&& (currentTick - lastHitTick) > COMBO_BUILDUP_TIMEOUT_TICKS) {
				comboHits = 0;
				lastHitTick = -1L;
			}
		}

		public void reset() {
			comboHits = 0;
			lastHitTick = -1L;
			active = false;
		}

		public int getComboHits() {
			return comboHits;
		}

		public boolean isActive() {
			return active;
		}
	}
}
