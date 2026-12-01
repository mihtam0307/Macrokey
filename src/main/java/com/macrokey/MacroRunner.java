package com.macrokey;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;

/** Chạy macro bằng cách "bấm" các nút gốc của game, nên hoạt động y như người chơi bấm thật. */
public final class MacroRunner {
	private static final class Run {
		final Macro macro;
		int index;
		int delay;

		Run(Macro macro) {
			this.macro = macro;
		}
	}

	private static final List<Run> RUNS = new ArrayList<>();
	private static final Map<KeyBinding, Integer> HOLDS = new HashMap<>();

	private MacroRunner() {}

	/** Bấm phím kích hoạt: đang chạy thì dừng, chưa chạy thì bắt đầu. */
	public static void toggle(Macro m) {
		for (Iterator<Run> it = RUNS.iterator(); it.hasNext();) {
			if (it.next().macro == m) {
				it.remove();
				return;
			}
		}
		if (!m.steps.isEmpty()) RUNS.add(new Run(m));
	}

	public static void stopAll() {
		RUNS.clear();
		for (KeyBinding kb : HOLDS.keySet()) kb.setPressed(false);
		HOLDS.clear();
	}

	public static void tick(MinecraftClient client) {
		if (client.player == null || client.currentScreen != null) {
			if (!RUNS.isEmpty() || !HOLDS.isEmpty()) stopAll();
			return;
		}

		// nhả các nút đã giữ đủ tick
		for (Iterator<Map.Entry<KeyBinding, Integer>> it = HOLDS.entrySet().iterator(); it.hasNext();) {
			Map.Entry<KeyBinding, Integer> e = it.next();
			int left = e.getValue() - 1;
			if (left <= 0) {
				e.getKey().setPressed(false);
				it.remove();
			} else {
				e.setValue(left);
			}
		}

		// chạy các bước: mỗi tick tối đa 1 bước, bước sau chỉ chạy khi bước trước đã xong (Giữ + Chờ)
		for (Iterator<Run> it = RUNS.iterator(); it.hasNext();) {
			Run r = it.next();
			if (r.delay > 0 && --r.delay > 0) continue;
			if (r.index >= r.macro.steps.size()) {
				it.remove();
				continue;
			}
			Macro.Step s = r.macro.steps.get(r.index++);
			press(client, s);
			r.delay = interval(s);
			if (r.index >= r.macro.steps.size()) it.remove();
		}
	}

	/** Số tick từ lúc bắt đầu bước này đến lúc bắt đầu bước kế tiếp (tối thiểu 1 tick). */
	private static int interval(Macro.Step s) {
		if (s.action == Action.WAIT) return Math.max(1, s.wait);
		return Math.max(1, s.hold) + Math.max(0, s.wait);
	}

	private static void press(MinecraftClient client, Macro.Step s) {
		KeyBinding kb = s.action.binding(client.options);
		if (kb == null || kb.isUnbound()) return;
		KeyBinding.onKeyPressed(KeyBindingHelper.getBoundKeyOf(kb));
		kb.setPressed(true);
		HOLDS.merge(kb, Math.max(1, s.hold), Math::max);
	}
}
