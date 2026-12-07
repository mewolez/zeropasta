package zeropaste.module.setting;

/** Checkbox. */
public final class BooleanSetting extends Setting<Boolean> {
	public BooleanSetting(String name, boolean value) {
		super(name, value);
	}

	public void toggle() {
		value = !value;
	}
}
