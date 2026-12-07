package zeropaste.module.impl;

import zeropaste.gui.ClickGuiScreen;
import zeropaste.module.Category;
import zeropaste.module.Module;

/**
 * Opens the ClickGUI. Unlike ArenikClient this module has no fixed bind: {@code zeropaste.mixin.InputMixin}
 * decides what opens the GUI, so the key can be changed in one place. Toggling the module simply
 * opens or closes the panel.
 */
public final class ClickGuiModule extends Module {
	public ClickGuiModule() {
		super("ClickGUI", Category.MISC);
	}

	/** GUI's own state; the module is never stored as on/off on disk. */
	@Override
	public boolean enabled() {
		return ClickGuiScreen.isOpen();
	}

	@Override
	public void toggle() {
		ClickGuiScreen.toggleGui();
	}
}
