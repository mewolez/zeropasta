package zeropaste.gui;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.platform.InputConstants;
import zeropaste.font.MsdfFont;
import zeropaste.module.Category;
import zeropaste.module.Module;
import zeropaste.module.ModuleManager;
import zeropaste.module.setting.*;
import zeropaste.render.Draw;
import zeropaste.render.Ui;

/**
 * ZeroPaste ClickGUI. The main panel holds the category and module columns. Settings live in a
 * separate rounded panel to the right that only appears while a module is selected, sliding and
 * fading in/out when the selection changes.
 *
 * <ul>
 *   <li>Left click a module: toggle it on/off.</li>
 *   <li>Right click a module: open its settings panel (click again to close).</li>
 *   <li>Left click a setting: boolean toggles, slider sets value, select/multi/color advance.
 *       Right click a select/multi: step back.</li>
 * </ul>
 * Drag the main header to move. Right Shift or Escape closes the GUI.
 */
public final class ClickGuiScreen extends Screen {
	/** Right Shift opens and closes the GUI. Mirrored by InputMixin so the key works from gameplay. */
	public static final int OPEN_KEY = InputConstants.KEY_RSHIFT;
	private static final int CLOSE_KEY = InputConstants.KEY_ESCAPE;
	// MouseButtonEvent.button() values observed in-game: left click reports 1, right click reports 3.
	private static final int LEFT_BUTTON = 1;
	private static final int RIGHT_BUTTON = 3;
	/** Middle click on a module row starts a bind. */
	private static final int MIDDLE_BUTTON = 2;
	/** Module waiting for a key or mouse button to bind to (null = not binding). */
	private Module bindingModule;

	// Delta palette: primary (133,156,255), outline white @10, disabled text (67,70,81).
	private static final int PRIMARY = 0xFF859CFF;
	private static final int PRIMARY_FILL = 0x4D859CFF;
	// Shared with the HUD: black glass body, faint white rim, same row fill.
	private static final int BG_PANEL = 0xD0000000;
	private static final int BG_HEADER = 0xD0000000;
	private static final int BG_ROW = 0x1AFFFFFF;
	private static final int BG_ROW_HOVER = 0x33FFFFFF;
	private static final int BG_ROW_ON = 0x33859CFF;
	private static final int OUTLINE = 0x33FFFFFF;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int TEXT_DIM = 0xFF6A6D7C;
	private static final int TOGGLE_OFF = 0x33FFFFFF;
	private static final int KNOB_OFF = 0xFFBBBBBB;

	private static final int GLASS_TINT = 0x8C08080C;

	// Sizes follow the HUD scale: row 15.5, radius 5, padding 6, text 7.
	private static final float BASE_PANEL_W = 260.0F;
	private static final float BASE_PANEL_H = 220.0F;
	private static final float BASE_SETTINGS_W = 190.0F;
	private static final float BASE_SETTINGS_GAP = 6.0F;
	private static final float BASE_HEADER = 18.0F;
	private static final float BASE_TAB_W = 80.0F;
	private static final float BASE_ROW = 15.5F;
	private static final float BASE_ROW_GAP = 3.0F;
	private static final float BASE_RADIUS = 5.0F;
	private static final float BASE_FONT = 7.0F;
	private static final float BASE_PAD = 6.0F;

	/** Animation speed for the settings panel, in fraction per second (1.0 = instant). */
	private static final float ANIM_SPEED = 6.0F;
	/** Open/close speed for the whole GUI (fraction per second). */
	private static final float OPEN_SPEED = 5.0F;

	private static final Category[] CATEGORIES = Category.values();

	private static MsdfFont font;

	private final Screen parent;
	private Category tab = CATEGORIES[0];
	/** Module whose settings are shown. Null means the settings panel is closed or closing. */
	private Module selected;
	/** Module whose settings are currently drawn (kept while the panel slides out). */
	private Module shown;
	/** 0 = hidden, 1 = fully shown. Eased toward 1 when a module is selected, toward 0 otherwise. */
	private float anim;
	/** Whole-GUI open fade and zoom: 0 = closed, 1 = fully open. */
	private float openAnim;
	/** True while the close animation runs; the screen is dismissed when it reaches 0. */
	private boolean closing;
	private long lastFrameNs = System.nanoTime();

	private SliderSetting dragSlider;
	private float dragX;
	private float dragW;
	private boolean draggingPanel;
	private float panelX = Float.NaN;
	private float panelY = Float.NaN;
	private float dragOffX;
	private float dragOffY;
	private double mouseX;
	private double mouseY;

	public ClickGuiScreen(Screen parent) {
		super(Component.literal("ZeroPaste"));
		this.parent = parent;
	}

	/* ------------------------------------------------------------------ open / close */

	public static void open() {
		Minecraft mc = Minecraft.getInstance();
		if (!(mc.gui.screen() instanceof ClickGuiScreen)) {
			mc.gui.setScreen(new ClickGuiScreen(mc.gui.screen()));
		}
	}

	/** Starts the close animation; the screen is dismissed once the fade-out finishes. */
	public static void close() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.screen() instanceof ClickGuiScreen gui) {
			gui.beginClose();
		}
	}

	private void beginClose() {
		if (!closing) {
			closing = true;
			lastFrameNs = System.nanoTime();
		}
	}

	public static void toggleGui() {
		if (isOpen()) {
			close();
		} else {
			open();
		}
	}

	public static boolean isOpen() {
		return Minecraft.getInstance().gui.screen() instanceof ClickGuiScreen;
	}

	/* ------------------------------------------------------------------ geometry */

	private static float scale() {
		Minecraft mc = Minecraft.getInstance();
		return Math.max(0.5F, mc.getWindow().getGuiScaledHeight() / 1080.0F * 2.0F);
	}

	private static MsdfFont font() {
		if (font == null) {
			font = MsdfFont.load(
				Identifier.fromNamespaceAndPath("zeropaste", "font/inter-bold.json"),
				Identifier.fromNamespaceAndPath("zeropaste", "font/inter-bold.png"));
		}
		return font;
	}

	private float panelW() {
		return BASE_PANEL_W * scale();
	}

	private float panelH() {
		return BASE_PANEL_H * scale();
	}

	private float tabW() {
		return BASE_TAB_W * scale();
	}

	private float rowH() {
		return BASE_ROW * scale();
	}

	private float rowStep() {
		return (BASE_ROW + BASE_ROW_GAP) * scale();
	}

	private float settingsW() {
		return BASE_SETTINGS_W * scale();
	}

	/** Settings panel sits right of the main panel, vertically aligned with it, with a gap. */
	private float settingsX() {
		return panelX + panelW() + BASE_SETTINGS_GAP * scale();
	}

	/** Ease-out so the panel decelerates into place. */
	private static float ease(float t) {
		return 1.0F - (1.0F - t) * (1.0F - t);
	}

	/** Panel is centred until the user drags it; afterwards its position is kept, clamped to the screen. */
	private void place() {
		float w = panelW() + BASE_SETTINGS_GAP * scale() + settingsW();
		float h = panelH();
		if (Float.isNaN(panelX) || Float.isNaN(panelY)) {
			panelX = (this.width - w) * 0.5F;
			panelY = (this.height - h) * 0.5F;
		}
		panelX = clamp(panelX, 0.0F, Math.max(0.0F, this.width - w));
		panelY = clamp(panelY, 0.0F, Math.max(0.0F, this.height - h));
	}

	/* ------------------------------------------------------------------ animation */

	/**
	 * Advances the settings panel animation. When the target module changes, the old panel fades out
	 * first; then the new module is shown and fades in.
	 */
	private void tickAnimation() {
		long now = System.nanoTime();
		float dt = Math.min(0.1F, (now - lastFrameNs) / 1_000_000_000.0F);
		lastFrameNs = now;
		float step = dt * ANIM_SPEED;

		// whole-GUI open/close
		if (closing) {
			openAnim = Math.max(0.0F, openAnim - dt * OPEN_SPEED);
			if (openAnim <= 0.0F) {
				Minecraft mc = Minecraft.getInstance();
				if (mc.gui.screen() == this) {
					mc.gui.setScreen(parent);
				}
				return;
			}
		} else {
			openAnim = Math.min(1.0F, openAnim + dt * OPEN_SPEED);
		}

		if (selected != shown && anim > 0.0F) {
			// fade the old module out before switching
			anim = Math.max(0.0F, anim - step);
			if (anim == 0.0F) {
				shown = selected;
			}
		} else if (selected != null) {
			shown = selected;
			anim = Math.min(1.0F, anim + step);
		} else {
			anim = Math.max(0.0F, anim - step);
		}
	}

	/* ------------------------------------------------------------------ screen behaviour */

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		close();
	}

	/* ------------------------------------------------------------------ input */

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		mouseX = mx;
		mouseY = my;
		int btn = event.button();
		if (closing) {
			return true;
		}
		// bind mode: any mouse button except left/right (and the middle trigger) becomes the bind
		if (bindingModule != null) {
			if (btn != LEFT_BUTTON && btn != RIGHT_BUTTON && btn != MIDDLE_BUTTON) {
				captureBind(ModuleManager.mouseCode(btn));
			} else if (btn == LEFT_BUTTON || btn == RIGHT_BUTTON) {
				bindingModule = null; // cancel on left/right
			}
			return true;
		}
		place();
		float s = scale();
		float pad = BASE_PAD * s;
		float header = BASE_HEADER * s;
		float tabW = tabW();
		float pw = panelW();
		float ph = panelH();
		float rowH = rowH();
		float rowStep = rowStep();

		// settings panel first, so it sits above the main panel where they touch
		if (shown != null && anim > 0.0F && Ui.inside(mx, my, settingsX(), panelY, settingsW(), ph)) {
			float sx = settingsX() + pad;
			float sw = settingsW() - pad * 2;
			float sy = panelY + header + pad;
			for (Setting<?> st : shown.settings()) {
				if (Ui.inside(mx, my, sx, sy, sw, rowH)) {
					clickSetting(st, btn, (float) mx, sx, sw);
					if (st instanceof SliderSetting sl) {
						dragSlider = sl;
						dragX = sx;
						dragW = sw;
					}
					return true;
				}
				sy += rowStep;
			}
			return true;
		}

		if (!Ui.inside(mx, my, panelX, panelY, pw, ph)) {
			if (btn == LEFT_BUTTON) {
				close();
			}
			return true;
		}

		if (Ui.inside(mx, my, panelX, panelY, pw, header)) {
			draggingPanel = true;
			dragOffX = (float) mx - panelX;
			dragOffY = (float) my - panelY;
			return true;
		}

		float bodyY = panelY + header + pad;

		// category column
		for (int i = 0; i < CATEGORIES.length; i++) {
			float y = bodyY + i * rowStep;
			if (Ui.inside(mx, my, panelX + pad, y, tabW - pad * 2, rowH)) {
				tab = CATEGORIES[i];
				selected = null;
				return true;
			}
		}

		// module column
		float listX = panelX + tabW;
		float listW = pw - tabW;
		float y = bodyY;
		for (Module m : ModuleManager.in(tab)) {
			if (Ui.inside(mx, my, listX + pad, y, listW - pad * 2, rowH)) {
				if (btn == MIDDLE_BUTTON) {
					bindingModule = m;
				} else if (btn == LEFT_BUTTON) {
					m.toggle();
				} else if (btn == RIGHT_BUTTON) {
					selected = (selected == m) ? null : m;
				}
				return true;
			}
			y += rowStep;
		}
		return true;
	}

	/** Binds the pressed key/mouse button to the module waiting for a bind; Esc clears it. */
	private boolean captureBind(int code) {
		if (bindingModule == null) {
			return false;
		}
		bindingModule.setKey(code == InputConstants.KEY_ESCAPE ? -1 : code);
		bindingModule = null;
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragSlider = null;
		draggingPanel = false;
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (draggingPanel) {
			panelX = (float) event.x() - dragOffX;
			panelY = (float) event.y() - dragOffY;
			place();
		} else if (dragSlider != null) {
			float t = clamp(((float) event.x() - dragX) / Math.max(1.0F, dragW), 0.0F, 1.0F);
			dragSlider.set(dragSlider.min() + (dragSlider.max() - dragSlider.min()) * t);
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.keycode();
		if (bindingModule != null) {
			captureBind(key);
			return true;
		}
		if (key == CLOSE_KEY || key == OPEN_KEY) {
			close();
		}
		return true;
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		return true;
	}

	/** Applies a click on one settings row. Left click advances, right click steps back. */
	private static void clickSetting(Setting<?> setting, int button, float mx, float boxX, float boxW) {
		if (setting instanceof BooleanSetting b) {
			b.toggle();
		} else if (setting instanceof SliderSetting s) {
			float t = clamp((mx - boxX) / Math.max(1.0F, boxW), 0.0F, 1.0F);
			s.set(s.min() + (s.max() - s.min()) * t);
		} else if (setting instanceof SelectSetting sel) {
			if (button == RIGHT_BUTTON) {
				List<String> options = sel.options();
				int i = options.indexOf(sel.get());
				sel.set(options.get((i - 1 + options.size()) % options.size()));
			} else {
				sel.next();
			}
		} else if (setting instanceof MultiSelectSetting ms) {
			if (!ms.options().isEmpty()) {
				int i = button == RIGHT_BUTTON ? ms.options().size() - 1 : 0;
				ms.toggle(ms.options().get(Math.min(i, ms.options().size() - 1)));
			}
		} else if (setting instanceof ColorSetting c) {
			c.set(ColorSetting.fromHue((c.hue() + 0.1F) % 1.0F));
		}
	}

	private static float clamp(float v, float lo, float hi) {
		return v < lo ? lo : Math.min(v, hi);
	}

	/** Short value text on the right of a setting row (booleans use a toggle instead). */
	static String valueText(Setting<?> setting) {
		if (setting instanceof SliderSetting sl) {
			return String.format("%.1f", sl.get());
		}
		if (setting instanceof MultiSelectSetting ms) {
			return String.join(", ", ms.get());
		}
		if (setting instanceof ColorSetting c) {
			return String.format("#%06X", c.get() & 0xFFFFFF);
		}
		if (setting instanceof SelectSetting) {
			return String.valueOf(setting.get());
		}
		return "";
	}

	/* ------------------------------------------------------------------ rendering */

	@Override
	public void extractRenderState(GuiGraphicsExtractor ctx, int mouseXIn, int mouseYIn, float partialTick) {
		tickAnimation();
		if (closing && openAnim <= 0.0F) {
			return; // screen was just dismissed by tickAnimation
		}
		place();
		float s = scale();
		MsdfFont f = font();
		float fs = BASE_FONT * s;
		float r = BASE_RADIUS * s;
		float pad = BASE_PAD * s;
		float header = BASE_HEADER * s;
		float tabW = tabW();
		float pw = panelW();
		float ph = panelH();
		float rowH = rowH();
		float rowStep = rowStep();
		double mx = mouseX;
		double my = mouseY;

		float oe = ease(openAnim);
		int oa = (int) (0xFF * oe);
		float slideY = (1.0F - oe) * 14.0F * s;
		float py = panelY + slideY;

		// dim the world, fading with the GUI
		int tintA = (int) (((GLASS_TINT >>> 24) & 0xFF) * oe);
		Draw.roundRect(ctx, 0.0F, 0.0F, this.width, this.height, 0.0F, (tintA << 24) | (GLASS_TINT & 0x00FFFFFF));

		// main panel: rounded body, then header with rounded TOP corners only
		Draw.roundRect(ctx, panelX - 0.5F, py - 0.5F, pw + 1.0F, ph + 1.0F, r, withAlpha(OUTLINE, oa));
		Draw.roundRect(ctx, panelX, py, pw, ph, r, withAlpha(BG_PANEL, oa));
		Draw.roundRect(ctx, panelX, py, pw, header, r, r, 0.0F, 0.0F, withAlpha(BG_HEADER, oa), 1.0F);
		Ui.textCentered(ctx, f, "ZeroPaste", fs, withAlpha(PRIMARY, oa), panelX, py, pw, header);

		float bodyY = py + header + pad;

		// category column
		for (int i = 0; i < CATEGORIES.length; i++) {
			Category c = CATEGORIES[i];
			float y = bodyY + i * rowStep;
			boolean active = c == tab;
			boolean hover = Ui.inside(mx, my, panelX + pad, y, tabW - pad * 2, rowH);
			Draw.roundRect(ctx, panelX + pad, y, tabW - pad * 2, rowH, r * 0.75F,
				withAlpha(active ? BG_ROW_ON : hover ? BG_ROW_HOVER : BG_ROW, oa));
			Ui.text(ctx, f, c.label(), fs, withAlpha(active ? PRIMARY : TEXT, oa),
				panelX + pad + 6.0F * s, y + (rowH - f.lineHeight(fs)) * 0.5F);
		}

		// separator between categories and modules
		Draw.roundRect(ctx, panelX + tabW - 0.5F, py + header, 1.0F, ph - header, 0.0F, withAlpha(OUTLINE, oa));

		// module column
		float listX = panelX + tabW;
		float listW = pw - tabW;
		float y = bodyY;
		for (Module m : ModuleManager.in(tab)) {
			boolean on = m.enabled();
			boolean hover = Ui.inside(mx, my, listX + pad, y, listW - pad * 2, rowH);
			boolean sel = m == selected;
			Draw.roundRect(ctx, listX + pad, y, listW - pad * 2, rowH, r * 0.75F,
				withAlpha(sel ? BG_ROW_ON : hover ? BG_ROW_HOVER : BG_ROW, oa));
			float ty = y + (rowH - f.lineHeight(fs)) * 0.5F;
			Ui.text(ctx, f, m.name(), fs, withAlpha(on ? TEXT : TEXT_DIM, oa),
				listX + pad + 6.0F * s, ty);
			// bind label next to the module name: "bind" while waiting, otherwise the bound key
			String bindLabel = m == bindingModule ? "bind..." : m.key() == -1 ? "" : ModuleManager.keyName(m.key());
			if (!bindLabel.isEmpty()) {
				float nameW = f.width(m.name(), fs);
				Ui.text(ctx, f, "[" + bindLabel + "]", fs * 0.85F, withAlpha(PRIMARY, oa),
					listX + pad + 6.0F * s + nameW + 4.0F * s, ty + 0.5F * s);
			}
			drawToggle(ctx, listX + listW - pad - 22.0F * s, y + (rowH - 8.5F * s) * 0.5F, on, s, oa);
			y += rowStep;
		}

		// settings panel, separate rounded box that slides and fades in/out
		if (shown != null && anim > 0.0F) {
			float e = ease(anim) * oe;
			float sw = settingsW();
			float slide = (1.0F - ease(anim)) * 12.0F * s;
			float sx = settingsX() + slide;
			float sy = py;
			int alpha = (int) (0xFF * e);
			int bgAlpha = (int) (0xE0 * e);
			int bg = (bgAlpha << 24) | (BG_PANEL & 0x00FFFFFF);
			int outline = (((int) (0x1A * e)) << 24) | (OUTLINE & 0x00FFFFFF);

			Draw.roundRect(ctx, sx - 0.5F, sy - 0.5F, sw + 1.0F, ph + 1.0F, r, outline);
			Draw.roundRect(ctx, sx, sy, sw, ph, r, bg);
			Draw.roundRect(ctx, sx, sy, sw, header, r, r, 0.0F, 0.0F, (((int) (0xE0 * e)) << 24) | (BG_HEADER & 0x00FFFFFF), 1.0F);
			Ui.textCentered(ctx, f, shown.name(), fs, withAlpha(PRIMARY, alpha), sx, sy, sw, header);

			float rx = sx + pad;
			float rw = sw - pad * 2;
			float ry = sy + header + pad;
			for (Setting<?> st : shown.settings()) {
				boolean hover = Ui.inside(mx, my, rx, ry, rw, rowH);
				Draw.roundRect(ctx, rx, ry, rw, rowH, r * 0.75F, withAlpha(hover ? BG_ROW_HOVER : BG_ROW, alpha));
				if (st instanceof SliderSetting sl) {
					Draw.roundRect(ctx, rx, ry, rw * sl.fraction(), rowH, r * 0.75F, withAlpha(PRIMARY_FILL, alpha));
				}
				Ui.text(ctx, f, st.name(), fs, withAlpha(TEXT, alpha), rx + 6.0F * s, ry + (rowH - f.lineHeight(fs)) * 0.5F);
				if (st instanceof BooleanSetting b) {
					drawToggle(ctx, rx + rw - 22.0F * s, ry + (rowH - 8.5F * s) * 0.5F, b.get(), s, alpha);
				} else {
					String v = valueText(st);
					if (!v.isEmpty()) {
						float vw = f.width(v, fs);
						Ui.text(ctx, f, v, fs, withAlpha(PRIMARY, alpha), rx + rw - vw - 6.0F * s,
							ry + (rowH - f.lineHeight(fs)) * 0.5F);
					}
				}
				ry += rowStep;
			}
		}
	}

	private static int withAlpha(int argb, int alpha) {
		return (((argb >>> 24) * alpha / 0xFF) << 24) | (argb & 0x00FFFFFF);
	}

	/** Delta-style toggle switch: 14x8.5 track, primary when on, knob slides across. */
	private static void drawToggle(GuiGraphicsExtractor ctx, float x, float y, boolean on, float s) {
		drawToggle(ctx, x, y, on, s, 0xFF);
	}

	private static void drawToggle(GuiGraphicsExtractor ctx, float x, float y, boolean on, float s, int alpha) {
		float tw = 14.0F * s;
		float th = 8.5F * s;
		Draw.roundRect(ctx, x, y, tw, th, th * 0.5F, withAlpha(on ? PRIMARY_FILL : TOGGLE_OFF, alpha));
		float knob = 5.5F * s;
		float kx = on ? x + tw - knob - 1.5F * s : x + 1.5F * s;
		Draw.roundRect(ctx, kx, y + 1.5F * s, knob, knob, knob * 0.5F, withAlpha(on ? PRIMARY : KNOB_OFF, alpha));
	}
}
