package zeropaste.module.setting;

/** Color (ARGB) with hue slider in the GUI. */
public final class ColorSetting extends Setting<Integer> {
	public ColorSetting(String name, int argb) {
		super(name, argb);
	}

	public static int fromHue(float hue) {
		return java.awt.Color.HSBtoRGB(hue, 0.65F, 1.0F) | 0xFF000000;
	}

	public float hue() {
		int c = value;
		return java.awt.Color.RGBtoHSB(c >> 16 & 0xFF, c >> 8 & 0xFF, c & 0xFF, null)[0];
	}
}
