package com.macrokey;

import java.util.ArrayList;
import java.util.List;

public class Macro {
	public String name = "Macro";
	public int key = Keys.NONE;
	public List<Step> steps = new ArrayList<>();
	/** Cả macro chạy hết trong bấy nhiêu tick (1 = tất cả các bước cùng 1 tick). */
	public int ticks = 1;
	public transient boolean wasDown;

	public static class Step {
		public Action action = Action.USE;
		/** Thời gian chờ TRƯỚC khi bước này chạy (tính từ lúc bước trước chạy). Tất cả (kể cả tickDelay) = 0 thì chạy theo tick của macro. */
		public int tickDelay;
		public int millis;
		public int seconds;
		public int minutes;
		public int hours;

		/** Có chờ gì không (tick hoặc thời gian)? false = chạy theo tick của macro. */
		public boolean hasDelay() {
			return tickDelay > 0 || timeMs() > 0;
		}

		/** Phần thời gian thực (mili giây + giây + phút + giờ), tính bằng mili giây. */
		public long timeMs() {
			return (((long) Math.max(0, hours) * 60 + Math.max(0, minutes)) * 60 + Math.max(0, seconds)) * 1000
				+ Math.max(0, millis);
		}

		/** Chữ gọn để hiện trong danh sách, vd "1g 2p 3s 500ms"; rỗng nếu chạy theo tick. */
		public String timeLabel() {
			StringBuilder b = new StringBuilder();
			if (tickDelay > 0) b.append(tickDelay).append(" tick ");
			if (hours > 0) b.append(hours).append("g ");
			if (minutes > 0) b.append(minutes).append("p ");
			if (seconds > 0) b.append(seconds).append("s ");
			if (millis > 0) b.append(millis).append("ms ");
			return b.toString().trim();
		}
	}

	public String displayName() {
		return name == null || name.isBlank() ? "Macro" : name;
	}
}
