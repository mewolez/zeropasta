package zeropaste.module;

import java.util.ArrayList;
import java.util.List;
import zeropaste.module.setting.Setting;

public abstract class Module {
	private final String name;
	private final Category category;
	private final List<Setting<?>> settings = new ArrayList<>();
	private boolean enabled;
	/** GLFW key code bound to this module; -1 = unbound. */
	private int key = -1;

	protected Module(String name, Category category) {
		this.name = name;
		this.category = category;
	}

	protected <S extends Setting<?>> S add(S setting) {
		settings.add(setting);
		return setting;
	}

	public String name() {
		return name;
	}

	public Category category() {
		return category;
	}

	public List<Setting<?>> settings() {
		return settings;
	}

	public boolean enabled() {
		return enabled;
	}

	public void toggle() {
		enabled = !enabled;
		if (enabled) {
			onEnable();
		} else {
			onDisable();
		}
	}

	/** Called when the module is switched on. Default: nothing. */
	public void onEnable() {
	}

	/** Called when the module is switched off. Default: nothing. */
	public void onDisable() {
	}

	public int key() {
		return key;
	}

	public void setKey(int key) {
		this.key = key;
	}

	/** Called on key press (action 1) for the bound key. Default: toggle. */
	public void onKeyPressed() {
		toggle();
	}

	/** Called once per client tick while the module is enabled. Default: nothing. */
	public void onTick() {
	}
}
