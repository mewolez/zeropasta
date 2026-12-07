package zeropaste.module.impl;

import java.util.List;
import zeropaste.module.Category;
import zeropaste.module.Module;
import zeropaste.module.setting.*;

/** Showcase module: one of every setting type. */
public final class TestModule extends Module {
	public final BooleanSetting checkbox = add(new BooleanSetting("Checkbox", true));
	public final SliderSetting slider = add(new SliderSetting("Slider", 5.0F, 0.0F, 10.0F, 0.5F));
	public final SelectSetting mode = add(new SelectSetting("Mode", "Alpha", "Alpha", "Beta", "Gamma"));
	public final MultiSelectSetting multi = add(new MultiSelectSetting("Multi", List.of("One"), "One", "Two", "Three"));
	public final InputSetting textBox = add(new InputSetting("Text Box", "ZeroPaste", 24));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFF7C5CFF));

	public TestModule() {
		super("Test", Category.MISC);
	}
}
