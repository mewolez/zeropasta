package zeropaste.hud;

import java.util.EnumMap;
import java.util.Map;

/**
 * Each HUD element's top-left corner (GUI pixels) and drawn size. The HUD records the drawn box every
 * frame, so the chat-screen drag can hit-test it; a moved element keeps its dragged position.
 */
public final class HudPositions {
	public enum Element { WATERMARK, KEYBINDS, POTIONS, TARGET }

	private static final Map<Element, float[]> BOX = new EnumMap<>(Element.class);
	private static final Map<Element, Boolean> MOVED = new EnumMap<>(Element.class);

	private HudPositions() {
	}

	/** Returns where the element should be drawn: its dragged position, or {@code fx,fy} by default. */
	public static float[] place(Element e, float fx, float fy) {
		float[] b = BOX.get(e);
		if (b != null && Boolean.TRUE.equals(MOVED.get(e))) {
			return new float[] {b[0], b[1]};
		}
		return new float[] {fx, fy};
	}

	/** Records the box an element was drawn at this frame. */
	public static void drawn(Element e, float x, float y, float w, float h) {
		BOX.put(e, new float[] {x, y, w, h});
	}

	/** Moves an element to (x, y) after a drag, keeping its last drawn size. */
	public static void move(Element e, float x, float y) {
		float[] b = BOX.get(e);
		float w = b == null ? 0.0F : b[2];
		float h = b == null ? 0.0F : b[3];
		BOX.put(e, new float[] {x, y, w, h});
		MOVED.put(e, true);
	}

	/** Whether the element has been dragged away from its default position. */
	public static boolean isMoved(Element e) {
		return Boolean.TRUE.equals(MOVED.get(e));
	}

	public static boolean contains(Element e, float mx, float my) {
		float[] b = BOX.get(e);
		return b != null && mx >= b[0] && mx <= b[0] + b[2] && my >= b[1] && my <= b[1] + b[3];
	}

	/** Top-left of the box as last drawn (used as the drag anchor). */
	public static float[] box(Element e) {
		return BOX.get(e);
	}
}
