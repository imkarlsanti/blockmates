package com.blockmates.network;

import com.blockmates.entity.blockmate.BlockmateEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * La tecla del menú (B por defecto): pide al servidor abrir el menú de acciones de un Blockmate propio. El cliente
 * manda el que tiene en la mira (o -1) y el servidor lo comprueba; si no vale, elige el que va cargado o el más cercano.
 */
public record OpenBlockmateMenuPayload(int entityId) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<OpenBlockmateMenuPayload> TYPE =
			new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("blockmates", "open_menu"));
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenBlockmateMenuPayload> CODEC =
			StreamCodec.composite(ByteBufCodecs.VAR_INT, OpenBlockmateMenuPayload::entityId, OpenBlockmateMenuPayload::new);

	/** Hasta dónde llega la tecla (bloques). */
	private static final double RANGE = 8.0D;

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** En el hilo del servidor. */
	public static void handle(OpenBlockmateMenuPayload payload, ServerPlayer player) {
		BlockmateEntity target = pick(payload.entityId(), player);
		if (target == null) {
			player.sendOverlayMessage(Component.translatable("blockmates.msg.none_nearby"));
			return;
		}
		target.openActionMenu(player);
	}

	@Nullable
	private static BlockmateEntity pick(int requestedId, ServerPlayer player) {
		Entity requested = requestedId >= 0 ? player.level().getEntity(requestedId) : null;
		if (requested instanceof BlockmateEntity blockmate && usable(blockmate, player)) {
			return blockmate;
		}
		var own = player.level().getEntitiesOfClass(BlockmateEntity.class, player.getBoundingBox().inflate(RANGE),
				blockmate -> usable(blockmate, player));
		// Primero el que va cargado (la cabeza antes que los hombros); si no, el más cercano
		return own.stream()
				.min(Comparator.<BlockmateEntity>comparingInt(b -> b.isMountedOnOwner() ? b.getCarrySlot() : 10)
						.thenComparingDouble(b -> b.distanceToSqr(player)))
				.orElse(null);
	}

	private static boolean usable(BlockmateEntity blockmate, ServerPlayer player) {
		return blockmate.isAlive() && blockmate.isOwnedBy(player) && blockmate.distanceToSqr(player) <= RANGE * RANGE;
	}
}
