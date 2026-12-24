package com.blockmates.entity.blockmate;

import net.minecraft.util.Mth;

/**
 * Animación procedural: en lugar de ciclos fijos, unos muelles amortiguados reaccionan al movimiento real
 * del Blockmate (inercia al arrancar y frenar, inclinación al girar, brazos que flotan al caer y
 * aplastamiento al aterrizar). Solo se calcula en el cliente.
 */
public final class ProceduralMotion {

	/** Muelle amortiguado que guarda el valor anterior para poder interpolar entre ticks. */
	private static final class Spring {
		private float value;
		private float previous;
		private float velocity;

		void tick(float target, float impulse, float stiffness, float damping) {
			this.previous = this.value;
			this.velocity += (target - this.value) * stiffness + impulse;
			this.velocity *= 1.0F - damping;
			this.value += this.velocity;
		}

		float get(float partial) {
			return Mth.lerp(partial, this.previous, this.value);
		}
	}

	private final Spring squash = new Spring();
	private final Spring pitch = new Spring();
	private final Spring roll = new Spring();
	private final Spring arms = new Spring();
	private float lastForward;
	private float lastVertical;
	private float lastYaw = Float.NaN;
	private boolean wasOnGround = true;

	public void tick(double dx, double dy, double dz, float bodyYaw, boolean onGround) {
		float turnDegrees = Float.isNaN(this.lastYaw) ? 0.0F : bodyYaw - this.lastYaw;
		this.lastYaw = bodyYaw;
		// Un salto enorme es un teletransporte (silbato, seguir al dueño), no movimiento
		if (dx * dx + dy * dy + dz * dz > 4.0D) {
			dx = dy = dz = 0.0D;
		}
		float yaw = bodyYaw * Mth.DEG_TO_RAD;
		float forward = (float) (-dx * Mth.sin(yaw) + dz * Mth.cos(yaw));
		float vertical = (float) dy;
		float accel = Mth.clamp(forward - this.lastForward, -0.3F, 0.3F);
		float turn = Mth.clamp(Mth.wrapDegrees(turnDegrees), -25.0F, 25.0F);

		float landing = 0.0F;
		if (onGround && !this.wasOnGround) {
			landing = -Mth.clamp(-this.lastVertical * 0.22F, 0.02F, 0.14F);
		} else if (!onGround && this.wasOnGround && vertical > 0.1F) {
			landing = 0.05F; // estirón al despegar
		}

		this.squash.tick(0.0F, landing, 0.35F, 0.30F);
		this.pitch.tick(0.0F, -accel * 0.45F, 0.22F, 0.28F);
		this.roll.tick(0.0F, -turn * 0.0022F, 0.20F, 0.25F);
		float armTarget = onGround ? 0.0F : Mth.clamp(vertical * 1.6F, -0.9F, 0.3F);
		this.arms.tick(armTarget, accel * 0.9F, 0.18F, 0.30F);

		this.lastForward = forward;
		this.lastVertical = vertical;
		this.wasOnGround = onGround;
	}

	public float squash(float partial) {
		return Mth.clamp(this.squash.get(partial), -0.2F, 0.15F);
	}

	public float pitch(float partial) {
		return Mth.clamp(this.pitch.get(partial), -0.3F, 0.3F);
	}

	public float roll(float partial) {
		return Mth.clamp(this.roll.get(partial), -0.2F, 0.2F);
	}

	public float arms(float partial) {
		return Mth.clamp(this.arms.get(partial), -1.0F, 0.5F);
	}
}
