package com.blockmates.client;

import com.blockmates.client.anim.BlockmateAnimator;
import com.blockmates.entity.blockmate.BlockmateEntity;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Qué Blockmates lleva encima cada jugador, según el dueño y no según dónde está el Blockmate en el mundo:
 * cuando corres, saltas o vuelas el Blockmate del cliente va un poco por detrás (se actualiza por ticks), y buscarlo
 * alrededor del jugador lo perdía y dejaba de dibujarse. Se rehace en cada tick del cliente.
 */
public final class BlockmateCarried {
	private static final Int2ObjectOpenHashMap<List<BlockmateEntity>> BY_CARRIER = new Int2ObjectOpenHashMap<>();
	private static ClientLevel lastLevel;
	private static int cleanupTicks;

	private BlockmateCarried() {
	}

	/** Los Blockmates que lleva encima la entidad con ese id (cabeza primero, luego hombros). */
	public static List<BlockmateEntity> on(int carrierId) {
		List<BlockmateEntity> list = BY_CARRIER.get(carrierId);
		return list == null ? Collections.emptyList() : list;
	}

	public static void tick(ClientLevel level) {
		if (level != lastLevel) {
			// Otro mundo u otra dimensión: las animaciones de antes ya no sirven
			lastLevel = level;
			BY_CARRIER.clear();
			BlockmateAnimator.forgetAll();
		}
		BY_CARRIER.clear();
		if (level == null) {
			return;
		}
		for (Entity entity : level.entitiesForRendering()) {
			if (entity instanceof BlockmateEntity blockmate && !blockmate.isRemoved() && blockmate.isMountedOnOwner()) {
				Entity owner = blockmate.getOwner();
				if (owner != null) {
					BY_CARRIER.computeIfAbsent(owner.getId(), id -> new ArrayList<>(3)).add(blockmate);
				}
			}
		}
		for (List<BlockmateEntity> list : BY_CARRIER.values()) {
			list.sort((a, b) -> Integer.compare(a.getCarrySlot(), b.getCarrySlot()));
		}
		// Cada 5 segundos olvida las animaciones de los Blockmates que ya no están
		if (++cleanupTicks >= 100) {
			cleanupTicks = 0;
			BlockmateAnimator.retain(id -> level.getEntity(id) instanceof BlockmateEntity);
		}
	}
}
