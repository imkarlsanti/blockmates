package com.blockmates.entity.blockmate;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.MenuConstructor;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Función de bloque vanilla que ofrece cada tipo de Blockmate.
 * Todas usan las pantallas del propio juego; el horno guarda su estado en el Blockmate (ver BlockmateFurnace).
 */
public enum BlockmateStation {
	NONE(null, ""),
	CRAFTING(Items.CRAFTING_TABLE, "container.crafting"),
	FURNACE(Items.FURNACE, "container.furnace"),
	ANVIL(Items.ANVIL, "container.repair"),
	ENDER_CHEST(Items.ENDER_CHEST, "container.enderchest"),
	SMITHING(Items.SMITHING_TABLE, "container.upgrade"),
	STONECUTTER(Items.STONECUTTER, "container.stonecutter");

	private final Item icon;
	private final String titleKey;

	BlockmateStation(Item icon, String titleKey) {
		this.icon = icon;
		this.titleKey = titleKey;
	}

	public Item icon() {
		return this.icon;
	}

	public Component title() {
		return Component.translatable(this.titleKey);
	}

	public static BlockmateStation of(BlockmateType type) {
		if (type.isWood()) {
			return CRAFTING;
		}
		return switch (type) {
			case STONE -> FURNACE;
			case IRON -> ANVIL;
			case OBSIDIAN -> ENDER_CHEST;
			case NETHERITE -> SMITHING;
			case DIAMOND -> STONECUTTER;
			default -> NONE;
		};
	}

	/** Abre la pantalla de la estación; no hace nada si el tipo no tiene una. */
	public void open(BlockmateEntity blockmate, ServerPlayer player) {
		// Los menús vanilla exigen un bloque real; aquí "la mesa" es el propio Blockmate, así que basta con seguir cerca
		ContainerLevelAccess access = ContainerLevelAccess.create(blockmate.level(), blockmate.blockPosition());
		MenuConstructor menu = switch (this) {
			case CRAFTING -> (id, inventory, user) -> new CraftingMenu(id, inventory, access) {
				@Override
				public boolean stillValid(Player p) {
					return isNear(blockmate, p);
				}
			};
			case ANVIL -> (id, inventory, user) -> new AnvilMenu(id, inventory, access) {
				@Override
				public boolean stillValid(Player p) {
					return isNear(blockmate, p);
				}
			};
			case SMITHING -> (id, inventory, user) -> new SmithingMenu(id, inventory, access) {
				@Override
				public boolean stillValid(Player p) {
					return isNear(blockmate, p);
				}
			};
			case STONECUTTER -> (id, inventory, user) -> new StonecutterMenu(id, inventory, access) {
				@Override
				public boolean stillValid(Player p) {
					return isNear(blockmate, p);
				}
			};
			case FURNACE -> (id, inventory, user) -> new FurnaceMenu(id, inventory, blockmate.getFurnace(), blockmate.getFurnace().data);
			case ENDER_CHEST -> (id, inventory, user) -> ChestMenu.threeRows(id, inventory, user.getEnderChestInventory());
			default -> null;
		};
		if (menu != null) {
			player.openMenu(new SimpleMenuProvider(menu, title()));
		}
	}

	private static boolean isNear(BlockmateEntity blockmate, Player player) {
		return blockmate.isAlive() && blockmate.distanceToSqr(player) <= 64.0D;
	}
}
