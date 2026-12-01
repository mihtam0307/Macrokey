package com.macrokey;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import com.macrokey.mixin.MinecraftClientInvoker;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Chạy macro bằng cách "bấm" các nút gốc của game, nên hoạt động y như người chơi bấm thật. */
public final class MacroRunner {
	private static final class Run {
		final Macro macro;
		int index;
		/** Bước đầu của đoạn đang chạy (-1 = chưa bắt đầu). Đoạn = 1 bước có thời gian + các bước thời gian 0 theo sau. */
		int segHead = -1;
		/** Số tick đã trôi qua kể từ đầu đoạn. */
		int elapsed;
		/** Tổng số tick đã chạy của macro này, và giá trị đó lúc bước trước chạy. */
		int totalTicks;
		int lastTick;
		/** Thời điểm (ms) bước trước chạy, hoặc lúc nhấn phím tắt. */
		long lastMs = nowMs();

		Run(Macro macro) {
			this.macro = macro;
		}
	}

	private static final List<Run> RUNS = new ArrayList<>();
	private static final Map<KeyBinding, Integer> HOLDS = new HashMap<>();

	private MacroRunner() {}

	private static long nowMs() {
		return System.nanoTime() / 1_000_000L;
	}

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

		// chạy các bước đến hạn của macro trong tick này (ticks = 1 thì cả macro chạy hết ngay tick đầu)
		for (Iterator<Run> it = RUNS.iterator(); it.hasNext();) {
			Run r = it.next();
			runBatch(client, r);
			r.elapsed++;
			r.totalTicks++;
			if (r.index >= r.macro.steps.size()) it.remove();
		}
	}

	/**
	 * Mỗi bước có khoảng chờ (tick, mili giây, giây, phút, giờ) kể từ lúc bước trước chạy
	 * (bước đầu: kể từ lúc nhấn phím tắt).
	 * - Thời gian = 0: chạy theo tick. Các bước thời gian 0 liền nhau chạy trong Macro.ticks tick
	 *   (mặc định 1 = tất cả cùng 1 tick), trải đều nếu ticks > 1.
	 * - Thời gian > 0: chờ đủ thời gian rồi mới chạy (độ chính xác theo tick, 1 tick = 50 ms).
	 * - Đổi ô tức thì; chuột phải/trái/giữa, ném đồ, đổi tay thực hiện ngay trong tick;
	 *   nhảy, ngồi, đi... bấm giữ phím 1 tick.
	 */
	private static void runBatch(MinecraftClient client, Run r) {
		List<Macro.Step> steps = r.macro.steps;
		int ticks = Math.max(1, r.macro.ticks);
		while (r.index < steps.size()) {
			if (client.player == null || client.currentScreen != null) return;
			Macro.Step s = steps.get(r.index);
			boolean delayed = s.hasDelay();

			// bắt đầu đoạn mới: bước đầu tiên, hoặc bước có thời gian > 0
			if ((r.index == 0 || delayed) && r.segHead != r.index) {
				if (s.tickDelay > 0 && r.totalTicks < r.lastTick + s.tickDelay) return;
				if (s.timeMs() > 0 && nowMs() < r.lastMs + s.timeMs()) return;
				r.segHead = r.index;
				r.elapsed = 0;
			}

			// các bước thời gian 0 trong đoạn được trải đều trong "ticks" tick
			int len = 1;
			for (int j = r.segHead + 1; j < steps.size() && !steps.get(j).hasDelay(); j++) len++;
			int due = (int) ((long) (r.index - r.segHead) * ticks / len);
			if (r.elapsed < due) return;

			r.index++;
			r.lastMs = nowMs();
			r.lastTick = r.totalTicks;
			Action a = s.action;
			int slot = a.slot();
			if (a == Action.WAIT) continue; // chỉ để tạo khoảng chờ
			if (slot >= 0) {
				client.player.getInventory().setSelectedSlot(slot);
				continue;
			}
			KeyBinding kb = a.binding(client.options);
			if (kb == null || kb.isUnbound()) continue;
			if (!runNow(client, a)) press(kb);
		}
	}

	/** Thực hiện ngay hành động trong tick hiện tại. Trả về false nếu hành động này phải bấm phím. */
	private static boolean runNow(MinecraftClient client, Action a) {
		MinecraftClientInvoker inv = (MinecraftClientInvoker) client;
		switch (a) {
			case USE -> inv.macrokey$doItemUse();
			case ATTACK -> inv.macrokey$doAttack();
			case PICK -> inv.macrokey$doItemPick();
			case DROP -> client.player.dropSelectedItem(false);
			case SWAP -> {
				if (!client.player.isSpectator() && client.getNetworkHandler() != null) {
					client.getNetworkHandler().sendPacket(new PlayerActionC2SPacket(
							PlayerActionC2SPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ORIGIN, Direction.DOWN));
				}
			}
			default -> {
				return false;
			}
		}
		return true;
	}

	private static void press(KeyBinding kb) {
		KeyBinding.onKeyPressed(KeyBindingHelper.getBoundKeyOf(kb));
		kb.setPressed(true);
		HOLDS.merge(kb, 1, Math::max);
	}
}
