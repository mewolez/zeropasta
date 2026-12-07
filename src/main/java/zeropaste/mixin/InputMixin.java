package zeropaste.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import zeropaste.gui.ClickGuiScreen;
import zeropaste.module.ModuleManager;

/**
 * Opens the ZeroPaste ClickGUI from gameplay (adapted from the Delta client's KeyboardMixin, which
 * hooks {@code KeyboardHandler#keyPress} at HEAD and calls {@code gui.setScreen} when no screen is
 * open).
 *
 * <p>Vanilla only feeds this method key events while the game is being played, so we only need to
 * check that no screen is currently shown. The opening press is cancelled so the key does not also
 * trigger a movement/inventory binding.
 */
@Mixin(KeyboardHandler.class)
public abstract class InputMixin {
	@Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
	private void zeropaste$onKey(long window, int action, KeyEvent input, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.gui == null) {
			return;
		}
		int key = input.key();
		if (action == InputConstants.PRESS) {
			ModuleManager.onKey(key, action);
		}
		if (action != InputConstants.PRESS || key != ClickGuiScreen.OPEN_KEY) {
			return;
		}
		if (mc.gui.screen() == null) {
			ClickGuiScreen.open();
			ci.cancel();
		} else if (mc.gui.screen() instanceof ClickGuiScreen) {
			ClickGuiScreen.close();
			ci.cancel();
		}
	}
}
