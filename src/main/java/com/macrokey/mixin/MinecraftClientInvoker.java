package com.macrokey.mixin;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Mở các hàm private của game để macro gọi trực tiếp, không phải chờ tick sau mới xử lý phím. */
@Mixin(MinecraftClient.class)
public interface MinecraftClientInvoker {
	@Invoker("doItemUse")
	void macrokey$doItemUse();

	@Invoker("doAttack")
	boolean macrokey$doAttack();

	@Invoker("doItemPick")
	void macrokey$doItemPick();
}
