package com.blockmates.client.anim;

import com.blockmates.client.renderer.entity.state.WeaponKind;
import com.blockmates.entity.blockmate.BlockmateType;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.util.Mth;

import java.util.Random;
import java.util.function.IntPredicate;

/**
 * La animación procedural de un Blockmate: una por cada uno que se ve, para que cada uno tenga su propio ritmo,
 * sus resortes y sus gestos. No usa nada del juego (se prueba sola): el renderizador le dice en cada cuadro dónde
 * está y qué hace (Input) y ella devuelve cuánto se mueve cada parte (BlockmatePose).
 * <ul>
 * <li>Capas que suben y bajan con suavidad: reposo, caminar/correr, sentado, dormido, en el aire, nadando, peleando,
 * cansado (poca vida) y con interés (le enseñas su comida).</li>
 * <li>Física con resortes a partir del movimiento real: se queda atrás al arrancar y se va hacia adelante al frenar,
 * se inclina hacia dentro en las curvas, se estira al saltar y se aplasta al aterrizar (más cuanto más alto cae),
 * y los brazos se quedan atrás con la inercia. Cada material pesa distinto: la piedra y los metales rebotan poco,
 * el slime es gelatina, la glowstone flota.</li>
 * <li>Cara viva: los ojos siguen lo que mira y saltan de un punto a otro, parpadea a ritmo irregular (a veces dos
 * veces seguidas) y cambian con su ánimo (entrecerrados peleando, muy abiertos al caer, cerrados dormido).</li>
 * <li>Gestos al azar cuando lleva un rato tranquilo (mirar alrededor, estirarse, saludar, saltitos, menearse, tamborilear
 * con el pie, bostezar...), sin repetir el anterior, y se queda dormido si nadie le hace caso.</li>
 * <li>Reacciones: se encoge al recibir un golpe, da saltitos de alegría, gira al subir de nivel y se sacude al salir
 * del agua.</li>
 * <li>Cargado en la cabeza o en el hombro: se mece con tus pasos, se queda atrás al arrancar y en las curvas, las
 * piernas cuelgan como péndulos, levanta los brazos al correr o caer, se aferra con elytras y "vuela" contigo en
 * creativo.</li>
 * </ul>
 * Ángulos en grados y distancias en píxeles del modelo; ver las convenciones de signos en BlockmatePose.
 */
public final class BlockmateAnimator {
	private static final Int2ObjectOpenHashMap<BlockmateAnimator> ALL = new Int2ObjectOpenHashMap<>();

	/** La del Blockmate con ese id (se crea la primera vez). Solo desde el hilo del juego. */
	public static BlockmateAnimator of(int entityId) {
		BlockmateAnimator animator = ALL.get(entityId);
		if (animator == null) {
			animator = new BlockmateAnimator(entityId);
			ALL.put(entityId, animator);
		}
		return animator;
	}

	/** Olvida las de las entidades que ya no existen. */
	public static void retain(IntPredicate alive) {
		ALL.int2ObjectEntrySet().removeIf(entry -> !alive.test(entry.getIntKey()));
	}

	public static void forgetAll() {
		ALL.clear();
	}

	private static final float DEG = (float) Math.PI / 180.0F;
	private static final float TAU = (float) (Math.PI * 2.0D);
	/** Unidades de walkAnimation por zancada completa (dos pasos): pasos cortos y rápidos de criatura pequeña. */
	private static final float STRIDE = 7.5F;
	/** Inclinación del cuerpo sentado (casi derecho: anula casi toda la de reposo). */
	private static final float SIT_PITCH = -3.0F;
	/** Media zancada de la animación de caminar del jugador (pi / 0.6662): un paso de quien lo lleva. */
	private static final float CARRY_STEP = 4.7157F;

	/** Lo que se sabe del Blockmate en este cuadro (lo rellena el renderizador). */
	public static final class Input {
		/** Reloj del cuadro en ticks (edad de la entidad más la fracción del cuadro). Igual en todo el cuadro. */
		public double clock;
		/** Dibujado en una pantalla (inventario): no se mueve ni gira por su cuenta, solo respira y mira. */
		public boolean gui;
		public double x, y, z;
		public float bodyYaw;
		public float walkPos, walkSpeed;
		public boolean onGround, inWater, sitting, sleepy, lowHealth, aggressive, interested;
		public int hurtTime, happyTicks, celebrateTicks;
		public WeaponKind mainKind = WeaponKind.NONE, offKind = WeaponKind.NONE;
		public BlockmateType type = BlockmateType.GRASS;
		public int oxidation;
		/** Cargado: 0 no, 1 cabeza, 2 hombro derecho, 3 hombro izquierdo. Vuelo de quien lo lleva: 0, 1 elytra, 2 creativo. */
		public int carrySlot, carryFlight;
		public double carrierX, carrierY, carrierZ;
		public float carrierYaw, carrierWalkPos, carrierWalkSpeed;
		public boolean carrierOnGround, carrierCrouching;
		/** Mojado (salió del agua o le llueve) y todavía no se ha sacudido. */
		public boolean wet;
		/** Sacudida como un perro: de 0 a 2 mientras dura (la manda el servidor); negativa si no se sacude. */
		public float shakeProgress = -1.0F;
		/** Agua sobre sus pies, en píxeles del modelo (0 fuera del agua): nada con la cabeza fuera. */
		public float waterDepth;
		/** Acciones que manda el servidor (ticks que quedan, como happyTicks): comer, despertarse, saludar, asustarse. */
		public int eatTicks, wakeTicks, greetTicks, scaredTicks;
		/** Baila (suena un tocadiscos cerca) y duerme junto a su dueño acostado. */
		public boolean dancing, cuddling;
	}

	/** Cómo se mueve cada material. */
	private record Material(float bounce, float waddle, float lean, float squash, float stride, float stiffness, float damping, float thud) {
		static Material of(BlockmateType type, int oxidation) {
			return switch (type) {
				case SLIME -> new Material(1.45F, 1.15F, 1.1F, 2.0F, 1.0F, 0.85F, 0.55F, -0.7F);
				case STONE, IRON, DIAMOND, NETHERITE, OBSIDIAN -> new Material(0.55F, 0.7F, 0.8F, 0.5F, 0.9F, 1.15F, 1.25F, 1.0F);
				case COPPER -> {
					// El óxido lo vuelve rígido
					float rust = 1.0F - 0.2F * Math.min(oxidation, 3);
					yield new Material(0.6F * rust, 0.75F * rust, 0.85F * rust, 0.55F * rust, 0.9F * rust, 1.15F, 1.3F, 1.0F);
				}
				case GLOWSTONE -> new Material(0.8F, 0.8F, 1.0F, 0.8F, 1.0F, 1.0F, 1.0F, 0.0F);
				default -> new Material(1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.3F);
			};
		}
	}

	/** Gestos de aburrimiento: duración (segundos) y si necesita las manos libres. */
	private enum Fidget {
		LOOK_AROUND(2.8F, false, false),
		STRETCH(2.3F, true, false),
		WAVE(1.9F, true, false),
		HOP(1.2F, false, false),
		WIGGLE(1.5F, false, false),
		TAP_FOOT(2.2F, false, false),
		INSPECT(2.6F, false, false),
		YAWN(2.4F, false, false),
		SIT_KICK(2.6F, false, true),
		SIT_SCRATCH(2.0F, true, true),
		SIT_SWAY(3.0F, false, true),
		SIT_LOOK(2.8F, false, true);

		final float seconds;
		final boolean hands;
		final boolean sitting;

		Fidget(float seconds, boolean hands, boolean sitting) {
			this.seconds = seconds;
			this.hands = hands;
			this.sitting = sitting;
		}
	}

	/** Gestos cargado cuando quien lo lleva está quieto. */
	private enum CarryFidget {
		LOOK_AROUND(2.8F),
		KICK(2.4F),
		DRUM(1.8F),
		WAVE(1.9F),
		YAWN(2.4F);

		final float seconds;

		CarryFidget(float seconds) {
			this.seconds = seconds;
		}
	}

	private final Random random;
	private final int seed;
	private final BlockmatePose pose = new BlockmatePose();

	// ---- Reloj ----
	private double lastClock = Double.NaN;
	/** Segundos de animación propios (solo avanzan cuando se dibuja). */
	private float time;
	private boolean initialized;
	private boolean carriedMode;

	// ---- Movimiento medido ----
	private double px, py, pz;
	private float lastYaw;
	private float vx, vy, vz, ax, az, rawVy, yawRate, slowForward;
	private boolean wasGrounded = true;
	private boolean rising;
	private float airTime, peakFall;
	private int lastStep;

	// ---- Capas ----
	private float walkW, runW, sitW, sleepW, airW, fallW, swimW, combatW, tiredW, interestW;
	private float calm;
	private float breathPhase, swimPhase;

	// ---- Resortes ----
	private final Spring lean = new Spring();
	private final Spring bank = new Spring();
	private final Spring squash = new Spring();
	private final Spring tuck = new Spring();
	private final Spring armLag = new Spring();
	private final Spring flap = new Spring();
	private final Spring flinch = new Spring();
	private final Spring eyeX = new Spring();
	private final Spring eyeY = new Spring();
	private final Spring jiggle = new Spring();

	// ---- Cara ----
	private float nextBlink;
	private float blinkStart = -10.0F;
	private boolean doubleBlink;
	private float nextGlance;
	private float glanceX, glanceY;

	// ---- Reacciones ----
	private int lastHurtTime, lastHappy, lastCelebrate;
	private float hurtStart = -10.0F, happyStart = -10.0F, celebrateStart = -10.0F;
	/** Mojado (0 seco, 1 empapado) y cuánto cierra los ojos al sacudirse en este cuadro. */
	private float wetW, shakeSquint;
	/** Altura del cuerpo en el agua (sigue la línea del agua con suavidad). */
	private final Spring floatY = new Spring();

	// ---- Acciones del servidor ----
	private static final float EAT_SECONDS = 1.5F, WAKE_SECONDS = 2.4F, GREET_SECONDS = 2.2F;
	private float eatStart = -10.0F, wakeStart = -10.0F, greetStart = -10.0F, scaredStart = -10.0F;
	private int lastEat, lastWake, lastGreet, lastScared;
	/** Pesos de los estados largos: bailando, asustado y acurrucado junto a su dueño. */
	private float danceW, scaredW, cuddleW;
	/** Compases bailados (2 por segundo); cuánto entrecierra los ojos de gusto en este cuadro. */
	private float danceBeats, joySquint;

	// ---- Gestos ----
	private Fidget fidget;
	private Fidget lastFidget;
	private float fidgetTime;
	private float nextFidgetAt;
	private CarryFidget carryFidget;
	private CarryFidget lastCarryFidget;
	private float carryFidgetTime;

	// ---- Cargado ----
	private double cpx, cpy, cpz;
	private float cLastYaw;
	private float cvF, cvS, cvU, caF, caS, caU, cTurn;
	private boolean cWasGrounded = true;
	private float cFallSpeed;
	private int cLastStep;
	private float sprintPose, carryFallPose, excitement, flightBlend, elytraBlend;
	private final Spring seatPitch = new Spring();
	private final Spring seatRoll = new Spring();
	private final Spring seatTwist = new Spring();
	private final Spring seatBob = new Spring();
	private final Limb rightLegLimb = new Limb(8.8F, 0.15F);
	private final Limb leftLegLimb = new Limb(8.0F, 0.12F);
	private final Limb rightArmLimb = new Limb(9.0F, 0.18F);
	private final Limb leftArmLimb = new Limb(8.2F, 0.2F);
	private final Spring grip = new Spring();

	private BlockmateAnimator(int seed) {
		this.seed = seed;
		this.random = new Random(seed * 341873128712L + 132897987541L);
		this.nextBlink = 1.0F + this.random.nextFloat() * 3.0F;
		this.nextFidgetAt = 6.0F + this.random.nextFloat() * 8.0F;
	}

	/** La pose del último cuadro (para quien lo dibuja otra vez en el mismo cuadro). */
	public BlockmatePose last() {
		return this.pose;
	}

	/** Avanza la animación hasta este cuadro y devuelve la pose. En el mismo cuadro devuelve la misma. */
	public BlockmatePose update(Input in) {
		if (!Double.isFinite(in.clock) || !Double.isFinite(in.x) || !Double.isFinite(in.y) || !Double.isFinite(in.z)
				|| !Float.isFinite(in.bodyYaw)) {
			return this.pose;
		}
		float dt;
		boolean restart = false;
		if (Double.isNaN(this.lastClock) || in.clock - this.lastClock > 10.0D) {
			restart = true;
			dt = 0.0F;
		} else if (in.clock <= this.lastClock) {
			// Mismo cuadro (otra pasada, como el muñeco del inventario) o el reloj del servidor retrocedió un poco
			if (in.clock < this.lastClock) {
				this.lastClock = in.clock;
			}
			return this.pose;
		} else {
			dt = (float) Math.min((in.clock - this.lastClock) / 20.0D, 0.1D);
		}
		this.lastClock = in.clock;

		boolean carried = in.carrySlot != 0;
		if (restart || !this.initialized || carried != this.carriedMode) {
			restart(in, carried);
			dt = 0.0F;
		}
		this.time += dt;

		this.pose.reset();
		if (carried) {
			updateCarried(in, dt);
		} else {
			updateGround(in, dt);
		}
		updateFace(in, dt);
		sanitize();
		return this.pose;
	}

	// =====================================================================================================
	// En el suelo
	// =====================================================================================================

	private void updateGround(Input in, float dt) {
		BlockmatePose p = this.pose;
		Material m = Material.of(in.type, in.oxidation);
		float t = this.time;

		// ---- Movimiento real ----
		boolean teleported = false;
		if (dt > 0.0F) {
			if (in.gui) {
				// En una pantalla no se mueve: la velocidad se apaga sola
				decayMotion(dt);
			} else {
				teleported = !measure(in.x, in.y, in.z, in.bodyYaw, dt);
			}
		}
		float yaw = (in.gui ? this.lastYaw : in.bodyYaw) * DEG;
		float fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
		float vF = this.vx * fx + this.vz * fz;
		float aF = this.ax * fx + this.az * fz;
		float speed = (float) Math.sqrt(this.vx * this.vx + this.vz * this.vz);

		boolean swimming = in.inWater && !in.onGround;
		boolean grounded = in.onGround || in.inWater || in.gui;

		// ---- Capas ----
		boolean sitting = in.sitting && grounded;
		boolean happy = t - this.happyStart < 1.8F;
		boolean celebrating = t - this.celebrateStart < 1.6F;
		updateActions(in, t, dt);
		boolean quiet = speed < 0.2F && grounded && !swimming && !in.aggressive && in.hurtTime <= 0 && !happy && !celebrating
				&& !in.interested && this.airW < 0.1F && !busy(t);
		if (dt > 0.0F) {
			this.calm = quiet ? this.calm + dt : 0.0F;
		}
		boolean dozing = quiet && this.calm > (sitting ? 35.0F : 70.0F);
		if (!grounded) {
			this.airTime += dt;
			this.peakFall = Math.max(this.peakFall, -this.vy);
		}

		this.walkW = approach(this.walkW, sitting ? 0.0F : Mth.clamp(speed / 2.4F, 0.0F, 1.0F), dt, 0.12F);
		this.runW = approach(this.runW, sitting ? 0.0F : Mth.clamp((speed - 3.0F) / 1.4F, 0.0F, 1.0F), dt, 0.2F);
		this.sitW = approach(this.sitW, sitting ? 1.0F : 0.0F, dt, 0.25F);
		this.airW = approach(this.airW, grounded ? 0.0F : 1.0F, dt, 0.07F);
		this.swimW = approach(this.swimW, swimming ? 1.0F : 0.0F, dt, 0.18F);
		boolean falling = !grounded && this.vy < -6.0F && this.airTime > 0.3F;
		this.fallW = approach(this.fallW, falling ? 1.0F : 0.0F, dt, falling ? 0.12F : 0.06F);
		this.combatW = approach(this.combatW, in.aggressive && !sitting ? 1.0F : 0.0F, dt, 0.2F);
		this.tiredW = approach(this.tiredW, in.lowHealth ? 1.0F : 0.0F, dt, 0.6F);
		this.interestW = approach(this.interestW, in.interested && !in.aggressive ? 1.0F : 0.0F, dt, 0.15F);
		boolean asleep = (in.sleepy && sitting) || dozing;
		this.sleepW = approach(this.sleepW, asleep ? 1.0F : 0.0F, dt, asleep ? 1.6F : 0.25F);

		// ---- Reacciones (flancos de subida) ----
		if (in.hurtTime > this.lastHurtTime) {
			this.hurtStart = t;
			this.flinch.kick(-170.0F);
			this.squash.kick(-1.3F * m.squash);
			this.flap.kick(110.0F);
			this.calm = 0.0F;
		}
		if (in.happyTicks > this.lastHappy) {
			this.happyStart = t;
			this.calm = 0.0F;
		}
		if (in.celebrateTicks > this.lastCelebrate) {
			this.celebrateStart = t;
			this.happyStart = t;
			this.calm = 0.0F;
		}
		this.lastHurtTime = in.hurtTime;
		this.lastHappy = in.happyTicks;
		this.lastCelebrate = in.celebrateTicks;
		this.wetW = approach(this.wetW, in.wet && !swimming ? 1.0F : 0.0F, dt, in.wet ? 0.4F : 0.9F);

		// ---- Brincos, escalones y caídas ----
		if (!teleported && dt > 0.0F) {
			boolean up = this.vy > 2.5F && !in.inWater;
			if (up && !this.rising) {
				float k = Math.min(1.0F, Math.max(this.vy, this.rawVy) / 8.0F);
				this.squash.kick(2.2F * k * m.squash);
				this.tuck.kick(260.0F * k);
				this.flap.kick(70.0F * k);
			}
			if (!up && this.rising && in.onGround && this.airTime < 0.12F) {
				// Subió un escalón sin despegarse: se asienta arriba
				this.squash.kick(-0.9F * m.squash);
			}
			this.rising = up;
			if (grounded && !this.wasGrounded) {
				float impact = this.peakFall;
				if (!in.inWater && this.airTime > 0.12F && impact > 2.0F) {
					// Aterriza: se aplasta (más cuanto más alto cayó), se inclina y abre los brazos
					this.squash.kick(-0.6F * impact * m.squash);
					this.lean.kick(9.0F * impact * m.lean);
					this.flap.kick(14.0F * impact);
					this.jiggle.kick(-0.8F * impact * Math.max(0.0F, m.squash - 1.0F));
				}
				this.airTime = 0.0F;
				this.peakFall = 0.0F;
			}
		}
		this.wasGrounded = grounded;

		// Pisada: los pesados dan un golpe seco, el slime tiembla
		int step = Mth.floor(in.walkPos * 2.0F / STRIDE);
		if (step != this.lastStep && grounded && this.walkW > 0.3F && dt > 0.0F) {
			this.squash.kick(-0.35F * this.walkW * m.thud);
			this.jiggle.kick(0.7F * this.walkW * Math.max(0.0F, m.squash - 1.0F));
		}
		this.lastStep = step;

		// ---- Resortes de la física ----
		float land = 1.0F - this.swimW;
		this.slowForward = approach(this.slowForward, vF, dt, 0.3F);
		this.lean.update(Mth.clamp(this.slowForward * 1.6F, -5.0F, 9.0F) * m.lean * land * (1.0F - this.fallW), 9.0F * m.stiffness, 0.45F, dt);
		this.lean.kick(-aF * 30.0F * dt * land * m.lean);
		float centripetal = vF * this.yawRate * DEG;
		this.bank.update(Mth.clamp(-centripetal * 1.4F, -9.0F, 9.0F) * land * m.lean, 8.0F * m.stiffness, 0.5F, dt);
		float stretch = 0.0F;
		if (!grounded) {
			stretch = this.vy > 2.0F ? 0.08F * Math.min(1.0F, this.vy / 8.0F) : (this.vy < -2.0F ? 0.05F : 0.03F);
		}
		this.squash.update(stretch * m.squash, 16.0F * m.stiffness, (grounded ? 0.32F : 0.7F) * m.damping, dt);
		this.tuck.update(!grounded ? (this.vy > 0.0F ? 22.0F : 8.0F) * (1.0F - this.fallW) : 0.0F, 14.0F, 0.42F, dt);
		this.armLag.update(0.0F, 7.0F, 0.22F, dt);
		this.armLag.kick(aF * 16.0F * dt * land);
		this.flap.update(0.0F, 9.0F, 0.3F, dt);
		this.flinch.update(0.0F, 11.0F, 0.35F, dt);
		this.jiggle.update(0.0F, 13.0F, 0.12F, dt);

		// ---- Pesos de las capas de tierra ----
		float stand = 1.0F - this.sitW;
		float ground = land * (1.0F - this.airW);
		float moveW = this.walkW * stand * ground;
		float idleW = Mth.clamp(1.0F - this.walkW, 0.0F, 1.0F) * stand * ground;
		float awake = 1.0F - this.sleepW;
		float rightFree = handFree(in.mainKind);
		float leftFree = handFree(in.offKind);
		p.sitting = this.sitW;
		p.pivotDrop = Mth.lerp(this.sitW, 11.0F, 9.0F);

		// ---- Respiración (más lenta dormido, rápida emocionado o cansado) ----
		float breathHz = 0.3F - 0.12F * this.sleepW + 0.2F * Math.max(this.combatW, this.tiredW) + (happy ? 0.25F : 0.0F);
		this.breathPhase = wrap(this.breathPhase + dt * breathHz * TAU);
		float breath = Mth.sin(this.breathPhase);
		float breathAmp = 0.014F + 0.012F * this.sleepW + 0.012F * this.tiredW;
		p.scaleY *= 1.0F + breathAmp * breath;
		p.scaleX *= 1.0F - breathAmp * 0.5F * breath;
		p.scaleZ *= 1.0F - breathAmp * 0.5F * breath;
		p.rightArmRoll += 1.6F * breath * idleW;
		p.leftArmRoll -= 1.6F * breath * idleW;

		// ---- Reposo: balanceo suave que no se repite y cambia el peso de pie ----
		float n1 = Mth.sin(t * 0.55F) + 0.6F * Mth.sin(t * 0.91F + 1.3F);
		float n2 = Mth.sin(t * 0.37F + 0.4F) + 0.5F * Mth.sin(t * 1.17F);
		float calmSway = idleW * awake * (1.0F - this.combatW);
		p.bodyRoll += 1.2F * n1 * calmSway;
		p.bodyYaw += 2.2F * n2 * calmSway;

		// ---- Caminar y correr: pasos alternos con rebote, contoneo y giro de cadera ----
		float phase = in.walkPos * TAU / STRIDE;
		float c = Mth.cos(phase), s = Mth.sin(phase);
		float legA = (20.0F + 14.0F * this.runW) * m.stride;
		p.rightLegPitch += -legA * c * moveW;
		p.leftLegPitch += legA * c * moveW;
		p.rightLegY -= 0.9F * Math.max(0.0F, -s) * moveW;
		p.leftLegY -= 0.9F * Math.max(0.0F, s) * moveW;
		float armA = (16.0F + 18.0F * this.runW) * m.stride;
		p.rightArmPitch += armA * c * moveW * (0.3F + 0.7F * rightFree);
		p.leftArmPitch += -armA * c * moveW * (0.3F + 0.7F * leftFree);
		p.rightArmRoll += 6.0F * this.runW * moveW;
		p.leftArmRoll -= 6.0F * this.runW * moveW;
		// Rebote: arriba a media zancada (pierna de apoyo recta bajo el cuerpo). Caminando, esa pierna se estira lo mismo
		// para que el pie no se despegue; corriendo sí hay un instante con los dos pies en el aire
		float bob = (0.6F + 0.9F * this.runW) * m.bounce * Math.abs(s) * moveW;
		p.bodyY -= bob;
		float plant = bob * (1.0F - this.runW);
		p.rightLegY += plant * Mth.clamp(s * 3.0F, 0.0F, 1.0F);
		p.leftLegY += plant * Mth.clamp(-s * 3.0F, 0.0F, 1.0F);
		p.bodyRoll += -(3.2F - 1.4F * this.runW) * m.waddle * s * moveW;
		p.bodyYaw += -3.0F * m.waddle * c * moveW;

		// ---- Física ----
		p.bodyPitch += this.lean.value;
		p.bodyRoll += this.bank.value;
		p.rightLegPitch -= this.tuck.value;
		p.leftLegPitch -= this.tuck.value;
		p.rightArmPitch += this.armLag.value * (0.4F + 0.6F * rightFree);
		p.leftArmPitch += this.armLag.value * (0.4F + 0.6F * leftFree);
		float spread = Mth.clamp(this.flap.value, -15.0F, 80.0F);
		p.rightArmRoll += spread * (0.4F + 0.6F * rightFree);
		p.leftArmRoll -= spread * (0.4F + 0.6F * leftFree);
		p.bodyPitch += this.flinch.value;

		// ---- Sentado: sobre su base, casi derecho, con las piernas estiradas delante (abiertas en V, sin taparle la
		// cara) y las manos apoyadas a los lados. El modelo deja las piernas justo en el suelo ----
		p.bodyY += 2.0F * this.sitW;
		p.bodyPitch += SIT_PITCH * this.sitW;
		p.rightLegPitch += -95.0F * this.sitW;
		p.leftLegPitch += -95.0F * this.sitW;
		p.rightLegYaw += 18.0F * this.sitW;
		p.leftLegYaw -= 18.0F * this.sitW;
		p.rightLegZ += -4.5F * this.sitW;
		p.leftLegZ += -4.5F * this.sitW;
		p.rightLegY += 2.0F * this.sitW;
		p.leftLegY += 2.0F * this.sitW;
		p.rightArmPitch += -14.0F * this.sitW;
		p.leftArmPitch += -14.0F * this.sitW;
		p.rightArmY += 1.5F * this.sitW;
		p.leftArmY += 1.5F * this.sitW;

		// ---- Dormido: se le cae el cuerpo (que es su cabeza) hacia delante y de lado ----
		float sleepSide = (this.seed & 1) == 0 ? 1.0F : -1.0F;
		p.bodyPitch += 9.0F * this.sleepW;
		p.bodyRoll += 4.5F * sleepSide * this.sleepW;
		p.rightArmPitch += 10.0F * this.sleepW;
		p.leftArmPitch += 10.0F * this.sleepW;

		// ---- Peleando: agachado, inclinado hacia delante, con las piernas abiertas y botando sobre las puntas ----
		p.bodyY += 0.7F * this.combatW - 0.45F * Math.abs(Mth.sin(t * TAU * 1.6F)) * this.combatW * (1.0F - this.walkW);
		p.bodyPitch += 6.0F * this.combatW;
		p.rightLegRoll += 5.0F * this.combatW * stand;
		p.leftLegRoll -= 5.0F * this.combatW * stand;

		// ---- Cansado (poca vida): encorvado, con los brazos caídos y temblando ----
		p.bodyPitch += 7.0F * this.tiredW;
		p.bodyY += 0.6F * this.tiredW;
		p.bodyRoll += Mth.sin(t * 19.0F) * 0.7F * this.tiredW;
		p.rightArmPitch += 8.0F * this.tiredW;
		p.leftArmPitch += 8.0F * this.tiredW;

		// ---- Interés (le enseñas su comida o el silbato): ladea el cuerpo como un perro y bota de emoción ----
		float tiltSide = (this.seed & 2) == 0 ? 1.0F : -1.0F;
		p.bodyRoll += 11.0F * tiltSide * this.interestW;
		p.bodyY -= 0.6F * Math.abs(Mth.sin(t * TAU * 1.8F)) * this.interestW * stand;
		p.rightArmPitch += -18.0F * this.interestW * rightFree;
		p.leftArmPitch += -18.0F * this.interestW * leftFree;

		// ---- En el aire: brazos arriba y abiertos, piernas recogidas; cayendo de alto, manotea ----
		float air = this.airW * land;
		p.rightArmPitch += -30.0F * air * (0.4F + 0.6F * rightFree);
		p.leftArmPitch += -30.0F * air * (0.4F + 0.6F * leftFree);
		p.rightArmRoll += 14.0F * air;
		p.leftArmRoll -= 14.0F * air;
		float flail = Mth.sin(t * 14.0F);
		p.rightArmPitch += -60.0F * this.fallW + 28.0F * flail * this.fallW;
		p.leftArmPitch += -60.0F * this.fallW - 28.0F * flail * this.fallW;
		p.rightLegPitch += 22.0F * Mth.sin(t * 12.0F) * this.fallW;
		p.leftLegPitch -= 22.0F * Mth.sin(t * 12.0F) * this.fallW;
		p.rightLegRoll += 12.0F * this.fallW;
		p.leftLegRoll -= 12.0F * this.fallW;

		// ---- Nadando a lo perrito: la cabeza fuera del agua, rema por delante en círculos alternando los brazos y
		// patalea detrás; quieto, se mantiene a flote con brazadas lentas ----
		// La línea del agua queda justo bajo los ojos (a 6,5 px del pivote del cuerpo), aunque el cuerpo se hunda o
		// bote al flotar: el resorte la sigue con suavidad
		this.floatY.update(swimming ? Mth.clamp(4.5F - in.waterDepth, -8.0F, 5.0F) : 0.0F, 6.0F, 0.9F, dt);
		if (this.swimW > 0.001F) {
			float effort = Mth.clamp(speed / 2.0F, 0.0F, 1.0F);
			this.swimPhase = wrap(this.swimPhase + dt * (0.9F + 1.5F * effort) * TAU);
			float sw = this.swimW;
			float st = Mth.sin(this.swimPhase), ct = Mth.cos(this.swimPhase);
			// Cada brazada lo sube un poco
			p.bodyY += (this.floatY.value + 0.45F * Mth.sin(this.swimPhase * 2.0F)) * sw;
			// Nadando, la cabeza en alto; se mece de lado con cada brazada
			p.bodyPitch += (-7.0F * effort + 2.0F * Mth.sin(this.swimPhase * 2.0F) * effort) * sw;
			p.bodyRoll += (1.5F + 1.5F * effort) * st * sw;
			p.bodyYaw += 3.0F * ct * effort * sw;
			// Brazos: por delante, bajan tirando del agua y suben en círculo para la siguiente brazada
			float reach = 18.0F + 12.0F * effort;
			p.rightArmPitch += (-46.0F + reach * st) * sw;
			p.leftArmPitch += (-46.0F - reach * st) * sw;
			p.rightArmY += 1.3F * ct * sw;
			p.leftArmY -= 1.3F * ct * sw;
			p.rightArmRoll += 8.0F * sw;
			p.leftArmRoll -= 8.0F * sw;
			// Piernas: patalean detrás, a contratiempo de los brazos
			float kick = Mth.sin(this.swimPhase + 1.3F);
			float kickA = 12.0F + 16.0F * effort;
			p.rightLegPitch += (18.0F * effort + kickA * kick) * sw;
			p.leftLegPitch += (18.0F * effort - kickA * kick) * sw;
			p.rightLegRoll += 5.0F * sw;
			p.leftLegRoll -= 5.0F * sw;
		}

		// ---- Mojado: un poco alicaído, con los brazos pegados y los ojos entrecerrados ----
		p.rightArmRoll -= 4.0F * this.wetW * (1.0F - this.swimW);
		p.leftArmRoll += 4.0F * this.wetW * (1.0F - this.swimW);
		p.scaleY *= 1.0F - 0.025F * this.wetW;

		// ---- Reacciones ----
		applyHurt(t);
		applyEat(t, m, rightFree, leftFree);
		applyHappy(t, m, rightFree, leftFree);
		applyShake(in.shakeProgress, 1.0F, m);
		float still = (1.0F - this.walkW) * (1.0F - this.swimW) * (1.0F - this.airW);
		applyDance(dt, m, rightFree, leftFree, this.danceW * still, 1.0F - this.sitW);
		applyScared(t, m, this.scaredW, 1.0F);
		applyGreet(t, m, rightFree, leftFree);
		applyWake(t, m, rightFree, leftFree, 1.0F);
		// Dormido junto a su dueño: acurrucado y un poco ladeado, con los brazos recogidos
		p.bodyRoll += 5.0F * this.cuddleW;
		p.bodyPitch += 1.0F * this.cuddleW;
		p.rightArmRoll -= 5.0F * this.cuddleW;
		p.leftArmRoll += 5.0F * this.cuddleW;

		// ---- Gestos de aburrimiento ----
		updateFidget(quiet && this.sleepW < 0.2F, sitting, rightFree > 0.5F && leftFree > 0.5F, dt);
		if (this.fidget != null) {
			float w = (this.fidget.sitting ? this.sitW : idleW) * awake;
			applyFidget(this.fidget, Mth.clamp(this.fidgetTime / this.fidget.seconds, 0.0F, 1.0F), w, m);
		}

		// ---- Mirada: la aplica el modelo con lo que mira en este cuadro (así el muñeco de las pantallas sigue al
		// ratón); aquí solo cuánto puede mirar: dormido o cayendo, casi nada ----
		p.lookWeight = awake * (1.0F - 0.7F * this.fallW) * (1.0F - 0.6F * this.swimW);

		// ---- Personalidad del material ----
		switch (in.type) {
			case SLIME -> {
				// Gelatina: tiembla después de cada golpe
				float j = Mth.clamp(this.jiggle.value, -0.25F, 0.25F);
				p.scaleY *= 1.0F + j;
				p.scaleX *= 1.0F - j * 0.5F;
				p.scaleZ *= 1.0F - j * 0.5F;
			}
			case GLOWSTONE -> {
				// Flota un poco sobre el suelo con las piernas sueltas
				float hover = (0.8F + 0.5F * Mth.sin(t * 1.7F)) * ground * stand;
				p.bodyY -= hover;
				p.rightLegPitch += 6.0F * Mth.sin(t * 1.7F + 0.5F) * ground * stand;
				p.leftLegPitch += 6.0F * Mth.sin(t * 1.7F + 1.1F) * ground * stand;
			}
			case SCULK -> {
				float pulse = 1.0F + 0.016F * Mth.sin(t * 1.2F);
				p.scaleX *= pulse;
				p.scaleY *= pulse;
				p.scaleZ *= pulse;
			}
			default -> {
			}
		}

		// Las piernas compensan casi toda la inclinación y el giro del cuerpo: los pies siguen en el suelo. Sentado
		// descansan en el suelo, así que compensan toda la inclinación que pase de la de sentado
		float pitchFix = p.bodyPitch * 0.75F * stand + (p.bodyPitch - SIT_PITCH) * this.sitW;
		p.rightLegPitch -= pitchFix;
		p.leftLegPitch -= pitchFix;
		p.rightLegRoll -= p.bodyRoll * 0.85F;
		p.leftLegRoll -= p.bodyRoll * 0.85F;
		p.rightLegYaw -= p.bodyYaw * 0.8F * stand;
		p.leftLegYaw -= p.bodyYaw * 0.8F * stand;
		// Al ladearse, el pie del lado que baja se hundiría y el otro flotaría: cada pierna sube o baja lo justo
		float rollLift = 4.0F * Mth.sin(p.bodyRoll * DEG);
		p.rightLegY += rollLift;
		p.leftLegY -= rollLift;

		// Celebración: una vuelta completa (las piernas giran con él)
		float cel = (t - this.celebrateStart) / 1.2F;
		if (cel >= 0.0F && cel < 1.0F) {
			p.spin += 360.0F * smoothstep(0.0F, 1.0F, cel);
		}
	}

	private void applyHurt(float t) {
		float age = t - this.hurtStart;
		if (age >= 0.0F && age < 0.45F) {
			float e = envelope(age / 0.45F);
			this.pose.bodyRoll += Mth.sin(age * 42.0F) * 6.0F * e;
		}
	}

	/** Flancos de subida de las acciones del servidor y pesos de los estados largos (en el suelo y cargado). */
	private void updateActions(Input in, float t, float dt) {
		if (in.eatTicks > this.lastEat) {
			this.eatStart = t;
			this.calm = 0.0F;
		}
		if (in.wakeTicks > this.lastWake) {
			this.wakeStart = t;
			this.calm = 0.0F;
		}
		if (in.greetTicks > this.lastGreet) {
			this.greetStart = t;
			this.calm = 0.0F;
		}
		if (in.scaredTicks > this.lastScared) {
			// Otro trueno: da un respingo (si no acababa de darlo)
			if (t - this.scaredStart > 1.0F) {
				this.flinch.kick(-150.0F);
				this.squash.kick(-1.1F);
				this.flap.kick(90.0F);
			}
			this.scaredStart = t;
			this.calm = 0.0F;
		}
		this.lastEat = in.eatTicks;
		this.lastWake = in.wakeTicks;
		this.lastGreet = in.greetTicks;
		this.lastScared = in.scaredTicks;
		this.danceW = approach(this.danceW, in.dancing ? 1.0F : 0.0F, dt, 0.35F);
		this.scaredW = approach(this.scaredW, in.scaredTicks > 0 ? 1.0F : 0.0F, dt, in.scaredTicks > 0 ? 0.08F : 0.7F);
		this.cuddleW = approach(this.cuddleW, in.cuddling ? 1.0F : 0.0F, dt, 0.8F);
		if (in.dancing) {
			this.danceBeats = (this.danceBeats + dt * 2.0F) % 64.0F;
		}
	}

	/** Ocupado en una acción (no hace gestos de aburrimiento ni se duerme). */
	private boolean busy(float t) {
		return t - this.eatStart < EAT_SECONDS || t - this.greetStart < GREET_SECONDS || t - this.wakeStart < WAKE_SECONDS
				|| this.danceW > 0.1F || this.scaredW > 0.1F;
	}

	private float flyingWeight() {
		return Math.max(this.elytraBlend, this.flightBlend);
	}

	/**
	 * Come: sostiene la comida con las dos manos delante de la boca y la mordisquea (cabecea con cada mordisco), con
	 * los ojos entrecerrados de gusto.
	 */
	private void applyEat(float t, Material m, float rightFree, float leftFree) {
		float age = t - this.eatStart;
		if (age < 0.0F || age >= EAT_SECONDS) {
			return;
		}
		BlockmatePose p = this.pose;
		float x = age / EAT_SECONDS;
		float hold = keys(x, new float[] {0.0F, 0.12F, 0.85F, 1.0F}, 0.0F, 1.0F, 1.0F, 0.0F);
		float bite = Math.max(0.0F, Mth.sin(age * 22.0F)) * smoothstep(0.08F, 0.2F, x) * (1.0F - smoothstep(0.82F, 0.95F, x));
		p.rightArmPitch += -70.0F * hold * rightFree;
		p.leftArmPitch += -70.0F * hold * leftFree;
		p.rightArmYaw += -9.0F * hold * rightFree;
		p.leftArmYaw += 9.0F * hold * leftFree;
		p.rightArmRoll -= 6.0F * hold;
		p.leftArmRoll += 6.0F * hold;
		p.bodyPitch += (5.0F + 4.0F * bite) * hold;
		p.bodyY += 0.35F * bite;
		p.scaleY *= 1.0F - 0.035F * bite * m.squash;
		p.scaleX *= 1.0F + 0.02F * bite * m.squash;
		this.joySquint = Math.max(this.joySquint, 0.7F * hold);
	}

	/**
	 * Baila con la música (2 compases por segundo): rebota en cada compás, se mece de lado cada dos, levanta los
	 * brazos por turnos, da pasitos y gira la cintura cada cuatro; los ojos, de gusto.
	 *
	 * @param legs 1 de pie (da pasitos); 0 sentado o cargado
	 */
	private void applyDance(float dt, Material m, float rightFree, float leftFree, float w, float legs) {
		if (w <= 0.001F) {
			return;
		}
		BlockmatePose p = this.pose;
		float b = this.danceBeats;
		float pi = (float) Math.PI;
		float bounce = Math.abs(Mth.sin(b * pi));
		float sway = Mth.sin(b * pi);
		float twist = Mth.sin(b * pi * 0.5F);
		float right = Math.max(0.0F, sway), left = Math.max(0.0F, -sway);
		p.bodyY -= 1.5F * bounce * m.bounce * w;
		p.scaleY *= 1.0F + (0.05F * bounce - 0.025F) * m.squash * w;
		p.bodyRoll += 8.0F * sway * w;
		p.bodyYaw += 12.0F * twist * w;
		p.rightArmPitch += (-85.0F - 55.0F * right) * w * rightFree;
		p.leftArmPitch += (-85.0F - 55.0F * left) * w * leftFree;
		p.rightArmRoll += (10.0F + 8.0F * bounce) * w;
		p.leftArmRoll -= (10.0F + 8.0F * bounce) * w;
		p.rightLegPitch += -18.0F * right * w * legs;
		p.leftLegPitch += -18.0F * left * w * legs;
		this.joySquint = Math.max(this.joySquint, 0.45F * w);
	}

	/**
	 * Asustado por un trueno: encogido y tembloroso, con los brazos pegados al cuerpo y los ojos muy abiertos mirando
	 * a todos lados.
	 *
	 * @param weight 1 en el suelo; menos cargado (encima de ti sobre todo se agarra fuerte)
	 */
	private void applyScared(float t, Material m, float w, float weight) {
		if (w <= 0.001F) {
			return;
		}
		BlockmatePose p = this.pose;
		float k = w * weight;
		float tremble = Mth.sin(t * 58.0F) * 0.6F + Mth.sin(t * 41.0F + 1.3F) * 0.4F;
		p.bodyRoll += 2.2F * tremble * k;
		p.bodyYaw += 1.4F * Mth.sin(t * 47.0F) * k;
		p.bodyY += 1.0F * k;
		p.bodyPitch += 3.0F * k;
		p.scaleY *= 1.0F - 0.06F * k * m.squash;
		p.scaleX *= 1.0F + 0.03F * k * m.squash;
		p.rightArmPitch += -22.0F * k;
		p.leftArmPitch += -22.0F * k;
		p.rightArmRoll -= 7.0F * k;
		p.leftArmRoll += 7.0F * k;
		p.rightLegRoll -= 3.0F * k;
		p.leftLegRoll += 3.0F * k;
	}

	/**
	 * Te saluda al volver: se yergue al verte, da dos saltitos y te saluda con la mano (la que tenga libre).
	 */
	private void applyGreet(float t, Material m, float rightFree, float leftFree) {
		float age = t - this.greetStart;
		if (age < 0.0F || age >= GREET_SECONDS) {
			return;
		}
		BlockmatePose p = this.pose;
		float x = age / GREET_SECONDS;
		float perk = keys(x, new float[] {0.0F, 0.06F, 0.16F, 0.3F}, 0.0F, 1.0F, 0.2F, 0.0F);
		p.scaleY *= 1.0F + 0.08F * perk * m.squash;
		p.bodyPitch += -8.0F * perk;
		float hops = x > 0.1F && x < 0.55F ? Math.abs(Mth.sin((x - 0.1F) / 0.45F * (float) Math.PI * 2.0F)) : 0.0F;
		p.bodyY -= 2.4F * hops * m.bounce;
		p.rightLegPitch -= 14.0F * hops;
		p.leftLegPitch -= 14.0F * hops;
		float wave = keys(x, new float[] {0.0F, 0.12F, 0.85F, 1.0F}, 0.0F, 1.0F, 1.0F, 0.0F);
		float shake = 8.0F + Mth.sin(age * 26.0F) * 14.0F;
		if (rightFree >= leftFree) {
			p.rightArmPitch += -150.0F * wave * rightFree;
			p.rightArmRoll += shake * wave * rightFree;
			p.bodyRoll += -3.0F * wave;
		} else {
			p.leftArmPitch += -150.0F * wave * leftFree;
			p.leftArmRoll -= shake * wave * leftFree;
			p.bodyRoll += 3.0F * wave;
		}
		this.joySquint = Math.max(this.joySquint, 0.6F * wave);
	}

	/** Al despertarse su dueño: se estira con los brazos arriba y bosteza. */
	private void applyWake(float t, Material m, float rightFree, float leftFree, float weight) {
		float age = t - this.wakeStart;
		if (age < 0.0F || age >= WAKE_SECONDS) {
			return;
		}
		BlockmatePose p = this.pose;
		float x = age / WAKE_SECONDS;
		float up = keys(x, new float[] {0.0F, 0.25F, 0.6F, 0.8F, 1.0F}, 0.0F, 1.0F, 1.0F, 0.3F, 0.0F) * weight;
		p.rightArmPitch += -135.0F * up * rightFree;
		p.leftArmPitch += -135.0F * up * leftFree;
		p.rightArmRoll += -6.0F * up;
		p.leftArmRoll -= -6.0F * up;
		p.bodyPitch += -9.0F * up;
		p.scaleY *= 1.0F + 0.07F * up * m.squash;
		this.yawnClose = Math.max(this.yawnClose, keys(x, new float[] {0.0F, 0.3F, 0.7F, 1.0F}, 0.0F, 1.0F, 1.0F, 0.0F) * weight);
	}

	private void applyHappy(float t, Material m, float rightFree, float leftFree) {
		float hp = (t - this.happyStart) / 1.8F;
		if (hp < 0.0F || hp >= 1.0F) {
			return;
		}
		BlockmatePose p = this.pose;
		float e = envelope(Math.min(1.0F, hp * 1.4F));
		float hop = Math.abs(Mth.sin(hp * (float) Math.PI * 3.0F)) * (1.0F - hp * 0.4F);
		p.bodyY -= 2.6F * hop * m.bounce;
		p.scaleY *= 1.0F + 0.06F * hop * m.squash - 0.05F * (1.0F - hop) * e * m.squash;
		p.rightArmPitch += -120.0F * e * rightFree;
		p.leftArmPitch += -120.0F * e * leftFree;
		p.rightArmRoll += Mth.sin(t * 14.0F) * 10.0F * e;
		p.leftArmRoll -= Mth.sin(t * 14.0F) * 10.0F * e;
		p.rightLegPitch -= 18.0F * hop;
		p.leftLegPitch -= 18.0F * hop;
	}

	/**
	 * Se sacude el agua como un perro (la misma curva que el lobo): once sacudidas dentro de una envolvente, el cuerpo
	 * primero y los brazos y piernas con retraso, con los ojos apretados y las piernas abiertas para no caerse.
	 *
	 * @param progress de 0 a 2 mientras dura; negativo si no se sacude
	 * @param weight   1 en el suelo; menos cargado (encima de ti se sacude con cuidado)
	 */
	private void applyShake(float progress, float weight, Material m) {
		if (progress < 0.0F) {
			return;
		}
		BlockmatePose p = this.pose;
		float env = Mth.sin(Mth.clamp(progress / 1.8F, 0.0F, 1.0F) * (float) Math.PI) * weight;
		float body = wolfShake(progress, 0.0F) * weight;
		float lag = wolfShake(progress, -0.1F) * weight;
		float tail = wolfShake(progress, -0.2F) * weight;
		p.bodyRoll += 24.0F * body;
		p.bodyYaw += 12.0F * lag;
		p.bodyY -= 0.4F * env;
		p.scaleY *= 1.0F - 0.05F * env * m.squash;
		p.scaleX *= 1.0F + 0.03F * env * m.squash;
		p.rightArmRoll += 20.0F * env + 26.0F * tail;
		p.leftArmRoll -= 20.0F * env - 26.0F * tail;
		p.rightArmPitch += -18.0F * env;
		p.leftArmPitch += -18.0F * env;
		p.rightLegRoll += 8.0F * env;
		p.leftLegRoll -= 8.0F * env;
		this.shakeSquint = Math.max(this.shakeSquint, env);
	}

	/** La onda de la sacudida del lobo (Wolf.getBodyRollAngle) sin su amplitud: de -1 a 1. */
	private static float wolfShake(float progress, float offset) {
		float f = Mth.clamp((progress + offset) / 1.8F, 0.0F, 1.0F);
		return Mth.sin(f * (float) Math.PI) * Mth.sin(f * (float) Math.PI * 11.0F);
	}

	private void updateFidget(boolean quiet, boolean sitting, boolean handsFree, float dt) {
		if (dt <= 0.0F) {
			return;
		}
		if (!quiet) {
			this.fidget = null;
			this.nextFidgetAt = 5.0F + this.random.nextFloat() * 7.0F;
			return;
		}
		if (this.fidget != null) {
			this.fidgetTime += dt;
			if (this.fidgetTime >= this.fidget.seconds || this.fidget.sitting != sitting) {
				this.fidget = null;
				this.nextFidgetAt = this.calm + 7.0F + this.random.nextFloat() * 10.0F;
			}
		} else if (this.calm >= this.nextFidgetAt) {
			Fidget[] all = Fidget.values();
			for (int attempt = 0; attempt < 12; attempt++) {
				Fidget pick = all[this.random.nextInt(all.length)];
				if (pick != this.lastFidget && pick.sitting == sitting && (handsFree || !pick.hands)) {
					this.fidget = pick;
					this.lastFidget = pick;
					this.fidgetTime = 0.0F;
					return;
				}
			}
			this.nextFidgetAt = this.calm + 3.0F;
		}
	}

	private void applyFidget(Fidget f, float p, float w, Material m) {
		if (w <= 0.001F) {
			return;
		}
		BlockmatePose o = this.pose;
		float e = envelope(p) * w;
		switch (f) {
			case LOOK_AROUND, SIT_LOOK -> {
				o.bodyYaw += keys(p, new float[] {0.0F, 0.18F, 0.42F, 0.62F, 0.85F, 1.0F}, 0.0F, 30.0F, 30.0F, -26.0F, -26.0F, 0.0F) * w;
				this.glanceX = keys(p, new float[] {0.0F, 0.14F, 0.42F, 0.56F, 0.85F, 1.0F}, 0.0F, -1.3F, -1.1F, 1.3F, 1.1F, 0.0F);
				o.bodyPitch += -4.0F * e;
			}
			case STRETCH -> {
				float up = keys(p, new float[] {0.0F, 0.3F, 0.7F, 0.85F, 1.0F}, 0.0F, 1.0F, 1.0F, 0.2F, 0.0F);
				o.rightArmPitch += -135.0F * up * w;
				o.leftArmPitch += -135.0F * up * w;
				o.rightArmRoll += -6.0F * up * w;
				o.leftArmRoll -= -6.0F * up * w;
				o.bodyPitch += -9.0F * up * w;
				o.scaleY *= 1.0F + 0.07F * up * w * m.squash;
				o.bodyRoll += Mth.sin(p * 40.0F) * 2.5F * smoothstep(0.75F, 0.85F, p) * (1.0F - smoothstep(0.9F, 1.0F, p)) * w;
			}
			case WAVE -> {
				float up = keys(p, new float[] {0.0F, 0.2F, 0.8F, 1.0F}, 0.0F, 1.0F, 1.0F, 0.0F);
				o.rightArmPitch += -150.0F * up * w;
				o.rightArmRoll += (8.0F + Mth.sin(p * 26.0F) * 14.0F) * up * w;
				o.bodyRoll += -3.0F * up * w;
				o.bodyYaw += 6.0F * up * w;
			}
			case HOP -> {
				float hop = Math.abs(Mth.sin(p * TAU));
				o.bodyY -= 2.2F * hop * w * m.bounce;
				o.scaleY *= 1.0F + (0.07F * hop - 0.05F * (1.0F - hop) * e) * m.squash;
				o.rightArmPitch += -40.0F * hop * w;
				o.leftArmPitch += -40.0F * hop * w;
				o.rightLegPitch -= 14.0F * hop * w;
				o.leftLegPitch -= 14.0F * hop * w;
			}
			case WIGGLE -> {
				float wave = Mth.sin(p * TAU * 4.0F);
				o.bodyRoll += wave * 9.0F * e;
				o.bodyYaw += Mth.sin(p * TAU * 4.0F + 1.2F) * 6.0F * e;
				o.rightArmRoll += (12.0F + wave * 10.0F) * e;
				o.leftArmRoll -= (12.0F - wave * 10.0F) * e;
			}
			case TAP_FOOT -> {
				float tap = Math.max(0.0F, Mth.sin(p * TAU * 4.0F));
				o.rightLegPitch += -22.0F * tap * e;
				o.rightLegY -= 0.8F * tap * e;
				this.glanceY = 0.6F * e;
				this.glanceX = 0.5F * e;
				o.bodyRoll += 2.0F * e;
			}
			case INSPECT -> {
				o.bodyPitch += 15.0F * e;
				o.bodyYaw += Mth.sin(p * TAU * 1.5F) * 10.0F * e;
				this.glanceY = 0.9F * e;
				o.rightArmPitch += -14.0F * e;
				o.leftArmPitch += -14.0F * e;
			}
			case YAWN -> {
				float big = keys(p, new float[] {0.0F, 0.35F, 0.65F, 1.0F}, 0.0F, 1.0F, 1.0F, 0.0F);
				o.scaleY *= 1.0F + 0.05F * big * w * m.squash;
				o.bodyPitch += -7.0F * big * w;
				o.rightArmRoll += 18.0F * big * w;
				o.leftArmRoll -= 18.0F * big * w;
				o.rightArmPitch += -30.0F * big * w;
				o.leftArmPitch += -30.0F * big * w;
				this.yawnClose = big * w;
			}
			case SIT_KICK -> {
				float kick = Mth.sin(p * TAU * 3.0F);
				o.rightLegPitch += 24.0F * kick * e;
				o.leftLegPitch -= 24.0F * kick * e;
				o.bodyRoll += kick * 2.0F * e;
			}
			case SIT_SCRATCH -> {
				float up = keys(p, new float[] {0.0F, 0.2F, 0.8F, 1.0F}, 0.0F, 1.0F, 1.0F, 0.0F);
				o.rightArmPitch += (-140.0F + Mth.sin(p * 46.0F) * 10.0F) * up * w;
				o.rightArmRoll += 10.0F * up * w;
				o.bodyRoll += -5.0F * up * w;
				this.yawnClose = 0.5F * up * w;
			}
			case SIT_SWAY -> {
				o.bodyRoll += Mth.sin(p * TAU * 2.0F) * 7.0F * e;
				o.bodyYaw += Mth.sin(p * TAU * 2.0F + 0.8F) * 5.0F * e;
			}
		}
	}

	// =====================================================================================================
	// Cargado en la cabeza o en el hombro
	// =====================================================================================================

	private void updateCarried(Input in, float dt) {
		BlockmatePose p = this.pose;
		Material m = Material.of(in.type, in.oxidation);
		float t = this.time;
		boolean head = in.carrySlot == 1;
		boolean onShoulder = !head;
		// Su brazo de dentro (hacia el cuello) es el izquierdo en el hombro derecho y al revés
		boolean innerIsLeft = in.carrySlot == 2;

		// ---- Cómo se mueve quien lo lleva (en su marco: adelante, derecha, arriba) ----
		if (dt > 0.0F) {
			measureCarrier(in, dt);
		}
		float speed = (float) Math.sqrt(this.cvF * this.cvF + this.cvS * this.cvS);
		float walk = Mth.clamp(in.carrierWalkSpeed, 0.0F, 1.2F);
		boolean elytra = in.carryFlight == 1;
		boolean creative = in.carryFlight == 2;

		// Pasos: un saltito por paso, alternando de lado (las piernas se mecen y se ladea hacia el paso)
		int step = Mth.floor(in.carrierWalkPos / CARRY_STEP);
		if (step != this.cLastStep && in.carrierOnGround && in.carrierWalkSpeed > 0.08F && dt > 0.0F && in.carryFlight == 0) {
			float alt = (step & 1) == 0 ? 1.0F : -1.0F;
			this.seatBob.kick(walk * 7.0F * m.bounce);
			this.seatPitch.kick(walk * 6.0F);
			this.seatRoll.kick(walk * 30.0F * alt * m.waddle);
			this.rightLegLimb.kick(walk * (alt > 0 ? 60.0F : -25.0F), walk * 18.0F * alt);
			this.leftLegLimb.kick(walk * (alt > 0 ? -25.0F : 55.0F), walk * 15.0F * alt);
			this.rightArmLimb.kick(walk * 18.0F, walk * 10.0F * alt);
			this.leftArmLimb.kick(walk * 16.0F, walk * 10.0F * alt);
			this.squash.kick(-0.45F * walk * m.squash);
			this.calm = 0.0F;
		}
		this.cLastStep = step;

		// Aterrizar de un salto: se aplasta, rebota y brazos y piernas saltan con el golpe
		if (!in.carrierOnGround && in.carryFlight == 0) {
			this.cFallSpeed = Math.max(this.cFallSpeed, -this.cvU);
		} else if (!this.cWasGrounded && dt > 0.0F) {
			float impact = Mth.clamp((this.cFallSpeed - 2.0F) / 12.0F, 0.0F, 1.0F);
			if (impact > 0.0F) {
				this.seatBob.kick(4.0F + 10.0F * impact);
				this.seatPitch.kick(45.0F * impact);
				this.squash.kick(-1.6F * impact * m.squash - 0.4F);
				this.rightLegLimb.kick(-170.0F * impact, 40.0F * impact);
				this.leftLegLimb.kick(-140.0F * impact, -40.0F * impact);
				this.flap.kick(160.0F * impact);
				this.jiggle.kick(-1.0F * impact * Math.max(0.0F, m.squash - 1.0F));
			}
			this.cFallSpeed = 0.0F;
		}
		this.cWasGrounded = in.carrierOnGround || in.carryFlight != 0;

		// ---- Poses de emoción (como en Nova): corriendo "¡wiii!", cayendo se asusta ----
		boolean airborne = !in.carrierOnGround && in.carryFlight == 0;
		this.sprintPose = approach(this.sprintPose, !airborne && speed > 4.8F && in.carryFlight == 0 ? 1.0F : 0.0F, dt, speed > 4.8F ? 0.25F : 0.4F);
		this.carryFallPose = approach(this.carryFallPose, airborne && this.cvU < -6.0F ? 1.0F : 0.0F, dt, 0.15F);
		float thrill = Math.max(Math.max(this.sprintPose, this.carryFallPose), creative ? Mth.clamp(speed / 12.0F, 0.0F, 1.0F) : 0.0F);
		this.excitement = approach(this.excitement, thrill, dt, thrill > this.excitement ? 0.6F : 4.0F);
		this.elytraBlend = approach(this.elytraBlend, elytra ? 1.0F : 0.0F, dt, 0.25F);
		this.flightBlend = approach(this.flightBlend, creative ? 1.0F : 0.0F, dt, 0.3F);
		float flying = Math.max(this.elytraBlend, this.flightBlend);
		float grounded = 1.0F - flying;

		// ---- Resortes del asiento (todo el cuerpo gira sobre donde se apoya) ----
		float rock = -(this.cvF * 0.45F + this.caF * 0.22F);
		this.seatPitch.update(Mth.clamp(rock, -10.0F, 8.0F) * grounded * m.lean, 9.0F * m.stiffness, 0.32F, dt);
		float fling = this.cvF * this.cTurn * DEG;
		this.seatRoll.update(Mth.clamp(this.caS * 0.18F + fling * 0.9F, -8.0F, 8.0F) * grounded * m.lean, 9.0F * m.stiffness, 0.35F, dt);
		this.seatTwist.update(Mth.clamp(-this.cTurn * 0.025F, -10.0F, 10.0F) * (1.0F - this.elytraBlend), 7.0F, 0.45F, dt);
		this.seatBob.update(Mth.clamp(this.caU * 0.03F, -0.6F, 0.8F) * grounded, 15.0F * m.stiffness, 0.28F * m.damping, dt);
		this.squash.update(0.0F, 16.0F * m.stiffness, 0.32F * m.damping, dt);
		this.flap.update(0.0F, 9.0F, 0.3F, dt);
		this.jiggle.update(0.0F, 13.0F, 0.12F, dt);

		// ---- Tranquilo encima de su dueño quieto: gestos y, con mucho rato, se duerme ----
		updateActions(in, t, dt);
		boolean still = speed < 0.3F && !airborne && in.carryFlight == 0 && Math.abs(this.cTurn) < 40.0F && !busy(t);
		if (dt > 0.0F) {
			this.calm = still ? this.calm + dt : 0.0F;
		}
		this.sleepW = approach(this.sleepW, still && this.calm > 60.0F ? 1.0F : 0.0F, dt, still ? 1.8F : 0.2F);
		updateCarryFidget(still && this.sleepW < 0.2F, dt);

		float n1 = Mth.sin(t * 0.55F) + 0.6F * Mth.sin(t * 0.91F + 1.3F);
		float n2 = Mth.sin(t * 0.37F + 0.4F) + 0.5F * Mth.sin(t * 1.17F);
		float awake = 1.0F - this.sleepW;

		// ---- Pose base según dónde va ----
		p.pivotDrop = 9.0F;
		// Sentado de verdad: la base del cuerpo apoyada en tu cabeza o en tu hombro (no sobre las piernas)
		p.bodyY += 2.0F;
		float hold = 1.0F - flying;
		// Se agarra más fuerte cuanto más movimiento hay (corriendo, saltando o cayendo)
		float clutch = Mth.clamp(this.grip.value, 0.0F, 1.0F);
		if (head) {
			// Agarrado a tu cabeza: en la coronilla, asomado hacia delante, con las manos bajando por los lados de tu
			// cabeza (sujetándola por las sienes) y las piernas abrazándola por detrás
			p.bodyPitch += 5.0F + 3.0F * clutch;
			p.rightArmPitch += (-10.0F - 6.0F * clutch) * hold;
			p.leftArmPitch += (-10.0F - 6.0F * clutch) * hold;
			p.rightArmY += 5.5F * hold;
			p.leftArmY += 5.5F * hold;
			p.rightArmRoll += (-7.0F - 4.0F * clutch) * hold;
			p.leftArmRoll -= (-7.0F - 4.0F * clutch) * hold;
			p.rightLegPitch += 38.0F;
			p.leftLegPitch += 38.0F;
			p.rightLegZ += 3.0F;
			p.leftLegZ += 3.0F;
			p.rightLegY += 2.5F;
			p.leftLegY += 2.5F;
			p.rightLegRoll += -5.0F;
			p.leftLegRoll -= -5.0F;
		} else {
			// En el borde de tu hombro con las piernas colgando por delante; con el brazo de dentro te abraza la cabeza
			// (la mano en tu sien) y con el de fuera se sujeta del hombro
			p.rightLegPitch += -28.0F;
			p.leftLegPitch += -28.0F;
			p.rightLegZ += -4.5F;
			p.leftLegZ += -4.5F;
			p.rightLegY += 3.0F;
			p.leftLegY += 3.0F;
			p.rightLegRoll += 3.0F;
			p.leftLegRoll -= 3.0F;
			// El brazo de dentro, alzado y con la palma apoyada en el lado de tu cabeza (recto, pegado a ella; aprieta un
			// poco más cuando se agarra fuerte)
			float hug = (0.5F + 3.0F * clutch) * hold;
			if (innerIsLeft) {
				p.leftArmPitch += -150.0F * hold;
				p.leftArmRoll += hug;
				p.leftArmReach = hold;
				p.rightArmPitch += 8.0F;
				p.rightArmY += 3.0F;
				p.rightArmRoll -= 4.0F;
			} else {
				p.rightArmPitch += -150.0F * hold;
				p.rightArmRoll -= hug;
				p.rightArmReach = hold;
				p.leftArmPitch += 8.0F;
				p.leftArmY += 3.0F;
				p.leftArmRoll += 4.0F;
			}
			// Se apoya en tu cabeza
			p.bodyRoll += (innerIsLeft ? 7.0F : -7.0F) * hold;
		}

		// ---- Asiento con física ----
		p.bodyPitch += this.seatPitch.value;
		p.bodyRoll += this.seatRoll.value;
		p.bodyYaw += this.seatTwist.value;
		p.bodyY += Mth.clamp(this.seatBob.value, -0.8F, 1.2F);
		float sq = Mth.clamp(this.squash.value + this.jiggle.value, -0.3F, 0.25F);
		p.scaleY *= 1.0F + sq;
		p.scaleX *= 1.0F - sq * 0.5F;
		p.scaleZ *= 1.0F - sq * 0.5F;

		// ---- Piernas y brazos como péndulos (gravedad, viento y golpes) ----
		if (dt > 0.0F) {
			float tiltX = -this.seatPitch.value;
			float tiltZ = -this.seatRoll.value;
			float windX = Mth.clamp(this.cvF * 3.2F + this.caF * 0.4F, -30.0F, 40.0F);
			float windZ = -Mth.clamp(this.cvS * 2.5F, -15.0F, 15.0F) + Mth.clamp(this.cTurn * 0.012F, -10.0F, 10.0F);
			float legSplit = 10.0F * this.carryFallPose + 4.0F * this.sprintPose;
			// En la cabeza las piernas se apoyan: casi no bajan, solo suben con los botes
			float legGravity = head ? 0.25F : 0.8F;
			this.rightLegLimb.update(Mth.clamp(legGravity * tiltX, -40.0F, 40.0F) + windX * grounded, Mth.clamp(0.8F * tiltZ, -30.0F, 30.0F) + windZ + legSplit, dt);
			this.leftLegLimb.update(Mth.clamp(legGravity * tiltX, -40.0F, 40.0F) * 0.92F + windX * grounded, Mth.clamp(0.8F * tiltZ, -30.0F, 30.0F) + windZ - legSplit, dt);
			float armWind = Mth.clamp(this.cvF * 2.0F + this.caF * 0.3F, -20.0F, 26.0F);
			this.rightArmLimb.update(armWind * 0.5F * grounded, 0.0F, dt);
			this.leftArmLimb.update(armWind * 0.5F * grounded, 0.0F, dt);
			this.grip.update(this.excitement > 0.5F || this.carryFallPose > 0.3F || this.scaredW > 0.3F ? 1.0F : 0.0F, 10.0F, 0.5F, dt);
		}
		float legX = head ? Math.min(this.rightLegLimb.x(), 6.0F) : this.rightLegLimb.x();
		float legXL = head ? Math.min(this.leftLegLimb.x(), 6.0F) : this.leftLegLimb.x();
		p.rightLegPitch += legX * grounded;
		p.leftLegPitch += legXL * grounded;
		p.rightLegRoll += this.rightLegLimb.z() * grounded;
		p.leftLegRoll += this.leftLegLimb.z() * grounded;
		p.rightArmPitch += this.rightArmLimb.x() * 0.35F * grounded;
		p.leftArmPitch += this.leftArmLimb.x() * 0.35F * grounded;
		float spread = Mth.clamp(this.flap.value, -15.0F, 90.0F);
		p.rightArmRoll += spread * 0.5F;
		p.leftArmRoll -= spread * 0.5F;

		// ---- Emoción: los brazos arriba ("¡wiii!") corriendo; cayendo, del susto ----
		float wiii = Math.max(this.sprintPose * 0.8F, this.carryFallPose) * grounded;
		p.rightArmPitch += -105.0F * wiii;
		p.leftArmPitch += -105.0F * wiii;
		p.rightArmRoll += 10.0F * wiii + Mth.sin(t * 11.0F) * 6.0F * this.excitement;
		p.leftArmRoll -= 10.0F * wiii + Mth.sin(t * 11.0F + 1.0F) * 6.0F * this.excitement;

		// ---- Elytra: aferrado contra el viento, las piernas ondeando atrás ----
		if (this.elytraBlend > 0.001F) {
			float e = this.elytraBlend;
			float wind = Mth.clamp(speed / 30.0F, 0.0F, 1.0F);
			float flutter = Mth.sin(t * 17.0F) * (3.0F + 9.0F * wind);
			p.bodyPitch += (10.0F + 6.0F * wind) * e;
			p.rightLegPitch += (90.0F + flutter) * e;
			p.leftLegPitch += (90.0F - flutter) * e;
			p.rightArmPitch += 30.0F * e;
			p.leftArmPitch += 30.0F * e;
			p.rightArmRoll += 4.0F * e;
			p.leftArmRoll -= 4.0F * e;
			p.bodyRoll += Mth.sin(t * 9.0F) * 2.0F * wind * e;
			p.scaleY *= 1.0F - 0.05F * wind * e;
		}

		// ---- Vuelo creativo: "vuela" él también con los brazos abiertos y patalea despacio ----
		if (this.flightBlend > 0.001F) {
			float f = this.flightBlend;
			float fast = Mth.clamp(speed / 10.0F, 0.0F, 1.0F);
			p.rightArmPitch += (-75.0F - 30.0F * fast) * f;
			p.leftArmPitch += (-75.0F - 30.0F * fast) * f;
			p.rightArmRoll += (35.0F - 20.0F * fast) * f;
			p.leftArmRoll -= (35.0F - 20.0F * fast) * f;
			float kick = Mth.sin(t * 3.2F) * 16.0F;
			p.rightLegPitch += (head ? 40.0F : 10.0F) * f + kick * f;
			p.leftLegPitch += (head ? 40.0F : 10.0F) * f - kick * f;
			p.bodyPitch += (-4.0F - 6.0F * fast) * f;
			p.bodyY += Mth.sin(t * 2.0F) * 0.6F * f;
		}

		// ---- Respiración y balanceo tranquilo ----
		float breathHz = 0.3F - 0.12F * this.sleepW + 0.3F * this.excitement;
		this.breathPhase = wrap(this.breathPhase + dt * breathHz * TAU);
		float breath = Mth.sin(this.breathPhase);
		p.scaleY *= 1.0F + (0.014F + 0.012F * this.sleepW) * breath;
		float calmW = Mth.clamp(1.0F - speed / 2.0F, 0.0F, 1.0F) * grounded;
		p.bodyRoll += 1.0F * n1 * calmW * awake;
		p.bodyYaw += 2.5F * n2 * calmW * awake;

		// ---- Dormido encima de ti ----
		float sleepSide = (this.seed & 1) == 0 ? 1.0F : -1.0F;
		p.bodyPitch += 8.0F * this.sleepW;
		p.bodyRoll += 4.0F * sleepSide * this.sleepW;

		// ---- Gestos ----
		if (this.carryFidget != null) {
			applyCarryFidget(this.carryFidget, Mth.clamp(this.carryFidgetTime / this.carryFidget.seconds, 0.0F, 1.0F),
					calmW * awake, head, innerIsLeft);
		}
		applyHappy(t, m, onShoulder && innerIsLeft ? 0.0F : 1.0F, onShoulder && !innerIsLeft ? 0.0F : 1.0F);
		// Encima de ti también baila (sin pasos), tiembla agarrado con los truenos y se estira al despertarse
		float freeR = onShoulder && !innerIsLeft ? 0.0F : 1.0F;
		float freeL = onShoulder && innerIsLeft ? 0.0F : 1.0F;
		applyDance(dt, m, freeR * (head ? 0.0F : 1.0F), freeL * (head ? 0.0F : 1.0F), this.danceW * 0.6F * (1.0F - flyingWeight()), 0.0F);
		applyScared(t, m, this.scaredW, 0.6F);
		applyWake(t, m, freeR, freeL, 0.6F);
		// Mojado encima de ti también se sacude (con más cuidado, para no caerse)
		this.wetW = approach(this.wetW, in.wet ? 1.0F : 0.0F, dt, in.wet ? 0.4F : 0.9F);
		applyShake(in.shakeProgress, 0.65F, m);

		// Mira hacia donde miras (lo que tú miras lo pone el modelo); dormido, nada
		p.lookWeight = awake;

		// Las piernas cuelgan: compensan buena parte del balanceo del asiento
		p.rightLegRoll -= p.bodyRoll * 0.5F;
		p.leftLegRoll -= p.bodyRoll * 0.5F;
	}

	private void updateCarryFidget(boolean quiet, float dt) {
		if (dt <= 0.0F) {
			return;
		}
		if (!quiet) {
			this.carryFidget = null;
			this.nextFidgetAt = 4.0F + this.random.nextFloat() * 6.0F;
			return;
		}
		if (this.carryFidget != null) {
			this.carryFidgetTime += dt;
			if (this.carryFidgetTime >= this.carryFidget.seconds) {
				this.carryFidget = null;
				this.nextFidgetAt = this.calm + 6.0F + this.random.nextFloat() * 9.0F;
			}
		} else if (this.calm >= this.nextFidgetAt) {
			CarryFidget[] all = CarryFidget.values();
			CarryFidget pick = all[this.random.nextInt(all.length)];
			if (pick == this.lastCarryFidget) {
				pick = all[(pick.ordinal() + 1) % all.length];
			}
			this.carryFidget = pick;
			this.lastCarryFidget = pick;
			this.carryFidgetTime = 0.0F;
		}
	}

	private void applyCarryFidget(CarryFidget f, float p, float w, boolean head, boolean innerIsLeft) {
		if (w <= 0.001F) {
			return;
		}
		BlockmatePose o = this.pose;
		float e = envelope(p) * w;
		switch (f) {
			case LOOK_AROUND -> {
				o.bodyYaw += keys(p, new float[] {0.0F, 0.18F, 0.42F, 0.62F, 0.85F, 1.0F}, 0.0F, 28.0F, 28.0F, -24.0F, -24.0F, 0.0F) * w;
				this.glanceX = keys(p, new float[] {0.0F, 0.14F, 0.42F, 0.56F, 0.85F, 1.0F}, 0.0F, -1.3F, -1.1F, 1.3F, 1.1F, 0.0F);
			}
			case KICK -> {
				float kick = Mth.sin(p * TAU * 3.0F);
				o.rightLegPitch += (head ? -14.0F : 26.0F) * kick * e;
				o.leftLegPitch -= (head ? -14.0F : 26.0F) * kick * e;
			}
			case DRUM -> {
				// Tamborilea con las manos (en la cabeza, sobre tu cabeza; en el hombro, sobre su regazo)
				float beat = Mth.sin(p * TAU * 5.0F);
				o.rightArmPitch += -22.0F * Math.max(0.0F, beat) * e;
				o.leftArmPitch += -22.0F * Math.max(0.0F, -beat) * e;
				o.bodyY -= 0.3F * Math.abs(beat) * e;
			}
			case WAVE -> {
				float up = keys(p, new float[] {0.0F, 0.2F, 0.8F, 1.0F}, 0.0F, 1.0F, 1.0F, 0.0F) * w;
				// Saluda con el brazo de fuera (en la cabeza, el derecho)
				if (head || innerIsLeft) {
					o.rightArmPitch += -110.0F * up;
					o.rightArmRoll += (10.0F + Mth.sin(p * 26.0F) * 14.0F) * up;
				} else {
					o.leftArmPitch += -110.0F * up;
					o.leftArmRoll -= (10.0F + Mth.sin(p * 26.0F) * 14.0F) * up;
				}
			}
			case YAWN -> {
				float big = keys(p, new float[] {0.0F, 0.35F, 0.65F, 1.0F}, 0.0F, 1.0F, 1.0F, 0.0F) * w;
				o.scaleY *= 1.0F + 0.05F * big;
				o.bodyPitch += -6.0F * big;
				this.yawnClose = big;
			}
		}
	}

	// =====================================================================================================
	// Cara: mirada, vistazos y parpadeo
	// =====================================================================================================

	/** Cuánto cierra los ojos un gesto de este cuadro (bostezo, rascarse). */
	private float yawnClose;

	private void updateFace(Input in, float dt) {
		BlockmatePose p = this.pose;
		float t = this.time;

		// Vistazos: los ojos saltan a otro punto cada pocos segundos cuando está tranquilo
		if (t >= this.nextGlance) {
			boolean scared = this.scaredW > 0.5F;
			// Asustado mira a todos lados, rápido
			this.nextGlance = t + (scared ? 0.25F + this.random.nextFloat() * 0.4F : 1.2F + this.random.nextFloat() * 2.6F);
			boolean calmNow = this.calm > 1.5F || scared;
			float reach = scared ? 1.3F : 0.7F;
			this.glanceTargetX = calmNow ? (this.random.nextFloat() * 2.0F - 1.0F) * reach : 0.0F;
			this.glanceTargetY = calmNow ? (this.random.nextFloat() * 2.0F - 1.0F) * 0.4F : 0.0F;
		}
		float targetX = this.glanceTargetX + this.glanceX;
		float targetY = this.glanceTargetY + this.glanceY;
		this.glanceX = 0.0F;
		this.glanceY = 0.0F;
		this.eyeX.update(Mth.clamp(targetX, -1.6F, 1.6F), 30.0F, 0.75F, dt);
		this.eyeY.update(Mth.clamp(targetY, -1.0F, 1.0F), 30.0F, 0.75F, dt);
		p.eyeX = this.eyeX.value;
		p.eyeY = this.eyeY.value;

		// Apertura según el ánimo
		float open = 1.0F;
		open = Mth.lerp(this.combatW, open, 0.72F);
		open = Mth.lerp(this.tiredW, open, 0.6F);
		open = Mth.lerp(this.interestW, open, 1.15F);
		open = Mth.lerp(Math.max(this.fallW, this.carryFallPose), open, 1.25F);
		if (this.carriedMode) {
			// Con elytras a toda velocidad entrecierra los ojos por el viento; emocionado, sonríe con los ojos
			open = Mth.lerp(this.elytraBlend * 0.8F, open, 0.45F);
			open = Mth.lerp(this.sprintPose * 0.6F, open, 0.55F);
		}
		float happy = (t - this.happyStart) / 1.8F;
		if (happy >= 0.0F && happy < 1.0F) {
			open = Mth.lerp(envelope(Math.min(1.0F, happy * 1.4F)), open, 0.45F);
		}
		float hurtAge = t - this.hurtStart;
		if (hurtAge >= 0.0F && hurtAge < 0.4F) {
			open = Mth.lerp(envelope(hurtAge / 0.4F), open, 0.3F);
		}
		open = Mth.lerp(this.yawnClose, open, 0.15F);
		this.yawnClose = 0.0F;
		open = Mth.lerp(this.wetW * 0.5F, open, 0.7F);
		open = Mth.lerp(this.joySquint, open, 0.5F);
		this.joySquint = 0.0F;
		open = Mth.lerp(this.scaredW, open, 1.3F);
		open = Mth.lerp(Mth.clamp(this.shakeSquint * 1.6F, 0.0F, 1.0F), open, 0.12F);
		this.shakeSquint = 0.0F;
		open = Mth.lerp(this.sleepW, open, 0.1F);

		// Parpadeo irregular, a veces doble
		if (t >= this.nextBlink) {
			this.blinkStart = t;
			this.doubleBlink = this.random.nextFloat() < 0.25F;
			this.nextBlink = t + 2.0F + this.random.nextFloat() * 4.0F;
		}
		float bt = t - this.blinkStart;
		float closed = Math.max(blink(bt), this.doubleBlink ? blink(bt - 0.24F) : 0.0F);
		p.eyeScale = Math.max(0.1F, open * (1.0F - 0.88F * closed));
		// Los ojos casi cerrados bajan hacia la mitad, como párpados
		p.eyeY += (1.0F - Math.min(1.0F, p.eyeScale)) * 1.0F;
	}

	private float glanceTargetX, glanceTargetY;

	/** Curva de un parpadeo: cierra en 50 ms, aguanta 40 ms y abre en 80 ms. */
	private static float blink(float x) {
		if (x < 0.0F || x > 0.17F) {
			return 0.0F;
		}
		if (x < 0.05F) {
			return x / 0.05F;
		}
		if (x < 0.09F) {
			return 1.0F;
		}
		return 1.0F - (x - 0.09F) / 0.08F;
	}

	// =====================================================================================================
	// Por dentro
	// =====================================================================================================

	/** Una pierna o un brazo que cuelga: dos resortes (adelante/atrás y de lado) con su propio ritmo. */
	private static final class Limb {
		final Spring swing = new Spring();
		final Spring sway = new Spring();
		private final float omega;
		private final float zeta;

		Limb(float omega, float zeta) {
			this.omega = omega;
			this.zeta = zeta;
		}

		void update(float targetX, float targetZ, float dt) {
			this.swing.update(targetX, this.omega, this.zeta, dt);
			this.sway.update(targetZ, this.omega * 1.08F, this.zeta * 1.1F, dt);
			// Tope de las articulaciones: un golpe muy fuerte no lo deja dando vueltas
			if (Math.abs(this.swing.value) > 70.0F) {
				this.swing.value = Math.copySign(70.0F, this.swing.value);
				this.swing.velocity *= -0.3F;
			}
			if (Math.abs(this.sway.value) > 40.0F) {
				this.sway.value = Math.copySign(40.0F, this.sway.value);
				this.sway.velocity *= -0.3F;
			}
		}

		float x() {
			return this.swing.value;
		}

		float z() {
			return this.sway.value;
		}

		void kick(float swingVelocity, float swayVelocity) {
			this.swing.kick(swingVelocity);
			this.sway.kick(swayVelocity);
		}

		void reset() {
			this.swing.reset(0.0F);
			this.sway.reset(0.0F);
		}
	}

	/** Velocidad y aceleración del Blockmate desde su posición. false si se teletransportó (empieza de cero). */
	private boolean measure(double x, double y, double z, float yaw, float dt) {
		double dx = x - this.px;
		double dy = y - this.py;
		double dz = z - this.pz;
		float dyaw = Mth.wrapDegrees(yaw - this.lastYaw);
		this.px = x;
		this.py = y;
		this.pz = z;
		this.lastYaw = yaw;
		if (dx * dx + dy * dy + dz * dz > 4.0D) {
			this.vx = this.vy = this.vz = this.ax = this.az = this.rawVy = this.yawRate = this.slowForward = 0.0F;
			return false;
		}
		float nvx = approach(this.vx, Mth.clamp((float) (dx / dt), -20.0F, 20.0F), dt, 0.06F);
		float nvz = approach(this.vz, Mth.clamp((float) (dz / dt), -20.0F, 20.0F), dt, 0.06F);
		this.rawVy = Mth.clamp((float) (dy / dt), -40.0F, 40.0F);
		this.vy = approach(this.vy, this.rawVy, dt, 0.04F);
		this.ax = approach(this.ax, Mth.clamp((nvx - this.vx) / dt, -60.0F, 60.0F), dt, 0.08F);
		this.az = approach(this.az, Mth.clamp((nvz - this.vz) / dt, -60.0F, 60.0F), dt, 0.08F);
		this.vx = nvx;
		this.vz = nvz;
		this.yawRate = approach(this.yawRate, Mth.clamp(dyaw / dt, -720.0F, 720.0F), dt, 0.08F);
		return true;
	}

	private void decayMotion(float dt) {
		this.vx = approach(this.vx, 0.0F, dt, 0.1F);
		this.vy = approach(this.vy, 0.0F, dt, 0.1F);
		this.vz = approach(this.vz, 0.0F, dt, 0.1F);
		this.ax = approach(this.ax, 0.0F, dt, 0.1F);
		this.az = approach(this.az, 0.0F, dt, 0.1F);
		this.yawRate = approach(this.yawRate, 0.0F, dt, 0.1F);
		this.rawVy = 0.0F;
	}

	/** Cómo se mueve quien lo lleva, en su propio marco (adelante, derecha, arriba). */
	private void measureCarrier(Input in, float dt) {
		double dx = in.carrierX - this.cpx;
		double dy = in.carrierY - this.cpy;
		double dz = in.carrierZ - this.cpz;
		float dyaw = Mth.wrapDegrees(in.carrierYaw - this.cLastYaw);
		this.cpx = in.carrierX;
		this.cpy = in.carrierY;
		this.cpz = in.carrierZ;
		this.cLastYaw = in.carrierYaw;
		if (dx * dx + dy * dy + dz * dz > 64.0D) {
			this.cvF = this.cvS = this.cvU = this.caF = this.caS = this.caU = this.cTurn = 0.0F;
			return;
		}
		double yaw = Math.toRadians(in.carrierYaw);
		double forwardX = -Math.sin(yaw), forwardZ = Math.cos(yaw);
		double rightX = -Math.cos(yaw), rightZ = -Math.sin(yaw);
		float rawForward = (float) ((dx * forwardX + dz * forwardZ) / dt);
		float rawSide = (float) ((dx * rightX + dz * rightZ) / dt);
		float rawUp = (float) (dy / dt);
		float nextForward = approach(this.cvF, Mth.clamp(rawForward, -60.0F, 60.0F), dt, 0.07F);
		float nextSide = approach(this.cvS, Mth.clamp(rawSide, -60.0F, 60.0F), dt, 0.07F);
		float nextUp = approach(this.cvU, Mth.clamp(rawUp, -80.0F, 80.0F), dt, 0.05F);
		this.caF = approach(this.caF, Mth.clamp((nextForward - this.cvF) / dt, -80.0F, 80.0F), dt, 0.06F);
		this.caS = approach(this.caS, Mth.clamp((nextSide - this.cvS) / dt, -80.0F, 80.0F), dt, 0.06F);
		this.caU = approach(this.caU, Mth.clamp((nextUp - this.cvU) / dt, -80.0F, 80.0F), dt, 0.04F);
		this.cvF = nextForward;
		this.cvS = nextSide;
		this.cvU = nextUp;
		this.cTurn = approach(this.cTurn, Mth.clamp(dyaw / dt, -1500.0F, 1500.0F), dt, 0.08F);
	}

	private void restart(Input in, boolean carried) {
		this.initialized = true;
		this.carriedMode = carried;
		this.px = in.x;
		this.py = in.y;
		this.pz = in.z;
		this.lastYaw = in.bodyYaw;
		this.vx = this.vy = this.vz = this.ax = this.az = this.rawVy = this.yawRate = this.slowForward = 0.0F;
		this.wasGrounded = in.onGround || in.inWater;
		this.rising = false;
		this.airTime = 0.0F;
		this.peakFall = 0.0F;
		this.lastStep = Mth.floor(in.walkPos * 2.0F / STRIDE);
		this.cpx = in.carrierX;
		this.cpy = in.carrierY;
		this.cpz = in.carrierZ;
		this.cLastYaw = in.carrierYaw;
		this.cvF = this.cvS = this.cvU = this.caF = this.caS = this.caU = this.cTurn = 0.0F;
		this.cWasGrounded = in.carrierOnGround || in.carryFlight != 0;
		this.cFallSpeed = 0.0F;
		this.cLastStep = Mth.floor(in.carrierWalkPos / CARRY_STEP);
		this.sprintPose = this.carryFallPose = this.excitement = 0.0F;
		this.elytraBlend = in.carryFlight == 1 ? 1.0F : 0.0F;
		this.flightBlend = in.carryFlight == 2 ? 1.0F : 0.0F;

		boolean sitting = in.sitting && (in.onGround || in.inWater);
		this.walkW = sitting ? 0.0F : Mth.clamp(in.walkSpeed * 1.5F, 0.0F, 1.0F);
		this.runW = 0.0F;
		this.sitW = sitting ? 1.0F : 0.0F;
		this.sleepW = in.sleepy && sitting ? 1.0F : 0.0F;
		this.airW = in.onGround || in.inWater || in.gui || carried ? 0.0F : 1.0F;
		this.fallW = 0.0F;
		this.swimW = in.inWater && !in.onGround && !carried ? 1.0F : 0.0F;
		this.combatW = in.aggressive ? 1.0F : 0.0F;
		this.tiredW = in.lowHealth ? 1.0F : 0.0F;
		this.interestW = in.interested ? 1.0F : 0.0F;
		this.calm = 0.0F;
		this.lastHurtTime = in.hurtTime;
		this.lastHappy = in.happyTicks;
		this.lastCelebrate = in.celebrateTicks;
		this.wetW = in.wet ? 1.0F : 0.0F;
		this.floatY.reset(0.0F);
		this.lastEat = in.eatTicks;
		this.lastWake = in.wakeTicks;
		this.lastGreet = in.greetTicks;
		this.lastScared = in.scaredTicks;
		this.eatStart = in.eatTicks > 0 ? this.time - (EAT_SECONDS - in.eatTicks / 20.0F) : -10.0F;
		this.wakeStart = in.wakeTicks > 0 ? this.time - (WAKE_SECONDS - in.wakeTicks / 20.0F) : -10.0F;
		this.greetStart = in.greetTicks > 0 ? this.time - (GREET_SECONDS - in.greetTicks / 20.0F) : -10.0F;
		this.danceW = in.dancing ? 1.0F : 0.0F;
		this.scaredW = in.scaredTicks > 0 ? 1.0F : 0.0F;
		this.cuddleW = in.cuddling ? 1.0F : 0.0F;
		this.fidget = null;
		this.carryFidget = null;
		for (Spring spring : new Spring[] {this.lean, this.bank, this.squash, this.tuck, this.armLag, this.flap, this.flinch,
				this.jiggle, this.seatPitch, this.seatRoll, this.seatTwist, this.seatBob, this.grip}) {
			spring.reset(0.0F);
		}
		for (Limb limb : new Limb[] {this.rightLegLimb, this.leftLegLimb, this.rightArmLimb, this.leftArmLimb}) {
			limb.reset();
		}
	}

	/** Ninguna suma rara (NaN o infinito) llega al modelo. */
	private void sanitize() {
		BlockmatePose p = this.pose;
		float[] all = {p.bodyX, p.bodyY, p.bodyZ, p.bodyPitch, p.bodyYaw, p.bodyRoll, p.scaleX, p.scaleY, p.scaleZ,
				p.rightLegPitch, p.leftLegPitch, p.rightLegRoll, p.leftLegRoll, p.rightLegYaw, p.leftLegYaw, p.rightLegY, p.leftLegY,
				p.rightArmPitch, p.leftArmPitch, p.rightArmRoll, p.leftArmRoll, p.rightArmYaw, p.leftArmYaw, p.eyeScale, p.eyeX, p.eyeY, p.spin,
				p.rightLegZ, p.leftLegZ, p.rightArmY, p.leftArmY, p.rightArmZ, p.leftArmZ, p.rightArmReach, p.leftArmReach,
				p.sitting, p.pivotDrop, p.lookWeight};
		for (float v : all) {
			if (!Float.isFinite(v)) {
				this.pose.reset();
				this.initialized = false;
				return;
			}
		}
	}

	/** 1 si la mano está libre para gestos; menos si sujeta algo (los gestos la mueven menos). */
	private static float handFree(WeaponKind kind) {
		return kind == WeaponKind.NONE ? 1.0F : 0.0F;
	}

	static float approach(float current, float target, float dt, float tau) {
		return current + (target - current) * (1.0F - (float) Math.exp(-dt / tau));
	}

	private static float wrap(float angle) {
		return angle > TAU ? angle - TAU * (float) Math.floor(angle / TAU) : angle;
	}

	static float smoothstep(float from, float to, float x) {
		float v = Mth.clamp((x - from) / (to - from), 0.0F, 1.0F);
		return v * v * (3.0F - 2.0F * v);
	}

	/** Curva suave 0 -> 1 -> 0. */
	static float envelope(float progress) {
		return Mth.sin(Mth.clamp(progress, 0.0F, 1.0F) * (float) Math.PI);
	}

	/** Interpola una serie de claves (tiempos de 0 a 1 en orden) con Catmull-Rom: pasa por todas sin esquinas. */
	static float keys(float t, float[] times, float... values) {
		int n = times.length;
		if (t <= times[0]) {
			return values[0];
		}
		if (t >= times[n - 1]) {
			return values[n - 1];
		}
		int i = 0;
		while (i < n - 2 && t > times[i + 1]) {
			i++;
		}
		float span = times[i + 1] - times[i];
		float u = span <= 0.0F ? 0.0F : (t - times[i]) / span;
		float p0 = values[Math.max(0, i - 1)];
		float p1 = values[i];
		float p2 = values[i + 1];
		float p3 = values[Math.min(n - 1, i + 2)];
		float u2 = u * u, u3 = u2 * u;
		return 0.5F * ((2.0F * p1) + (-p0 + p2) * u + (2.0F * p0 - 5.0F * p1 + 4.0F * p2 - p3) * u2 + (-p0 + 3.0F * p1 - 3.0F * p2 + p3) * u3);
	}
}
