package zeropaste.module.impl;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import zeropaste.module.Category;
import zeropaste.module.Module;
import zeropaste.module.setting.BooleanSetting;
import zeropaste.module.setting.SelectSetting;

/** Keeps the player sprinting whenever it is safe to (ported from ArenikClient's AutoSprint). */
public final class AutoSprintModule extends Module {
	private final SelectSetting mode = add(new SelectSetting("Mode", "Normal", "Normal", "Packet"));
	private final BooleanSetting water = add(new BooleanSetting("Sprint in Water", false));

	public AutoSprintModule() {
		super("AutoSprint", Category.MOVEMENT);
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null) {
			return;
		}
		boolean inWater = p.isInWater() || p.isUnderWater();
		boolean moving = p.input != null && p.input.getMoveVector().lengthSquared() > 0.0F;
		boolean safe = moving
			&& !p.isFallFlying()
			&& !p.horizontalCollision
			&& !p.isShiftKeyDown()
			&& !p.isUsingItem()
			&& (water.get() || !inWater);
		if (!safe) {
			mc.options.keySprint.setDown(false);
			p.setSprinting(false);
		} else if ("Packet".equals(mode.get())) {
			mc.options.keySprint.setDown(false);
			p.setSprinting(true);
		} else {
			mc.options.keySprint.setDown(true);
		}
	}

	@Override
	public void onDisable() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.options != null) {
			mc.options.keySprint.setDown(false);
		}
	}
}
