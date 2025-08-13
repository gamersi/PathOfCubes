package at.gamersi.pathfinding.core;

import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.*;

public final class AStarPathfinder {
	private static final int COST_ORTHOGONAL = 10;
	private static final int COST_DIAGONAL = 14;

	public static Optional<Path> findPath(ServerWorld world, BlockPos start, BlockPos goal, PathOptions options) {
		if (start.equals(goal)) return Optional.of(new Path(List.of(start)));
		if (start.getSquaredDistance(goal) > (long) options.maxRange * (long) options.maxRange) return Optional.empty();

		PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingInt(n -> n.fCost));
		Map<BlockPos, Node> all = new HashMap<>();
		Set<BlockPos> closed = new HashSet<>();

		Node startNode = new Node(start, null, 0, heuristic(start, goal));
		open.add(startNode);
		all.put(start, startNode);

		int expanded = 0;
		while (!open.isEmpty()) {
			Node current = open.poll();
			if (!closed.add(current.pos)) continue;

			if (current.pos.equals(goal)) {
				return Optional.of(reconstruct(current));
			}

			if (++expanded > options.maxNodes) return Optional.empty();

			for (Neighbor neighbor : neighbors(world, current.pos, options)) {
				if (closed.contains(neighbor.pos)) continue;

				int tentativeG = current.gCost + neighbor.cost;
				Node existing = all.get(neighbor.pos);
				if (existing == null || tentativeG < existing.gCost) {
					Node next = new Node(neighbor.pos, current, tentativeG, heuristic(neighbor.pos, goal));
					all.put(neighbor.pos, next);
					open.add(next);
				}
			}
		}
		return Optional.empty();
	}

	private static int heuristic(BlockPos a, BlockPos b) {
		int dx = Math.abs(a.getX() - b.getX());
		int dy = Math.abs(a.getY() - b.getY());
		int dz = Math.abs(a.getZ() - b.getZ());
		int minXY = Math.min(dx, dz);
		int rem = Math.abs(dx - dz);
		int base = minXY * COST_DIAGONAL + rem * COST_ORTHOGONAL;
		return base + dy * COST_ORTHOGONAL;
	}

	private record Neighbor(BlockPos pos, int cost) {}

	private static List<Neighbor> neighbors(ServerWorld world, BlockPos pos, PathOptions options) {
		List<Neighbor> list = new ArrayList<>(options.allowDiagonal ? 26 : 6);

		if (options.allowFlying) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					for (int dz = -1; dz <= 1; dz++) {
						if (dx == 0 && dy == 0 && dz == 0) continue;
						if (!options.allowDiagonal && (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > 1)) continue;
						BlockPos next = pos.add(dx, dy, dz);
						if (!isFreeSpace(world, next)) continue;
						int cost = (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) == 1) ? COST_ORTHOGONAL : COST_DIAGONAL;
						list.add(new Neighbor(next, cost));
					}
				}
			}
			return list;
		}

		// Walking: stay on ground, step up 1 block, avoid head collisions
		for (Direction dir : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
			BlockPos forward = pos.offset(dir);
			if (isWalkable(world, forward)) {
				list.add(new Neighbor(forward, COST_ORTHOGONAL));
			} else {
				BlockPos up = forward.up();
				if (isWalkable(world, up) && isFreeSpace(world, forward.up())) {
					list.add(new Neighbor(up, COST_DIAGONAL));
				}
			}
		}
		// Step down if possible
		BlockPos down = pos.down();
		if (isWalkable(world, down)) list.add(new Neighbor(down, COST_ORTHOGONAL));

		return list;
	}

	private static boolean isFreeSpace(ServerWorld world, BlockPos pos) {
		return isAirLike(world, pos) && isAirLike(world, pos.up());
	}

	private static boolean isWalkable(ServerWorld world, BlockPos feet) {
		if (!isAirLike(world, feet) || !isAirLike(world, feet.up())) return false;
		BlockPos below = feet.down();
		return !isAirLike(world, below) && !isDangerous(world, feet) && !isDangerous(world, feet.up()) && !isDangerous(world, feet.down());
	}

	private static boolean isAirLike(ServerWorld world, BlockPos pos) {
		BlockState state = world.getBlockState(pos);
		return state.isAir() || state.getCollisionShape(world, pos).isEmpty();
	}

	private static boolean isDangerous(ServerWorld world, BlockPos pos) {
		BlockState state = world.getBlockState(pos);
		return state.getFluidState().isIn(net.minecraft.registry.tag.FluidTags.LAVA);
	}

	private static Path reconstruct(Node node) {
		List<BlockPos> reversed = new ArrayList<>();
		Node cur = node;
		while (cur != null) {
			reversed.add(cur.pos);
			cur = cur.parent;
		}
		Collections.reverse(reversed);
		return new Path(reversed);
	}

	private static final class Node {
		final BlockPos pos;
		final Node parent;
		final int gCost;
		final int hCost;
		final int fCost;

		Node(BlockPos pos, Node parent, int gCost, int hCost) {
			this.pos = pos;
			this.parent = parent;
			this.gCost = gCost;
			this.hCost = hCost;
			this.fCost = gCost + hCost;
		}
	}
} 