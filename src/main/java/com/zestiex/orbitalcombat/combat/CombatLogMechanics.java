package com.zestiex.orbitalcombat.combat;

import com.zestiex.orbitalcombat.config.Feature;
import com.zestiex.orbitalcombat.config.OrbitalCombatConfig;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side 20-second action bar combat log displaying a bar draining from purple to gray
 * (right to left) whenever a player attacks or is attacked by another living entity.
 */
public final class CombatLogMechanics {
	public static final int COMBAT_DURATION_SECONDS = 20;
	public static final int COMBAT_DURATION_TICKS = COMBAT_DURATION_SECONDS * 20;
	public static final int BAR_SEGMENTS = 20;
	public static final int PURPLE_RGB = 0xA855F7;
	public static final int GRAY_RGB = 0x6B7280;
	public static final String SEGMENT_CHAR = "\u2588";

	private static final int UPDATE_INTERVAL_TICKS = 2;
	private static final Map<UUID, Integer> REMAINING_TICKS = new ConcurrentHashMap<>();

	private CombatLogMechanics() {
	}

	public static void register(OrbitalCombatConfig config) {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, damageSource, baseDamageTaken, damageTaken, blocked) ->
				onAfterDamage(entity, damageSource, damageTaken, blocked, config)
		);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
			if (entity instanceof ServerPlayer deadPlayer) {
				clearPlayer(deadPlayer);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
				REMAINING_TICKS.remove(handler.player.getUUID())
		);
		ServerTickEvents.END_SERVER_TICK.register(server -> tick(server, config));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> REMAINING_TICKS.clear());
	}

	/**
	 * Immediately clears or refreshes active combat bars when config changes.
	 */
	public static void syncAllPlayers(MinecraftServer server, OrbitalCombatConfig config) {
		if (server == null) {
			return;
		}
		if (config == null || !config.isEnabled(Feature.COMBAT_LOG)) {
			clearAll(server);
			return;
		}
		boolean showMomentum = config.isEnabled(Feature.MOMENTUM_HEAT);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Integer remaining = REMAINING_TICKS.get(player.getUUID());
			if (remaining != null && remaining > 0) {
				sendCombatBar(player, remaining, showMomentum);
			}
		}
	}

	/**
	 * Computes how many purple segments remain on the left side of the bar while draining
	 * from right to left.
	 */
	public static int calculateFilledSegments(int remainingTicks, int totalTicks, int totalSegments) {
		if (remainingTicks <= 0 || totalTicks <= 0 || totalSegments <= 0) {
			return 0;
		}
		int clamped = Math.min(remainingTicks, totalTicks);
		return (int) Math.ceil((double) clamped * totalSegments / totalTicks);
	}

	/**
	 * Builds the action bar component with purple remaining segments on the left, gray drained
	 * segments on the right, remaining seconds, and optional Momentum/Heat status.
	 */
	public static MutableComponent buildActionBar(
			int remainingTicks,
			boolean showMomentum,
			boolean momentumActive,
			int comboHits
	) {
		int clampedTicks = Math.max(0, Math.min(remainingTicks, COMBAT_DURATION_TICKS));
		int filled = calculateFilledSegments(clampedTicks, COMBAT_DURATION_TICKS, BAR_SEGMENTS);
		int drained = BAR_SEGMENTS - filled;

		MutableComponent bar = Component.literal("Combat ")
				.withStyle(style -> style.withColor(TextColor.fromRgb(PURPLE_RGB)).withBold(true))
				.append(Component.literal("[").withStyle(ChatFormatting.DARK_GRAY));

		if (filled > 0) {
			bar.append(Component.literal(SEGMENT_CHAR.repeat(filled))
					.withStyle(style -> style.withColor(TextColor.fromRgb(PURPLE_RGB))));
		}
		if (drained > 0) {
			bar.append(Component.literal(SEGMENT_CHAR.repeat(drained))
					.withStyle(style -> style.withColor(TextColor.fromRgb(GRAY_RGB))));
		}

		String secondsText = String.format(Locale.ROOT, "%.1fs", clampedTicks / 20.0);
		bar.append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY))
				.append(Component.literal(secondsText).withStyle(ChatFormatting.WHITE));

		if (showMomentum) {
			if (momentumActive) {
				bar.append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY))
						.append(Component.literal("HEAT +15%").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
			} else if (comboHits > 0) {
				bar.append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY))
						.append(Component.literal("Combo " + comboHits + "/" + MomentumMechanics.COMBO_THRESHOLD)
								.withStyle(ChatFormatting.YELLOW));
			}
		}

		return bar;
	}

	private static void onAfterDamage(
			LivingEntity victim,
			DamageSource damageSource,
			float damageTaken,
			boolean blocked,
			OrbitalCombatConfig config
	) {
		if (config == null || !config.isEnabled(Feature.COMBAT_LOG)) {
			return;
		}
		if (damageTaken <= 0.0f && !blocked) {
			return;
		}
		if (!(damageSource.getEntity() instanceof LivingEntity attacker) || attacker == victim) {
			return;
		}

		if (attacker instanceof ServerPlayer attackerPlayer) {
			tagInCombat(attackerPlayer, config);
		}
		if (victim instanceof ServerPlayer victimPlayer) {
			tagInCombat(victimPlayer, config);
		}
	}

	private static void tagInCombat(ServerPlayer player, OrbitalCombatConfig config) {
		REMAINING_TICKS.put(player.getUUID(), COMBAT_DURATION_TICKS);
		sendCombatBar(player, COMBAT_DURATION_TICKS, config.isEnabled(Feature.MOMENTUM_HEAT));
	}

	private static void tick(MinecraftServer server, OrbitalCombatConfig config) {
		if (config == null || !config.isEnabled(Feature.COMBAT_LOG)) {
			if (!REMAINING_TICKS.isEmpty()) {
				clearAll(server);
			}
			return;
		}

		if (REMAINING_TICKS.isEmpty()) {
			return;
		}

		boolean showMomentum = config.isEnabled(Feature.MOMENTUM_HEAT);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			UUID uuid = player.getUUID();
			Integer current = REMAINING_TICKS.get(uuid);
			if (current == null) {
				continue;
			}

			int next = current - 1;
			if (next <= 0) {
				REMAINING_TICKS.remove(uuid);
				player.sendOverlayMessage(Component.empty());
			} else {
				REMAINING_TICKS.put(uuid, next);
				if (next % UPDATE_INTERVAL_TICKS == 0) {
					sendCombatBar(player, next, showMomentum);
				}
			}
		}
	}

	private static void clearPlayer(ServerPlayer player) {
		if (REMAINING_TICKS.remove(player.getUUID()) != null) {
			player.sendOverlayMessage(Component.empty());
		}
	}

	private static void clearAll(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			clearPlayer(player);
		}
		REMAINING_TICKS.clear();
	}

	private static void sendCombatBar(ServerPlayer player, int remainingTicks, boolean showMomentum) {
		UUID uuid = player.getUUID();
		boolean active = showMomentum && MomentumMechanics.isMomentumActive(uuid);
		int comboHits = showMomentum ? MomentumMechanics.getComboHits(uuid) : 0;
		player.sendOverlayMessage(buildActionBar(remainingTicks, showMomentum, active, comboHits));
	}
}
