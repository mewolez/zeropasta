package zeropaste.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import zeropaste.module.combat.RotationController;

/**
 * Silent aim: the movement packet is built in {@code LocalPlayer#sendPosition} from the player's
 * yaw/pitch. While aura is active we swap in the aim rotation just for that call and restore the
 * free-look camera afterwards, so the server sees the aim and the screen does not move.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
	@Inject(method = "sendPosition", at = @At("HEAD"))
	private void zeropaste$applyAim(CallbackInfo ci) {
		if (!RotationController.active()) {
			return;
		}
		LocalPlayer self = (LocalPlayer) (Object) this;
		RotationController.syncCamera(self);
		self.setYRot(RotationController.aimYaw());
		self.setXRot(RotationController.aimPitch());
	}

	@Inject(method = "sendPosition", at = @At("RETURN"))
	private void zeropaste$restoreCamera(CallbackInfo ci) {
		if (!RotationController.active()) {
			return;
		}
		LocalPlayer self = (LocalPlayer) (Object) this;
		self.setYRot(RotationController.camYaw());
		self.setXRot(RotationController.camPitch());
	}
}
