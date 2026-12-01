package com.macrokey;

import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Menu kiểu Dynamic Island. Tự vẽ toàn bộ bằng các khối màu (fill) và chữ,
 * KHÔNG dùng texture/widget của Minecraft. Giao diện "immediate mode": mỗi khung hình
 * tự vẽ + tự xử lý bấm chuột (đọc trực tiếp qua GLFW).
 */
public class IslandScreen extends Screen {
	private static final int BLACK = 0xFF000000;
	private static final int BORDER = 0xFF1C1C1E;
	private static final int BTN = 0xFF2C2C2E;
	private static final int BTN_HOVER = 0xFF3A3A3C;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GRAY = 0xFF8E8E93;
	private static final int GREEN = 0xFF30D158;
	private static final int RED = 0xFFFF453A;
	private static final int BLUE = 0xFF0A84FF;

	private static final int ICON_PLUS = 0, ICON_MINUS = 1, ICON_CROSS = 2, ICON_UP = 3,
		ICON_DOWN = 4, ICON_LEFT = 5, ICON_RIGHT = 6;

	private static final int PILL_W = 96, PILL_H = 26;
	private static final int ROW = 24;
	private static final int PICK_ROW = 22;
	private static final float SPRING_K = 320f, SPRING_C = 26f;

	private enum View { LIST, EDIT, PICK, TIME }

	private View view = View.LIST;
	private Macro editing;
	private Macro.Step pickStep;
	private int listPage;
	private int stepPage;
	private boolean listening;
	private boolean armed;

	// animation
	private float curW = PILL_W, curH = PILL_H, velW, velH;
	private long lastNanos = System.nanoTime();
	private boolean closing;
	private long closeStart;

	// input
	private boolean prevDown;
	private boolean clicked;
	private int mx, my;
	private int holdId = -1;
	private long holdStart, holdLast;

	public IslandScreen() {
		super(Text.literal("MacroKey"));
	}

	// ---------------------------------------------------------------- vòng đời

	@Override
	protected void init() {
		prevDown = mouseDown();
	}

	private boolean mouseDown() {
		return GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return !listening;
	}

	@Override
	public void close() {
		switch (view) {
			case PICK, TIME -> view = View.EDIT;
			case EDIT -> backToList();
			case LIST -> startClose();
		}
	}

	@Override
	public void removed() {
		MacroConfig.save();
	}

	private void startClose() {
		if (closing) return;
		closing = true;
		closeStart = System.nanoTime();
		listening = false;
		MacroConfig.save();
	}

	private void backToList() {
		view = View.LIST;
		listening = false;
		MacroConfig.save();
	}

	@Override
	public void tick() {
		super.tick();
		if (closing) {
			if ((curH < 32 && curW < 112) || System.nanoTime() - closeStart > 450_000_000L) client.setScreen(null);
			return;
		}
		if (listening && view == View.EDIT && editing != null) {
			int pressed = Keys.scan(client.getWindow().getHandle(), true);
			if (!armed) {
				if (pressed == Keys.NONE) armed = true;
				return;
			}
			if (pressed == Keys.NONE) return;
			listening = false;
			if (pressed != GLFW.GLFW_KEY_ESCAPE) {
				editing.key = pressed;
				MacroConfig.save();
			}
		}
	}

	/** Không blur, không texture: chỉ làm tối nhẹ phía sau. */
	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		ctx.fill(0, 0, width, height, 0x55000000);
	}

	// ---------------------------------------------------------------- kích thước

	private int targetW() {
		return Math.min(300, width - 12);
	}

	private int listRows() {
		return Math.max(1, (height - 12 - 64) / ROW);
	}

	private int listPages() {
		return Math.max(1, (MacroConfig.get().macros.size() + listRows() - 1) / listRows());
	}

	private int listCount() {
		return Math.max(0, Math.min(listRows(), MacroConfig.get().macros.size() - listPage * listRows()));
	}

	private int editRows() {
		return Math.max(1, (height - 12 - 142) / ROW);
	}

	private int editPages() {
		return Math.max(1, (editing.steps.size() + editRows() - 1) / editRows());
	}

	private int editCount() {
		return Math.max(0, Math.min(editRows(), editing.steps.size() - stepPage * editRows()));
	}

	private int pickRows(int cols) {
		return (Action.values().length + cols - 1) / cols;
	}

	private int pickCols() {
		int c = 4;
		while (c < 6 && pickRows(c) * PICK_ROW + 46 > height - 12) c++;
		return c;
	}

	private int targetH() {
		return switch (view) {
			case LIST -> 64 + Math.max(1, listCount()) * ROW;
			case EDIT -> 142 + Math.max(1, editCount()) * ROW;
			case PICK -> 46 + pickRows(pickCols()) * PICK_ROW;
			case TIME -> 180;
		};
	}

	// ---------------------------------------------------------------- vẽ chính

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		super.render(ctx, mouseX, mouseY, delta); // chỉ vẽ nền (đã ghi đè ở trên)

		mx = mouseX;
		my = mouseY;
		boolean down = mouseDown();
		clicked = down && !prevDown && !closing;
		prevDown = down;
		if (!down) holdId = -1;

		if (editing == null && view != View.LIST) view = View.LIST;
		listPage = Math.max(0, Math.min(listPage, listPages() - 1));
		if (editing != null) stepPage = Math.max(0, Math.min(stepPage, editPages() - 1));

		int tw = closing ? PILL_W : targetW();
		int th = closing ? PILL_H : targetH();

		long now = System.nanoTime();
		float dt = Math.min(0.05f, (now - lastNanos) / 1_000_000_000f);
		lastNanos = now;
		for (int i = 0; i < 3; i++) {
			float s = dt / 3f;
			velW += (SPRING_K * (tw - curW) - SPRING_C * velW) * s;
			curW += velW * s;
			velH += (SPRING_K * (th - curH) - SPRING_C * velH) * s;
			curH += velH * s;
		}
		curW = Math.max(40f, Math.min(curW, width - 4f));
		curH = Math.max(22f, Math.min(curH, height - 8f));

		int w = Math.round(curW);
		int h = Math.round(curH);
		int x = width / 2 - w / 2;
		int y = 6;
		int r = Math.min(18, h / 2);
		roundRect(ctx, x - 1, y - 1, w + 2, h + 2, r + 1, BORDER);
		roundRect(ctx, x, y, w, h, r, BLACK);

		boolean showContent = !closing && curW > tw - 28 && curH > th - 20;
		if (!showContent) return;

		ctx.enableScissor(x + 2, y + 2, x + w - 2, y + h - 2);
		int innerW = tw - 24;
		int left = width / 2 - tw / 2 + 12;
		int y0 = y + 10;
		switch (view) {
			case LIST -> drawList(ctx, left, innerW, y0);
			case EDIT -> drawEdit(ctx, left, innerW, y0);
			case PICK -> drawPick(ctx, left, innerW, y0);
			case TIME -> drawTime(ctx, left, innerW, y0);
		}
		ctx.disableScissor();
	}

	// ---------------------------------------------------------------- màn: danh sách

	private void drawList(DrawContext ctx, int left, int innerW, int y0) {
		MacroConfig cfg = MacroConfig.get();
		int rows = listRows();

		text(ctx, "MacroKey", left, y0, WHITE);
		if (innerW >= 230) {
			String hint = "Mở menu: " + openKeyName();
			text(ctx, hint, left + innerW - textRenderer.getWidth(hint), y0, GRAY);
		}

		int y = y0 + 20;
		int from = listPage * rows;
		int to = Math.min(cfg.macros.size(), from + rows);
		if (cfg.macros.isEmpty()) {
			textC(ctx, "Chưa có macro", left + innerW / 2, y + 6, GRAY);
		}
		for (int i = from; i < to; i++) {
			Macro m = cfg.macros.get(i);
			int rw = innerW - 24;
			boolean hov = hover(left, y, rw, 20);
			roundRect(ctx, left, y, rw, 20, 10, hov ? BTN_HOVER : BTN);
			text(ctx, "Macro " + (i + 1) + " · " + m.steps.size() + " bước", left + 10, y + 6, WHITE);
			String kn = Keys.name(m.key);
			text(ctx, kn, left + rw - 10 - textRenderer.getWidth(kn), y + 6, m.key == Keys.NONE ? GRAY : BLUE);
			if (hov && clicked) {
				editing = m;
				stepPage = 0;
				listening = false;
				view = View.EDIT;
			}
			if (iconButton(ctx, left + innerW - 20, y, 20, 20, ICON_CROSS, BTN, RED)) {
				cfg.macros.remove(m);
				MacroRunner.stopAll();
				MacroConfig.save();
				break;
			}
			y += ROW;
		}

		int fy = y0 + 20 + Math.max(1, listCount()) * ROW + 4;
		if (button(ctx, left + innerW - 52, fy, 52, 20, "Xong", BTN, WHITE)) {
			startClose();
			return;
		}
		int bx = left;
		int avail = innerW - 56;
		if (listPages() > 1) {
			if (iconButton(ctx, left, fy, 20, 20, ICON_LEFT, BTN, listPage > 0 ? WHITE : GRAY) && listPage > 0) listPage--;
			if (iconButton(ctx, left + 24, fy, 20, 20, ICON_RIGHT, BTN, listPage < listPages() - 1 ? WHITE : GRAY)
				&& listPage < listPages() - 1) listPage++;
			bx += 48;
			avail -= 48;
		}
		if (button(ctx, bx, fy, avail, 20, "+ Thêm macro", GREEN, BLACK)) {
			Macro m = new Macro();
			m.name = "Macro " + (cfg.macros.size() + 1);
			cfg.macros.add(m);
			MacroConfig.save();
			editing = m;
			stepPage = 0;
			listening = false;
			view = View.EDIT;
		}
	}

	private String openKeyName() {
		try {
			return MacroKeyClient.openKey.getBoundKeyLocalizedText().getString();
		} catch (Exception e) {
			return "?";
		}
	}

	// ---------------------------------------------------------------- màn: sửa macro

	private void drawEdit(DrawContext ctx, int left, int innerW, int y0) {
		Macro m = editing;
		List<Macro.Step> steps = m.steps;
		int idx = MacroConfig.get().macros.indexOf(m);

		if (iconButton(ctx, left, y0, 20, 20, ICON_LEFT, BTN, WHITE)) {
			backToList();
			return;
		}
		text(ctx, "Macro " + (idx + 1), left + 28, y0 + 6, WHITE);

		// hàng phím kích hoạt
		int ky = y0 + 24;
		text(ctx, "Phím kích hoạt", left + 2, ky + 6, GRAY);
		int badgeW = Math.max(60, Math.min(110, innerW - 20 - 4 - 92));
		int bx = left + innerW - 20 - 4 - badgeW;
		String kl = listening ? "Bấm phím..." : Keys.name(m.key);
		int fg = (!listening && m.key == Keys.NONE) ? GRAY : WHITE;
		if (button(ctx, bx, ky, badgeW, 20, kl, listening ? BLUE : BTN, fg)) {
			listening = !listening;
			armed = false;
		}
		if (iconButton(ctx, left + innerW - 20, ky, 20, 20, ICON_CROSS, BTN, RED)) {
			m.key = Keys.NONE;
			listening = false;
			MacroConfig.save();
		}

		// hàng số tick: cả macro chạy hết trong bao nhiêu tick
		int ty = y0 + 48;
		text(ctx, "Chạy hết trong (tick)", left + 2, ty + 6, GRAY);
		m.ticks = stepper(ctx, 90, left + innerW - 50, ty, m.ticks, 1, false);

		// tiêu đề cột
		int actionW = innerW - 164;
		int ax = left;
		int hx = left + actionW + 4;
		int wx = hx + 54;
		int cx0 = wx + 54;
		int hy = y0 + 74;
		text(ctx, "Nút", ax + 4, hy, GRAY);
		textC(ctx, "Thời gian", hx + 52, hy, GRAY);

		// các bước
		int rows = editRows();
		int from = stepPage * rows;
		int to = Math.min(steps.size(), from + rows);
		int ry = y0 + 86;
		if (steps.isEmpty()) {
			textC(ctx, "Chưa có bước nào", left + innerW / 2, ry + 6, GRAY);
		}
		for (int i = from; i < to; i++) {
			Macro.Step s = steps.get(i);

			boolean hov = hover(ax, ry, actionW, 20);
			roundRect(ctx, ax, ry, actionW, 20, 10, hov ? BTN_HOVER : BTN);
			textC(ctx, s.action.label, ax + actionW / 2, ry + 6, WHITE);
			if (hov && clicked) {
				pickStep = s;
				view = View.PICK;
				return;
			}

			String tl = s.timeLabel();
			boolean tickMode = tl.isEmpty();
			if (button(ctx, hx, ry, 104, 20, textRenderer.trimToWidth(tickMode ? "Tick" : tl, 96), tickMode ? BTN : BLUE,
				tickMode ? GRAY : WHITE)) {
				pickStep = s;
				view = View.TIME;
				return;
			}

			boolean canUp = i > 0;
			boolean canDown = i < steps.size() - 1;
			if (iconButton(ctx, cx0, ry, 16, 20, ICON_UP, BTN, canUp ? WHITE : GRAY) && canUp) {
				Collections.swap(steps, i, i - 1);
				break;
			}
			if (iconButton(ctx, cx0 + 18, ry, 16, 20, ICON_DOWN, BTN, canDown ? WHITE : GRAY) && canDown) {
				Collections.swap(steps, i, i + 1);
				break;
			}
			if (iconButton(ctx, cx0 + 36, ry, 16, 20, ICON_CROSS, BTN, RED)) {
				steps.remove(i);
				break;
			}
			ry += ROW;
		}

		// chân
		int yr = y0 + 86 + Math.max(1, editCount()) * ROW;
		textC(ctx, "20 tick = 1 giây · Thời gian toàn 0 = tick của macro", left + innerW / 2, yr + 2, GRAY);
		int fy = yr + 16;
		if (button(ctx, left + innerW - 52, fy, 52, 20, "Xong", BTN, WHITE)) {
			backToList();
			return;
		}
		int fx = left;
		int avail = innerW - 56;
		if (editPages() > 1) {
			if (iconButton(ctx, left, fy, 20, 20, ICON_LEFT, BTN, stepPage > 0 ? WHITE : GRAY) && stepPage > 0) stepPage--;
			if (iconButton(ctx, left + 24, fy, 20, 20, ICON_RIGHT, BTN, stepPage < editPages() - 1 ? WHITE : GRAY)
				&& stepPage < editPages() - 1) stepPage++;
			fx += 48;
			avail -= 48;
		}
		if (button(ctx, fx, fy, avail, 20, "+ Thêm bước", GREEN, BLACK)) {
			steps.add(new Macro.Step());
			stepPage = editPages() - 1;
		}
	}

	// ---------------------------------------------------------------- màn: chọn nút

	private void drawPick(DrawContext ctx, int left, int innerW, int y0) {
		if (iconButton(ctx, left, y0, 20, 20, ICON_LEFT, BTN, WHITE)) {
			view = View.EDIT;
			return;
		}
		text(ctx, "Chọn nút", left + 28, y0 + 6, WHITE);

		Action[] all = Action.values();
		int cols = pickCols();
		int chipW = (innerW - (cols - 1) * 4) / cols;
		for (int i = 0; i < all.length; i++) {
			int cx = left + (i % cols) * (chipW + 4);
			int cy = y0 + 26 + (i / cols) * PICK_ROW;
			boolean sel = pickStep != null && pickStep.action == all[i];
			boolean hov = hover(cx, cy, chipW, 18);
			roundRect(ctx, cx, cy, chipW, 18, 9, sel ? BLUE : (hov ? BTN_HOVER : BTN));
			textC(ctx, all[i].label, cx + chipW / 2, cy + 5, WHITE);
			if (hov && clicked && pickStep != null) {
				pickStep.action = all[i];
				MacroConfig.save();
				view = View.EDIT;
				return;
			}
		}
	}

	// ---------------------------------------------------------------- màn: thời gian của 1 bước

	private void drawTime(DrawContext ctx, int left, int innerW, int y0) {
		Macro.Step s = pickStep;
		if (s == null || iconButton(ctx, left, y0, 20, 20, ICON_LEFT, BTN, WHITE)) {
			MacroConfig.save();
			view = View.EDIT;
			return;
		}
		text(ctx, "Thời gian · " + s.action.label, left + 28, y0 + 6, WHITE);

		int sx = left + innerW - 50;
		int y = y0 + 26;
		text(ctx, "Tick (20 tick = 1 giây)", left + 2, y + 6, GRAY);
		s.tickDelay = stepperStep(ctx, 118, sx, y, s.tickDelay, 0, 99999, 1);
		y += ROW;
		text(ctx, "Mili giây (mỗi lần 10)", left + 2, y + 6, GRAY);
		s.millis = stepperStep(ctx, 120, sx, y, s.millis, 0, 9990, 10);
		y += ROW;
		text(ctx, "Giây", left + 2, y + 6, GRAY);
		s.seconds = stepperStep(ctx, 122, sx, y, s.seconds, 0, 9999, 1);
		y += ROW;
		text(ctx, "Phút", left + 2, y + 6, GRAY);
		s.minutes = stepperStep(ctx, 124, sx, y, s.minutes, 0, 9999, 1);
		y += ROW;
		text(ctx, "Giờ", left + 2, y + 6, GRAY);
		s.hours = stepperStep(ctx, 126, sx, y, s.hours, 0, 9999, 1);
		y += ROW;
		textC(ctx, "Chờ sau bước trước · toàn 0 = tick của macro", left + innerW / 2, y + 2, GRAY);
	}

	// ---------------------------------------------------------------- thành phần UI

	private boolean hover(int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private void text(DrawContext ctx, String s, int x, int y, int color) {
		ctx.drawText(textRenderer, s, x, y, color, false);
	}

	private void textC(DrawContext ctx, String s, int cx, int y, int color) {
		text(ctx, s, cx - textRenderer.getWidth(s) / 2, y, color);
	}

	private boolean button(DrawContext ctx, int x, int y, int w, int h, String label, int bg, int fg) {
		boolean hov = hover(x, y, w, h);
		roundRect(ctx, x, y, w, h, h / 2, hov ? hoverColor(bg) : bg);
		textC(ctx, label, x + w / 2, y + (h - 8) / 2, fg);
		return hov && clicked;
	}

	private boolean iconButton(DrawContext ctx, int x, int y, int w, int h, int icon, int bg, int fg) {
		boolean hov = hover(x, y, w, h);
		roundRect(ctx, x, y, w, h, Math.min(w, h) / 2, hov ? hoverColor(bg) : bg);
		icon(ctx, icon, x + w / 2, y + h / 2, fg);
		return hov && clicked;
	}

	/** Nút giữ-để-lặp. Trả về số bước (1, hoặc 5 nếu giữ lâu). */
	private int repeatButton(DrawContext ctx, int id, int x, int y, int w, int h, int icon) {
		boolean hov = hover(x, y, w, h);
		roundRect(ctx, x, y, w, h, Math.min(w, h) / 2, hov ? BTN_HOVER : BTN);
		icon(ctx, icon, x + w / 2, y + h / 2, WHITE);
		long now = System.currentTimeMillis();
		if (hov && clicked) {
			holdId = id;
			holdStart = now;
			holdLast = now;
			return 1;
		}
		if (hov && holdId == id && now - holdStart > 400 && now - holdLast >= 70) {
			holdLast = now;
			return now - holdStart > 1600 ? 5 : 1;
		}
		return 0;
	}

	/** [-] giá trị [+] rộng 50px. */
	private int stepper(DrawContext ctx, int id, int x, int y, int value, int min, boolean dim) {
		int minus = repeatButton(ctx, id, x, y, 12, 20, ICON_MINUS);
		int plus = repeatButton(ctx, id + 1, x + 38, y, 12, 20, ICON_PLUS);
		textC(ctx, String.valueOf(value), x + 25, y + 6, dim ? GRAY : WHITE);
		return Math.max(min, Math.min(9999, value + plus - minus));
	}

	/** Như stepper nhưng có bước nhảy và giá trị tối đa tuỳ chọn. */
	private int stepperStep(DrawContext ctx, int id, int x, int y, int value, int min, int max, int step) {
		int minus = repeatButton(ctx, id, x, y, 12, 20, ICON_MINUS);
		int plus = repeatButton(ctx, id + 1, x + 38, y, 12, 20, ICON_PLUS);
		textC(ctx, String.valueOf(value), x + 25, y + 6, WHITE);
		return Math.max(min, Math.min(max, value + (plus - minus) * step));
	}

	private static int hoverColor(int c) {
		int r = Math.min(255, ((c >> 16) & 255) + 18);
		int g = Math.min(255, ((c >> 8) & 255) + 18);
		int b = Math.min(255, (c & 255) + 18);
		return (c & 0xFF000000) | (r << 16) | (g << 8) | b;
	}

	private static int withAlpha(int color, int a) {
		return (Math.max(0, Math.min(255, a)) << 24) | (color & 0xFFFFFF);
	}

	/** Hình dạng góc bo đã tính sẵn (tính 1 lần cho mỗi bán kính, không tính lại mỗi khung hình). */
	private static final class Corner {
		final int[] inset;
		final int[] level; // độ phủ của điểm ảnh khử răng cưa: 0..4 (4 = 100%)

		Corner(int r) {
			inset = new int[r];
			level = new int[r];
			for (int i = 0; i < r; i++) {
				double dy = r - i - 0.5;
				double edge = r - Math.sqrt(r * (double) r - dy * dy);
				inset[i] = (int) Math.ceil(edge);
				double cov = inset[i] - edge;
				level[i] = (inset[i] > 0 && cov > 0.02) ? Math.max(0, Math.min(4, (int) Math.round(cov * 4))) : 0;
			}
		}
	}

	private static final Corner[] CORNERS = new Corner[64];
	/** Chỉ khử răng cưa cho hình có bán kính >= số này; hình nhỏ vẽ không khử để đỡ tốn lệnh vẽ. */
	private static final int AA_MIN_R = 12;

	private static Corner corner(int r) {
		if (r >= CORNERS.length) return new Corner(r);
		Corner c = CORNERS[r];
		if (c == null) CORNERS[r] = c = new Corner(r);
		return c;
	}

	/**
	 * Hình chữ nhật bo góc. Các dòng có cùng độ lõm được gộp thành 1 lệnh fill
	 * (ít lệnh vẽ hơn nhiều so với vẽ từng dòng) nên menu nhẹ hơn.
	 */
	private static void roundRect(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
		if (w <= 0 || h <= 0) return;
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		if (r == 0) {
			ctx.fill(x, y, x + w, y + h, color);
			return;
		}
		Corner c = corner(r);
		ctx.fill(x, y + r, x + w, y + h - r, color);
		for (int i = 0; i < r;) {
			int j = i + 1;
			while (j < r && c.inset[j] == c.inset[i]) j++;
			int in = c.inset[i];
			ctx.fill(x + in, y + i, x + w - in, y + j, color);
			ctx.fill(x + in, y + h - j, x + w - in, y + h - i, color);
			i = j;
		}
		if (r < AA_MIN_R) return;
		int a = color >>> 24;
		for (int i = 0; i < r;) {
			int j = i + 1;
			while (j < r && c.inset[j] == c.inset[i] && c.level[j] == c.level[i]) j++;
			int in = c.inset[i];
			if (c.level[i] > 0) {
				int pc = withAlpha(color, a * c.level[i] / 4);
				ctx.fill(x + in - 1, y + i, x + in, y + j, pc);
				ctx.fill(x + w - in, y + i, x + w - in + 1, y + j, pc);
				ctx.fill(x + in - 1, y + h - j, x + in, y + h - i, pc);
				ctx.fill(x + w - in, y + h - j, x + w - in + 1, y + h - i, pc);
			}
			i = j;
		}
	}

	/** Icon vẽ bằng các điểm ảnh, không dùng ảnh. */
	private static void icon(DrawContext ctx, int kind, int cx, int cy, int c) {
		switch (kind) {
			case ICON_PLUS -> {
				ctx.fill(cx - 3, cy, cx + 4, cy + 1, c);
				ctx.fill(cx, cy - 3, cx + 1, cy + 4, c);
			}
			case ICON_MINUS -> ctx.fill(cx - 3, cy, cx + 4, cy + 1, c);
			case ICON_CROSS -> {
				for (int i = -3; i <= 3; i++) {
					ctx.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, c);
					ctx.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, c);
				}
			}
			case ICON_UP -> {
				for (int i = 0; i < 4; i++) ctx.fill(cx - i, cy - 2 + i, cx + i + 1, cy - 1 + i, c);
			}
			case ICON_DOWN -> {
				for (int i = 0; i < 4; i++) ctx.fill(cx - i, cy + 1 - i, cx + i + 1, cy + 2 - i, c);
			}
			case ICON_LEFT -> {
				for (int i = 0; i < 4; i++) {
					ctx.fill(cx - 2 + i, cy - i, cx - 1 + i, cy - i + 1, c);
					ctx.fill(cx - 2 + i, cy + i, cx - 1 + i, cy + i + 1, c);
				}
			}
			case ICON_RIGHT -> {
				for (int i = 0; i < 4; i++) {
					ctx.fill(cx + 1 - i, cy - i, cx + 2 - i, cy - i + 1, c);
					ctx.fill(cx + 1 - i, cy + i, cx + 2 - i, cy + i + 1, c);
				}
			}
			default -> { }
		}
	}
}
