package at.gamersi.pathfinding.core;

import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Path {
	private final List<BlockPos> positions;

	public Path(List<BlockPos> positions) {
		this.positions = Collections.unmodifiableList(new ArrayList<>(positions));
	}

	public List<BlockPos> positions() {
		return positions;
	}

	public int length() {
		return positions.size();
	}

	public BlockPos start() {
		return positions.isEmpty() ? null : positions.getFirst();
	}

	public BlockPos goal() {
		return positions.isEmpty() ? null : positions.getLast();
	}
} 