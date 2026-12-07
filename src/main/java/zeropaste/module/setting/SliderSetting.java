package zeropaste.module.setting;

/** Slider (scroller). */
public final class SliderSetting extends Setting<Float> {
	private final float min;
	private final float max;
	private final float step;

	public SliderSetting(String name, float value, float min, float max, float step) {
		super(name, value);
		this.min = Math.min(min, max);
		this.max = Math.max(min, max);
		this.step = Math.max(1.0E-4F, step);
		set(value);
	}

	public float min() {
		return min;
	}

	public float max() {
		return max;
	}

	public float step() {
		return step;
	}

	@Override
	public void set(Float v) {
		float snapped = Math.round(v / step) * step;
		value = Math.max(min, Math.min(max, snapped));
	}

	public float fraction() {
		return (value - min) / (max - min);
	}
}
