package com.macrokey;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MacroConfig {
	private static final Logger LOG = LoggerFactory.getLogger("macrokey");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static MacroConfig instance = new MacroConfig();

	public List<Macro> macros = new ArrayList<>();

	public static MacroConfig get() {
		return instance;
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("macrokey.json");
	}

	public static void load() {
		try {
			Path p = file();
			if (!Files.exists(p)) return;
			MacroConfig c = GSON.fromJson(Files.readString(p), MacroConfig.class);
			if (c == null) return;
			if (c.macros == null) c.macros = new ArrayList<>();
			for (Macro m : c.macros) {
				if (m.steps == null) m.steps = new ArrayList<>();
				m.steps.removeIf(s -> s == null || s.action == null);
				for (Macro.Step s : m.steps) {
					s.hold = Math.max(1, s.hold);
					s.wait = Math.max(0, s.wait);
				}
			}
			instance = c;
		} catch (Exception e) {
			LOG.error("Không đọc được macrokey.json", e);
		}
	}

	public static void save() {
		try {
			Files.writeString(file(), GSON.toJson(instance));
		} catch (Exception e) {
			LOG.error("Không lưu được macrokey.json", e);
		}
	}
}
