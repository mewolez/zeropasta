package zeropaste.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import zeropaste.module.Module;
import zeropaste.module.ModuleManager;
import zeropaste.module.setting.BooleanSetting;
import zeropaste.module.setting.ColorSetting;
import zeropaste.module.setting.InputSetting;
import zeropaste.module.setting.MultiSelectSetting;
import zeropaste.module.setting.SelectSetting;
import zeropaste.module.setting.Setting;
import zeropaste.module.setting.SliderSetting;

/**
 * Saves and loads module state (enabled, bind, settings) to
 * {@code <.minecraft>/zeropaste/config/config}. One {@code key=value} line per value, keyed as
 * {@code Module.Setting} (or {@code Module.enabled} / {@code Module.bind}).
 */
public final class ConfigManager {
	private static final String FILE_NAME = "config";
	private static final String SEPARATOR = "|";

	private ConfigManager() {
	}

	/** Config file: {@code <.minecraft>/zeropaste/config/config}. */
	public static Path file() {
		Path gameDir = Minecraft.getInstance().gameDirectory.toPath();
		return gameDir.resolve("zeropaste").resolve("config").resolve(FILE_NAME);
	}

	public static void save() {
		List<String> lines = new ArrayList<>();
		for (Module m : ModuleManager.all()) {
			if (m.name().equals("ClickGUI")) {
				continue; // GUI state is not a config value
			}
			lines.add(m.name() + ".enabled=" + m.enabled());
			lines.add(m.name() + ".bind=" + m.key());
			for (Setting<?> s : m.settings()) {
				lines.add(m.name() + "." + s.name() + "=" + encode(s));
			}
		}
		Path path = file();
		try {
			Files.createDirectories(path.getParent());
			Files.write(path, lines, StandardCharsets.UTF_8);
		} catch (IOException e) {
			System.err.println("[ZeroPaste] Could not save config: " + e.getMessage());
		}
	}

	public static void load() {
		Path path = file();
		if (!Files.isRegularFile(path)) {
			return;
		}
		try {
			for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
				int eq = line.indexOf('=');
				if (eq <= 0) {
					continue;
				}
				apply(line.substring(0, eq), line.substring(eq + 1));
			}
		} catch (IOException e) {
			System.err.println("[ZeroPaste] Could not load config: " + e.getMessage());
		}
	}

	private static void apply(String id, String value) {
		int dot = id.indexOf('.');
		if (dot <= 0) {
			return;
		}
		String moduleName = id.substring(0, dot);
		String field = id.substring(dot + 1);
		for (Module m : ModuleManager.all()) {
			if (!m.name().equals(moduleName)) {
				continue;
			}
			if (field.equals("enabled")) {
				if (Boolean.parseBoolean(value) != m.enabled()) {
					m.toggle();
				}
				return;
			}
			if (field.equals("bind")) {
				try {
					m.setKey(Integer.parseInt(value));
				} catch (NumberFormatException ignored) {
				}
				return;
			}
			for (Setting<?> s : m.settings()) {
				if (s.name().equals(field)) {
					decode(s, value);
				}
			}
			return;
		}
	}

	private static String encode(Setting<?> s) {
		if (s instanceof MultiSelectSetting ms) {
			return String.join(SEPARATOR, new ArrayList<>(ms.get()));
		}
		if (s instanceof ColorSetting c) {
			return String.valueOf(c.get());
		}
		return String.valueOf(s.get());
	}

	private static void decode(Setting<?> s, String value) {
		try {
			if (s instanceof BooleanSetting b) {
				b.set(Boolean.parseBoolean(value));
			} else if (s instanceof SliderSetting sl) {
				sl.set(Float.parseFloat(value));
			} else if (s instanceof SelectSetting sel) {
				sel.set(value);
			} else if (s instanceof MultiSelectSetting ms) {
				Set<String> picked = new HashSet<>();
				if (!value.isEmpty()) {
					for (String v : value.split("\\" + SEPARATOR)) {
						if (ms.options().contains(v)) {
							picked.add(v);
						}
					}
				}
				ms.set(picked);
			} else if (s instanceof ColorSetting c) {
				c.set(Integer.parseInt(value));
			} else if (s instanceof InputSetting in) {
				in.set(value);
			}
		} catch (RuntimeException ignored) {
			// malformed value: keep the default
		}
	}
}
