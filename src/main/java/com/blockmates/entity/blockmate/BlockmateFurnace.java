package com.blockmates.entity.blockmate;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

import java.util.Optional;

/**
 * El horno del Blockmate de piedra: las mismas tres ranuras (entrada, combustible, salida) y el mismo ritmo
 * que un horno normal, mostrado con la pantalla de horno del juego.
 */
public class BlockmateFurnace extends SimpleContainer {
	private static final int INPUT = 0, FUEL = 1, RESULT = 2;

	private final BlockmateEntity blockmate;
	private int litTime;
	private int litTotal;
	private int cookTime;
	private int cookTotal;

	/** Los cuatro números que la pantalla de horno lee para dibujar la llama y la flecha. */
	public final ContainerData data = new ContainerData() {
		@Override
		public int get(int index) {
			return switch (index) {
				case 0 -> litTime;
				case 1 -> litTotal;
				case 2 -> cookTime;
				case 3 -> cookTotal;
				default -> 0;
			};
		}

		@Override
		public void set(int index, int value) {
			switch (index) {
				case 0 -> litTime = value;
				case 1 -> litTotal = value;
				case 2 -> cookTime = value;
				case 3 -> cookTotal = value;
				default -> {
				}
			}
		}

		@Override
		public int getCount() {
			return 4;
		}
	};

	public BlockmateFurnace(BlockmateEntity blockmate) {
		super(3);
		this.blockmate = blockmate;
	}

	@Override
	public boolean stillValid(Player player) {
		return this.blockmate.isAlive() && this.blockmate.getBlockmateType() == BlockmateType.STONE
				&& this.blockmate.distanceToSqr(player) <= 64.0D;
	}

	public void tick(ServerLevel level) {
		if (this.litTime > 0) {
			this.litTime--;
			if (this.litTime % 10 == 0) {
				level.sendParticles(ParticleTypes.SMOKE, this.blockmate.getX(), this.blockmate.getY() + this.blockmate.getBbHeight(),
						this.blockmate.getZ(), 1, 0.08D, 0.04D, 0.08D, 0.01D);
			}
		}

		ItemStack input = getItem(INPUT);
		var recipe = input.isEmpty() ? Optional.<net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.SmeltingRecipe>>empty()
				: level.recipeAccess().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(input), level);
		ItemStack result = recipe.isPresent() ? recipe.get().value().assemble(new SingleRecipeInput(input)) : ItemStack.EMPTY;
		if (result.isEmpty() || !fits(result)) {
			this.cookTime = 0;
			return;
		}

		this.cookTotal = recipe.get().value().cookingTime();
		if (this.litTime <= 0) {
			ItemStack fuel = getItem(FUEL);
			int burn = burnDuration(level, fuel);
			if (burn <= 0) {
				// Sin combustible el avance retrocede, como en el horno normal
				this.cookTime = Math.max(0, this.cookTime - 2);
				return;
			}
			this.litTime = burn;
			this.litTotal = burn;
			ItemStackTemplate remainder = fuel.getItem().getCraftingRemainder();
			fuel.shrink(1);
			if (fuel.isEmpty() && remainder != null) {
				setItem(FUEL, remainder.create());
			}
			setChanged();
		}

		if (++this.cookTime >= this.cookTotal) {
			this.cookTime = 0;
			if (getItem(RESULT).isEmpty()) {
				setItem(RESULT, result.copy());
			} else {
				getItem(RESULT).grow(result.getCount());
			}
			input.shrink(1);
			setChanged();
			this.blockmate.playSound(SoundEvents.FURNACE_FIRE_CRACKLE, 0.8F, 1.0F);
		}
	}

	private boolean fits(ItemStack result) {
		ItemStack current = getItem(RESULT);
		return current.isEmpty() || (ItemStack.isSameItemSameComponents(current, result)
				&& current.getCount() + result.getCount() <= current.getMaxStackSize());
	}

	private static int burnDuration(ServerLevel level, ItemStack fuel) {
		if (fuel.isEmpty()) {
			return 0;
		}
		LootContext context = new LootContext.Builder(new LootParams.Builder(level).create(LootContextParamSets.EMPTY))
				.create(Optional.empty());
		return ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL, component -> component.burnTime(), context, 0);
	}
}
