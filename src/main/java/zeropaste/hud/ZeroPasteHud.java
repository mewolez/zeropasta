package zeropaste.hud;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import zeropaste.font.FontRenderer;
import zeropaste.font.MsdfFont;
import zeropaste.module.Module;
import zeropaste.module.ModuleManager;
import zeropaste.render.Draw;
import zeropaste.render.Head;

/**
 * ZeroPaste HUD: Watermark, KeyBinds, PotionHUD and TargetHUD, styled after Arenik's HUD. Each element
 * is switched on or off from Interface and can be dragged while the chat screen is open.
 * Sizes are GUI-pixel values, so Minecraft's GUI scale grows or shrinks them.
 */
public final class ZeroPasteHud {
	private static final float MARGIN = 12.0F;
	private static final float PAD_X = 6.0F;
	private static final float ROW_HEIGHT = 15.5F;
	private static final float ROW_RADIUS = 5.0F;
	private static final float ROW_GAP = 3.0F;
	private static final float TEXT_SIZE = 7.0F;
	private static final float SMALL_SIZE = 5.8F;
	private static final float SEP_GAP = 4.0F;
	private static final int BG = 0xCC101014;
	private static final int TEXT = 0xFFF4F4F7;
	private static final int TEXT_DIM = 0xFFA0A3B1;
	private static final int PRIMARY = 0xFF859CFF;
	private static final int PRIMARY_FILL = 0x4D859CFF;
	private static final int DIVIDER = 0x33FFFFFF;
	private static final float ICON_PAD = PAD_X;
	private static final float ICON_SIZE = 6.5F;
	private static final float ICON_GAP = 4.0F;
	private static final float HEADER_H = ROW_HEIGHT;
	private static final float ROW_H = ROW_HEIGHT;
	private static final float PANEL_PAD = 3.0F;
	private static final float PANEL_RADIUS = ROW_RADIUS;
	private static final int PANEL_FILL = 0xD0000000;
	private static final int PANEL_RIM = 0x33FFFFFF;
	private static final int SECTION = 0xFF8C93A8;

	// TargetHUD card, ported from the TargetHud-Quick layout (100x38, radius 5.5).
	private static final float TARGET_W = 100.0F;
	private static final float TARGET_H = 38.0F;
	private static final float TARGET_RADIUS = 5.5F;
	private static final float TARGET_HEAD = 32.0F;
	private static final float TARGET_HEAD_PAD = 3.0F;
	private static final float TARGET_NAME_X = 37.5F;
	private static final float TARGET_NAME_Y = 4.3F;
	private static final float TARGET_BAR_X = 37.0F;
	private static final float TARGET_BAR_Y = 27.6F;
	private static final float TARGET_BAR_W = 58.0F;
	private static final float TARGET_BAR_H = 4.0F;
	private static final float TARGET_BAR_R = 2.0F;
	private static final float TARGET_NAME_SIZE = 7.0F;
	private static final float TARGET_HP_SIZE = 5.5F;

	private static MsdfFont font;

	private ZeroPasteHud() {
	}

	private static MsdfFont font() {
		if (font == null) {
			font = MsdfFont.load(
				Identifier.fromNamespaceAndPath("zeropaste", "font/inter-bold.json"),
				Identifier.fromNamespaceAndPath("zeropaste", "font/inter-bold.png"));
		}
		return font;
	}

	public static void render(GuiGraphicsExtractor ctx) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.getWindow() == null || ModuleManager.INTERFACE == null) {
			return;
		}
		if (!ModuleManager.INTERFACE.enabled()) {
			return;
		}
		HudDrag.update(mc);
		if (ModuleManager.INTERFACE.watermark.get()) {
			drawWatermark(ctx, mc);
		}
		if (ModuleManager.INTERFACE.keyBinds.get()) {
			drawKeyBinds(ctx, mc);
		}
		if (ModuleManager.INTERFACE.potionHud.get()) {
			drawPotions(ctx, mc);
		}
		if (ModuleManager.INTERFACE.targetHud.get()) {
			drawTarget(ctx, mc);
		}
	}

	/* ------------------------------------------------------------------ watermark (top-left) */

	private static void drawWatermark(GuiGraphicsExtractor ctx, Minecraft mc) {
		MsdfFont f = font();
		float[] p = HudPositions.place(HudPositions.Element.WATERMARK, MARGIN, MARGIN);
		float x = p[0];
		float y = p[1];

		// row 1: brand "zero" (white) + "paste" (accent), fps and ping
		String fps = Integer.toString(Math.max(0, mc.getFps()));
		String ping = Integer.toString(pingOf(mc));
		float h = ROW_HEIGHT;
		float ty = y + (h - f.lineHeight(TEXT_SIZE)) * 0.5F;

		float x1 = x + PAD_X;
		float brandW = f.width("zero", TEXT_SIZE) + f.width("paste", TEXT_SIZE);
		float fpsW = f.width(fps, TEXT_SIZE) + f.width(" fps", SMALL_SIZE);
		float pingW = f.width(ping, TEXT_SIZE) + f.width(" ms", SMALL_SIZE);
		float totalW = PAD_X * 2 + brandW + SEP_GAP * 2 + 1 + SEP_GAP * 2 + fpsW + SEP_GAP + 1 + SEP_GAP + pingW;

		drawGlassPanel(ctx, x, y, totalW, h);
		FontRenderer.drawString(ctx, f, "zero", TEXT_SIZE, TEXT, x1, ty);
		x1 += f.width("zero", TEXT_SIZE);
		FontRenderer.drawString(ctx, f, "paste", TEXT_SIZE, PRIMARY, x1, ty);
		x1 += f.width("paste", TEXT_SIZE) + SEP_GAP;
		divider(ctx, x1, y, h);
		x1 += SEP_GAP * 2 + 1;
		FontRenderer.drawString(ctx, f, fps, TEXT_SIZE, TEXT, x1, ty);
		x1 += f.width(fps, TEXT_SIZE);
		FontRenderer.drawString(ctx, f, " fps", SMALL_SIZE, TEXT_DIM, x1, ty + 0.6F);
		x1 += f.width(" fps", SMALL_SIZE) + SEP_GAP;
		divider(ctx, x1, y, h);
		x1 += SEP_GAP * 2 + 1 - SEP_GAP;
		FontRenderer.drawString(ctx, f, ping, TEXT_SIZE, TEXT, x1, ty);
		x1 += f.width(ping, TEXT_SIZE);
		FontRenderer.drawString(ctx, f, " ms", SMALL_SIZE, TEXT_DIM, x1, ty + 0.6F);

		HudPositions.drawn(HudPositions.Element.WATERMARK, x, y, totalW, h);
	}

	private static int pingOf(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (mc.getConnection() == null || p == null) {
			return 0;
		}
		PlayerInfo info = mc.getConnection().getPlayerInfo(p.getUUID());
		return info == null ? 0 : Math.max(0, info.getLatency());
	}

	private static void divider(GuiGraphicsExtractor ctx, float x, float y, float h) {
		Draw.roundRect(ctx, x, y + 3.5F, 1.0F, h - 7.0F, 0.5F, DIVIDER);
	}

	/* ------------------------------------------------------------------ KeyBinds (top-right) */

	private static void drawKeyBinds(GuiGraphicsExtractor ctx, Minecraft mc) {
		List<Module> bound = new ArrayList<>();
		for (Module m : ModuleManager.all()) {
			if (m.key() != -1 && m.enabled()) {
				bound.add(m);
			}
		}
		MsdfFont f = font();
		float screenW = mc.getWindow().getGuiScaledWidth();
		float[] p = HudPositions.place(HudPositions.Element.KEYBINDS, screenW - 110.0F - MARGIN, MARGIN);
		float x = p[0];
		float y = p[1];

		float rowsW = 0.0F;
		for (Module m : bound) {
			rowsW = Math.max(rowsW, rowWidth(f, m));
		}
		float w = Math.max(96.0F, Math.max(f.width("Keybinds", TEXT_SIZE) + ICON_PAD * 2 + ICON_SIZE, rowsW));
		float headH = HEADER_H;
		float rowH = ROW_H;
		float bodyH = bound.isEmpty() ? 0.0F : bound.size() * (rowH + ROW_GAP);
		float totalH = headH + (bound.isEmpty() ? 0.0F : ROW_GAP + bodyH - ROW_GAP) + PANEL_PAD;

		drawGlassPanel(ctx, x, y, w, totalH);

		// header: crosshair icon + bold title, divider below
		drawCrosshairIcon(ctx, x + ICON_PAD, y + (headH - ICON_SIZE) * 0.5F, ICON_SIZE, TEXT);
		FontRenderer.drawString(ctx, f, "Keybinds", TEXT_SIZE, TEXT,
			x + ICON_PAD + ICON_SIZE + ICON_GAP, y + (headH - f.lineHeight(TEXT_SIZE)) * 0.5F);
		Draw.roundRect(ctx, x + ICON_PAD, y + headH, w - ICON_PAD * 2, 0.8F, 0.4F, DIVIDER);

		float cy = y + headH + ROW_GAP;
		for (Module m : bound) {
			String key = keyName(m);
			float ty = cy + (rowH - f.lineHeight(TEXT_SIZE)) * 0.5F;
			drawCrosshairIcon(ctx, x + ICON_PAD, cy + (rowH - ICON_SIZE) * 0.5F, ICON_SIZE, PRIMARY);
			FontRenderer.drawString(ctx, f, m.name(), TEXT_SIZE, TEXT, x + ICON_PAD + ICON_SIZE + ICON_GAP, ty);
			float kw = f.width(key, TEXT_SIZE);
			FontRenderer.drawString(ctx, f, key, TEXT_SIZE, TEXT_DIM, x + w - ICON_PAD - kw, ty);
			cy += rowH + ROW_GAP;
		}
		HudPositions.drawn(HudPositions.Element.KEYBINDS, x, y, w, totalH);
	}

	private static float rowWidth(MsdfFont f, Module m) {
		return f.width(m.name(), TEXT_SIZE) + f.width(keyName(m), TEXT_SIZE) + ICON_PAD * 2 + ICON_SIZE + ICON_GAP * 2 + 8.0F;
	}

	/** Frosted-glass panel: translucent blue-grey body with a faint rim, matching the ClickGUI look. */
	private static void drawGlassPanel(GuiGraphicsExtractor ctx, float x, float y, float w, float h) {
		Draw.roundRect(ctx, x - 0.5F, y - 0.5F, w + 1.0F, h + 1.0F, PANEL_RADIUS + 0.5F, PANEL_RIM);
		Draw.roundRect(ctx, x, y, w, h, PANEL_RADIUS, PANEL_FILL);
	}

	/** Small crosshair/aim icon drawn from rounded rects (QuickClient-style keybind glyph). */
	private static void drawCrosshairIcon(GuiGraphicsExtractor ctx, float x, float y, float s, int color) {
		float t = Math.max(1.0F, s * 0.14F);
		Draw.roundRect(ctx, x + s * 0.5F - t * 0.5F, y, t, s, t * 0.5F, color);
		Draw.roundRect(ctx, x, y + s * 0.5F - t * 0.5F, s, t, t * 0.5F, color);
		Draw.roundRect(ctx, x + s * 0.5F - s * 0.22F, y + s * 0.5F - s * 0.22F, s * 0.44F, s * 0.44F, s * 0.22F, color);
	}

	private static String keyName(Module m) {
		return ModuleManager.keyName(m.key());
	}

	/* ------------------------------------------------------------------ PotionHUD (right, below KeyBinds) */

	private static void drawPotions(GuiGraphicsExtractor ctx, Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null) {
			return;
		}
		MsdfFont f = font();
		List<MobEffectInstance> effects = new ArrayList<>();
		for (MobEffectInstance effect : player.getActiveEffects()) {
			effects.add(effect);
		}
		float screenW = mc.getWindow().getGuiScaledWidth();
		float w = 118.0F;
		float[] p = HudPositions.place(HudPositions.Element.POTIONS, screenW - w - MARGIN, MARGIN + 110.0F);
		float x = p[0];
		float y = p[1];
		float sectionH = 12.0F;
		float h = HEADER_H + sectionH + effects.size() * (ROW_H + ROW_GAP) + PANEL_PAD;

		drawGlassPanel(ctx, x, y, w, h);

		// header: heart-style icon + title
		drawCrosshairIcon(ctx, x + ICON_PAD, y + (HEADER_H - ICON_SIZE) * 0.5F, ICON_SIZE, TEXT);
		FontRenderer.drawString(ctx, f, "Potions", TEXT_SIZE, TEXT,
			x + ICON_PAD + ICON_SIZE + ICON_GAP, y + (HEADER_H - f.lineHeight(TEXT_SIZE)) * 0.5F);
		Draw.roundRect(ctx, x + ICON_PAD, y + HEADER_H, w - ICON_PAD * 2, 0.8F, 0.4F, DIVIDER);

		// section label with count
		float sy = y + HEADER_H + 2.0F;
		String count = String.valueOf(effects.size());
		FontRenderer.drawString(ctx, f, "POSITIVE", SMALL_SIZE, SECTION, x + ICON_PAD, sy);
		FontRenderer.drawString(ctx, f, count, SMALL_SIZE, SECTION, x + w - ICON_PAD - f.width(count, SMALL_SIZE), sy);

		float cy = y + HEADER_H + sectionH;
		for (MobEffectInstance effect : effects) {
			String name = Component.translatable(effect.getEffect().value().getDescriptionId()).getString();
			if (effect.getAmplifier() > 0) {
				name += " " + (effect.getAmplifier() + 1);
			}
			String time = formatDuration(effect.getDuration());
			float ty = cy + (ROW_H - f.lineHeight(TEXT_SIZE)) * 0.5F;
			int iconColor = effect.getEffect().value().isBeneficial() ? PRIMARY : 0xFFE05A5A;
			drawCrosshairIcon(ctx, x + ICON_PAD, cy + (ROW_H - ICON_SIZE) * 0.5F, ICON_SIZE, iconColor);
			FontRenderer.drawString(ctx, f, name, TEXT_SIZE, TEXT, x + ICON_PAD + ICON_SIZE + ICON_GAP, ty);
			float tw = f.width(time, TEXT_SIZE);
			FontRenderer.drawString(ctx, f, time, TEXT_SIZE, TEXT_DIM, x + w - ICON_PAD - tw, ty);
			cy += ROW_H + ROW_GAP;
		}
		HudPositions.drawn(HudPositions.Element.POTIONS, x, y, w, h);
	}

	private static String formatDuration(int ticks) {
		if (ticks < 0) {
			return "";
		}
		int total = ticks / 20;
		return String.format("%d:%02d", total / 60, total % 60);
	}

	/* ------------------------------------------------------------------ TargetHUD (bottom-centre) */

	private static void drawTarget(GuiGraphicsExtractor ctx, Minecraft mc) {
		LivingEntity target = resolveTarget(mc);
		if (target == null) {
			return;
		}
		MsdfFont f = font();
		float defX = mc.getWindow().getGuiScaledWidth() * 0.5F + 16.0F;
		float defY = mc.getWindow().getGuiScaledHeight() * 0.5F + 24.0F;
		float[] p = HudPositions.place(HudPositions.Element.TARGET, defX, defY);
		float x = p[0];
		float y = p[1];

		Draw.roundRect(ctx, x, y, TARGET_W, TARGET_H, TARGET_RADIUS, 0xCC1E1928);

		// head: the target's real skin face (with hat layer), on a rounded tile
		float hx = x + TARGET_HEAD_PAD;
		float hy = y + TARGET_HEAD_PAD;
		Draw.roundRect(ctx, hx, hy, TARGET_HEAD, TARGET_HEAD, 4.0F, PRIMARY_FILL);
		if (target instanceof Player player) {
			Head.draw(ctx, player, hx, hy, TARGET_HEAD);
		}

		String name = target.getName().getString();
		FontRenderer.drawString(ctx, f, name, TARGET_NAME_SIZE, TEXT,
			x + TARGET_NAME_X, y + TARGET_NAME_Y);

		float maxHp = Math.max(1.0F, target.getMaxHealth());
		float hp = Math.max(0.0F, target.getHealth());
		float pct = Math.min(hp / maxHp, 1.0F);
		float bx = x + TARGET_BAR_X;
		float by = y + TARGET_BAR_Y;
		Draw.roundRect(ctx, bx, by, TARGET_BAR_W, TARGET_BAR_H, TARGET_BAR_R, 0x4D000000);
		if (pct > 0.001F) {
			Draw.roundRect(ctx, bx, by, TARGET_BAR_W * pct, TARGET_BAR_H, TARGET_BAR_R, PRIMARY);
		}
		String hpStr = String.valueOf(Math.round(hp));
		float hw = f.width(hpStr, TARGET_HP_SIZE);
		FontRenderer.drawString(ctx, f, hpStr, TARGET_HP_SIZE, TEXT,
			bx + TARGET_BAR_W - hw, by - TARGET_HP_SIZE - 2.0F);

		HudPositions.drawn(HudPositions.Element.TARGET, x, y, TARGET_W, TARGET_H);
	}

	/** Crosshair target if it is a living entity, otherwise nothing. */
	private static LivingEntity resolveTarget(Minecraft mc) {
		Entity e = mc.crosshairPickEntity;
		if (e instanceof LivingEntity living && living.isAlive()) {
			return living;
		}
		return null;
	}
}
