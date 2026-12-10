package com.zestiex.orbitalcombat.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.zestiex.orbitalcombat.OrbitalCombat;
import com.zestiex.orbitalcombat.combat.CombatLogMechanics;
import com.zestiex.orbitalcombat.combat.MomentumMechanics;
import com.zestiex.orbitalcombat.combat.TridentMechanics;
import com.zestiex.orbitalcombat.config.Feature;
import com.zestiex.orbitalcombat.config.OrbitalCombatConfig;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;

import java.util.Optional;
import java.util.function.Predicate;

/**
 * Registers {@code /orbitalcombat} (and alias {@code /oc}) with typed feature toggles
 * and an interactive chat-based config menu.
 */
public final class OrbitalCombatCommand {
	private static final Predicate<CommandSourceStack> CAN_CONFIGURE =
			Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);

	private OrbitalCombatCommand() {
	}

	public static void register(OrbitalCombatConfig config) {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(buildRoot("orbitalcombat", config));
			dispatcher.register(buildRoot("oc", config));
		});
	}

	private static LiteralArgumentBuilder<CommandSourceStack> buildRoot(String literal, OrbitalCombatConfig config) {
		return Commands.literal(literal)
				.executes(ctx -> sendStatusSummary(ctx, config))
				.then(buildConfigNode("config", config))
				.then(Commands.literal("menu")
						.requires(CAN_CONFIGURE)
						.executes(ctx -> sendConfigMenu(ctx.getSource(), config)))
				.then(buildFeatureActionNode("enable", config, true))
				.then(buildFeatureActionNode("disable", config, false))
				.then(buildFeatureToggleNode("toggle", config));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> buildConfigNode(String literal, OrbitalCombatConfig config) {
		return Commands.literal(literal)
				.requires(CAN_CONFIGURE)
				.executes(ctx -> sendConfigMenu(ctx.getSource(), config))
				.then(buildFeatureActionNode("enable", config, true))
				.then(buildFeatureActionNode("disable", config, false))
				.then(buildFeatureToggleNode("toggle", config))
				.then(Commands.literal("status")
						.then(Commands.argument("feature", StringArgumentType.word())
								.suggests((ctx, builder) -> SharedSuggestionProvider.suggest(Feature.allIds(), builder))
								.executes(ctx -> sendFeatureStatus(ctx, config))))
				.then(Commands.literal("reload")
						.executes(ctx -> reloadConfig(ctx.getSource(), config)))
				.then(Commands.literal("reset")
						.executes(ctx -> resetConfig(ctx.getSource(), config)));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> buildFeatureActionNode(
			String literal,
			OrbitalCombatConfig config,
			boolean enable
	) {
		return Commands.literal(literal)
				.requires(CAN_CONFIGURE)
				.then(Commands.argument("feature", StringArgumentType.word())
						.suggests((ctx, builder) -> SharedSuggestionProvider.suggest(Feature.allIds(), builder))
						.executes(ctx -> setFeatureEnabled(ctx, config, enable)));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> buildFeatureToggleNode(
			String literal,
			OrbitalCombatConfig config
	) {
		return Commands.literal(literal)
				.requires(CAN_CONFIGURE)
				.then(Commands.argument("feature", StringArgumentType.word())
						.suggests((ctx, builder) -> SharedSuggestionProvider.suggest(Feature.allIds(), builder))
						.executes(ctx -> toggleFeature(ctx, config)));
	}

	private static int sendStatusSummary(CommandContext<CommandSourceStack> ctx, OrbitalCombatConfig config) {
		CommandSourceStack source = ctx.getSource();
		MutableComponent message = Component.literal("[Orbital Combat] ")
				.withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
				.append(Component.literal("Active (" + OrbitalCombat.MOD_ID + "). ")
						.withStyle(ChatFormatting.GRAY));

		if (CAN_CONFIGURE.test(source)) {
			message.append(clickableButton(
					"[Open Config Menu]",
					ChatFormatting.GOLD,
					"/orbitalcombat config",
					"Click to open the interactive Orbital Combat config menu"
			));
		}

		source.sendSuccess(() -> message, false);

		for (Feature feature : Feature.values()) {
			boolean enabled = config.isEnabled(feature);
			source.sendSuccess(() -> Component.literal(" - ")
					.withStyle(ChatFormatting.DARK_GRAY)
					.append(Component.literal(feature.getDisplayName()).withStyle(ChatFormatting.WHITE))
					.append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
					.append(Component.literal(enabled ? "ON" : "OFF")
							.withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED)), false);
		}
		return 1;
	}

	private static int sendConfigMenu(CommandSourceStack source, OrbitalCombatConfig config) {
		source.sendSuccess(() -> Component.literal("=== Orbital Combat Config ===")
				.withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), false);

		for (Feature feature : Feature.values()) {
			boolean enabled = config.isEnabled(feature);
			String actionLabel = enabled ? "[ON]" : "[OFF]";
			ChatFormatting badgeColor = enabled ? ChatFormatting.GREEN : ChatFormatting.RED;
			String hover = feature.getDescription()
					+ "\nID: " + feature.getId()
					+ "\nDefault: " + (feature.isDefaultEnabled() ? "ON" : "OFF")
					+ "\nClick to toggle.";

			MutableComponent row = clickableButton(
					actionLabel,
					badgeColor,
					"/orbitalcombat config toggle " + feature.getId(),
					hover
			)
					.append(Component.literal(" "))
					.append(Component.literal(feature.getDisplayName()).withStyle(style -> style
							.withColor(ChatFormatting.WHITE)
							.withHoverEvent(new HoverEvent.ShowText(Component.literal(feature.getDescription())))))
					.append(Component.literal(" (" + feature.getId() + ")").withStyle(ChatFormatting.DARK_GRAY));

			source.sendSuccess(() -> row, false);
		}

		MutableComponent footer = clickableButton(
				"[Reload Config]",
				ChatFormatting.YELLOW,
				"/orbitalcombat config reload",
				"Reload orbital_combat.json from disk"
		)
				.append(Component.literal(" "))
				.append(clickableButton(
						"[Reset Defaults]",
						ChatFormatting.GOLD,
						"/orbitalcombat config reset",
						"Reset all features to their default values"
				));

		source.sendSuccess(() -> footer, false);
		return 1;
	}

	private static int setFeatureEnabled(
			CommandContext<CommandSourceStack> ctx,
			OrbitalCombatConfig config,
			boolean enable
	) {
		CommandSourceStack source = ctx.getSource();
		Optional<Feature> maybeFeature = resolveFeatureOrError(source, StringArgumentType.getString(ctx, "feature"));
		if (maybeFeature.isEmpty()) {
			return 0;
		}

		Feature feature = maybeFeature.get();
		config.setEnabled(feature, enable);
		syncAllMechanics(source.getServer(), config);

		source.sendSuccess(() -> Component.literal("[Orbital Combat] ")
				.withStyle(ChatFormatting.AQUA)
				.append(Component.literal(feature.getDisplayName() + " ").withStyle(ChatFormatting.WHITE))
				.append(Component.literal(enable ? "ENABLED" : "DISABLED")
						.withStyle(enable ? ChatFormatting.GREEN : ChatFormatting.RED, ChatFormatting.BOLD)), true);
		return 1;
	}

	private static int toggleFeature(CommandContext<CommandSourceStack> ctx, OrbitalCombatConfig config) {
		CommandSourceStack source = ctx.getSource();
		Optional<Feature> maybeFeature = resolveFeatureOrError(source, StringArgumentType.getString(ctx, "feature"));
		if (maybeFeature.isEmpty()) {
			return 0;
		}

		Feature feature = maybeFeature.get();
		boolean nextState = config.toggle(feature);
		syncAllMechanics(source.getServer(), config);

		source.sendSuccess(() -> Component.literal("[Orbital Combat] ")
				.withStyle(ChatFormatting.AQUA)
				.append(Component.literal(feature.getDisplayName() + " toggled to ").withStyle(ChatFormatting.WHITE))
				.append(Component.literal(nextState ? "ON" : "OFF")
						.withStyle(nextState ? ChatFormatting.GREEN : ChatFormatting.RED, ChatFormatting.BOLD)), true);

		sendConfigMenu(source, config);
		return 1;
	}

	private static int sendFeatureStatus(CommandContext<CommandSourceStack> ctx, OrbitalCombatConfig config) {
		CommandSourceStack source = ctx.getSource();
		Optional<Feature> maybeFeature = resolveFeatureOrError(source, StringArgumentType.getString(ctx, "feature"));
		if (maybeFeature.isEmpty()) {
			return 0;
		}

		Feature feature = maybeFeature.get();
		boolean enabled = config.isEnabled(feature);
		source.sendSuccess(() -> Component.literal("[Orbital Combat] ")
				.withStyle(ChatFormatting.AQUA)
				.append(Component.literal(feature.getDisplayName() + " (" + feature.getId() + "): ").withStyle(ChatFormatting.WHITE))
				.append(Component.literal(enabled ? "ON" : "OFF")
						.withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED, ChatFormatting.BOLD))
				.append(Component.literal(" — " + feature.getDescription()).withStyle(ChatFormatting.GRAY)), false);
		return 1;
	}

	private static int reloadConfig(CommandSourceStack source, OrbitalCombatConfig config) {
		config.reload();
		syncAllMechanics(source.getServer(), config);
		source.sendSuccess(() -> Component.literal("[Orbital Combat] Reloaded config from disk.")
				.withStyle(ChatFormatting.GREEN), true);
		sendConfigMenu(source, config);
		return 1;
	}

	private static int resetConfig(CommandSourceStack source, OrbitalCombatConfig config) {
		config.resetDefaults();
		syncAllMechanics(source.getServer(), config);
		source.sendSuccess(() -> Component.literal("[Orbital Combat] Reset all features to defaults.")
				.withStyle(ChatFormatting.YELLOW), true);
		sendConfigMenu(source, config);
		return 1;
	}

	private static void syncAllMechanics(MinecraftServer server, OrbitalCombatConfig config) {
		TridentMechanics.syncAllPlayers(server, config);
		MomentumMechanics.syncAllPlayers(server, config);
		CombatLogMechanics.syncAllPlayers(server, config);
	}

	private static Optional<Feature> resolveFeatureOrError(CommandSourceStack source, String rawId) {
		Optional<Feature> feature = Feature.fromId(rawId);
		if (feature.isEmpty()) {
			source.sendFailure(Component.literal("Unknown feature '" + rawId + "'. Available features: "
					+ String.join(", ", Feature.allIds())));
		}
		return feature;
	}

	private static MutableComponent clickableButton(
			String label,
			ChatFormatting color,
			String command,
			String hoverText
	) {
		return Component.literal(label).withStyle(style -> style
				.withColor(color)
				.withBold(true)
				.withClickEvent(new ClickEvent.RunCommand(command))
				.withHoverEvent(new HoverEvent.ShowText(Component.literal(hoverText))));
	}
}
