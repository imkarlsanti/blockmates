package com.blockmates.inventory;

import com.blockmates.Blockmates;
import com.blockmates.entity.blockmate.BlockmateEntity;
import com.blockmates.entity.blockmate.BlockmateStation;
import net.minecraft.network.chat.Component;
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

public class BlockmateMenu extends AbstractContainerMenu {

	/** Los botones de modo usan los ids BUTTON_MODE_BASE + ordinal del modo. */
	public static final int BUTTON_MODE_BASE = 10;
	/** Icono de la estación (mesa, yunque, cofre de Ender...) en la caja del modelo. */
	public static final int BUTTON_STATION = 3;

	private final Container container;
	private final ContainerData data;
	private final BlockmateEntity blockmate;

	// Client-side constructor
	public BlockmateMenu(int syncId, Inventory playerInventory) {
		this(syncId, playerInventory, new SimpleContainer(11), new SimpleContainerData(9), null);
	}

	// Server-side constructor
	public BlockmateMenu(int syncId, Inventory playerInventory, Container container, ContainerData data, BlockmateEntity blockmate) {
		super(Blockmates.BLOCKMATE_MENU, syncId);
		checkContainerSize(container, 11);
		checkContainerDataCount(data, 9);
		this.container = container;
		this.data = data;
		this.blockmate = blockmate;

		container.startOpen(playerInventory.player);
		this.addDataSlots(data);

		// Slots 0 y 1: un arma, herramienta o escudo cada una (a la izquierda, como la silla y la armadura del caballo)
		this.addSlot(new EquipmentSlot(container, 0, 8, 18));
		this.addSlot(new EquipmentSlot(container, 1, 8, 36));

		// Slots 2-10: inventario 3x3 siempre disponible, centrado en el panel de la derecha
		for (int row = 0; row < 3; ++row) {
			for (int col = 0; col < 3; ++col) {
				this.addSlot(new Slot(container, 2 + col + row * 3, 98 + col * 18, 18 + row * 18));
			}
		}
		// Player Inventory (3 rows x 9 cols)
		for (int row = 0; row < 3; ++row) {
			for (int col = 0; col < 9; ++col) {
				this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
			}
		}

		// Player Hotbar (9 cols)
		for (int col = 0; col < 9; ++col) {
			this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
		}
	}

	/**
	 * Ranura para un arma, herramienta o escudo (uno solo por ranura).
	 */
	public static class EquipmentSlot extends Slot {
		public EquipmentSlot(Container container, int index, int x, int y) {
			super(container, index, x, y);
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

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (this.blockmate == null) {
			return false;
		}

		if (id == BUTTON_STATION) {
			if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
				BlockmateStation.of(this.blockmate.getBlockmateType()).open(this.blockmate, serverPlayer);
			}
			// false: este menú ya se cerró al abrir el otro, no hay que sincronizarlo
			return false;
		}

		if (id == 0) {
			this.blockmate.cycleTaskMode(player);
			return true;
		} else if (id >= BUTTON_MODE_BASE && id < BUTTON_MODE_BASE + BlockmateEntity.Mode.values().length) {
			// Un botón por cada modo (Sentado / Seguir / Guardia / Vagar)
			this.blockmate.chooseTaskMode(BlockmateEntity.Mode.fromId(id - BUTTON_MODE_BASE), player);
			return true;
		} else if (id == 1) {
			this.blockmate.packToItem(player);
			if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
				sp.closeContainer();
			}
			return true;
		} else if (id == 2) {
			if (this.blockmate.getBlockmateLevel() <= 4) {
				this.blockmate.mountOnOwner(player, false);
				player.sendOverlayMessage(Component.translatable("blockmates.msg.shoulder"));
				if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
					sp.closeContainer();
				}
				return true;
			} else {
				player.sendOverlayMessage(Component.translatable("blockmates.msg.too_big"));
				return false;
			}
		}

		return false;
	}

	@Override
	public boolean stillValid(Player player) {
		return this.container.stillValid(player);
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
				if (!this.moveItemStackTo(current, 0, 11, false)) {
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
