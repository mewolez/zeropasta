package zeropaste.module.setting;

import java.util.List;

/** Single choice (mode) list. */
public final class SelectSetting extends Setting<String> {
	private final List<String> options;

	public SelectSetting(String name, String value, String... options) {
		super(name, value);
		this.options = List.of(options);
	}

	public List<String> options() {
		return options;
	}

	public void next() {
		int i = options.indexOf(value);
		value = options.get((i + 1) % options.size());
	}
}
