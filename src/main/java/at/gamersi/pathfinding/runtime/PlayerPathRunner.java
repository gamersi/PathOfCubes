package at.gamersi.pathfinding.runtime;

import at.gamersi.pathfinding.core.Path;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerPathRunner {
	public static final PlayerPathRunner INSTANCE = new PlayerPathRunner();

	private final Map<UUID, ArrayDeque<BlockPos>> active = new ConcurrentHashMap<>();
	private static final double SPEED_BLOCKS_PER_TICK = 0.25; // ~5 bps
	private static final double REACH_THRESHOLD = 0.35;

	private PlayerPathRunner() {}

	public void start(ServerPlayerEntity player, Path path) {
		ArrayDeque<BlockPos> queue = new ArrayDeque<>(path.positions());
		if (!queue.isEmpty()) {
			BlockPos first = queue.peekFirst();
			BlockPos current = player.getBlockPos();
			if (first.equals(current)) queue.pollFirst();
		}
		active.put(player.getUuid(), queue);
	}

	public void cancel(ServerPlayerEntity player) {
		active.remove(player.getUuid());
	}

	public void tick(MinecraftServer server) {
		if (active.isEmpty()) return;
		Iterator<Map.Entry<UUID, ArrayDeque<BlockPos>>> it = active.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, ArrayDeque<BlockPos>> entry = it.next();
			ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
			if (player == null) {
				it.remove();
				continue;
			}
			ArrayDeque<BlockPos> queue = entry.getValue();
			BlockPos target = queue.peekFirst();
			if (target == null) {
				it.remove();
				continue;
			}

			Vec3d playerPos = player.getPos();
			Vec3d goal = new Vec3d(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
			Vec3d to = goal.subtract(playerPos);
			double dist = to.length();
			if (dist <= REACH_THRESHOLD) {
				queue.pollFirst();
				player.setVelocity(Vec3d.ZERO);
				continue;
			}

			Vec3d dir = to.normalize();
			Vec3d vel = dir.multiply(SPEED_BLOCKS_PER_TICK);
			player.setVelocity(vel);
			player.velocityModified = true;
		}
	}
} 