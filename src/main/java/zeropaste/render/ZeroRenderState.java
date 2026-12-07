package zeropaste.render;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Consumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;

/** A single queued rounded-rect GUI element. */
public record ZeroRenderState(
	RenderPipeline pipeline,
	TextureSetup textureSetup,
	ScreenRectangle scissorArea,
	ScreenRectangle bounds,
	Consumer<VertexConsumer> vertices
) implements GuiElementRenderState {

	public void buildVertices(VertexConsumer buffer) {
		this.vertices.accept(buffer);
	}
}
