package at.gamersi.pathfinding.core;

public final class PathOptions {
	public final boolean allowFlying;
	public final boolean allowDiagonal;
	public final int maxRange;
	public final int maxNodes;

	private PathOptions(boolean allowFlying, boolean allowDiagonal, int maxRange, int maxNodes) {
		this.allowFlying = allowFlying;
		this.allowDiagonal = allowDiagonal;
		this.maxRange = maxRange;
		this.maxNodes = maxNodes;
	}

	public static Builder builder() {
		return new Builder();
	}

	public static PathOptions defaults() {
		return builder().build();
	}

	public static final class Builder {
		private boolean allowFlying = true;
		private boolean allowDiagonal = false;
		private int maxRange = 128;
		private int maxNodes = 20000;

		public Builder allowFlying(boolean value) {
			this.allowFlying = value;
			return this;
		}

		public Builder allowDiagonal(boolean value) {
			this.allowDiagonal = value;
			return this;
		}

		public Builder maxRange(int value) {
			this.maxRange = value;
			return this;
		}

		public Builder maxNodes(int value) {
			this.maxNodes = value;
			return this;
		}

		public PathOptions build() {
			return new PathOptions(allowFlying, allowDiagonal, maxRange, maxNodes);
		}
	}
} 