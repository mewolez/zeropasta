package zeropaste.render;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;

/** ZeroPaste's own GPU pipelines. Does not use Minecraft's font or GUI draw helpers. */
public final class RenderPipelines {
	private static final DepthStencilState GUI_DEPTH = new DepthStencilState(CompareOp.ALWAYS_PASS, false);
	public static RenderPipeline ROUNDED;
	public static RenderPipeline MSDF_TEXT;
	/** Plain textured quads (player skin heads). */
	public static RenderPipeline HEAD;

	private RenderPipelines() {
	}

	public static void init() {
		ROUNDED = build("pipeline/rounded", "core/rounded", roundedFormat(), false);
		MSDF_TEXT = build("pipeline/msdf_text", "core/msdf_text", textFormat(), true);
		HEAD = build("pipeline/head", "core/head", textFormat(), true);
	}

	private static RenderPipeline build(String location, String shader, VertexFormat format, boolean textured) {
		Identifier id = Identifier.fromNamespaceAndPath("zeropaste", shader);
		RenderPipeline.Builder builder = RenderPipeline.builder()
			.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
			.withBindGroupLayout(BindGroupLayouts.PROJECTION)
			.withLocation(Identifier.fromNamespaceAndPath("zeropaste", location))
			.withVertexShader(id)
			.withFragmentShader(id)
			.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
			.withDepthStencilState(GUI_DEPTH)
			.withCull(false)
			.withVertexBinding(0, format)
			.withPrimitiveTopology(PrimitiveTopology.QUADS);
		if (textured) {
			builder.withBindGroupLayout(BindGroupLayouts.SAMPLER0);
		}
		return builder.build();
	}

	private static VertexFormat roundedFormat() {
		return VertexFormat.builder(0)
			.addAttribute("Position", GpuFormat.RGB32_FLOAT)
			.addAttribute("UV0", GpuFormat.RG32_FLOAT)
			.addAttribute("Color", GpuFormat.RGBA8_UNORM)
			.addAttribute("UV1", GpuFormat.RG32_FLOAT)
			.addAttribute("RadiusXY", GpuFormat.RG32_FLOAT)
			.addAttribute("RadiusZW", GpuFormat.RG32_FLOAT)
			.addAttribute("ExtraData1", GpuFormat.RG32_FLOAT)
			.build();
	}

	private static VertexFormat textFormat() {
		return VertexFormat.builder(0)
			.addAttribute("Position", GpuFormat.RGB32_FLOAT)
			.addAttribute("UV0", GpuFormat.RG32_FLOAT)
			.addAttribute("Color", GpuFormat.RGBA8_UNORM)
			.build();
	}
}
