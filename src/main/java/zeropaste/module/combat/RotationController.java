package zeropaste.module.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/**
 * Silent-aim rotation state, ported from Delta's {@code RotationProcessor} + {@code Look}.
 *
 * <p>Two rotations are kept apart:
 * <ul>
 *   <li><b>camera (free look)</b>: what the player sees and steers with the mouse. It is never
 *       changed by aura, so the screen does not move.</li>
 *   <li><b>aim (server/client rotation)</b>: the yaw/pitch the attack is computed from and that is
 *       written into the outgoing movement packet while aura is active.</li>
 * </ul>
 *
 * <p>Each tick the aim moves toward the target by a capped step and the step is quantised to the
 * mouse sensitivity grid (Delta's {@code RotationProcessor.a(last, current)}), so the per-tick
 * delta is a rotation the client could have produced by a real mouse move. This is what keeps the
 * movement looking like a human aim to Grim's aim checks.
 */
public final class RotationController {
	private static boolean active;
	/** Free-look camera yaw/pitch. */
	private static float camYaw;
	private static float camPitch;
	/** Aim yaw/pitch, sent to the server while active. */
	private static float aimYaw;
	private static float aimPitch;
	private static boolean hasAim;

	private RotationController() {
	}

	public static boolean active() {
		return active;
	}

	/** Called when aura starts: capture the current camera as the free-look base. */
	public static void begin(LocalPlayer p) {
		camYaw = p.getYRot();
		camPitch = p.getXRot();
		aimYaw = camYaw;
		aimPitch = camPitch;
		hasAim = true;
		active = true;
	}

	/** Called when aura stops: drop the aim so the camera is used again. */
	public static void end() {
		active = false;
		hasAim = false;
	}

	/** Keep the free-look base in sync with the mouse so the camera never jumps. */
	public static void syncCamera(LocalPlayer p) {
		if (!hasAim) {
			return;
		}
		camYaw = p.getYRot();
		camPitch = p.getXRot();
	}

	/** Step the aim toward (targetYaw, targetPitch) by at most maxStep degrees on each axis. */
	public static void stepToward(LocalPlayer p, float targetYaw, float targetPitch, float maxStep) {
		if (!hasAim) {
			return;
		}
		float dy = Mth.wrapDegrees(targetYaw - aimYaw);
		float dp = targetPitch - aimPitch;

		float sy = Mth.clamp(dy, -maxStep, maxStep);
		float sp = Mth.clamp(dp, -maxStep, maxStep);

		aimYaw = quantizeYaw(aimYaw + sy, aimYaw);
		aimPitch = Mth.clamp(quantizePitch(aimPitch + sp, aimPitch), -90.0F, 90.0F);
	}

	/** Snap the aim onto the target once it is inside one step (no overshoot oscillation). */
	public static boolean reached(float targetYaw, float targetPitch, float tolerance) {
		return Math.abs(Mth.wrapDegrees(targetYaw - aimYaw)) <= tolerance
			&& Math.abs(targetPitch - aimPitch) <= tolerance;
	}

	public static float aimYaw() {
		return aimYaw;
	}

	public static float aimPitch() {
		return aimPitch;
	}

	public static float camYaw() {
		return camYaw;
	}

	public static float camPitch() {
		return camPitch;
	}

	/** Mouse sensitivity grid step, identical to Vanilla's mouse-to-rotation scaling. */
	private static double gcd() {
		double sens = Minecraft.getInstance().options.sensitivity().get() * 0.6D + 0.2D;
		return sens * sens * sens * 8.0D;
	}

	private static float quantizeYaw(float current, float last) {
		double g = gcd();
		double step = 0.15000000596046448D;
		double d = (current - last) / g / step;
		return (float) (last + Math.ceil(d) * g * step);
	}

	private static float quantizePitch(float current, float last) {
		return quantizeYaw(current, last);
	}
}
