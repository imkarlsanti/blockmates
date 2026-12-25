package com.blockmates.entity.blockmate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Trabajo según la herramienta que lleve en la mano principal (no necesita un modo propio):
 * pico = minar menas, hacha = talar árboles, azada = cosechar cultivos maduros (y replantarlos), pala = cavar arena, grava y arcilla.
 * Solo trabaja si no está sentado, no está peleando y se mantiene cerca de su dueño (o de su puesto en modo Guardia).
 */
public class BlockmateWorkGoal extends Goal {

	private enum Task { MINE, CHOP, FARM, DIG }

	private static final int HORIZONTAL_RADIUS = 8;
	private static final int VERTICAL_UP = 4;
	private static final int VERTICAL_DOWN = 3;
	/** Distancia máxima al dueño para trabajar en modo Seguir. */
	private static final double FOLLOW_WORK_RANGE_SQR = 12.0D * 12.0D;
	private static final double REACH_SQR = 2.6D * 2.6D;

	private static final List<TagKey<Block>> ORE_TAGS = List.of("coal_ores", "iron_ores", "copper_ores", "gold_ores", "lapis_ores",
			"redstone_ores", "diamond_ores", "emerald_ores").stream()
			.map(name -> TagKey.create(Registries.BLOCK, Identifier.withDefaultNamespace(name))).toList();

	private final BlockmateEntity blockmate;
	private BlockPos target;
	private Path path;
	private int breakTicks;
	private int breakTotal;
	private int cooldown;
	private int stuckTicks;

	public BlockmateWorkGoal(BlockmateEntity blockmate) {
		this.blockmate = blockmate;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	private Task currentTask() {
		ItemStack tool = this.blockmate.getMainHandItem();
		if (tool.isEmpty()) {
			return null;
		}
		if (tool.is(net.minecraft.tags.ItemTags.PICKAXES)) return Task.MINE;
		if (tool.is(net.minecraft.tags.ItemTags.AXES)) return Task.CHOP;
		if (tool.is(net.minecraft.tags.ItemTags.HOES)) return Task.FARM;
		if (tool.is(net.minecraft.tags.ItemTags.SHOVELS)) return Task.DIG;
		return null;
	}

	/** Condiciones generales para estar trabajando (se vuelven a comprobar mientras trabaja). */
	private boolean mayWork() {
		if (!this.blockmate.isTame() || this.blockmate.isMountedOnOwner() || this.blockmate.isFrozenStatue() || this.blockmate.getTarget() != null) {
			return false;
		}
		BlockmateEntity.Mode mode = this.blockmate.getTaskMode();
		if (mode == BlockmateEntity.Mode.SIT) {
			return false;
		}
		if (mode == BlockmateEntity.Mode.FOLLOW) {
			LivingEntity owner = this.blockmate.getOwner();
			return owner != null && owner.level() == this.blockmate.level() && this.blockmate.distanceToSqr(owner) <= FOLLOW_WORK_RANGE_SQR;
		}
		return true;
	}

	@Override
	public boolean canUse() {
		if (this.cooldown > 0) {
			this.cooldown--;
			return false;
		}
		Task task = currentTask();
		if (task == null || !mayWork() || !(this.blockmate.level() instanceof ServerLevel level)) {
			return false;
		}
		if (!findTarget(level, task)) {
			this.cooldown = 60 + this.blockmate.getRandom().nextInt(40);
			return false;
		}
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		return this.target != null && currentTask() != null && mayWork();
	}

	@Override
	public void start() {
		this.breakTicks = 0;
		this.breakTotal = 0;
		this.stuckTicks = 0;
		// Mientras trabaja te sigue de más lejos (no deja la tarea a medias por cada paso que das)
		this.blockmate.setWorking(true);
		if (this.path != null) {
			this.blockmate.getNavigation().moveTo(this.path, 1.0D);
		}
	}

	@Override
	public void stop() {
		if (this.target != null) {
			this.blockmate.level().destroyBlockProgress(this.blockmate.getId(), this.target, -1);
		}
		this.target = null;
		this.path = null;
		this.blockmate.getNavigation().stop();
		this.blockmate.setWorking(false);
	}

	@Override
	public void tick() {
		if (this.target == null || !(this.blockmate.level() instanceof ServerLevel level)) {
			return;
		}
		Task task = currentTask();
		BlockState state = level.getBlockState(this.target);
		if (task == null || !isTargetBlock(task, state, this.target)) {
			this.target = null; // alguien lo rompió o cambió: se busca otro
			return;
		}

		Vec3 center = Vec3.atCenterOf(this.target);
		this.blockmate.getLookControl().setLookAt(center.x, center.y, center.z);

		if (this.blockmate.distanceToSqr(center) > REACH_SQR) {
			// Camina hacia el bloque; si no avanza durante 2 segundos, lo abandona
			if (this.blockmate.getNavigation().isDone()) {
				this.blockmate.getNavigation().moveTo(center.x, center.y, center.z, 1.0D);
			}
			if (++this.stuckTicks > 40) {
				this.cooldown = 80;
				this.target = null;
			}
			return;
		}
		this.stuckTicks = 0;
		this.blockmate.getNavigation().stop();

		ItemStack tool = this.blockmate.getMainHandItem();
		if (this.breakTotal == 0) {
			float hardness = state.getDestroySpeed(level, this.target);
			float speed = Math.max(1.0F, tool.getDestroySpeed(state));
			boolean correct = !state.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(state);
			this.breakTotal = Math.max(10, (int) (hardness * (correct ? 30.0F : 100.0F) / speed * 1.3F));
		}

		this.breakTicks++;
		if (this.breakTicks % 8 == 1) {
			this.blockmate.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
			level.playSound(null, this.target, state.getSoundType().getHitSound(), net.minecraft.sounds.SoundSource.NEUTRAL, 0.6F, 0.9F);
		}
		level.destroyBlockProgress(this.blockmate.getId(), this.target, Math.min(9, this.breakTicks * 10 / this.breakTotal));

		if (this.breakTicks >= this.breakTotal) {
			harvest(level, task, state, tool);
		}
	}

	private void harvest(ServerLevel level, Task task, BlockState state, ItemStack tool) {
		BlockPos pos = this.target;
		// Los objetos van directo a su inventario; lo que no cabe se suelta en el suelo
		List<ItemStack> drops = Block.getDrops(state, level, pos, level.getBlockEntity(pos), this.blockmate, tool);
		level.destroyBlockProgress(this.blockmate.getId(), pos, -1);
		level.destroyBlock(pos, false, this.blockmate);
		if (task == Task.FARM && state.getBlock() instanceof CropBlock crop) {
			level.setBlock(pos, crop.getStateForAge(0), 3);
		}
		for (ItemStack drop : drops) {
			ItemStack remaining = this.blockmate.addToBackpack(drop);
			if (!remaining.isEmpty()) {
				this.blockmate.dropItem(remaining);
			}
		}

		if (!this.blockmate.sparesDurability()) {
			tool.hurtAndBreak(1, this.blockmate, EquipmentSlot.MAINHAND);
		}
		this.blockmate.syncEquipmentToInventory();
		this.blockmate.addXp(2);

		this.target = null;
		this.path = null;
		this.cooldown = 4;
	}

	private boolean findTarget(ServerLevel level, Task task) {
		BlockPos origin = this.blockmate.getTaskMode() == BlockmateEntity.Mode.GUARD && this.blockmate.guardCenterPos != null
				? this.blockmate.guardCenterPos : this.blockmate.blockPosition();
		LivingEntity owner = this.blockmate.getOwner();
		boolean followLimit = this.blockmate.getTaskMode() == BlockmateEntity.Mode.FOLLOW && owner != null;

		List<BlockPos> candidates = new ArrayList<>();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int dx = -HORIZONTAL_RADIUS; dx <= HORIZONTAL_RADIUS; dx++) {
			for (int dz = -HORIZONTAL_RADIUS; dz <= HORIZONTAL_RADIUS; dz++) {
				for (int dy = -VERTICAL_DOWN; dy <= VERTICAL_UP; dy++) {
					cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
					if (followLimit && owner.distanceToSqr(Vec3.atCenterOf(cursor)) > FOLLOW_WORK_RANGE_SQR) {
						continue;
					}
					BlockState state = level.getBlockState(cursor);
					if (!state.isAir() && isTargetBlock(task, state, cursor)) {
						candidates.add(cursor.immutable());
					}
				}
			}
		}
		if (candidates.isEmpty()) {
			return false;
		}

		Vec3 here = this.blockmate.position();
		candidates.sort(Comparator.comparingDouble(pos -> Vec3.atCenterOf(pos).distanceToSqr(here)));
		// Solo se comprueba el camino de los más cercanos (los de bajo tierra suelen ser inalcanzables)
		for (int i = 0; i < Math.min(6, candidates.size()); i++) {
			BlockPos candidate = candidates.get(i);
			Path candidatePath = this.blockmate.getNavigation().createPath(candidate, 1);
			if (candidatePath != null && endsNear(candidatePath, candidate)) {
				this.target = candidate;
				this.path = candidatePath;
				return true;
			}
		}
		return false;
	}

	private static boolean endsNear(Path path, BlockPos block) {
		if (path.getNodeCount() == 0) {
			return false;
		}
		var end = path.getEndNode();
		double dx = end.x + 0.5D - (block.getX() + 0.5D);
		double dy = end.y + 0.5D - (block.getY() + 0.5D);
		double dz = end.z + 0.5D - (block.getZ() + 0.5D);
		return dx * dx + dy * dy + dz * dz <= 2.5D * 2.5D;
	}

	private boolean isTargetBlock(Task task, BlockState state, BlockPos pos) {
		ItemStack tool = this.blockmate.getMainHandItem();
		return switch (task) {
			case MINE -> isOre(state) && tool.isCorrectToolForDrops(state);
			case CHOP -> state.is(BlockTags.LOGS) && hasLeavesNearby(pos);
			case FARM -> (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) || state.is(Blocks.PUMPKIN) || state.is(Blocks.MELON);
			case DIG -> (state.is(Blocks.SAND) || state.is(Blocks.RED_SAND) || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY))
					&& pos.getY() >= this.blockmate.blockPosition().getY();
		};
	}

	private static boolean isOre(BlockState state) {
		if (state.is(Blocks.NETHER_GOLD_ORE) || state.is(Blocks.NETHER_QUARTZ_ORE)) {
			return true;
		}
		for (TagKey<Block> tag : ORE_TAGS) {
			if (state.is(tag)) {
				return true;
			}
		}
		return false;
	}

	/** Solo se talan troncos de árboles (con hojas cerca), no los de construcciones. */
	private boolean hasLeavesNearby(BlockPos pos) {
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				for (int dy = 0; dy <= 6; dy++) {
					cursor.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
					if (this.blockmate.level().getBlockState(cursor).is(BlockTags.LEAVES)) {
						return true;
					}
				}
			}
		}
		return false;
	}
}
