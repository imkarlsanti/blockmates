package com.blockmates.client.anim;

/**
 * Resorte amortiguado para la animación procedural: el valor persigue un objetivo, se pasa un poco y se asienta.
 * omega es la rigidez (más alto = más rápido) y zeta la amortiguación (menos de 1 rebota, 1 llega sin pasarse).
 * Se integra en pasos de 8 ms, así que es estable aunque los cuadros por segundo cambien mucho.
 */
public final class Spring {
	private static final float STEP = 0.008F;

	public float value;
	public float velocity;

	public void update(float target, float omega, float zeta, float dt) {
		float remaining = Math.min(dt, 0.25F);
		while (remaining > 0.0F) {
			float step = Math.min(remaining, STEP);
			float accel = omega * omega * (target - this.value) - 2.0F * zeta * omega * this.velocity;
			this.velocity += accel * step;
			this.value += this.velocity * step;
			remaining -= step;
		}
		if (!Float.isFinite(this.value) || !Float.isFinite(this.velocity)) {
			reset(target);
		}
	}

	/** Un golpe: cambia la velocidad de golpe (al aterrizar, al dar un paso o al recibir un golpe). */
	public void kick(float deltaVelocity) {
		this.velocity += deltaVelocity;
	}

	public void reset(float to) {
		this.value = to;
		this.velocity = 0.0F;
	}
}
