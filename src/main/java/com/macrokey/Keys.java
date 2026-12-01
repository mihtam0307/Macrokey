package com.macrokey;

import java.util.Map;
import org.lwjgl.glfw.GLFW;

/** Đọc phím/chuột trực tiếp qua GLFW. Mã >= 1000 là nút chuột (1000 + số nút). */
public final class Keys {
	public static final int NONE = -1;
	public static final int MOUSE_BASE = 1000;

	private static final Map<Integer, String> SPECIAL = Map.ofEntries(
		Map.entry(32, "Space"), Map.entry(256, "Esc"), Map.entry(257, "Enter"), Map.entry(258, "Tab"),
		Map.entry(259, "Backspace"), Map.entry(260, "Insert"), Map.entry(261, "Delete"),
		Map.entry(262, "Right"), Map.entry(263, "Left"), Map.entry(264, "Down"), Map.entry(265, "Up"),
		Map.entry(266, "PageUp"), Map.entry(267, "PageDown"), Map.entry(268, "Home"), Map.entry(269, "End"),
		Map.entry(280, "CapsLock"), Map.entry(281, "ScrollLock"), Map.entry(282, "NumLock"),
		Map.entry(283, "PrintScreen"), Map.entry(284, "Pause"),
		Map.entry(340, "L-Shift"), Map.entry(341, "L-Ctrl"), Map.entry(342, "L-Alt"), Map.entry(343, "L-Super"),
		Map.entry(344, "R-Shift"), Map.entry(345, "R-Ctrl"), Map.entry(346, "R-Alt"), Map.entry(347, "R-Super"),
		Map.entry(348, "Menu"));

	private Keys() {}

	public static boolean isDown(long window, int code) {
		if (code == NONE) return false;
		if (code >= MOUSE_BASE) {
			return GLFW.glfwGetMouseButton(window, code - MOUSE_BASE) == GLFW.GLFW_PRESS;
		}
		return GLFW.glfwGetKey(window, code) == GLFW.GLFW_PRESS;
	}

	/** Trả về phím đang được nhấn (hoặc NONE). Chuột trái/phải bị bỏ qua vì dùng để bấm menu. */
	public static int scan(long window, boolean includeMouse) {
		for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
			if (GLFW.glfwGetKey(window, k) == GLFW.GLFW_PRESS) return k;
		}
		if (includeMouse) {
			for (int b = 2; b <= 7; b++) {
				if (GLFW.glfwGetMouseButton(window, b) == GLFW.GLFW_PRESS) return MOUSE_BASE + b;
			}
		}
		return NONE;
	}

	public static String name(int code) {
		if (code == NONE) return "Chưa gán";
		if (code >= MOUSE_BASE) {
			int b = code - MOUSE_BASE;
			return b == 2 ? "Chuột giữa" : "Chuột nút " + (b + 1);
		}
		String s = SPECIAL.get(code);
		if (s != null) return s;
		if ((code >= 65 && code <= 90) || (code >= 48 && code <= 57)) return String.valueOf((char) code);
		if (code >= 290 && code <= 314) return "F" + (code - 289);
		if (code >= 320 && code <= 329) return "Num " + (code - 320);
		String n = GLFW.glfwGetKeyName(code, 0);
		return n != null ? n.toUpperCase() : "Phím " + code;
	}
}
