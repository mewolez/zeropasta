package zeropaste.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix3x2f;
import zeropaste.mixin.GuiGraphicsAccessor;

/** Draws a player's face (with hat layer) from its real skin texture. */
public final class Head {
	private static final float SKIN = 64.0F;

	private Head() {
	}

	/** Draws the face of {@code player} at (x, y) with the given square size, in GUI pixels. */
	public static void draw(GuiGraphicsExtractor ctx, Player player, float x, float y, float size) {
		if (player == null || RenderPipelines.HEAD == null) {
			return;
		}
		Identifier skin = skinOf(player);
		if (skin == null) {
			return;
		}
		var view = Minecraft.getInstance().getTextureManager().getTexture(skin).getTextureView();
		quad(ctx, view, x, y, size, 8.0F, 8.0F);   // face
		quad(ctx, view, x, y, size, 40.0F, 8.0F);  // hat layer
	}

	private static Identifier skinOf(Player player) {
		Minecraft mc = Minecraft.getInstance();
		PlayerSkin textures = null;
		try {
			if (mc.getConnection() != null) {
				PlayerInfo info = mc.getConnection().getPlayerInfo(player.getUUID());
				if (info != null) {
					textures = info.getSkin();
				}
			}
		} catch (Exception ignored) {
		}
		if (textures == null) {
			textures = DefaultPlayerSkin.get(player.getUUID());
		}
		return textures != null && textures.body() != null ? textures.body().texturePath() : null;
	}

	private static void quad(GuiGraphicsExtractor ctx, GpuTextureView view,
							 float x, float y, float size, float u, float v) {
		Matrix3x2f mat = new Matrix3x2f(ctx.pose());
		ScreenRectangle bounds = new ScreenRectangle((int) x, (int) y, (int) Math.ceil(size) + 2, (int) Math.ceil(size) + 2)
			.transformMaxBounds(ctx.pose());
		float u0 = u / SKIN;
		float v0 = v / SKIN;
		float u1 = (u + 8.0F) / SKIN;
		float v1 = (v + 8.0F) / SKIN;

		Consumer<VertexConsumer> verts = buffer -> {
			DirectVertexConsumer dvc = new DirectVertexConsumer((BufferBuilder) buffer, false);
			dvc.addVertexWith2DPose(mat, x, y).setUv(u0, v0).setColor(0xFFFFFFFF);
			dvc.addVertexWith2DPose(mat, x, y + size).setUv(u0, v1).setColor(0xFFFFFFFF);
			dvc.addVertexWith2DPose(mat, x + size, y + size).setUv(u1, v1).setColor(0xFFFFFFFF);
			dvc.addVertexWith2DPose(mat, x + size, y).setUv(u1, v0).setColor(0xFFFFFFFF);
		};

		((GuiGraphicsAccessor) ctx).getState().addGuiElement(new ZeroRenderState(
			RenderPipelines.HEAD,
			TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST)),
			null,
			bounds,
			verts
		));
	}
}
