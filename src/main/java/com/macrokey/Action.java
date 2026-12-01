package com.macrokey;

import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;

/** Các nút có thể gán vào 1 bước của macro. */
public enum Action {
	USE("Chuột phải"), ATTACK("Chuột trái"), PICK("Chuột giữa"),
	SLOT1("Ô 1"), SLOT2("Ô 2"), SLOT3("Ô 3"), SLOT4("Ô 4"), SLOT5("Ô 5"),
	SLOT6("Ô 6"), SLOT7("Ô 7"), SLOT8("Ô 8"), SLOT9("Ô 9"),
	JUMP("Nhảy"), SNEAK("Ngồi"), SPRINT("Chạy nhanh"),
	FORWARD("Đi tới"), BACK("Đi lùi"), LEFT("Sang trái"), RIGHT("Sang phải"),
	DROP("Ném đồ"), SWAP("Đổi tay"), WAIT("Chờ");

	public final String label;

	Action(String label) {
		this.label = label;
	}

	/** 0..8 nếu là nút chọn ô hotbar, ngược lại -1. */
	public int slot() {
		int i = ordinal() - SLOT1.ordinal();
		return i >= 0 && i < 9 ? i : -1;
	}

	/** Thứ tự game xử lý nút này trong 1 tick (số nhỏ xử lý trước). */
	public int phase() {
		return switch (this) {
			case SWAP -> 1;
			case DROP -> 2;
			case ATTACK -> 3;
			case USE -> 4;
			case PICK -> 5;
			default -> 6; // nhảy, ngồi, chạy, đi...: game đọc trạng thái sau khi xử lý các nút trên
		};
	}

	public Action next() {
		Action[] all = values();
		return all[(ordinal() + 1) % all.length];
	}

	/** Nút tương ứng trong cài đặt phím của game (null nếu là WAIT). */
	public KeyBinding binding(GameOptions o) {
		return switch (this) {
			case USE -> o.useKey;
			case ATTACK -> o.attackKey;
			case PICK -> o.pickItemKey;
			case SLOT1 -> o.hotbarKeys[0];
			case SLOT2 -> o.hotbarKeys[1];
			case SLOT3 -> o.hotbarKeys[2];
			case SLOT4 -> o.hotbarKeys[3];
			case SLOT5 -> o.hotbarKeys[4];
			case SLOT6 -> o.hotbarKeys[5];
			case SLOT7 -> o.hotbarKeys[6];
			case SLOT8 -> o.hotbarKeys[7];
			case SLOT9 -> o.hotbarKeys[8];
			case JUMP -> o.jumpKey;
			case SNEAK -> o.sneakKey;
			case SPRINT -> o.sprintKey;
			case FORWARD -> o.forwardKey;
			case BACK -> o.backKey;
			case LEFT -> o.leftKey;
			case RIGHT -> o.rightKey;
			case DROP -> o.dropKey;
			case SWAP -> o.swapHandsKey;
			case WAIT -> null;
		};
	}
}
