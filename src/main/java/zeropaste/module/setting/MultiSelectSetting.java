package zeropaste.module.setting;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Multiple choice list; value is the set of enabled options. */
public final class MultiSelectSetting extends Setting<Set<String>> {
	private final List<String> options;

	public MultiSelectSetting(String name, List<String> defaults, String... options) {
		super(name, new LinkedHashSet<>(defaults));
		this.options = List.of(options);
	}

	public List<String> options() {
		return options;
	}

	public boolean has(String option) {
		return value.contains(option);
	}

	public void toggle(String option) {
		if (!value.remove(option)) {
			value.add(option);
		}
	}
}
