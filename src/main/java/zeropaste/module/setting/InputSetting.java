package zeropaste.module.setting;

/** Text box. */
public final class InputSetting extends Setting<String> {
	private final int maxLength;

	public InputSetting(String name, String value, int maxLength) {
		super(name, value);
		this.maxLength = Math.max(1, maxLength);
	}

	public int maxLength() {
		return maxLength;
	}

	@Override
	public void set(String v) {
		value = v.length() > maxLength ? v.substring(0, maxLength) : v;
	}
}
