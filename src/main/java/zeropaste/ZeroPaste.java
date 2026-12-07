package zeropaste;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import zeropaste.config.ConfigManager;
import zeropaste.hud.HudManager;
import zeropaste.module.ModuleManager;
import zeropaste.render.RenderPipelines;

public final class ZeroPaste implements ClientModInitializer {
	public static final String NAME = "ZeroPaste";
	/** Autosave interval in game ticks (20 ticks/s, so 5 minutes). */
	private static final int AUTOSAVE_TICKS = 20 * 60 * 5;
	private static ZeroPaste instance;
	private int autosaveCounter;

	@Override
	public void onInitializeClient() {
		instance = this;
		RenderPipelines.init();
		ModuleManager.init();
		ConfigManager.load();
		HudManager.init();

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			ModuleManager.tick();
			if (++autosaveCounter >= AUTOSAVE_TICKS) {
				autosaveCounter = 0;
				ConfigManager.save();
			}
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ConfigManager.save());
	}

	public static ZeroPaste getInstance() {
		return instance;
	}
}
