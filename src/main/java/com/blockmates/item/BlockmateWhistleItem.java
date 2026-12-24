package com.blockmates.item;

import com.blockmates.Blockmates;
import com.blockmates.entity.blockmate.BlockmateEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class BlockmateWhistleItem extends Item {

	public BlockmateWhistleItem(Properties properties) {
		super(properties);
	}

	/**
	 * Silbato sobre tu Blockmate (nivel 4 o menos): en la mano principal lo sube a tu cabeza, en la secundaria a un hombro.
	 * Shift + clic derecho lo empaqueta como ítem.
	 */
	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		if (!(target instanceof BlockmateEntity blockmate) || !blockmate.isOwnedBy(player)) {
			return InteractionResult.PASS;
		}
		if (!player.level().isClientSide()) {
			if (player.isShiftKeyDown()) {
				blockmate.packToItem(player);
				player.sendOverlayMessage(Component.translatable("blockmates.msg.packed"));
			} else if (blockmate.getBlockmateLevel() <= 4) {
				boolean shoulder = hand == InteractionHand.OFF_HAND;
				if (blockmate.mountOnOwner(player, shoulder)) {
					player.sendOverlayMessage(Component.translatable(shoulder ? "blockmates.msg.on_shoulder" : "blockmates.msg.shoulder"));
				} else if (!blockmate.isFrozenStatue()) {
					player.sendOverlayMessage(Component.translatable("blockmates.msg.no_room"));
				}
			} else {
				player.sendOverlayMessage(Component.translatable("blockmates.msg.too_big"));
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);

		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				Blockmates.BLOCKMATE_WHISTLE_SOUND,
				SoundSource.PLAYERS,
				1.0F,
				1.0F
		);

		if (!level.isClientSide()) {
			AABB searchBox = player.getBoundingBox().inflate(32.0D);
			List<BlockmateEntity> blockmates = level.getEntitiesOfClass(BlockmateEntity.class, searchBox, b -> b.isOwnedBy(player));

			if (blockmates.isEmpty()) {
				player.sendOverlayMessage(Component.translatable("blockmates.msg.whistle_none"));
			} else {
				for (BlockmateEntity blockmate : blockmates) {
					if (player.isShiftKeyDown()) {
						blockmate.cycleTaskMode(player);
					} else {
						blockmate.setOrderedToSit(false);
						blockmate.setTaskMode(BlockmateEntity.Mode.FOLLOW);
						blockmate.teleportTo(player.getX() + (level.getRandom().nextDouble() - 0.5D) * 2.0D, player.getY(), player.getZ() + (level.getRandom().nextDouble() - 0.5D) * 2.0D);
						if (level instanceof ServerLevel serverLevel) {
							serverLevel.broadcastEntityEvent(blockmate, BlockmateEntity.EVENT_HAPPY);
							serverLevel.sendParticles(ParticleTypes.PORTAL, blockmate.getX(), blockmate.getY() + 0.5D, blockmate.getZ(), 20, 0.3D, 0.3D, 0.3D, 0.1D);
						}
					}
				}
				player.sendOverlayMessage(Component.translatable("blockmates.msg.whistle_called", blockmates.size()));
			}
		}

		return InteractionResult.SUCCESS;
	}
}
