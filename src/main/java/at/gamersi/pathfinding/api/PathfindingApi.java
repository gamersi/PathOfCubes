package at.gamersi.pathfinding.api;

import at.gamersi.pathfinding.core.AStarPathfinder;
import at.gamersi.pathfinding.core.Path;
import at.gamersi.pathfinding.core.PathOptions;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;

public final class PathfindingApi {
	private PathfindingApi() {}

	public static Optional<Path> find(ServerWorld world, BlockPos start, BlockPos goal, PathOptions options) {
		return AStarPathfinder.findPath(world, start, goal, options);
	}

	public static Optional<Path> find(ServerWorld world, BlockPos start, BlockPos goal) {
		return find(world, start, goal, PathOptions.defaults());
	}
} 