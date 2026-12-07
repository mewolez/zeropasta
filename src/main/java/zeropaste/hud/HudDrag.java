package zeropaste.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;

/**
 * HUD editor, ported from ArenikClient's {@code HudElementManager}: only while the chat screen is
 * open, a left press on an element grabs it (keeping the grab offset), it follows the cursor clamped
 * to the screen, and it lets go on release. The button state comes from the press/release edges
 * fed by {@link #onLeftButton}, so it does not depend on MouseHandler's internal flags.
 */
public final class HudDrag {
	private static boolean leftDown;
	private static HudPositions.Element grabbed;
	private static float offX;
	private static float offY;

	private HudDrag() {
	}

	/** Called from MouseMixin for the left button only (raw GLFW button 0). action: 1 press, 0 release. */
	public static void onLeftButton(int action) {
		leftDown = action != 0;
	}

	/** Called once per frame from the HUD render path, before elements are drawn. */
	public static void update(Minecraft mc) {
		boolean chat = mc.gui.screen() instanceof ChatScreen;
		if (!chat || !leftDown) {
			grabbed = null;
			return;
		}

		float mx = (float) mc.mouseHandler.getScaledXPos(mc.getWindow());
		float my = (float) mc.mouseHandler.getScaledYPos(mc.getWindow());

		if (grabbed == null) {
			for (HudPositions.Element e : HudPositions.Element.values()) {
				if (HudPositions.contains(e, mx, my)) {
					grabbed = e;
					float[] b = HudPositions.box(e);
					offX = mx - b[0];
					offY = my - b[1];
					break;
				}
			}
		}

		if (grabbed != null) {
			float sw = mc.getWindow().getGuiScaledWidth();
			float sh = mc.getWindow().getGuiScaledHeight();
			float[] b = HudPositions.box(grabbed);
			float nx = clamp(mx - offX, 0.0F, Math.max(0.0F, sw - b[2]));
			float ny = clamp(my - offY, 0.0F, Math.max(0.0F, sh - b[3]));
			HudPositions.move(grabbed, nx, ny);
		}
	}

	private static float clamp(float v, float lo, float hi) {
		return Math.max(lo, Math.min(hi, v));
	}
}
