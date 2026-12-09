package com.zestiex.orbitalcombat.command;

import com.zestiex.orbitalcombat.OrbitalCombat;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * Registers the {@code /orbitalcombat} server command.
 */
public final class OrbitalCombatCommand {
	private OrbitalCombatCommand() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
				dispatcher.register(
						Commands.literal("orbitalcombat")
								.executes(context -> {
									context.getSource().sendSuccess(
											() -> Component.literal("[" + OrbitalCombat.MOD_ID + "] Orbital Combat is active!"),
											false
									);
									return 1;
								})
				)
		);
	}
}
