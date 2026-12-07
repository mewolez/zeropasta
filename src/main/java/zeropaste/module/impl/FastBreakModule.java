package zeropaste.module.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import zeropaste.module.Category;
import zeropaste.module.Module;
import zeropaste.module.setting.BooleanSetting;

/** Speeds up block breaking with a Haste effect (ported from ArenikClient's FastBreak). */
public final class FastBreakModule extends Module {
	private final BooleanSetting haste = add(new BooleanSetting("Haste", true));

	public FastBreakModule() {
		super("FastBreak", Category.PLAYER);
	}

	@Override
	public void onTick() {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p != null && haste.get()) {
			p.addEffect(new MobEffectInstance(MobEffects.HASTE, 40, 1, false, false));
		}
	}

	@Override
	public void onDisable() {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p != null) {
			p.removeEffect(MobEffects.HASTE);
		}
	}
}
