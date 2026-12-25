package com.blockmates.client.renderer.entity.layer;

import com.blockmates.client.BlockmateCarried;
import com.mojang.blaze3d.vertex.PoseStack;
import com.blockmates.client.renderer.entity.BlockmateRenderer;
import com.blockmates.client.renderer.entity.model.BlockmateModel;
import com.blockmates.client.renderer.entity.state.BlockmateRenderState;
import com.blockmates.entity.blockmate.BlockmateEntity;
import com.blockmates.entity.blockmate.BlockmateType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * Dibuja al Blockmate agarrado a la cabeza de su dueño como un accesorio puesto. Al ser una capa del jugador,
 * también aparece en el muñeco de la pantalla de inventario y en tercera persona.
 */
public class BlockmateWornLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

	private final BlockmateModel model;
	private final ItemModelResolver itemModelResolver;

	public BlockmateWornLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityRendererProvider.Context context) {
		super(parent);
		this.model = new BlockmateModel(context.bakeLayer(BlockmateModel.LAYER_LOCATION));
		this.itemModelResolver = context.getItemModelResolver();
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight, AvatarRenderState state, float yRot, float xRot) {
		if (state.isInvisible) {
			return;
		}
		// Por dueño, no por posición: el Blockmate del cliente va un poco por detrás cuando corres, saltas o vuelas
		List<BlockmateEntity> worn = BlockmateCarried.on(state.id);
		for (BlockmateEntity blockmate : worn) {
			if (!blockmate.isRemoved() && blockmate.isMountedOnOwner()) {
				submitWorn(blockmate, poseStack, collector, packedLight, state);
			}
		}
	}

	private void submitWorn(BlockmateEntity blockmate, PoseStack poseStack, SubmitNodeCollector collector, int packedLight, AvatarRenderState state) {
		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		BlockmateRenderState blockmateState = new BlockmateRenderState();
		blockmateState.ageInTicks = blockmate.tickCount + partial;
		blockmateState.x = blockmate.getX();
		blockmateState.z = blockmate.getZ();
		BlockmateRenderer.extractBlockmateState(blockmate, blockmateState, this.itemModelResolver, partial);
		blockmateState.clinging = true;
		blockmateState.lightCoords = packedLight;

		float scale = (float) blockmate.getScale();
		int slot = blockmate.getCarrySlot();
		if (slot != BlockmateEntity.CARRY_HEAD) {
			// En el hombro mira hacia donde miras tú (en la cabeza ya gira con ella)
			blockmateState.yRot = state.yRot;
			blockmateState.xRot = state.xRot;
		}

		poseStack.pushPose();
		if (slot == BlockmateEntity.CARRY_HEAD) {
			this.getParentModel().head.translateAndRotate(poseStack);
			// La coronilla está 8 px (0,5) por encima del pivote; los pies del Blockmate, a 1,5 de su origen
			poseStack.translate(0.0F, -0.5F - 1.5F * scale + 0.02F, 0.0F);
		} else {
			// Más pequeño en el hombro para no tapar la cabeza; va con el torso, no con el brazo, y un poco hacia fuera
			// para que la mano con la que se agarra quede apoyada en el lado de tu cabeza y no dentro de ella
			scale *= 0.6F;
			this.getParentModel().body.translateAndRotate(poseStack);
			float side = slot == BlockmateEntity.CARRY_RIGHT_SHOULDER ? -1.0F : 1.0F;
			poseStack.translate(side * 7.5F / 16.0F, -1.55F * scale, 0.0F);
		}
		poseStack.scale(scale, scale, scale);

		this.model.setupAnim(blockmateState);
		Identifier texture = blockmateState.type == BlockmateType.COPPER
				? blockmateState.type.getTexture(blockmateState.oxidationLevel)
				: blockmateState.type.getTexture();
		renderColoredCutoutModel(this.model, texture, poseStack, collector, packedLight, blockmateState, BlockmateRenderer.wetTint(blockmateState), 1);
		BlockmateAccessoryLayer.submitAccessories(this.model, blockmateState, poseStack, collector, packedLight);
		poseStack.popPose();
	}
}
