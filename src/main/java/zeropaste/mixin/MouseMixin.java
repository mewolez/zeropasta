package zeropaste.mixin;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import zeropaste.gui.ClickGuiScreen;
import zeropaste.hud.HudDrag;
import zeropaste.module.ModuleManager;

/**
 * Dispatches mouse-button presses to modules bound to a mouse button. Hooks the public
 * {@code MouseHandler.onButton} method (stable across builds, unlike a compiler-generated lambda
 * name). Skipped while the ClickGUI is open, so binding a button in the GUI does not also fire it.
 */
@Mixin(MouseHandler.class)
public abstract class MouseMixin {
	@Inject(method = "onButton", at = @At("HEAD"))
	private void zeropaste$onMouseButton(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
		if (info.button() == 1) {
			HudDrag.onLeftButton(action);
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.gui == null || mc.gui.screen() instanceof ClickGuiScreen) {
			return;
		}
		ModuleManager.onMouse(info.button(), action);
	}
}
