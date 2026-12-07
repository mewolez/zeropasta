package zeropaste.render;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import zeropaste.font.FontRenderer;
import zeropaste.font.MsdfFont;

/** Small shared helpers: panels, text, hit testing. All coordinates are GUI pixels already scaled. */
public final class Ui {
	private Ui() {
	}

	public static boolean inside(double mx, double my, float x, float y, float w, float h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	public static void text(GuiGraphicsExtractor ctx, MsdfFont font, String s, float size, int argb,
							float x, float y) {
		FontRenderer.drawString(ctx, font, s, size, argb, x, y);
	}

	public static void textCentered(GuiGraphicsExtractor ctx, MsdfFont font, String s, float size, int argb,
									float x, float y, float w, float h) {
		float tw = font.width(s, size);
		float th = font.lineHeight(size);
		FontRenderer.drawString(ctx, font, s, size, argb, x + (w - tw) * 0.5F, y + (h - th) * 0.5F);
	}
}
