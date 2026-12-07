package zeropaste.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix3x2f;
import zeropaste.mixin.GuiGraphicsAccessor;

/**
 * Rounded-rectangle API on ZeroPaste's SDF pipeline.
 * Coordinates are GUI pixels. Radii order: topLeft, topRight, bottomRight, bottomLeft.
 */
public final class Draw {
	private Draw() {
	}

	public static void roundRect(GuiGraphicsExtractor ctx, float x, float y, float w, float h,
								 float radius, int argb) {
		roundRect(ctx, x, y, w, h, radius, radius, radius, radius, argb, 1.0F);
	}

	public static void roundRect(GuiGraphicsExtractor ctx, float x, float y, float w, float h,
								 float tl, float tr, float br, float bl, int argb, float smoothness) {
		if (w <= 0 || h <= 0 || RenderPipelines.ROUNDED == null) {
			return;
		}
		float max = Math.min(w, h) * 0.5F;
		float r1 = Math.min(tl, max);
		float r2 = Math.min(tr, max);
		float r3 = Math.min(br, max);
		float r4 = Math.min(bl, max);

		Matrix3x2f mat = new Matrix3x2f(ctx.pose());
		int c = toAbgr(argb);
		ScreenRectangle bounds = new ScreenRectangle(
			(int) Math.floor(x), (int) Math.floor(y), (int) Math.ceil(w) + 1, (int) Math.ceil(h) + 1
		).transformMaxBounds(ctx.pose());

		Consumer<VertexConsumer> verts = buffer -> {
			DirectVertexConsumer dvc = new DirectVertexConsumer((BufferBuilder) buffer, false);
			corner(dvc, mat, x, y, 0, 0, w, h, r1, r2, r3, r4, c, smoothness);
			corner(dvc, mat, x, y + h, 0, 1, w, h, r1, r2, r3, r4, c, smoothness);
			corner(dvc, mat, x + w, y + h, 1, 1, w, h, r1, r2, r3, r4, c, smoothness);
			corner(dvc, mat, x + w, y, 1, 0, w, h, r1, r2, r3, r4, c, smoothness);
		};

		((GuiGraphicsAccessor) ctx).getState().addGuiElement(new ZeroRenderState(
			RenderPipelines.ROUNDED, TextureSetup.noTexture(), null, bounds, verts));
	}

	/** Emits one vertex in the ROUNDED attribute order: UV0, Color, UV1, RadiusXY, RadiusZW, ExtraData1. */
	private static void corner(DirectVertexConsumer dvc, Matrix3x2f mat, float px, float py, float u, float v,
							   float w, float h, float r1, float r2, float r3, float r4, int c, float smooth) {
		dvc.addVertexWith2DPose(mat, px, py)
			.setUv(u, v)
			.setColor(c)
			.setUv(w, h)
			.setUv(r1, r2)
			.setUv(r3, r4)
			.setUv(smooth, 0.0F);
	}

	static int toAbgr(int argb) {
		int a = argb >>> 24 & 0xFF;
		int r = argb >>> 16 & 0xFF;
		int g = argb >>> 8 & 0xFF;
		int b = argb & 0xFF;
		return a << 24 | b << 16 | g << 8 | r;
	}
}
