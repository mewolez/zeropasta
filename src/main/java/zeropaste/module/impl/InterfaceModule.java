package zeropaste.module.impl;

import zeropaste.module.Category;
import zeropaste.module.Module;
import zeropaste.module.setting.BooleanSetting;

/** Controls HUD elements: Watermark, KeyBinds, PotionHUD, TargetHUD. */
public final class InterfaceModule extends Module {
	public final BooleanSetting watermark = add(new BooleanSetting("Watermark", true));
	public final BooleanSetting keyBinds = add(new BooleanSetting("KeyBinds", true));
	public final BooleanSetting potionHud = add(new BooleanSetting("PotionHUD", true));
	public final BooleanSetting targetHud = add(new BooleanSetting("TargetHUD", true));

	public InterfaceModule() {
		super("Interface", Category.RENDER);
		toggle(); // enabled by default
	}
}
