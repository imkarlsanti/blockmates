package com.blockmates.client.renderer.entity.state;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Clase de objeto que sostiene el Blockmate en una mano; cada una tiene su propia animación de uso.
 */
public enum WeaponKind {
	NONE, SWORD, AXE, PICKAXE, SHOVEL, HOE, MACE, SPEAR, TRIDENT, BOW, CROSSBOW, SHIELD;

	public static WeaponKind of(ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return NONE;
		}
		if (stack.is(Items.SHIELD)) return SHIELD;
		if (stack.is(Items.BOW)) return BOW;
		if (stack.is(Items.CROSSBOW)) return CROSSBOW;
		if (stack.is(Items.TRIDENT)) return TRIDENT;
		if (stack.is(Items.MACE)) return MACE;
		if (stack.is(ItemTags.SPEARS)) return SPEAR;
		if (stack.is(ItemTags.SWORDS)) return SWORD;
		if (stack.is(ItemTags.AXES)) return AXE;
		if (stack.is(ItemTags.PICKAXES)) return PICKAXE;
		if (stack.is(ItemTags.SHOVELS)) return SHOVEL;
		if (stack.is(ItemTags.HOES)) return HOE;
		return NONE;
	}

	/** Duración (en ticks) del golpe: las armas pesadas son más lentas. */
	public int swingDuration() {
		return switch (this) {
			case SWORD -> 8;
			case SPEAR -> 12;
			case TRIDENT -> 14;
			case AXE, PICKAXE, SHOVEL -> 12;
			case HOE -> 10;
			case MACE -> 18;
			default -> 8;
		};
	}
}
