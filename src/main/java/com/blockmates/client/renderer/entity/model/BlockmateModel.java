package com.blockmates.client.renderer.entity.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.blockmates.client.renderer.entity.state.BlockmateRenderState;
import com.blockmates.client.renderer.entity.state.WeaponKind;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

public class BlockmateModel extends EntityModel<BlockmateRenderState> implements ArmedModel<BlockmateRenderState> {

	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(Identifier.fromNamespaceAndPath("blockmates", "blockmate"), "main");

	public static final float BODY_BASE_ROT_X = 0.0872665F;
	public static final float RIGHT_LEG_BASE_ROT_X = -BODY_BASE_ROT_X;
	public static final float LEFT_LEG_BASE_ROT_X = -BODY_BASE_ROT_X;
	public static final float RIGHT_ARM_BASE_ROT_X = 0.785398F - BODY_BASE_ROT_X;
	public static final float LEFT_ARM_BASE_ROT_X = 0.785398F - BODY_BASE_ROT_X;

	private final ModelPart body;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightEye;
	private final ModelPart leftEye;

	public BlockmateModel(ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.rightLeg = this.body.getChild("right_leg");
		this.leftLeg = this.body.getChild("left_leg");
		this.rightArm = this.body.getChild("right_arm");
		this.leftArm = this.body.getChild("left_arm");
		this.rightEye = this.body.getChild("right_eye");
		this.leftEye = this.body.getChild("left_eye");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition body = root.addOrReplaceChild(
				"body",
				CubeListBuilder.create()
						.texOffs(16, 0)
						.addBox(-6.0F, -3.0F, -6.0F, 12.0F, 12.0F, 12.0F),
				PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, BODY_BASE_ROT_X, 0.0F, 0.0F)
		);

		body.addOrReplaceChild(
				"right_leg",
				CubeListBuilder.create()
						.texOffs(16, 24)
						.addBox(-1.5F, 1.0F, -3.5F, 5.0F, 6.0F, 6.0F),
				PartPose.offsetAndRotation(-4.0F, 4.0F, 0.5F, -RIGHT_LEG_BASE_ROT_X, 0.0F, 0.0F)
		);

		body.addOrReplaceChild(
				"left_leg",
				CubeListBuilder.create()
						.texOffs(42, 24)
						.addBox(-3.5F, 1.0F, -3.5F, 5.0F, 6.0F, 6.0F),
				PartPose.offsetAndRotation(4.0F, 4.0F, 0.5F, -LEFT_LEG_BASE_ROT_X, 0.0F, 0.0F)
		);

		body.addOrReplaceChild(
				"right_arm",
				CubeListBuilder.create()
						.texOffs(0, 12)
						.addBox(-2.0F, 0.0F, -7.0F, 2.0F, 6.0F, 6.0F),
				PartPose.offsetAndRotation(-6.0F, 0.0F, 0.0F, RIGHT_ARM_BASE_ROT_X, 0.0F, 0.0F)
		);

		body.addOrReplaceChild(
				"left_arm",
				CubeListBuilder.create()
						.texOffs(64, 12)
						.addBox(0.0F, 0.0F, -7.0F, 2.0F, 6.0F, 6.0F),
				PartPose.offsetAndRotation(6.0F, 0.0F, 0.0F, LEFT_ARM_BASE_ROT_X, 0.0F, 0.0F)
		);

		body.addOrReplaceChild(
				"right_eye",
				CubeListBuilder.create()
						.texOffs(22, 8)
						.addBox(-1.0F, -0.2F, 1.5F, 2.0F, 3.0F, 1.0F),
				PartPose.offset(-2.0F, 3.0F, -8.0F)
		);

		body.addOrReplaceChild(
				"left_eye",
				CubeListBuilder.create()
						.texOffs(52, 8)
						.addBox(-1.0F, -0.2F, 1.5F, 2.0F, 3.0F, 1.0F),
				PartPose.offset(2.0F, 3.0F, -8.0F)
		);

		return LayerDefinition.create(mesh, 128, 64);
	}

	private static float lerpSmooth(float x, float from, float to) {
		return Mth.lerp(smoothStep(x), from, to);
	}

	/**
	 * Posturas y golpes propios de cada arma, herramienta y escudo (según WeaponKind de cada mano).
	 */
	private void applyHeldItemPoses(BlockmateRenderState s) {
		WeaponKind main = s.mainKind;
		float t = s.ageInTicks;

		// Escudo en la mano izquierda: guardia al frente, más alta si está peleando, y empujón al bloquear un golpe
		if (s.offKind == WeaponKind.SHIELD) {
			float push = s.blockTicks > 0 ? s.blockTicks / 10.0F : 0.0F;
			this.leftArm.xRot = -0.35F - (s.aggressive ? 0.3F : 0.0F) - push * 0.25F;
			this.leftArm.yRot = -0.4F;
			this.leftArm.zRot = 0.1F;
			this.leftArm.z -= push * 3.0F;
			this.body.xRot -= push * 0.1F;
			this.body.zRot += Mth.sin(t * 3.0F) * 0.03F * push;
		}

		// Postura de reposo según lo que lleva en la mano principal
		boolean melee = main == WeaponKind.SWORD || main == WeaponKind.AXE || main == WeaponKind.MACE
				|| main == WeaponKind.SPEAR || main == WeaponKind.TRIDENT;
		if (melee && s.aggressive && s.swingAnimation <= 0.0F) {
			// Listo para el combate: el arma al frente, con un vaivén sutil
			this.rightArm.xRot -= 0.4F + Mth.sin(t * 0.3F) * 0.05F;
			this.body.xRot += 0.05F;
		}

		if (main == WeaponKind.BOW) {
			// Arco: el brazo derecho lo sostiene al frente; si pelea, el izquierdo tensa la cuerda en ciclos de 24 ticks
			this.rightArm.xRot = -0.9F;
			if (s.offKind != WeaponKind.SHIELD) {
				float c = (t % 24.0F) / 24.0F;
				float pull = s.aggressive ? smoothStep(Math.min(1.0F, c / 0.8F)) : 0.0F;
				float release = s.aggressive && c > 0.9F ? (c - 0.9F) * 10.0F : 0.0F;
				this.leftArm.xRot = -0.95F;
				this.leftArm.yRot = 0.45F;
				this.leftArm.z += pull * 3.0F - release * 2.0F;
				this.body.xRot -= pull * 0.05F;
				this.body.xRot -= release * 0.1F;
			}
		} else if (main == WeaponKind.CROSSBOW) {
			// Ballesta: se apoya con las dos manos y retrocede un poco en cada disparo
			float c = (t % 30.0F) / 30.0F;
			float recoil = s.aggressive && c > 0.9F ? (c - 0.9F) * 10.0F : 0.0F;
			this.rightArm.xRot = -0.75F - recoil * 0.15F;
			if (s.offKind != WeaponKind.SHIELD) {
				this.leftArm.xRot = -0.8F;
				this.leftArm.yRot = 0.6F;
			}
			this.body.xRot -= recoil * 0.12F;
		}

		if (s.swingAnimation > 0.0F) {
			applySwing(s, main, s.swingAnimation);
		}
	}

	/** Golpe de arriba abajo en tres tiempos: preparación, impacto y recuperación. */
	private void overheadSwing(float p, float windEnd, float slamEnd, float raise, float slamTo, float lean, boolean twoHanded) {
		float arm;
		float body;
		if (p < windEnd) {
			arm = lerpSmooth(p / windEnd, 0.0F, raise);
			body = -0.12F * smoothStep(p / windEnd);
		} else if (p < slamEnd) {
			arm = lerpSmooth((p - windEnd) / (slamEnd - windEnd), raise, slamTo);
			body = lean * smoothStep((p - windEnd) / (slamEnd - windEnd));
		} else {
			arm = lerpSmooth((p - slamEnd) / (1.0F - slamEnd), slamTo, 0.0F);
			body = lean * (1.0F - smoothStep((p - slamEnd) / (1.0F - slamEnd)));
		}
		this.rightArm.xRot += arm;
		if (twoHanded && this.leftArm.xRot > -0.2F) {
			this.leftArm.xRot += arm * 0.6F;
		}
		this.body.xRot += body;
	}

	private void applySwing(BlockmateRenderState s, WeaponKind kind, float p) {
		switch (kind) {
			case SWORD -> {
				// Tajo diagonal: el brazo se alza hacia fuera y barre de lado a lado girando el cuerpo
				float arm, out, yaw;
				if (p < 0.25F) {
					float w = smoothStep(p / 0.25F);
					arm = -1.7F * w;
					out = 0.7F * w;
					yaw = 0.5F * w;
				} else if (p < 0.5F) {
					float sl = (p - 0.25F) / 0.25F;
					arm = lerpSmooth(sl, -1.7F, 0.5F);
					out = lerpSmooth(sl, 0.7F, -0.6F);
					yaw = lerpSmooth(sl, 0.5F, -0.7F);
				} else {
					float r = (p - 0.5F) / 0.5F;
					arm = lerpSmooth(r, 0.5F, 0.0F);
					out = lerpSmooth(r, -0.6F, 0.0F);
					yaw = lerpSmooth(r, -0.7F, 0.0F);
				}
				this.rightArm.xRot += arm;
				this.rightArm.zRot += out;
				this.body.yRot += yaw;
				this.body.xRot += 0.1F * envelope((p - 0.2F) / 0.4F);
			}
			case AXE -> overheadSwing(p, 0.4F, 0.55F, -2.3F, 0.9F, 0.4F, true);
			case PICKAXE -> overheadSwing(p, 0.35F, 0.5F, -2.1F, 0.8F, 0.3F, true);
			case MACE -> {
				// Mazo: preparación larga y muy alta, impacto brusco con temblor posterior
				overheadSwing(p, 0.55F, 0.66F, -2.7F, 1.0F, 0.55F, true);
				this.body.zRot += Mth.sin(p * 60.0F) * 0.05F * envelope((p - 0.66F) / 0.2F);
			}
			case SHOVEL -> {
				// Pala: se agacha a hundirla y se endereza levantando la carga
				float arm, lean;
				if (p < 0.4F) {
					float d = smoothStep(p / 0.4F);
					arm = 0.5F * d;
					lean = 0.35F * d;
				} else {
					float u = (p - 0.4F) / 0.6F;
					arm = lerpSmooth(u, 0.5F, 0.0F) - envelope(u) * 1.2F;
					lean = lerpSmooth(u, 0.35F, 0.0F);
				}
				this.rightArm.xRot += arm;
				if (this.leftArm.xRot > -0.2F) {
					this.leftArm.xRot += arm * 0.6F;
				}
				this.body.xRot += lean;
			}
			case HOE -> {
				// Azada: la alza al frente y tira de ella hacia sí inclinando el cuerpo
				float arm, lean;
				if (p < 0.35F) {
					float w = smoothStep(p / 0.35F);
					arm = -1.1F * w;
					lean = 0.1F * w;
				} else if (p < 0.7F) {
					float pl = (p - 0.35F) / 0.35F;
					arm = lerpSmooth(pl, -1.1F, 0.9F);
					lean = lerpSmooth(pl, 0.1F, 0.4F);
				} else {
					float r = (p - 0.7F) / 0.3F;
					arm = lerpSmooth(r, 0.9F, 0.0F);
					lean = lerpSmooth(r, 0.4F, 0.0F);
				}
				this.rightArm.xRot += arm;
				if (this.leftArm.xRot > -0.2F) {
					this.leftArm.xRot += arm * 0.6F;
				}
				this.body.xRot += lean;
			}
			case SPEAR, TRIDENT -> {
				// Estocada: retrocede un poco y lanza el brazo hacia delante (el tridente, más alto)
				float high = kind == WeaponKind.TRIDENT ? -0.6F : 0.0F;
				float back, forward, yaw;
				if (p < 0.35F) {
					float w = smoothStep(p / 0.35F);
					back = 3.0F * w;
					forward = 0.0F;
					yaw = 0.3F * w;
				} else if (p < 0.55F) {
					float th = (p - 0.35F) / 0.2F;
					back = lerpSmooth(th, 3.0F, -4.0F);
					forward = th;
					yaw = lerpSmooth(th, 0.3F, -0.2F);
				} else {
					float r = (p - 0.55F) / 0.45F;
					back = lerpSmooth(r, -4.0F, 0.0F);
					forward = 1.0F - smoothStep(r);
					yaw = lerpSmooth(r, -0.2F, 0.0F);
				}
				this.rightArm.z += back;
				this.rightArm.xRot += high * smoothStep(Math.min(1.0F, p / 0.35F)) * (1.0F - smoothStep(Math.max(0.0F, (p - 0.55F) / 0.45F))) - 0.9F * forward;
				this.body.yRot += yaw;
				this.body.xRot += 0.2F * forward;
			}
			default -> {
				// Sin arma o con arco/ballesta cuerpo a cuerpo: puñetazo
				float arm, forward;
				if (p < 0.3F) {
					float w = smoothStep(p / 0.3F);
					arm = -0.4F * w;
					forward = 1.5F * w;
				} else if (p < 0.5F) {
					float th = (p - 0.3F) / 0.2F;
					arm = lerpSmooth(th, -0.4F, -0.9F);
					forward = lerpSmooth(th, 1.5F, -3.5F);
				} else {
					float r = (p - 0.5F) / 0.5F;
					arm = lerpSmooth(r, -0.9F, 0.0F);
					forward = lerpSmooth(r, -3.5F, 0.0F);
				}
				this.rightArm.xRot += arm;
				this.rightArm.z += forward;
				this.body.xRot += 0.15F * envelope((p - 0.2F) / 0.5F);
			}
		}
	}
	private static float smoothStep(float x) {
		float v = Mth.clamp(x, 0.0F, 1.0F);
		return v * v * (3.0F - 2.0F * v);
	}

	/** Curva suave 0 -> 1 -> 0 para entrar y salir de una acción sin saltos bruscos. */
	private static float envelope(float progress) {
		return Mth.sin(Mth.clamp(progress, 0.0F, 1.0F) * (float) Math.PI);
	}

	@Override
	public void setupAnim(BlockmateRenderState state) {
		this.resetPose();
		this.pose(state);
		if (!state.isFrozenStatue) {
			this.applyProceduralMotion(state);
		}
		// Siempre lo último: ninguna pose ni suma de animaciones puede despegar los brazos
		anchorArm(this.rightArm, -1.0F);
		anchorArm(this.leftArm, 1.0F);
	}

	private void applyProceduralMotion(BlockmateRenderState state) {
		float weight = switch (state.type) {
			case SLIME -> 1.6F;
			case STONE, IRON, COPPER, DIAMOND, NETHERITE, OBSIDIAN -> 0.6F;
			default -> 1.0F;
		};

		this.rightArm.xRot += state.motionArms;
		this.leftArm.xRot += state.motionArms;
		if (state.clinging || state.isSitting) {
			return;
		}

		// El cuerpo se inclina con la inercia; las piernas lo compensan para que los pies sigan en el suelo
		this.body.xRot += state.motionPitch;
		this.body.zRot += state.motionRoll * weight;
		this.rightLeg.xRot -= state.motionPitch;
		this.leftLeg.xRot -= state.motionPitch;
		this.rightLeg.zRot -= state.motionRoll * weight;
		this.leftLeg.zRot -= state.motionRoll * weight;

		// Aplastamiento y estirón: conserva el volumen y mantiene los pies apoyados (11 px bajo el pivote)
		float squash = state.motionSquash * weight;
		this.body.yScale *= 1.0F + squash;
		this.body.xScale *= 1.0F - squash * 0.5F;
		this.body.zScale *= 1.0F - squash * 0.5F;
		this.body.y -= 11.0F * squash;
	}

	/**
	 * Mantiene el brazo pegado al costado. Limita los ángulos que lo separarían, lo mete hacia el cuerpo
	 * lo que su cara interior se haya abierto (queda oculto dentro del cubo) y, si se levanta mucho,
	 * baja el hombro para que no flote por encima.
	 *
	 * @param outward -1 para el brazo derecho (lado -X), 1 para el izquierdo
	 */
	private static void anchorArm(ModelPart arm, float outward) {
		arm.xRot = Mth.clamp(arm.xRot, -1.9F, 1.45F);
		arm.yRot = Mth.clamp(arm.yRot, -0.2F, 0.2F);
		arm.zRot = Mth.clamp(arm.zRot, -0.22F, 0.22F);
		arm.z = Mth.clamp(arm.z, -2.5F, 2.5F);

		float sinX = Mth.sin(arm.xRot), cosX = Mth.cos(arm.xRot);
		float sinY = Mth.sin(arm.yRot);
		float sinZ = Mth.sin(arm.zRot), cosZ = Mth.cos(arm.zRot);
		float gap = 0.0F;
		for (float y = 0.0F; y <= 6.0F; y += 6.0F) {
			for (float z = -7.0F; z <= -1.0F; z += 6.0F) {
				float rotatedY = y * cosX - z * sinX;
				float rotatedZ = y * sinX + z * cosX;
				float x = rotatedZ * sinY * cosZ - rotatedY * sinZ;
				gap = Math.max(gap, x * outward);
			}
		}
		arm.x -= outward * gap;

		float centerY = arm.y + 3.0F * cosX + 4.0F * sinX;
		if (centerY < -1.0F) {
			arm.y += -1.0F - centerY;
		}
	}

	private void poseCarried(BlockmateRenderState state, float t, float breathe, float sway) {
		boolean shoulder = state.carrySlot >= 2;
		// El brazo "interior" es el que queda hacia el cuello del jugador
		ModelPart inner = state.carrySlot == 3 ? this.rightArm : this.leftArm;
		ModelPart outer = state.carrySlot == 3 ? this.leftArm : this.rightArm;
		float speed = Mth.clamp(state.flightSpeed / 1.2F, 0.0F, 1.0F);
		float walk = state.ownerWalkAmount;
		float pos = state.ownerWalkPos * 0.6662F;

		this.body.y = (shoulder ? 16.0F : 13.0F) + breathe * 0.15F;

		if (state.carryFlight == 1) {
			// Elytra: aplastado contra el viento, agarrado con fuerza y las piernas ondeando atrás
			float flutter = Mth.sin(t * 1.3F) * (0.05F + 0.15F * speed);
			this.body.xRot += 0.35F + speed * 0.55F;
			this.body.zRot += Mth.sin(t * 0.9F) * 0.05F * speed;
			this.rightArm.xRot = 1.35F;
			this.leftArm.xRot = 1.35F;
			this.rightLeg.xRot = 0.7F + speed * 0.6F + flutter;
			this.leftLeg.xRot = 0.7F + speed * 0.6F - flutter;
			if (speed > 0.6F) {
				this.rightEye.yScale = Math.min(this.rightEye.yScale, 0.45F);
				this.leftEye.yScale = Math.min(this.leftEye.yScale, 0.45F);
			}
		} else if (state.carryFlight == 2) {
			// Vuelo creativo: disfruta el paseo, flota, patalea y levanta los brazos como volando él
			this.body.y += Mth.sin(t * 0.12F) * 0.8F - 0.6F;
			this.body.xRot += 0.08F + speed * 0.45F;
			this.body.zRot += Mth.sin(t * 0.07F) * 0.08F;
			float kick = Mth.sin(t * 0.25F) * 0.4F;
			this.rightLeg.xRot = 0.35F + kick;
			this.leftLeg.xRot = 0.35F - kick;
			this.rightArm.xRot = -0.9F - speed * 0.6F + sway * 0.15F;
			this.leftArm.xRot = -0.9F - speed * 0.6F - sway * 0.15F;
			if (shoulder) {
				inner.xRot = 1.2F;
			}
		} else if (state.ownerAirborne) {
			// Salto o caída: el cuerpo se despega un poco y los brazos se levantan; al caer, manotea
			boolean falling = state.ownerVertical < -0.35F;
			float flail = falling ? Mth.sin(t * 1.6F) * 0.5F : 0.0F;
			this.body.y -= falling ? 1.5F : 0.8F;
			this.rightArm.xRot = -1.1F + flail;
			this.leftArm.xRot = -1.1F - flail;
			this.rightLeg.xRot = -0.8F - flail * 0.4F;
			this.leftLeg.xRot = -0.8F + flail * 0.4F;
			if (shoulder) {
				inner.xRot = 1.2F;
			}
		} else if (shoulder) {
			// Sentado en el hombro: balancea los pies, se sujeta con un brazo y de vez en cuando saluda
			float kick = Mth.sin(t * 0.1F) * 0.18F;
			this.rightLeg.xRot = -1.2F + kick;
			this.leftLeg.xRot = -1.2F - kick;
			inner.xRot = 1.1F;
			outer.xRot += breathe * 0.05F - 0.1F;
			this.body.zRot += Mth.sin(pos) * 0.1F * walk;
			this.body.xRot += 0.08F * walk;
			this.body.yRot += Mth.sin(t * 0.025F + state.seed) * 0.2F;
			float wave = (t + state.seed * 53.0F) % 240.0F;
			if (wave < 50.0F && walk < 0.1F) {
				float e = envelope(wave / 50.0F);
				outer.xRot -= e * 2.2F;
				outer.zRot += Mth.sin(t * 1.1F) * 0.2F * e;
			}
		} else {
			// En la cabeza: abrazado con las piernas colgando; rebota con cada paso y se echa atrás al correr
			float step = Mth.sin(pos);
			this.body.y -= Math.abs(Mth.cos(pos)) * walk * 1.0F;
			this.body.zRot += step * 0.07F * walk;
			this.body.xRot += 0.08F - Math.max(0.0F, walk - 0.7F) * 0.6F;
			this.body.yRot += Mth.sin(t * 0.03F + state.seed) * 0.25F * (1.0F - walk);
			this.rightArm.xRot = 1.35F + sway * 0.04F;
			this.leftArm.xRot = 1.35F - sway * 0.04F;
			this.rightLeg.xRot = -0.5F + sway * 0.05F + step * 0.35F * walk;
			this.leftLeg.xRot = -0.5F - sway * 0.05F - step * 0.35F * walk;
		}

		if (state.happyTicks > 0) {
			this.body.zRot += Mth.sin(t * 1.4F) * 0.1F * (state.happyTicks / 40.0F);
		}
	}

	private void pose(BlockmateRenderState state) {

		float t = state.ageInTicks;
		float phase = t + state.seed * 37.0F;

		// Parpadeo: cada ~5 segundos, desfasado entre Blockmates; cerrados del todo si duerme
		float eyeScale = state.sleepy ? 0.1F : (phase % 100.0F < 4.0F ? 0.15F : 1.0F);
		this.rightEye.yScale = eyeScale;
		this.leftEye.yScale = eyeScale;

		// Los materiales pesados se mueven con menos rebote
		float weight = switch (state.type) {
			case STONE, IRON, COPPER, DIAMOND, NETHERITE, OBSIDIAN -> 0.6F;
			default -> 1.0F;
		};

		// Estatua de cobre completamente congelada
		if (state.isFrozenStatue) {
			this.rightArm.xRot = RIGHT_ARM_BASE_ROT_X * 0.4F;
			this.leftArm.xRot = LEFT_ARM_BASE_ROT_X * 0.4F;
			this.rightLeg.xRot = 0.0F;
			this.leftLeg.xRot = 0.0F;
			this.body.xRot = 0.0F;
			return;
		}

		// Mirada: el cuerpo gira un poco hacia donde mira
		float lookYaw = Mth.clamp(state.yRot, -30.0F, 30.0F) * Mth.DEG_TO_RAD * 0.3F;
		this.body.yRot += lookYaw;
		// Las piernas son hijas del cuerpo: se contrarresta el giro para que los pies no se tuerzan al mirar
		this.rightLeg.yRot -= lookYaw * 0.8F;
		this.leftLeg.yRot -= lookYaw * 0.8F;
		this.body.xRot += Mth.clamp(state.xRot, -25.0F, 25.0F) * Mth.DEG_TO_RAD * 0.3F;

		float breathe = Mth.sin(t * (state.sleepy ? 0.04F : 0.08F));
		float sway = Mth.sin(t * 0.07F);

		// Cargado por el jugador (cabeza u hombro): postura propia según lo que esté haciendo quien lo lleva
		if (state.clinging) {
			poseCarried(state, t, breathe, sway);
			return;
		}

		boolean shield = state.leftHandItemStack != null && state.leftHandItemStack.is(net.minecraft.world.item.Items.SHIELD);
		boolean ranged = state.rightHandItemStack != null
				&& (state.rightHandItemStack.is(net.minecraft.world.item.Items.BOW) || state.rightHandItemStack.is(net.minecraft.world.item.Items.CROSSBOW));
		boolean handsFree = (state.rightHandItemStack == null || state.rightHandItemStack.isEmpty())
				&& (state.leftHandItemStack == null || state.leftHandItemStack.isEmpty());

		float amount = Math.min(state.walkAnimationSpeed * 1.4F, 1.0F);
		boolean idle = amount < 0.05F && state.swingAnimation <= 0.0F && !state.airborne && !state.isInWater;

		if (state.isSitting) {
			// Sentado: cuerpo bajo, piernas al frente y respiración lenta
			this.body.y = 16.0F + breathe * 0.2F;
			this.body.xRot += 0.05F;
			this.rightLeg.xRot = -1.2F;
			this.leftLeg.xRot = -1.2F;
			this.rightArm.xRot += breathe * 0.03F - 0.2F;
			this.leftArm.xRot += -breathe * 0.03F - 0.2F;

			if (state.sleepy) {
				// Dormita de noche: la cabeza cae y respira muy despacio
				this.body.xRot += 0.28F + breathe * 0.03F;
				this.body.y += 0.6F;
			} else if (idle) {
				// Acciones de reposo sentado: rascarse la cabeza o balancearse
				float window = 420.0F;
				int slot = (int) Math.floor(phase / window);
				float local = phase - slot * window;
				int pick = Math.floorMod(slot * 31 + state.seed * 17, 4);
				if (pick == 1 && local >= 100.0F && local < 170.0F) {
					float p = (local - 100.0F) / 70.0F;
					float e = envelope(p);
					this.rightArm.xRot -= e * 2.6F;
					this.rightArm.zRot += Mth.sin(p * 30.0F) * 0.2F * e;
					this.body.zRot += e * 0.1F;
				} else if (pick == 2 && local >= 100.0F && local < 220.0F) {
					float p = (local - 100.0F) / 120.0F;
					this.body.zRot += Mth.sin(p * (float) Math.PI * 3.0F) * 0.12F * envelope(p);
					this.body.yRot += Mth.sin(p * (float) Math.PI * 3.0F) * 0.08F * envelope(p);
				}
			}
		} else {
			float pos = state.walkAnimationPos * 0.55F;
			float run = amount > 0.7F ? 1.3F : 1.0F;

			// Reposo: respiración y balanceo suave de brazos
			this.body.y += breathe * 0.2F * (1.0F - amount);
			this.rightArm.zRot += sway * 0.04F * (1.0F - amount);
			this.leftArm.zRot -= sway * 0.04F * (1.0F - amount);

			// Caminar / correr: pasos alternos, pequeño rebote y balanceo del cuerpo
			float step = Mth.cos(pos);
			this.body.y -= Math.abs(step) * amount * 1.2F * weight * run;
			this.body.zRot += Mth.sin(pos) * 0.05F * amount * weight;
			this.body.xRot += 0.08F * amount * run;
			this.rightLeg.xRot += step * 0.6F * amount * run;
			this.leftLeg.xRot -= step * 0.6F * amount * run;
			this.rightArm.xRot -= step * 0.45F * amount * run;
			this.leftArm.xRot += step * 0.45F * amount * run;

			// Acciones de reposo de pie: mirar alrededor, estirarse, saludar, saltitos y menearse
			if (idle && state.happyTicks <= 0 && state.celebrateTicks <= 0 && handsFree) {
				float window = 420.0F;
				int slot = (int) Math.floor(phase / window);
				float local = phase - slot * window;
				int pick = Math.floorMod(slot * 31 + state.seed * 17, 7);
				float start = 100.0F;
				switch (pick) {
					case 2 -> {
						if (local >= start && local < start + 90.0F) {
							float p = (local - start) / 90.0F;
							this.body.yRot += Mth.sin(p * (float) Math.PI * 2.0F) * 0.8F;
						}
					}
					case 3 -> {
						if (local >= start && local < start + 70.0F) {
							float e = envelope((local - start) / 70.0F);
							this.rightArm.xRot -= e * 3.3F;
							this.leftArm.xRot -= e * 3.3F;
							this.rightArm.zRot += e * 0.5F;
							this.leftArm.zRot -= e * 0.5F;
							this.body.xRot -= e * 0.35F;
							this.body.y -= e * 0.5F;
						}
					}
					case 4 -> {
						if (local >= start && local < start + 60.0F) {
							float p = (local - start) / 60.0F;
							float e = envelope(p);
							this.rightArm.xRot -= e * 2.9F;
							this.rightArm.zRot += e * 0.3F + Mth.sin(p * 20.0F) * 0.4F * e;
							this.body.zRot += Mth.sin(p * (float) Math.PI * 2.0F) * 0.03F;
						}
					}
					case 5 -> {
						if (local >= start && local < start + 40.0F) {
							float p = (local - start) / 40.0F;
							float h = Math.abs(Mth.sin(p * (float) Math.PI * 2.0F));
							this.body.y -= h * 3.0F * weight;
							this.rightArm.xRot -= h * 0.8F;
							this.leftArm.xRot -= h * 0.8F;
							this.rightLeg.xRot -= h * 0.6F;
							this.leftLeg.xRot -= h * 0.6F;
						}
					}
					case 6 -> {
						if (local >= start && local < start + 40.0F) {
							float e = envelope((local - start) / 40.0F);
							this.body.zRot += Mth.sin(t * 1.8F) * 0.18F * e;
							this.rightArm.zRot += Mth.sin(t * 1.8F + 1.0F) * 0.3F * e;
							this.leftArm.zRot -= Mth.sin(t * 1.8F + 1.0F) * 0.3F * e;
						}
					}
					default -> {
					}
				}
			}

			applyHeldItemPoses(state);

			// En el aire: brazos abiertos y piernas recogidas
			if (state.airborne) {
				this.rightArm.xRot -= 0.5F;
				this.leftArm.xRot -= 0.5F;
				this.rightArm.zRot += 0.6F;
				this.leftArm.zRot -= 0.6F;
				this.rightLeg.xRot -= 0.3F;
				this.leftLeg.xRot -= 0.3F;
			}

			// Nadando: chapotea con brazos y piernas
			if (state.isInWater) {
				this.body.y += 1.0F;
				this.rightArm.xRot += Mth.sin(t * 0.4F) * 0.6F;
				this.leftArm.xRot -= Mth.sin(t * 0.4F) * 0.6F;
				this.rightLeg.xRot += Mth.sin(t * 0.5F) * 0.4F;
				this.leftLeg.xRot -= Mth.sin(t * 0.5F) * 0.4F;
			}
		}

		// Alegría (comida, domesticar, silbato): saltitos con los brazos arriba
		if (state.happyTicks > 0) {
			float p = 1.0F - state.happyTicks / 40.0F;
			float fade = 1.0F - p * 0.5F;
			float h = Math.abs(Mth.sin(p * (float) Math.PI * 4.0F));
			this.body.y -= h * 3.2F * fade * weight;
			this.rightArm.xRot -= (1.0F + h) * 1.1F * fade;
			this.leftArm.xRot -= (1.0F + h) * 1.1F * fade;
			this.rightArm.zRot += Mth.sin(t * 2.0F) * 0.3F * fade;
			this.leftArm.zRot -= Mth.sin(t * 2.0F) * 0.3F * fade;
			this.rightLeg.xRot -= h * 0.5F;
			this.leftLeg.xRot -= h * 0.5F;
		}

		// Celebración al subir de nivel: giro completo
		if (state.celebrateTicks > 0) {
			float q = 1.0F - state.celebrateTicks / 36.0F;
			this.body.yRot += q * q * (3.0F - 2.0F * q) * (float) (Math.PI * 2.0D);
		}

		// Poca vida: encogido y temblando
		if (state.lowHealth) {
			this.body.xRot += 0.2F;
			this.body.y += 0.8F;
			this.body.zRot += Mth.sin(t * 3.1F) * 0.03F;
			this.rightArm.xRot += 0.3F;
			this.leftArm.xRot += 0.3F;
		}

		// Daño recibido: sacudida rápida
		if (state.hasRedOverlay) {
			this.body.zRot += Mth.sin(t * 2.0F) * 0.12F;
			this.body.xRot -= 0.25F;
		}

		// Personalidad de cada material
		switch (state.type) {
			case SLIME -> {
				// Gelatina: se aplasta y estira al respirar y al saltar
				float squash = Mth.sin(t * 0.15F) * 0.04F + Math.abs(Mth.cos(state.walkAnimationPos * 0.6662F)) * 0.08F * amount;
				this.body.xScale = 1.0F + squash;
				this.body.zScale = 1.0F + squash;
				this.body.yScale = 1.0F - squash * 1.5F;
			}
			case GLOWSTONE -> this.body.y += Mth.sin(t * 0.1F) * 0.8F - 0.5F;
			case SCULK -> {
				float pulse = 1.0F + Mth.sin(t * 0.05F) * 0.015F;
				this.body.xScale = pulse;
				this.body.yScale = pulse;
				this.body.zScale = pulse;
			}
			default -> {
			}
		}
	}
	/**
	 * Coloca el PoseStack sobre la cabeza del cuerpo (donde va la flor).
	 */
	public void translateToHead(PoseStack poseStack) {
		this.root().translateAndRotate(poseStack);
		this.body.translateAndRotate(poseStack);
		poseStack.translate(0.0F, -3.0F / 16.0F, 0.0F);
	}

	/**
	 * Coloca el PoseStack sobre la espalda del cuerpo (donde va la mochila).
	 */
	public void translateToBack(PoseStack poseStack) {
		this.root().translateAndRotate(poseStack);
		this.body.translateAndRotate(poseStack);
		poseStack.translate(0.0F, 3.0F / 16.0F, 6.0F / 16.0F + 0.12F);
	}

	@Override
	public void translateToHand(BlockmateRenderState state, HumanoidArm arm, PoseStack poseStack) {
		this.root().translateAndRotate(poseStack);
		this.body.translateAndRotate(poseStack);
		if (arm == HumanoidArm.LEFT) {
			this.leftArm.translateAndRotate(poseStack);
			poseStack.translate(0.0625D, 0.125D, -0.25D);
		} else {
			this.rightArm.translateAndRotate(poseStack);
			poseStack.translate(-0.0625D, 0.125D, -0.25D);
		}
	}
}
