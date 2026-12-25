package com.blockmates.inventory;

import com.blockmates.Blockmates;
import com.blockmates.entity.blockmate.BlockmateEntity;
import com.blockmates.entity.blockmate.BlockmateStation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** El menú de acciones del Blockmate (sin ranuras): cada botón de la pantalla llega aquí, al servidor. */
public class BlockmateActionMenu extends AbstractContainerMenu {
	public static final int STATION = 0, INVENTORY = 1, HEAD = 2, SHOULDER = 3, PACK = 4, DISMOUNT = 5;
	/** Un botón por modo: MODE_BASE + ordinal. */
	public static final int MODE_BASE = 10;

	private final ContainerData data;
	private final BlockmateEntity blockmate;

	// Cliente
	public BlockmateActionMenu(int syncId, Inventory playerInventory) {
		this(syncId, new SimpleContainerData(BlockmateEntity.MENU_DATA_COUNT), null);
	}

	// Servidor
	public BlockmateActionMenu(int syncId, ContainerData data, BlockmateEntity blockmate) {
		super(Blockmates.BLOCKMATE_ACTION_MENU, syncId);
		checkContainerDataCount(data, BlockmateEntity.MENU_DATA_COUNT);
		this.data = data;
		this.blockmate = blockmate;
		this.addDataSlots(data);
	}

	public int getLevel() {
		return this.data.get(0);
	}

	public int getXp() {
		return this.data.get(1);
	}

	public int getXpToNext() {
		return this.data.get(2);
	}

	/** Si está minando, talando, cosechando o cavando ahora mismo. */
	public boolean isWorking() {
		return this.data.get(10) != 0;
	}

	public int getModeId() {
		return this.data.get(3);
	}

	public int getHealth() {
		return this.data.get(4);
	}

	public int getMaxHealth() {
		return this.data.get(5);
	}

	/** Dónde lo llevas ahora (BlockmateEntity.CARRY_NONE si va por su cuenta). */
	public int getCarrySlot() {
		return this.data.get(9);
	}

	public int getBlockmateEntityId() {
		return (this.data.get(7) & 0xFFFF) | (this.data.get(8) << 16);
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (this.blockmate == null || !(player instanceof ServerPlayer serverPlayer) || !stillValid(player)) {
			return false;
		}
		if (id >= MODE_BASE && id < MODE_BASE + BlockmateEntity.Mode.values().length) {
			this.blockmate.chooseTaskMode(BlockmateEntity.Mode.fromId(id - MODE_BASE), player);
			return true;
		}
		// Las demás acciones cierran este menú o abren otro: se devuelve false para no sincronizar uno ya cerrado
		switch (id) {
			case STATION -> BlockmateStation.of(this.blockmate.getBlockmateType()).open(this.blockmate, serverPlayer);
			case INVENTORY -> {
				this.blockmate.syncEquipmentToInventory();
				serverPlayer.openMenu(this.blockmate);
			}
			case HEAD, SHOULDER -> {
				boolean shoulder = id == SHOULDER;
				if (this.blockmate.isMountedOnOwner()) {
					// Ya lo llevas: se cambia de sitio (de la cabeza al hombro o al revés)
					this.blockmate.dismountFromOwner();
				}
				if (this.blockmate.getBlockmateLevel() > 4) {
					player.sendOverlayMessage(Component.translatable("blockmates.msg.too_big"));
				} else if (this.blockmate.mountOnOwner(player, shoulder)) {
					player.sendOverlayMessage(Component.translatable(shoulder ? "blockmates.msg.on_shoulder" : "blockmates.msg.shoulder"));
				} else if (!this.blockmate.isFrozenStatue()) {
					player.sendOverlayMessage(Component.translatable("blockmates.msg.no_room"));
				}
				serverPlayer.closeContainer();
			}
			case DISMOUNT -> {
				serverPlayer.closeContainer();
				if (this.blockmate.isMountedOnOwner()) {
					this.blockmate.dismountFromOwner();
					player.sendOverlayMessage(Component.translatable("blockmates.msg.dismounted"));
				}
			}
			case PACK -> {
				serverPlayer.closeContainer();
				this.blockmate.packToItem(player);
				player.sendOverlayMessage(Component.translatable("blockmates.msg.packed"));
			}
			default -> {
			}
		}
		return false;
	}

	@Override
	public boolean stillValid(Player player) {
		return this.blockmate == null || (this.blockmate.isAlive() && this.blockmate.distanceToSqr(player) <= 64.0D);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}
}
