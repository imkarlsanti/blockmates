package com.blockmates.inventory;

import com.blockmates.Blockmates;
import com.blockmates.entity.blockmate.BlockmateEntity;
import com.blockmates.entity.blockmate.BlockmateStation;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * La pantalla del Blockmate: su equipo (2 ranuras), su inventario (3x3) y el del jugador, más los botones de la
 * columna izquierda (modos y acciones), que llegan aquí al servidor con clickMenuButton.
 */
public class BlockmateMenu extends AbstractContainerMenu {
	public static final int STATION = 0, HEAD = 2, SHOULDER = 3, PACK = 4, DISMOUNT = 5;
	/** Un botón por modo: MODE_BASE + ordinal. */
	public static final int MODE_BASE = 10;

	// Posiciones (en la pantalla) de las ranuras: el equipo a la izquierda del modelo y su inventario a la derecha
	public static final int EQUIPMENT_X = 8, EQUIPMENT_Y = 39;
	public static final int STORAGE_X = 116, STORAGE_Y = 39;
	public static final int PLAYER_INVENTORY_Y = 108;

	private final Container container;
	private final ContainerData data;
	private final BlockmateEntity blockmate;

	// Client-side constructor
	public BlockmateMenu(int syncId, Inventory playerInventory) {
		this(syncId, playerInventory, new SimpleContainer(11), new SimpleContainerData(BlockmateEntity.MENU_DATA_COUNT), null);
	}

	// Server-side constructor
	public BlockmateMenu(int syncId, Inventory playerInventory, Container container, ContainerData data, BlockmateEntity blockmate) {
		super(Blockmates.BLOCKMATE_MENU, syncId);
		checkContainerSize(container, 11);
		checkContainerDataCount(data, BlockmateEntity.MENU_DATA_COUNT);
		this.container = container;
		this.data = data;
		this.blockmate = blockmate;

		container.startOpen(playerInventory.player);
		this.addDataSlots(data);

		// Slots 0 y 1: un arma o herramienta (arriba) y otra o un escudo (abajo), a la izquierda del modelo.
		// En el servidor, cada cambio pasa al momento a sus manos: si muere o se guarda el mundo con la pantalla
		// abierta, no se duplica ni se pierde lo que acabas de poner o quitar.
		Runnable toHands = blockmate == null ? null : blockmate::syncInventoryToEquipment;
		this.addSlot(new EquipmentSlot(container, 0, EQUIPMENT_X, EQUIPMENT_Y, toHands));
		this.addSlot(new EquipmentSlot(container, 1, EQUIPMENT_X, EQUIPMENT_Y + 18, toHands));

		// Slots 2-10: su inventario 3x3, siempre disponible, a la derecha del modelo
		for (int row = 0; row < 3; ++row) {
			for (int col = 0; col < 3; ++col) {
				this.addSlot(new Slot(container, 2 + col + row * 3, STORAGE_X + col * 18, STORAGE_Y + row * 18));
			}
		}
		// Inventario del jugador (3 filas de 9) y su barra rápida
		for (int row = 0; row < 3; ++row) {
			for (int col = 0; col < 9; ++col) {
				this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, PLAYER_INVENTORY_Y + row * 18));
			}
		}
		for (int col = 0; col < 9; ++col) {
			this.addSlot(new Slot(playerInventory, col, 8 + col * 18, PLAYER_INVENTORY_Y + 58));
		}
	}

	/**
	 * Ranura para un arma, herramienta o escudo (uno solo por ranura). Vacía muestra la silueta de vanilla.
	 */
	public static class EquipmentSlot extends Slot {
		private static final Identifier EMPTY_MAIN = Identifier.withDefaultNamespace("container/slot/sword");
		private static final Identifier EMPTY_OFF = Identifier.withDefaultNamespace("container/slot/shield");

		private final Runnable onChange;

		public EquipmentSlot(Container container, int index, int x, int y, Runnable onChange) {
			super(container, index, x, y);
			this.onChange = onChange;
		}

		@Override
		public void setChanged() {
			super.setChanged();
			if (this.onChange != null) {
				this.onChange.run();
			}
		}

		@Override
		public Identifier getNoItemIcon() {
			return this.getContainerSlot() == 0 ? EMPTY_MAIN : EMPTY_OFF;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return isEquipable(stack);
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}
	}

	public static boolean isEquipable(ItemStack stack) {
		return stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES)
				|| stack.is(ItemTags.SPEARS) || stack.is(Items.MACE)
				|| stack.is(Items.TRIDENT) || stack.is(Items.BOW) || stack.is(Items.CROSSBOW) || stack.is(Items.SHIELD);
	}

	/** Id de la entidad (dos datos de 16 bits) para que el cliente pueda dibujar su modelo en la GUI. */
	public int getBlockmateEntityId() {
		return (this.data.get(7) & 0xFFFF) | (this.data.get(8) << 16);
	}

	public BlockmateEntity getBlockmate() {
		return blockmate;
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

	public int getModeId() {
		return this.data.get(3);
	}

	public int getHealth() {
		return this.data.get(4);
	}

	public int getMaxHealth() {
		return this.data.get(5);
	}

	public boolean hasChest() {
		return this.data.get(6) == 1;
	}

	/** Dónde lo llevas ahora (BlockmateEntity.CARRY_NONE si va por su cuenta). */
	public int getCarrySlot() {
		return this.data.get(9);
	}

	/** Si está minando, talando, cosechando o cavando ahora mismo. */
	public boolean isWorking() {
		return this.data.get(10) != 0;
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
		// Las demás acciones cierran esta pantalla o abren otra: se devuelve false para no sincronizar una ya cerrada
		switch (id) {
			case STATION -> BlockmateStation.of(this.blockmate.getBlockmateType()).open(this.blockmate, serverPlayer);
			case HEAD, SHOULDER -> {
				boolean shoulder = id == SHOULDER;
				// Primero se cierra: así su equipo vuelve a sus manos antes de subirlo
				serverPlayer.closeContainer();
				if (this.blockmate.getBlockmateLevel() > 4) {
					player.sendOverlayMessage(Component.translatable("blockmates.msg.too_big"));
				} else if (this.blockmate.isFrozenStatue()) {
					player.sendOverlayMessage(Component.translatable("blockmates.msg.statue_heavy"));
				} else {
					// Si ya lo llevas, se cambia de sitio; si el nuevo no está libre, vuelve a donde iba
					int previous = this.blockmate.getCarrySlot();
					if (previous != BlockmateEntity.CARRY_NONE) {
						this.blockmate.dismountFromOwner();
					}
					if (this.blockmate.mountOnOwner(player, shoulder)) {
						player.sendOverlayMessage(Component.translatable(shoulder ? "blockmates.msg.on_shoulder" : "blockmates.msg.shoulder"));
					} else {
						if (previous != BlockmateEntity.CARRY_NONE) {
							this.blockmate.mountOnOwner(player, previous != BlockmateEntity.CARRY_HEAD);
						}
						player.sendOverlayMessage(Component.translatable("blockmates.msg.no_room"));
					}
				}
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
				if (this.blockmate.isAlive()) {
					this.blockmate.packToItem(player);
					player.sendOverlayMessage(Component.translatable("blockmates.msg.packed"));
				}
			}
			default -> {
			}
		}
		return false;
	}

	@Override
	public boolean stillValid(Player player) {
		// Se cierra si el Blockmate muere, se empaqueta o te alejas más de 8 bloques
		return this.container.stillValid(player) && (this.blockmate == null || (this.blockmate.isAlive()
				&& this.blockmate.level() == player.level() && this.blockmate.distanceToSqr(player) <= 64.0D));
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		ItemStack itemstack = ItemStack.EMPTY;
		Slot slot = this.slots.get(index);

		if (slot != null && slot.hasItem()) {
			ItemStack current = slot.getItem();
			itemstack = current.copy();

			if (index < 11) {
				if (!this.moveItemStackTo(current, 11, 47, true)) {
					return ItemStack.EMPTY;
				}
			} else {
				// Desde tu inventario: un escudo va a la mano secundaria (donde bloquea), un arma o herramienta a la
				// principal; lo demás (o si esa mano está ocupada) a su inventario
				boolean moved = false;
				if (current.is(Items.SHIELD)) {
					moved = this.moveItemStackTo(current, 1, 2, false);
				} else if (isEquipable(current)) {
					moved = this.moveItemStackTo(current, 0, 1, false);
				}
				if (!moved && !this.moveItemStackTo(current, 2, 11, false)) {
					return ItemStack.EMPTY;
				}
			}

			if (current.isEmpty()) {
				slot.setByPlayer(ItemStack.EMPTY);
			} else {
				slot.setChanged();
			}

			if (current.getCount() == itemstack.getCount()) {
				return ItemStack.EMPTY;
			}

			slot.onTake(player, current);
		}

		return itemstack;
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		this.container.stopOpen(player);
		if (this.blockmate != null) {
			this.blockmate.syncInventoryToEquipment();
		}
	}
}
