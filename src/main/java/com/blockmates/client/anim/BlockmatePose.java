package com.blockmates.client.anim;

/**
 * Lo que la animación procedural suma a la pose de reposo del modelo en este cuadro.
 * Ángulos en grados y distancias en píxeles del modelo (y hacia abajo, el frente es -Z), igual que ModelPart.
 * Convención de signos: pitch positivo inclina la parte de arriba hacia delante (en piernas y brazos lleva el pie o
 * la mano hacia atrás); roll positivo ladea la parte de arriba hacia su izquierda (+X); yaw positivo gira hacia su derecha.
 */
public final class BlockmatePose {
	public float bodyX, bodyY, bodyZ;
	public float bodyPitch, bodyYaw, bodyRoll;
	public float scaleX = 1.0F, scaleY = 1.0F, scaleZ = 1.0F;

	public float rightLegPitch, leftLegPitch, rightLegRoll, leftLegRoll, rightLegYaw, leftLegYaw;
	public float rightLegY, leftLegY, rightLegZ, leftLegZ;

	public float rightArmPitch, leftArmPitch, rightArmRoll, leftArmRoll, rightArmYaw, leftArmYaw;
	public float rightArmY, leftArmY, rightArmZ, leftArmZ;

	/** Apertura de los ojos (1 abiertos, 0,1 cerrados) y hacia dónde miran (píxeles sobre la cara). */
	public float eyeScale = 1.0F, eyeX, eyeY;

	/** Cuánto está sentado (0 de pie, 1 sentado): el modelo lo usa para no mover las piernas con las armas. */
	public float sitting;

	/**
	 * Píxeles bajo el pivote del cuerpo alrededor de los que gira y se aplasta: 11 son los pies (de pie, así no
	 * resbalan al inclinarse) y 9 la base del cuerpo (sentado o cargado, gira sobre donde se apoya).
	 */
	public float pivotDrop = 11.0F;

	/** Giro de todo el cuerpo que las piernas no compensan (una vuelta completa al celebrar). */
	public float spin;

	/** Cuánto sigue con el cuerpo y los ojos hacia donde mira (0 dormido, 1 despierto). */
	public float lookWeight = 1.0F;

	/**
	 * Cuánto puede separar cada brazo del cuerpo para agarrarse de algo (0 pegado al costado, 1 libre): cargado, el
	 * brazo con el que se sujeta de tu cabeza se abre hacia ella sin que el modelo lo vuelva a pegar al cuerpo.
	 */
	public float rightArmReach, leftArmReach;

	public void reset() {
		bodyX = bodyY = bodyZ = 0.0F;
		bodyPitch = bodyYaw = bodyRoll = 0.0F;
		scaleX = scaleY = scaleZ = 1.0F;
		rightLegPitch = leftLegPitch = rightLegRoll = leftLegRoll = rightLegYaw = leftLegYaw = 0.0F;
		rightLegY = leftLegY = rightLegZ = leftLegZ = 0.0F;
		rightArmPitch = leftArmPitch = rightArmRoll = leftArmRoll = rightArmYaw = leftArmYaw = 0.0F;
		rightArmY = leftArmY = rightArmZ = leftArmZ = 0.0F;
		eyeScale = 1.0F;
		eyeX = eyeY = 0.0F;
		sitting = 0.0F;
		pivotDrop = 11.0F;
		spin = 0.0F;
		lookWeight = 1.0F;
		rightArmReach = leftArmReach = 0.0F;
	}

	public void copyFrom(BlockmatePose o) {
		bodyX = o.bodyX;
		bodyY = o.bodyY;
		bodyZ = o.bodyZ;
		bodyPitch = o.bodyPitch;
		bodyYaw = o.bodyYaw;
		bodyRoll = o.bodyRoll;
		scaleX = o.scaleX;
		scaleY = o.scaleY;
		scaleZ = o.scaleZ;
		rightLegPitch = o.rightLegPitch;
		leftLegPitch = o.leftLegPitch;
		rightLegRoll = o.rightLegRoll;
		leftLegRoll = o.leftLegRoll;
		rightLegYaw = o.rightLegYaw;
		leftLegYaw = o.leftLegYaw;
		rightLegY = o.rightLegY;
		leftLegY = o.leftLegY;
		rightLegZ = o.rightLegZ;
		leftLegZ = o.leftLegZ;
		rightArmPitch = o.rightArmPitch;
		leftArmPitch = o.leftArmPitch;
		rightArmRoll = o.rightArmRoll;
		leftArmRoll = o.leftArmRoll;
		rightArmYaw = o.rightArmYaw;
		leftArmYaw = o.leftArmYaw;
		rightArmY = o.rightArmY;
		leftArmY = o.leftArmY;
		rightArmZ = o.rightArmZ;
		leftArmZ = o.leftArmZ;
		eyeScale = o.eyeScale;
		eyeX = o.eyeX;
		eyeY = o.eyeY;
		sitting = o.sitting;
		pivotDrop = o.pivotDrop;
		spin = o.spin;
		lookWeight = o.lookWeight;
		rightArmReach = o.rightArmReach;
		leftArmReach = o.leftArmReach;
	}
}
