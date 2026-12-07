package zeropaste.module.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import zeropaste.module.Category;
import zeropaste.module.Module;
import zeropaste.module.combat.RotationController;
import zeropaste.module.setting.BooleanSetting;
import zeropaste.module.setting.SelectSetting;
import zeropaste.module.setting.SliderSetting;

/**
 * Attack aura with silent aim.
 *
 * <ul>
 *   <li>Targets a living entity within reach, visible from the eye (block raycast) or optionally
 *       through walls.</li>
 *   <li>Aim point: the visible point on the hitbox closest to the centroid of visible points
 *       (Delta's {@code AuraUtil.a(eye, target, reach, throughWalls)}), not the centre, so the
 *       rotation does not lock onto a single pixel.</li>
 *   <li>Rotation is stepped toward that point at a capped, sensitivity-quantised rate
 *       ({@link RotationController}), so the aim delta looks like a human mouse move.</li>
 *   <li>Attacks only when the attack cooldown is ready ({@code getAttackStrengthScale >= 0.9},
 *       GDC-safe: no early swings) and the target is in reach.</li>
 * </ul>
 */
public final class AttackAuraModule extends Module {
	private final SliderSetting reach = add(new SliderSetting("Reach", 3.0F, 2.5F, 6.0F, 0.1F));
	private final SliderSetting turnSpeed = add(new SliderSetting("Turn speed", 22.0F, 4.0F, 60.0F, 1.0F));
	private final SelectSetting priority = add(new SelectSetting("Priority", "Distance", "Distance", "Angle", "Health"));
	private final BooleanSetting players = add(new BooleanSetting("Players", true));
	private final BooleanSetting mobs = add(new BooleanSetting("Mobs", false));
	private final BooleanSetting throughWalls = add(new BooleanSetting("Through walls", false));
	private final BooleanSetting critOnly = add(new BooleanSetting("Crit only", false));

	private LivingEntity target;

	public AttackAuraModule() {
		super("AttackAura", Category.COMBAT);
	}

	@Override
	public void onEnable() {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p != null) {
			RotationController.begin(p);
		}
	}

	@Override
	public void onDisable() {
		target = null;
		RotationController.end();
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		ClientLevel level = mc.level;
		MultiPlayerGameMode gm = mc.gameMode;
		if (p == null || level == null || gm == null || mc.gui.screen() != null) {
			target = null;
			return;
		}

		double r = reach.get();
		// Select within a wider radius so the aim can close in before the reach check.
		target = pickTarget(p, level, r + 3.0D);
		if (target == null) {
			return;
		}

		Vec3 eye = p.getEyePosition();
		Vec3 aim = aimPoint(eye, target, r + 3.0D);
		if (aim == null) {
			return;
		}

		float wantYaw = (float) (Math.toDegrees(Math.atan2(aim.z - eye.z, aim.x - eye.x)) - 90.0D);
		float wantPitch = Mth.clamp((float) -Math.toDegrees(Math.atan2(aim.y - eye.y, Math.hypot(aim.x - eye.x, aim.z - eye.z))), -90.0F, 90.0F);
		RotationController.stepToward(p, Mth.wrapDegrees(wantYaw), wantPitch, turnSpeed.get());

		boolean inReach = eye.distanceTo(aim) <= r;
		boolean aimed = RotationController.reached(Mth.wrapDegrees(wantYaw), wantPitch, 6.0F);
		boolean ready = p.getAttackStrengthScale(0.5F) >= 0.9F;
		boolean crit = !critOnly.get() || (p.fallDistance > 0.0F && !p.onGround());

		if (aimed && inReach && ready && crit) {
			gm.attack(p, target);
		}
	}

	private LivingEntity pickTarget(LocalPlayer p, ClientLevel level, double r) {
		List<LivingEntity> cands = new ArrayList<>();
		AABB box = p.getBoundingBox().inflate(r + 1.0D);
		for (Entity e : level.getEntities(p, box)) {
			if (!(e instanceof LivingEntity le) || le == p || !le.isAlive()) {
				continue;
			}
			boolean isPlayer = e instanceof Player;
			if (isPlayer ? !players.get() : !mobs.get()) {
				continue;
			}
			if (p.getEyePosition().distanceTo(le.getBoundingBox().getCenter()) > r + 1.5D) {
				continue;
			}
			cands.add(le);
		}
		if (cands.isEmpty()) {
			return null;
		}
		Comparator<LivingEntity> cmp = switch (priority.get()) {
			case "Health" -> Comparator.comparingDouble(LivingEntity::getHealth);
			case "Angle" -> Comparator.comparingDouble(e -> angleTo(p, e));
			default -> Comparator.comparingDouble(e -> p.distanceToSqr(e));
		};
		return cands.stream().min(cmp).orElse(null);
	}

	private static double angleTo(LocalPlayer p, LivingEntity e) {
		Vec3 eye = p.getEyePosition();
		Vec3 c = e.getBoundingBox().getCenter();
		float yaw = (float) (Math.toDegrees(Math.atan2(c.z - eye.z, c.x - eye.x)) - 90.0D);
		return Math.abs(Mth.wrapDegrees(yaw - RotationController.camYaw()));
	}

	/**
	 * Visible point on the target hitbox closest to the centroid of visible points. Samples the
	 * hitbox on a 9x9x9 lattice (edges only) like Delta's AuraUtil.
	 */
	private Vec3 aimPoint(Vec3 eye, LivingEntity t, double r) {
		AABB bb = t.getBoundingBox();
		double[] s = {0.0D, 0.125D, 0.25D, 0.375D, 0.5D, 0.625D, 0.75D, 0.875D, 1.0D};
		List<Vec3> visible = new ArrayList<>();
		Minecraft mc = Minecraft.getInstance();
		for (int a = 0; a < s.length; a++) {
			for (int b = 0; b < s.length; b++) {
				for (int c = 0; c < s.length; c++) {
					if (a != 0 && a != s.length - 1 && b != 0 && b != s.length - 1 && c != 0 && c != s.length - 1) {
						continue;
					}
					Vec3 pt = new Vec3(Mth.lerp(s[a], bb.minX, bb.maxX), Mth.lerp(s[b], bb.minY, bb.maxY), Mth.lerp(s[c], bb.minZ, bb.maxZ));
					if (eye.distanceTo(pt) > r) {
						continue;
					}
					if (throughWalls.get() || clear(mc, eye, pt)) {
						visible.add(pt);
					}
				}
			}
		}
		if (visible.isEmpty()) {
			return null;
		}
		Vec3 centroid = Vec3.ZERO;
		for (Vec3 v : visible) {
			centroid = centroid.add(v);
		}
		centroid = centroid.scale(1.0D / visible.size());
		Vec3 best = visible.get(0);
		double bestD = best.distanceToSqr(centroid);
		for (Vec3 v : visible) {
			double d = v.distanceToSqr(centroid);
			if (d < bestD) {
				bestD = d;
				best = v;
			}
		}
		return best;
	}

	private static boolean clear(Minecraft mc, Vec3 from, Vec3 to) {
		return mc.level.clip(new net.minecraft.world.level.ClipContext(from, to,
			net.minecraft.world.level.ClipContext.Block.COLLIDER,
			net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player)).getType()
			== net.minecraft.world.phys.HitResult.Type.MISS;
	}
}
