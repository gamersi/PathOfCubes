package at.gamersi.pathfinding.client;

import at.gamersi.pathfinding.network.RunPathPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.Iterator;

public final class PathClientRunner {
	private static final MinecraftClient MC = MinecraftClient.getInstance();
	private static final ArrayDeque<BlockPos> queue = new ArrayDeque<>();
	private static boolean allowFlight = true;
	private static boolean active = false;
	private static final double REACH_SQ = 0.60 * 0.60;
	private static final double LOOK_AHEAD_BLOCKS = 0.9;
	private static final double Y_OFFSET = 0.12;
	private static final float MAX_YAW_STEP = 8.0f;
	private static final float STRAFE_DEADZONE = 0.35f;
	private static final float STRAFE_MAX_ERROR = 1.2f;

	private PathClientRunner() {}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(RunPathPayload.ID, (payload, context) -> {
			queue.clear();
			queue.addAll(payload.positions());
			allowFlight = payload.allowFlight();
			active = true;
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> tick());
	}

	private static void tick() {
		if (!active) return;
		ClientPlayerEntity p = MC.player;
		if (p == null || MC.world == null) return;
		if (queue.isEmpty()) { stop(); return; }

		Vec3d playerPos = p.getPos();

		while (!queue.isEmpty()) {
			BlockPos next = queue.peekFirst();
			Vec3d nextC = center(next);
			double dNext = nextC.squaredDistanceTo(playerPos);
			if (dNext <= REACH_SQ) { queue.pollFirst(); continue; }
			if (queue.size() >= 2) {
				Iterator<BlockPos> it = queue.iterator();
				BlockPos a = it.next();
				BlockPos b = it.next();
				Vec3d aC = center(a);
				Vec3d bC = center(b);
				double dB = bC.squaredDistanceTo(playerPos);
				Vec3d seg = bC.subtract(aC);
				boolean passed = playerPos.subtract(aC).dotProduct(seg) > 0;
				if (passed || dB + 0.05 < dNext) { queue.pollFirst(); continue; }
			}
			break;
		}

		if (queue.isEmpty()) { stop(); return; }

		Vec3d targetPoint = computeTargetPoint(playerPos);
		Vec3d to = targetPoint.subtract(playerPos);
		Vec3d horizTo = new Vec3d(to.x, 0, to.z);
		if (horizTo.lengthSquared() > 1.0e-6) {
			float yawTarget = (float) (Math.toDegrees(Math.atan2(horizTo.z, horizTo.x)) - 90.0);
			float yaw = p.getYaw();
			float diff = wrapDegrees(yawTarget - yaw);
			float step = MathHelper.clamp(diff, -MAX_YAW_STEP, MAX_YAW_STEP);
			p.setYaw(yaw + step);
		}

		boolean shouldJump = !allowFlight && shouldAutoJump(playerPos);

		setForward(true);
		setBack(false);
		setLeft(false);
		setRight(false);

		p.getAbilities().flying = allowFlight;
		if (allowFlight) {
			double dy = targetPoint.y - playerPos.y;
			setJump(dy > 0.12);
			setSneak(dy < -0.12);
		} else {
			setJump(shouldJump);
			setSneak(false);
		}
	}

	private static float computeStrafeCommand(Vec3d player, Vec3d a, Vec3d v, float currentYaw) {
		double len = v.length();
		if (len < 1.0e-6) return 0f;
		Vec3d vNorm = v.multiply(1.0 / len);
		Vec3d ap = player.subtract(a);
		double lateral = ap.crossProduct(vNorm).y;
		float e = (float) MathHelper.clamp(lateral, -STRAFE_MAX_ERROR, STRAFE_MAX_ERROR);
		float yawToSeg = (float) (Math.toDegrees(Math.atan2(vNorm.z, vNorm.x)) - 90.0);
		float yawErr = Math.abs(wrapDegrees(yawToSeg - currentYaw));
		if (yawErr > 35.0f) return 0f;
		if (Math.abs(e) < STRAFE_DEADZONE) return 0f;
		return MathHelper.clamp(e, -1f, 1f);
	}

	private static boolean shouldAutoJump(Vec3d playerPos) {
		if (queue.isEmpty()) return false;
		BlockPos next = queue.peekFirst();
		double dx = Math.abs(center(next).x - playerPos.x);
		double dz = Math.abs(center(next).z - playerPos.z);
		boolean nearHoriz = dx + dz < 1.25;
		int py = MathHelper.floor(playerPos.y);
		return nearHoriz && next.getY() > py;
	}

	private static boolean shouldSafeWalk(Vec3d playerPos, float yaw) {
		Vec3d dir = forwardVector(yaw).multiply(0.6);
		Vec3d ahead = playerPos.add(dir);
		BlockPos below = BlockPos.ofFloored(ahead.x, ahead.y - 0.1, ahead.z).down();
		return isAirLike(below);
	}

	private static Vec3d computeTargetPoint(Vec3d playerPos) {
		if (queue.size() >= 2) {
			Iterator<BlockPos> it = queue.iterator();
			Vec3d a = center(it.next());
			Vec3d b = center(it.next());
			Vec3d v = b.subtract(a);
			double len = v.length();
			if (len > 1.0e-6) {
				Vec3d ap = playerPos.subtract(a);
				double t = clamp(ap.dotProduct(v) / (len * len), 0.0, 1.0);
				double t2 = clamp(t + LOOK_AHEAD_BLOCKS / len, 0.0, 1.0);
				Vec3d point = a.add(v.multiply(t2));
				return new Vec3d(point.x, point.y + Y_OFFSET, point.z);
			}
		}
		Vec3d c = center(queue.peekFirst());
		return new Vec3d(c.x, c.y + Y_OFFSET, c.z);
	}

	private static Vec3d center(BlockPos pos) {
		return new Vec3d(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
	}

	private static void stop() {
		releaseInputs();
		active = false;
	}

	private static void releaseInputs() {
		setForward(false);
		setBack(false);
		setLeft(false);
		setRight(false);
		setJump(false);
		setSneak(false);
	}

	private static void setForward(boolean pressed) {
		GameOptions o = MC.options;
		o.forwardKey.setPressed(pressed);
	}

	private static void setBack(boolean pressed) {
		GameOptions o = MC.options;
		o.backKey.setPressed(pressed);
	}

	private static void setLeft(boolean pressed) {
		GameOptions o = MC.options;
		o.leftKey.setPressed(pressed);
	}

	private static void setRight(boolean pressed) {
		GameOptions o = MC.options;
		o.rightKey.setPressed(pressed);
	}

	private static void setJump(boolean pressed) {
		GameOptions o = MC.options;
		o.jumpKey.setPressed(pressed);
	}

	private static void setSneak(boolean pressed) {
		GameOptions o = MC.options;
		o.sneakKey.setPressed(pressed);
	}

	private static Vec3d forwardVector(float yaw) {
		double rad = Math.toRadians(yaw + 90.0f);
		return new Vec3d(Math.cos(rad), 0, Math.sin(rad));
	}

	private static float wrapDegrees(float f) {
		f = f % 360.0f;
		if (f >= 180.0f) f -= 360.0f;
		if (f < -180.0f) f += 360.0f;
		return f;
	}

	private static double clamp(double v, double min, double max) {
		return Math.max(min, Math.min(max, v));
	}

	private static boolean isAirLike(BlockPos pos) {
		var w = MC.world;
		if (w == null) return false;
		var state = w.getBlockState(pos);
		return state.isAir() || state.getCollisionShape(w, pos).isEmpty();
	}
} 