package at.gamersi.pathfinding.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

public record RunPathPayload(List<BlockPos> positions, boolean allowFlight) implements CustomPayload {
	public static final CustomPayload.Id<RunPathPayload> ID = new CustomPayload.Id<>(Identifier.of("pathfinding", "run_path"));
	public static final PacketCodec<RegistryByteBuf, RunPathPayload> CODEC = CustomPayload.codecOf(RunPathPayload::write, RunPathPayload::new);

	public RunPathPayload(RegistryByteBuf buf) {
		this(readPositions(buf), buf.readBoolean());
	}

	public void write(RegistryByteBuf buf) {
		buf.writeVarInt(positions.size());
		for (BlockPos pos : positions) {
			buf.writeVarInt(pos.getX());
			buf.writeVarInt(pos.getY());
			buf.writeVarInt(pos.getZ());
		}
		buf.writeBoolean(allowFlight);
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}

	private static List<BlockPos> readPositions(RegistryByteBuf buf) {
		int size = buf.readVarInt();
		List<BlockPos> list = new ArrayList<>(size);
		for (int i = 0; i < size; i++) {
			int x = buf.readVarInt();
			int y = buf.readVarInt();
			int z = buf.readVarInt();
			list.add(new BlockPos(x, y, z));
		}
		return list;
	}
} 