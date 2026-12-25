package com.blockmates.client.renderer.entity.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.blockmates.client.anim.BlockmatePose;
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
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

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
		this.resetPose();
		this.rightLegRestLow = legLowest(this.rightLeg, -1.5F, 3.5F);
		this.leftLegRestLow = legLowest(this.leftLeg, -3.5F, 1.5F);
	}

	/** Lo más bajo de cada pierna en la pose de reposo: así se apoyan en el suelo. */
	private final float rightLegRestLow;
	private final float leftLegRestLow;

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
			this.leftArm.xRot = -0.35F - (s.aggressive ? 0.3F : 0.0F) - push * 0.25F + keep(this.leftArm.xRot, LEFT_ARM_BASE_ROT_X);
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
			this.rightArm.xRot = -0.9F + keep(this.rightArm.xRot, RIGHT_ARM_BASE_ROT_X);
			if (s.offKind != WeaponKind.SHIELD) {
				float c = (t % 24.0F) / 24.0F;
				float pull = s.aggressive ? smoothStep(Math.min(1.0F, c / 0.8F)) : 0.0F;
				float release = s.aggressive && c > 0.9F ? (c - 0.9F) * 10.0F : 0.0F;
				this.leftArm.xRot = -0.95F + keep(this.leftArm.xRot, LEFT_ARM_BASE_ROT_X);
				this.leftArm.yRot = 0.45F;
				this.leftArm.z += pull * 3.0F - release * 2.0F;
				this.body.xRot -= pull * 0.05F;
				this.body.xRot -= release * 0.1F;
			}
		} else if (main == WeaponKind.CROSSBOW) {
			// Ballesta: se apoya con las dos manos y retrocede un poco en cada disparo
			float c = (t % 30.0F) / 30.0F;
			float recoil = s.aggressive && c > 0.9F ? (c - 0.9F) * 10.0F : 0.0F;
			this.rightArm.xRot = -0.75F - recoil * 0.15F + keep(this.rightArm.xRot, RIGHT_ARM_BASE_ROT_X);
			if (s.offKind != WeaponKind.SHIELD) {
				this.leftArm.xRot = -0.8F + keep(this.leftArm.xRot, LEFT_ARM_BASE_ROT_X);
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
	/** Una parte del movimiento que la animación ya le dio al brazo (para que sujetando algo no se quede rígido). */
	private static float keep(float current, float rest) {
		return (current - rest) * 0.3F;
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
		if (state.isFrozenStatue) {
			// Estatua de cobre: inmóvil del todo
			this.rightArm.xRot = RIGHT_ARM_BASE_ROT_X * 0.4F;
			this.leftArm.xRot = LEFT_ARM_BASE_ROT_X * 0.4F;
			this.rightLeg.xRot = 0.0F;
			this.leftLeg.xRot = 0.0F;
			this.body.xRot = 0.0F;
			return;
		}
		BlockmatePose pose = state.anim;
		applyPose(pose);
		applyLook(state, pose);
		if (!state.clinging) {
			// Cargado no lleva nada en las manos: se agarra a ti
			applyHeldItemPoses(state);
		}
		plantBody(pose.pivotDrop);
		// Sentado, las piernas estiradas delante se aplanan un poco (como patitas apoyadas): así no le tapan la cara
		float flat = 1.0F - 0.45F * pose.sitting;
		this.rightLeg.zScale = flat;
		this.leftLeg.zScale = flat;
		if (!state.clinging) {
			// De pie, ningún pie se mete en el suelo: ni al dar un paso, ni al ladearse, ni al agacharse
			float stand = 1.0F - pose.sitting;
			groundLeg(this.rightLeg, -1.5F, 3.5F, this.rightLegRestLow, stand);
			groundLeg(this.leftLeg, -3.5F, 1.5F, this.leftLegRestLow, stand);
			// Sentado, las piernas estiradas delante descansan en el suelo: ni se hunden ni flotan
			sitLeg(this.rightLeg, -1.5F, 3.5F, pose.sitting);
			sitLeg(this.leftLeg, -3.5F, 1.5F, pose.sitting);
		}
		// Siempre lo último: ninguna pose ni suma de animaciones puede despegar los brazos (salvo el que se agarra)
		anchorArm(this.rightArm, -1.0F, pose.rightArmReach);
		anchorArm(this.leftArm, 1.0F, pose.leftArmReach);
	}

	/** Suma la animación procedural (BlockmateAnimator) a la pose de reposo. */
	private void applyPose(BlockmatePose p) {
		float d = Mth.DEG_TO_RAD;
		this.body.x += p.bodyX;
		this.body.y += p.bodyY;
		this.body.z += p.bodyZ;
		this.body.xRot += p.bodyPitch * d;
		this.body.yRot += (p.bodyYaw + p.spin) * d;
		this.body.zRot += p.bodyRoll * d;
		this.body.xScale *= p.scaleX;
		this.body.yScale *= p.scaleY;
		this.body.zScale *= p.scaleZ;
		limb(this.rightLeg, p.rightLegPitch, p.rightLegYaw, p.rightLegRoll, p.rightLegY, p.rightLegZ);
		limb(this.leftLeg, p.leftLegPitch, p.leftLegYaw, p.leftLegRoll, p.leftLegY, p.leftLegZ);
		limb(this.rightArm, p.rightArmPitch, p.rightArmYaw, p.rightArmRoll, p.rightArmY, p.rightArmZ);
		limb(this.leftArm, p.leftArmPitch, p.leftArmYaw, p.leftArmRoll, p.leftArmY, p.leftArmZ);
	}

	private static void limb(ModelPart part, float pitch, float yaw, float roll, float y, float z) {
		part.xRot += pitch * Mth.DEG_TO_RAD;
		part.yRot += yaw * Mth.DEG_TO_RAD;
		part.zRot += roll * Mth.DEG_TO_RAD;
		part.y += y;
		part.z += z;
	}

	/**
	 * Mirada de este cuadro: el cuerpo (que también es su cabeza) gira un poco hacia donde mira, las piernas lo
	 * compensan para que los pies no se tuerzan y los ojos van más allá. Se toma del estado y no de la animación
	 * para que el muñeco de las pantallas siga al ratón.
	 */
	private void applyLook(BlockmateRenderState state, BlockmatePose p) {
		float w = p.lookWeight;
		float yaw = Mth.clamp(state.yRot, -60.0F, 60.0F);
		float pitch = Mth.clamp(state.xRot, -35.0F, 35.0F);
		float stand = 1.0F - p.sitting;
		float bodyYaw = yaw * 0.28F * w * Mth.DEG_TO_RAD;
		float bodyPitch = pitch * 0.22F * w * (1.0F - 0.5F * p.sitting) * Mth.DEG_TO_RAD;
		this.body.yRot += bodyYaw;
		this.body.xRot += bodyPitch;
		this.rightLeg.yRot -= bodyYaw * 0.8F * stand;
		this.leftLeg.yRot -= bodyYaw * 0.8F * stand;
		this.rightLeg.xRot -= bodyPitch * 0.75F * stand;
		this.leftLeg.xRot -= bodyPitch * 0.75F * stand;

		float eyeX = Mth.clamp(p.eyeX - Mth.clamp(yaw / 40.0F, -1.0F, 1.0F) * 1.1F * w, -1.6F, 1.6F);
		float eyeY = Mth.clamp(p.eyeY + Mth.clamp(pitch / 30.0F, -1.0F, 1.0F) * 0.7F * w, -0.9F, 1.4F);
		this.rightEye.x += eyeX;
		this.leftEye.x += eyeX;
		this.rightEye.y += eyeY;
		this.leftEye.y += eyeY;
		this.rightEye.yScale = p.eyeScale;
		this.leftEye.yScale = p.eyeScale;
	}

	/**
	 * El cuerpo gira y se aplasta alrededor de un punto que está d píxeles bajo su pivote (los pies de pie, la base
	 * sentado o cargado) y no alrededor del pivote: así los pies no resbalan al inclinarse ni se hunde o flota al
	 * aplastarse. Mueve el pivote lo que ese punto se habría movido respecto a la pose de reposo.
	 */
	private void plantBody(float d) {
		float sx = Mth.sin(this.body.xRot), cx = Mth.cos(this.body.xRot);
		float sy = Mth.sin(this.body.yRot), cy = Mth.cos(this.body.yRot);
		float sz = Mth.sin(this.body.zRot), cz = Mth.cos(this.body.zRot);
		float h = d * this.body.yScale;
		// El punto (0, d, 0) del cuerpo tras rotar como ModelPart (Z, luego Y, luego X) y escalar
		float nowX = h * (sx * sy * cz - cx * sz);
		float nowY = h * (sx * sy * sz + cx * cz);
		float nowZ = h * sx * cy;
		this.body.x -= nowX;
		this.body.y += d * Mth.cos(BODY_BASE_ROT_X) - nowY;
		this.body.z += d * Mth.sin(BODY_BASE_ROT_X) - nowZ;
	}

	/**
	 * Mantiene el brazo pegado al costado. Limita los ángulos que lo separarían (con suavidad, para que una animación
	 * que se pasa no se quede "pegada" en el tope), lo mete hacia el cuerpo lo que su cara interior se haya abierto
	 * (queda oculto dentro del cubo) y, si se levanta mucho, baja el hombro para que no flote por encima.
	 *
	 * @param outward -1 para el brazo derecho (lado -X), 1 para el izquierdo
	 * @param reach   0 pegado al costado; 1 libre para abrirse y agarrarse de algo (gira sobre el hombro, sin pegarlo)
	 */
	private static void anchorArm(ModelPart arm, float outward, float reach) {
		arm.xRot = Mth.clamp(arm.xRot, -1.9F, 1.45F);
		arm.yRot = softClamp(arm.yRot, Mth.lerp(reach, 0.2F, 0.7F));
		arm.zRot = softClamp(arm.zRot, Mth.lerp(reach, 0.24F, 2.2F));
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
		arm.x -= outward * gap * (1.0F - reach);

		float centerY = arm.y + 3.0F * cosX + 4.0F * sinX;
		if (centerY < -1.0F) {
			arm.y += -1.0F - centerY;
		}
	}

	private final Matrix4f legMatrix = new Matrix4f();
	private final Quaternionf legRotation = new Quaternionf();
	private final Vector3f legCorner = new Vector3f();

	/** El punto más bajo de una pierna en el espacio del modelo (24 es el suelo), con el cuerpo y la pierna como están. */
	private float legLowest(ModelPart leg, float x0, float x1) {
		Matrix4f m = this.legMatrix.identity();
		transform(m, this.body);
		transform(m, leg);
		float low = -Float.MAX_VALUE;
		for (int i = 0; i < 8; i++) {
			m.transformPosition((i & 1) == 0 ? x0 : x1, (i & 2) == 0 ? 1.0F : 7.0F, (i & 4) == 0 ? -3.5F : 2.5F, this.legCorner);
			low = Math.max(low, this.legCorner.y);
		}
		return low;
	}

	/** Lo mismo que ModelPart.translateAndRotate, en píxeles. */
	private void transform(Matrix4f m, ModelPart part) {
		m.translate(part.x, part.y, part.z);
		if (part.xRot != 0.0F || part.yRot != 0.0F || part.zRot != 0.0F) {
			m.rotate(this.legRotation.rotationZYX(part.zRot, part.yRot, part.xRot));
		}
		if (part.xScale != 1.0F || part.yScale != 1.0F || part.zScale != 1.0F) {
			m.scale(part.xScale, part.yScale, part.zScale);
		}
	}

	/**
	 * Una pierna girada o un cuerpo agachado meterían el pie en el suelo: la pierna sube justo lo que bajaría respecto
	 * a la pose de reposo (las piernas son bloques rígidos: así parece que se doblan).
	 */
	private void groundLeg(ModelPart leg, float x0, float x1, float restLow, float weight) {
		if (weight <= 0.0F) {
			return;
		}
		float dip = legLowest(leg, x0, x1) - restLow;
		if (dip > 0.0F) {
			leg.y -= dip * weight / Math.max(0.5F, this.body.yScale);
		}
	}

	/**
	 * Sentado, cada pierna baja o sube lo justo para que su punto más bajo toque el suelo: estiradas delante quedan
	 * apoyadas, y si levanta un pie (pataleando) gira sobre el talón en vez de flotar.
	 */
	private void sitLeg(ModelPart leg, float x0, float x1, float weight) {
		if (weight <= 0.0F) {
			return;
		}
		float low = legLowest(leg, x0, x1);
		leg.y += (24.0F - low) * weight / Math.max(0.5F, this.body.yScale);
	}

	/** Igual que clamp(v, -limit, limit) pero sin esquina: se acerca al tope poco a poco. */
	private static float softClamp(float v, float limit) {
		return limit * (float) Math.tanh(v / limit);
	}

	/**
	 * Coloca el PoseStack sobre la cabeza del cuerpo (donde va la flor).
	 */
	public void translateToHead(PoseStack poseStack) {
		this.root().translateAndRotate(poseStack);
		this.body.translateAndRotate(poseStack);
		poseStack.translate(0.0F, -3.0F / 16.0F, 0.0F);
	}

	/** Coloca el PoseStack delante de su cara, a la altura de la boca (donde sostiene lo que come). */
	public void translateToMouth(PoseStack poseStack) {
		this.root().translateAndRotate(poseStack);
		this.body.translateAndRotate(poseStack);
		// Justo bajo los ojos (que acaban a 5,8 px), un poco por delante de la cara
		poseStack.translate(0.0F, 8.6F / 16.0F, -7.2F / 16.0F);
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
