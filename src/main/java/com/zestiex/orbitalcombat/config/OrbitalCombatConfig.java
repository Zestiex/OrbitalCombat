package com.zestiex.orbitalcombat.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.zestiex.orbitalcombat.OrbitalCombat;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Thread-safe JSON configuration for Orbital Combat feature toggles.
 */
public final class OrbitalCombatConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path configPath;
	private final EnumMap<Feature, Boolean> states = new EnumMap<>(Feature.class);

	public OrbitalCombatConfig(Path configPath) {
		this.configPath = Objects.requireNonNull(configPath, "configPath");
		applyDefaults();
	}

	public Path getConfigPath() {
		return configPath;
	}

	/**
	 * Loads configuration from disk, creating the file with defaults if absent and
	 * migrating any newly added features.
	 */
	public synchronized void load() {
		applyDefaults();
		if (Files.notExists(configPath)) {
			save();
			return;
		}

		boolean needsSave = false;
		try (Reader reader = Files.newBufferedReader(configPath, StandardCharsets.UTF_8)) {
			ConfigPayload payload = GSON.fromJson(reader, ConfigPayload.class);
			if (payload == null || payload.features == null) {
				needsSave = true;
			} else {
				for (Feature feature : Feature.values()) {
					Boolean configured = payload.features.get(feature.getId());
					if (configured == null) {
						needsSave = true;
					} else {
						states.put(feature, configured);
					}
				}
			}
		} catch (IOException | JsonParseException e) {
			OrbitalCombat.LOGGER.error("Failed to read config from {}, using defaults", configPath, e);
			return;
		}

		if (needsSave) {
			save();
		}
	}

	/**
	 * Reloads configuration from disk.
	 */
	public synchronized void reload() {
		load();
	}

	/**
	 * Writes the current configuration state to disk as pretty-printed JSON.
	 */
	public synchronized void save() {
		ConfigPayload payload = new ConfigPayload();
		payload.features = new LinkedHashMap<>();
		for (Feature feature : Feature.values()) {
			payload.features.put(feature.getId(), isEnabled(feature));
		}

		try {
			Path parent = configPath.getParent();
			if (parent != null) {
				Files.createDirectories(parent);
			}
			try (Writer writer = Files.newBufferedWriter(configPath, StandardCharsets.UTF_8)) {
				GSON.toJson(payload, writer);
			}
		} catch (IOException e) {
			OrbitalCombat.LOGGER.error("Failed to save config to {}", configPath, e);
		}
	}

	public synchronized boolean isEnabled(Feature feature) {
		return states.getOrDefault(Objects.requireNonNull(feature, "feature"), feature.isDefaultEnabled());
	}

	public synchronized void setEnabled(Feature feature, boolean enabled) {
		states.put(Objects.requireNonNull(feature, "feature"), enabled);
		save();
	}

	public synchronized boolean toggle(Feature feature) {
		boolean next = !isEnabled(feature);
		setEnabled(feature, next);
		return next;
	}

	public synchronized void resetDefaults() {
		applyDefaults();
		save();
	}

	public synchronized Map<Feature, Boolean> snapshot() {
		return Collections.unmodifiableMap(new EnumMap<>(states));
	}

	private void applyDefaults() {
		for (Feature feature : Feature.values()) {
			states.put(feature, feature.isDefaultEnabled());
		}
	}

	private static final class ConfigPayload {
		Map<String, Boolean> features;
	}
}
