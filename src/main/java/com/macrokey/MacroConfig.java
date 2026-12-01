package com.macrokey;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MacroConfig {
	private static final Logger LOG = LoggerFactory.getLogger("macrokey");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static MacroConfig instance = new MacroConfig();
	/** Ghi file ở luồng nền để không làm đứng game (điện thoại ghi file chậm). */
	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "macrokey-io");
		t.setDaemon(true);
		return t;
	});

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
				m.ticks = Math.max(1, m.ticks);
				m.steps.removeIf(s -> s == null || s.action == null);
				for (Macro.Step s : m.steps) {
					s.tickDelay = Math.max(0, s.tickDelay);
					s.millis = Math.max(0, s.millis);
					s.seconds = Math.max(0, s.seconds);
					s.minutes = Math.max(0, s.minutes);
					s.hours = Math.max(0, s.hours);
				}
			}
			instance = c;
		} catch (Exception e) {
			LOG.error("Không đọc được macrokey.json", e);
		}
	}

	public static void save() {
		final String json;
		final Path p;
		try {
			json = GSON.toJson(instance); // chuyển JSON ở luồng chính (nhanh), ghi đĩa ở luồng nền
			p = file();
		} catch (Exception e) {
			LOG.error("Không lưu được macrokey.json", e);
			return;
		}
		IO.execute(() -> {
			try {
				Files.writeString(p, json);
			} catch (Exception e) {
				LOG.error("Không lưu được macrokey.json", e);
			}
		});
	}
}
