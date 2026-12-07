package zeropaste.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import zeropaste.hud.ZeroPasteHud;

/** Draws the ZeroPaste HUD (watermark) on top of the vanilla HUD. */
@Mixin(Hud.class)
public abstract class HudMixin {
	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void zeropaste$drawHud(GuiGraphicsExtractor context, DeltaTracker deltaTracker, CallbackInfo ci) {
		ZeroPasteHud.render(context);
	}
}
