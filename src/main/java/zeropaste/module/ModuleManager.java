package zeropaste.module;

import java.util.ArrayList;
import java.util.List;
import zeropaste.module.impl.ClickGuiModule;
import zeropaste.module.impl.AutoSprintModule;
import zeropaste.module.impl.FastBreakModule;
import zeropaste.module.impl.InterfaceModule;
import zeropaste.module.impl.TestModule;

public final class ModuleManager {
	private static final List<Module> MODULES = new ArrayList<>();
	public static InterfaceModule INTERFACE;
	public static TestModule TEST;
	public static ClickGuiModule CLICK_GUI;

	private ModuleManager() {
	}

	public static void init() {
		INTERFACE = new InterfaceModule();
		TEST = new TestModule();
		CLICK_GUI = new ClickGuiModule();
		MODULES.add(INTERFACE);
		MODULES.add(TEST);
		MODULES.add(CLICK_GUI);
		MODULES.add(new AutoSprintModule());
		MODULES.add(new FastBreakModule());
		MODULES.add(new zeropaste.module.impl.AttackAuraModule());
	}

	public static List<Module> all() {
		return MODULES;
	}

	public static List<Module> in(Category category) {
		List<Module> out = new ArrayList<>();
		for (Module m : MODULES) {
			if (m.category() == category) {
				out.add(m);
			}
		}
		return out;
	}

	/** Dispatches a key press to every module bound to that key (ArenikClient-style). */
	public static void onKey(int key, int action) {
		if (action != 1) {
			return;
		}
		for (Module m : MODULES) {
			if (m.key() == key && key != -1) {
				m.onKeyPressed();
			}
		}
	}

	/** Runs every enabled module's per-tick logic. */
	public static void tick() {
		for (Module m : MODULES) {
			if (m.enabled()) {
				m.onTick();
			}
		}
	}

	/** Mouse binds are stored as negative codes: {@link #mouseCode(int)}. */
	public static int mouseCode(int button) {
		return -100 - button;
	}

	/** Dispatches a mouse button press to modules bound to that button. */
	public static void onMouse(int button, int action) {
		if (action != 1) {
			return;
		}
		int code = mouseCode(button);
		for (Module m : MODULES) {
			if (m.key() == code) {
				m.onKeyPressed();
			}
		}
	}

	/** Display name of a bind code (keyboard or mouse), e.g. "R" or "Mouse 4". */
	public static String keyName(int code) {
		if (code == -1) {
			return "NONE";
		}
		if (code <= -100) {
			return "Mouse " + (-100 - code);
		}
		// key and keycode both carry the GLFW code, as they do for a real key press
		return com.mojang.blaze3d.platform.InputConstants.getKey(new net.minecraft.client.input.KeyEvent(code, code, 0))
			.getDisplayName().getString();
	}
}
