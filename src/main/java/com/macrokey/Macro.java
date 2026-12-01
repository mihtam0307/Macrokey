package com.macrokey;

import java.util.ArrayList;
import java.util.List;

public class Macro {
	public String name = "Macro";
	public int key = Keys.NONE;
	public List<Step> steps = new ArrayList<>();
	public transient boolean wasDown;

	public static class Step {
		public Action action = Action.USE;
		/** Số tick giữ nút (20 tick = 1 giây). */
		public int hold = 1;
		/** Số tick chờ rồi mới chạy bước kế tiếp (0 = cùng lúc). */
		public int wait = 0;
	}

	public String displayName() {
		return name == null || name.isBlank() ? "Macro" : name;
	}
}
