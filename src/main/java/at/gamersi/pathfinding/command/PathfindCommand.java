package at.gamersi.pathfinding.command;

import at.gamersi.pathfinding.api.PathfindingApi;
import at.gamersi.pathfinding.core.Path;
import at.gamersi.pathfinding.core.PathOptions;
import at.gamersi.pathfinding.network.RunPathPayload;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public final class PathfindCommand {
	public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access) {
		dispatcher.register(CommandManager.literal("pf")
				.requires(src -> src.hasPermissionLevel(2))
				.then(CommandManager.argument("start", BlockPosArgumentType.blockPos())
						.then(CommandManager.argument("goal", BlockPosArgumentType.blockPos())
								.executes(ctx -> run(ctx.getSource(), BlockPosArgumentType.getBlockPos(ctx, "start"), BlockPosArgumentType.getBlockPos(ctx, "goal"))))));
	}

	private static int run(ServerCommandSource source, BlockPos start, BlockPos goal) {
		ServerWorld world = source.getWorld();
		ServerPlayerEntity player = source.getPlayer();
		if (player == null) {
			source.sendError(Text.literal("Player required"));
			return 0;
		}
		long t0 = System.nanoTime();
		var result = PathfindingApi.find(world, start, goal, PathOptions.builder().allowFlying(true).allowDiagonal(true).maxRange(512).maxNodes(100000).build());
		long dt = (System.nanoTime() - t0) / 1_000_000L;
		if (result.isEmpty()) {
			source.sendFeedback(() -> Text.literal("No path found (" + dt + " ms)"), false);
			return 0;
		}
		Path path = result.get();
		ServerPlayNetworking.send(player, new RunPathPayload(path.positions(), true));
		source.sendFeedback(() -> Text.literal("Client following path: " + path.length() + " nodes (" + dt + " ms)"), false);
		return path.length();
	}
} 