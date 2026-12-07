package zeropaste.font;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix3x2f;
import zeropaste.render.DirectVertexConsumer;
import zeropaste.render.RenderPipelines;
import zeropaste.render.ZeroRenderState;
import zeropaste.mixin.GuiGraphicsAccessor;

/** Draws MSDF text through ZeroPaste's own text pipeline. */
public final class FontRenderer {
	private FontRenderer() {
	}

	/** (x, y) is the top-left of the text line. */
	public static void drawString(GuiGraphicsExtractor ctx, MsdfFont font, String text,
								  float size, int argb, float x, float y) {
		if (text == null || text.isEmpty() || RenderPipelines.MSDF_TEXT == null) {
			return;
		}
		float w = font.width(text, size);
		float h = font.lineHeight(size);
		if (w <= 0 || h <= 0) {
			return;
		}

		Matrix3x2f mat = new Matrix3x2f(ctx.pose());
		int color = toAbgr(argb);
		float baseY = y + size * 0.7F;

		Consumer<VertexConsumer> verts = buffer -> {
			DirectVertexConsumer dvc = new DirectVertexConsumer((BufferBuilder) buffer, false);
			float cursor = x;
			int prev = -1;
			int i = 0;
			while (i < text.length()) {
				int cp = text.codePointAt(i);
				i += Character.charCount(cp);
				MsdfFont.Glyph g = font.glyph(cp);
				if (g == null) {
					continue;
				}
				cursor += font.kerningAdvance(prev, cp, size);
				float gy = baseY - g.top * size;
				float gw = g.width * size;
				float gh = g.height * size;
				dvc.addVertexWith2DPose(mat, cursor, gy).setUv(g.minU, g.minV).setColor(color);
				dvc.addVertexWith2DPose(mat, cursor, gy + gh).setUv(g.minU, g.maxV).setColor(color);
				dvc.addVertexWith2DPose(mat, cursor + gw, gy + gh).setUv(g.maxU, g.maxV).setColor(color);
				dvc.addVertexWith2DPose(mat, cursor + gw, gy).setUv(g.maxU, g.minV).setColor(color);
				cursor += g.advance * size;
				prev = cp;
			}
		};

		ScreenRectangle bounds = new ScreenRectangle((int) x, (int) y, (int) Math.ceil(w) + 2, (int) Math.ceil(h) + 2)
			.transformMaxBounds(ctx.pose());

		((GuiGraphicsAccessor) ctx).getState().addGuiElement(new ZeroRenderState(
			RenderPipelines.MSDF_TEXT,
			TextureSetup.singleTexture(font.textureView(),
				RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
			null,
			bounds,
			verts
		));
	}

	private static int toAbgr(int argb) {
		int a = argb >>> 24 & 0xFF;
		int r = argb >>> 16 & 0xFF;
		int g = argb >>> 8 & 0xFF;
		int b = argb & 0xFF;
		return a << 24 | b << 16 | g << 8 | r;
	}
}
