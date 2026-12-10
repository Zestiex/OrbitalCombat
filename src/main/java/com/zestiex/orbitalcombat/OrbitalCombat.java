package com.zestiex.orbitalcombat;

import com.zestiex.orbitalcombat.combat.CombatLogMechanics;
import com.zestiex.orbitalcombat.combat.MomentumMechanics;
import com.zestiex.orbitalcombat.combat.TridentMechanics;
import com.zestiex.orbitalcombat.command.OrbitalCombatCommand;
import com.zestiex.orbitalcombat.config.OrbitalCombatConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entrypoint for Orbital Combat (Minecraft 26.3).
 * Runs on both dedicated servers (server-side only) and single-player integrated servers.
 */
public class OrbitalCombat implements ModInitializer {
	public static final String MOD_ID = "orbital_combat";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static OrbitalCombatConfig config;

	@Override
	public void onInitialize() {
		config = new OrbitalCombatConfig(FabricLoader.getInstance().getConfigDir().resolve("orbital_combat.json"));
		config.load();

		TridentMechanics.register(config);
		MomentumMechanics.register(config);
		CombatLogMechanics.register(config);
		OrbitalCombatCommand.register(config);

		ServerLifecycleEvents.SERVER_STARTED.register(server ->
				LOGGER.info("{} ready ({})", MOD_ID, server.isDedicatedServer() ? "dedicated server" : "integrated server")
		);

		LOGGER.info("{} initialized", MOD_ID);
	}

	public static OrbitalCombatConfig getConfig() {
		return config;
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
