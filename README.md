# 🧱 Blockmates — Modern Reborn (Minecraft 26.3 / Fabric 0.20.1)

¡Los compañeros más leales, adorables y protectores regresan completamente renovados para la última era de Minecraft! **Blockmates** es una reimaginación moderna del mod **Blocklings**, reescrita para **Fabric Loader 0.20.1** y **Minecraft 26.3** (Java 25).

Convierte los bloques de tu mundo en criaturas vivientes con personalidad propia: cuídalos, aliméntalos, entrénalos en combate, equípalos con armas y escudos como a un verdadero jugador, adórnalos con flores, colócales mochilas en la espalda y desbloquea poderosas habilidades según su material.

---

## 🌟 Novedades Destacadas

* ⚔️ **Jugabilidad y Combate como un Jugador:**
  * **Armas en la mano principal:** Ponle espadas, hachas de combate, picos, tridentes, arcos o ballestas en su inventario (la primera ranura). Si tiene un arma a distancia, disparará flechas con precisión.
  * **Uso de Escudos en la mano secundaria:** Puede bloquear activamente ataques frontales y absorber daño a expensas de la durabilidad del escudo. ¡Cuidado! Si un mob lo ataca con un hacha, deshabilitará su guardia por 5 segundos con el sonido auténtico de ruptura de escudo.
* ⛏️ **Trabajo según la Herramienta (sin modo propio):**
  * Lo que lleva en la mano principal decide qué hace cuando está libre (sin pelear, no sentado, y cerca de ti en modo Seguir o de su puesto en modo Guardia):
    * **Pico:** mina menas cercanas (carbón, hierro, cobre, oro, lapislázuli, redstone, diamante, esmeralda y las del Nether), solo las que ese pico puede recoger.
    * **Hacha:** tala árboles (solo troncos con hojas cerca, nunca construcciones).
    * **Azada:** cosecha cultivos maduros y los replanta; también calabazas y sandías.
    * **Pala:** cava arena, grava y arcilla.
  * Camina hasta el bloque, tarda según la dureza y la herramienta, gasta durabilidad, gana XP y guarda los objetos en su inventario (lo que no cabe cae al suelo).
* 🎭 **Animaciones por Arma:** cada espada, hacha, pico, pala, azada, mazo, lanza, tridente, arco, ballesta y escudo tiene su propio golpe o postura; las armas pesadas son más lentas.
* 🌀 **Animación Procedural:** se mueven con resortes e inercia, no con poses fijas:
  * Al caminar dan pasos con rebote sin hundir los pies en el suelo; se inclinan al arrancar y al frenar, y hacia dentro en las curvas.
  * Se estiran al saltar, se aplastan al aterrizar (el slime como gelatina, los de piedra o metal casi nada) y manotean al caer.
  * Parpadean a ritmo irregular, miran a su alrededor, hacen gestos sin repetirse (estirarse, saludar, dar saltitos, golpear el suelo con el pie, bostezar) y se duermen si nadie les hace caso.
  * Reaccionan: se encogen al recibir un golpe, saltan de alegría al comer y celebran con un giro al subir de nivel.
  * Sentados, se apoyan en su base con las piernas estiradas delante y las manos a los lados.
  * Nadan a lo perrito: con la cabeza fuera del agua, reman con los brazos por delante, patalean detrás y salpican al avanzar.
  * Mojados (por el agua o la lluvia) se ven más oscuros y gotean; en cuanto se quedan quietos en tierra firme, o encima de ti, se sacuden el agua como un perro, con su sonido y sus gotas.
  * Cargados se agarran de verdad: en tu cabeza, con las manos por los lados y las piernas por detrás; en tu hombro, con la mano de dentro apoyada en tu cabeza y las piernas colgando por delante. Se mecen con tus pasos, se quedan atrás al arrancar y en las curvas, levantan los brazos al correr o caer, se pegan a ti con elytras y abren los brazos en vuelo creativo.
* 🐾 **Vida Propia:**
  * **Come con las dos manos:** sostiene la comida delante de la boca y la mordisquea, con migas y ruiditos; mientras come no se mueve y al terminar se alegra. Al domesticarlo, primero se come lo que le diste y luego verás si te aceptó (corazones) o no (humo).
  * **Baila** cuando suena un tocadiscos a menos de 8 bloques, incluso encima de tu cabeza.
  * **Duerme contigo:** cuando te acuestas va junto a tu cama y se duerme; al levantarte se estira y bosteza. En Guardia se queda de guardia, y sentado se duerme donde está si estás cerca.
  * **Te saluda al volver:** si estuviste lejos (o desconectado) más de un minuto, al verte se yergue, da dos saltitos y te saluda con la mano.
  * **Le asustan los truenos:** tiembla con los ojos muy abiertos y, si te está siguiendo, se esconde detrás de ti; encima de ti se agarra más fuerte.
* 🌸 **Adornos Florales en la Cabeza (Blockmate de Césped / Tierra):**
  * Dale cualquier flor vainilla con clic derecho y la portará sobre su cabeza como un adorno 3D.
  * ¿Quieres quitársela o cambiarla? Hazle `Shift + Clic derecho` con unas tijeras o con la mano vacía.
* 🍂 **Hojas y Esporas Reales para TODAS las Maderas:**
  * No solo el Cerezo suelta pétalos flotantes (`CHERRY_LEAVES`); **cada madera tiene sus propias partículas características**:
    * **Abedul:** Hojas doradas de álamo (`YELLOW_POPLAR_LEAVES`).
    * **Acacia:** Hojas anaranjadas (`ORANGE_POPLAR_LEAVES`).
    * **Jungla:** Esporas de flor floreciente (`FALLING_SPORE_BLOSSOM`).
    * **Manglar:** Esporas aéreas de manglar (`SPORE_BLOSSOM_AIR`).
    * **Carmesí:** Esporas carmesí brillantes del Nether (`CRIMSON_SPORE`).
    * **Distorsionado:** Esporas turquesa del Nether (`WARPED_SPORE`).
    * **Roble, Roble Oscuro y Abeto:** Follaje forestal (`PALE_OAK_LEAVES`).
* 🎒 **Una sola pantalla para todo (y Mochila con Cofre o Barril):**
  * Arriba, su nombre y lo que está haciendo, su vida en corazones, su nivel y su barra de experiencia. En medio, como en el caballo: su equipo (mano principal arriba, secundaria abajo), su modelo en 3D y su inventario de 9 ranuras. Abajo, tu inventario, para pasarle cosas con `Shift + clic`.
  * A la izquierda, una columna de botones con icono: sus cuatro modos (el activo con borde verde) y, debajo, su estación, subirlo a tu cabeza u hombro (o bajarlo) y empaquetarlo. Cada botón explica lo que hace al pasar el ratón.
  * Hazle clic derecho con un cofre o barril para ponerle una mochila visible en la espalda: con ella recoge automáticamente los objetos que caen cerca.
* 🧗 **Transporte en el Hombro / Cabeza & Vuelo con Elytras:**
  * Súbelo a tu cabeza o a un hombro cuando sea pequeño (Nivel ≤ 4) para cruzar ríos o explorar cuevas: va agarrado a ti como un accesorio, no te empuja y se ve en tu inventario aunque corras, saltes o vueles. Agáchate o usa «Bájate» en su pantalla para bajarlo.
  * ¡Si planeas con tus **Elytras**, tu Blockmate adoptará una pose aerodinámica contra el viento!
* 📦 **Empaquetado Portátil ("Pocket Blockmate"):**
  * Guárdalo como un cubo en tu inventario con el Silbato, con todos sus datos NBT, nivel y botín protegidos, ideal para cruzar portales del Nether o viajar distancias kilométricas.

---

## 🧭 Catálogo de Variantes y Habilidades

### 🌿 1. Los Compañeros de Inicio
* **Césped / Tierra:**
  * El primer amigo que encontrarás. Se domestica fácilmente con flores, semillas o tierra.
  * Transforma gradualmente la tierra infértil que pisa en bloques de césped fértil.
  * ¡Personalizable con cualquier flor en su cabeza!
* **Familia de las Maderas (*"Madera es Madera"*):**
  * Incluye Roble, Abedul, Abeto, Jungla, Acacia, Roble Oscuro, Manglar y Cerezo.
  * **Alimentación Universal:** Todas las maderas se alimentan entre sí con cualquier madera del juego (troncos, tablas, brotes o palos).
  * **Auto-regeneración:** Curan sus heridas pasivamente con el tiempo.
  * **Maderas del Nether (Carmesí y Distorsionada):**
    * Inmunes al fuego y la lava.
    * **Fuego en la cabeza encendible:** Hazles clic derecho con un Mechero o Carga Ígnea para prenderles una llama real en la cabeza (fuego normal en el Carmesí, fuego de almas en el Distorsionado); sus ataques quemarán a los enemigos durante 4 segundos y la llama ilumina como una antorcha móvil.
    * Son, junto con la Obsidiana, los únicos que resisten el fuego, y los únicos que pueden prender a sus enemigos.
    * **Extinción con Agua:** El fuego se apaga automáticamente al entrar en agua, lluvia o mares.

---

### ⚔️ 2. Línea de Minerales (Progresión y Combate)
* **Piedra / Deepslate:** El tanque accesible para el juego temprano.
* **Hierro:** Excelente armadura y balance para tus primeras incursiones en cuevas.
* **Oro:** Concede a su dueño un **aura constante de Velocidad** y **pacifica a los Piglins del Nether** para que no te ataquen mientras esté a tu lado.
* **Diamante:** Asesta **golpes críticos demoledores** con partículas brillantes y daño amplificado.
* **Netherite:** El titán ofensivo supremo. El que más fuerte golpea de todos y uno de los más duraderos, con gran resistencia al empuje (Knockback). No es inmune al fuego ni prende a sus enemigos, y en resistencia total lo supera el Blockmate de Obsidiana.

---

### ⚡ 3. Variantes con Mecánicas Especiales Únicas

#### 🥉 El Blockmate de Cobre (Óxido, Hacha y Panal)
* **Oxidación Progresiva:** Con el tiempo avanza por 4 fases (Normal ➔ Expuesto ➔ Degradado ➔ Oxidado). Cada nivel reduce su velocidad de movimiento un 10%, pero incrementa su armadura un 15%. **Mojado se oxida cuatro veces más rápido** (en el agua, con la lluvia o recién salido, hasta que se sacude).
* **Estatua Inmóvil de Cobre:** Al alcanzar el 100% de óxido (totalmente verde), se transforma en una **estatua pétrea inmóvil**: su velocidad pasa a 0 y gana +12 puntos de armadura.
* **Raspado con Hacha:** Haz clic derecho con cualquier hacha para raspar el óxido, descongelar la estatua y devolverle su velocidad con el sonido clásico de raspado.
* **Encerado con Panal:** Dale un Panal (Honeycomb) para bloquear permanentemente su etapa estética preferida.

#### 🍯 El Híbrido de Slime y Miel
* Una criatura gelatinosa mitad baba verde y mitad miel dorada elaborada con ambos materiales.
* Se alimenta indistintamente con bolas de slime, bloques de baba, miel o panales.
* **Ataque Pegajoso:** Aplica lentitud severa a sus objetivos y se cura a sí mismo en combate.
* **Imán de Botín:** Atrae y recoge automáticamente los ítems y minerales sueltos en el suelo hacia sí mismo.

#### 🛡️ Obsidiana: *"La Caja Fuerte con Patas"*
* Inmune al fuego, la lava y el daño por calor.
* **Núcleo Colapsado (Inmortalidad Exclusiva):** Cuando su salud llega a 0 en combate o cae en un mar de lava, **no desaparece**: se colapsa en un bloque indestructible en el suelo llamado **Núcleo de Blockmate Dormido**.
* **Protección Total de Botín:** Guarda intactos su nivel, nombre y **todo el contenido de su inventario de 9 espacios**. Solo debes hacer clic derecho en el suelo para revivirlo sano y salvo.

#### 🔮 Utilidades Mágicas y Tácticas
* **Sculk (Radar de Cuevas):** Detecta vibraciones hostiles tras las paredes en un radio de 16 bloques, emite partículas sónicas y aplica el contorno brillante (**Glowing**) a los monstruos para que nunca te tomen por sorpresa. Además, devora orbes de experiencia cercanos para subir de nivel.
* **Glowstone (Antorcha Móvil):** Ilumina dinámicamente el área donde camina (Nivel 15 de luz) y otorga Visión Nocturna constante a su dueño.
* **Lapis Lázuli (Catalizador de XP):** Cada golpe exitoso genera orbes de experiencia adicionales, ideal para granjas y encantamientos.
* **Esmeralda (Suerte del Héroe):** Concede los efectos de **Héroe de la Aldea** y **Suerte** a su dueño.

---

## 🧬 Cómo Conseguir Cada Tipo

* **En la naturaleza:** aparecen solos según el bioma. Césped en casi todo el mundo (a veces con una flor en la cabeza), cada madera en su bosque (abedul, abeto en la taiga, jungla, acacia en la sabana, roble oscuro, cerezo y manglar), Roble o Slime en los pantanos, Sculk en la Oscuridad Profunda, Piedra bajo tierra, y Carmesí y Distorsionado en sus bosques del Nether.
* **En la mesa de crafteo (nivel 1):** semillas de trigo y dos ingredientes más.

| Tipo | Ingredientes |
|---|---|
| Césped | Semillas + tierra (o césped, tierra gruesa, podzol) + una flor |
| Maderas | Semillas + un tronco (o tallo del Nether) + un brote; el tronco decide la madera |
| Piedra | Semillas + piedra (o roca, pizarra o pizarra rocosa) + carbón (o carbón vegetal) |
| Slime y Miel | Semillas + bloque de slime o de miel + bola de slime, panal o botella de miel |
| Sculk | Semillas + bloque de sculk (o catalizador) + fragmento de eco |

* **Minerales (mejorar a uno que ya tienes):** empaquétalo con el silbato y junta su ítem en la mesa de crafteo con un bloque de hierro, oro, diamante, cobre (o cobre en bruto), obsidiana (o llorosa), glowstone, esmeralda o lapislázuli. Conserva su nivel y gana 50 de experiencia.
* **Netherite:** en la mesa de herrería, con la plantilla de mejora de netherite, un Blockmate de Diamante empaquetado y un lingote de netherite.
* **Darle el material de otro tipo no lo transforma:** cada uno solo come lo suyo. La estatua de cobre no come hasta que la raspas.

---

## 🎮 Controles e Interacción

| Acción | Método en el Juego |
|---|---|
| **Domesticar** | Clic derecho con el alimento o material respectivo. Si es de otro jugador, al hacerle clic te dice de quién es. |
| **Modo Guardia** | Ataca a los monstruos que se acerquen a su puesto (radio de 12 bloques). En los demás modos solo defiende a su dueño o responde a quien lo ataca. |
| **Su pantalla** | Clic derecho con la mano vacía, `Shift + clic derecho` o la tecla `B` (el que miras o el más cercano; se cambia en Controles). Ahí están su vida, nivel, XP, equipo e inventario, y los botones de modo (*Sentar, Seguir, Guardia, Vagar*), estación, cabeza, hombro, bajarlo y empaquetarlo. Se cierra con `Esc`, `E` o `B`. |
| **Modo Seguir** | Te sigue de cerca sin ponerse a pasear: arranca cuando te alejas unos 4 bloques, se para a 2 y se teletransporta a tu lado si quedas a más de 12. |
| **Adornar con Flor** | Clic derecho con una flor (Blockmate de Césped). |
| **Retirar Flor** | `Shift + Clic Derecho` con tijeras o mano vacía. |
| **Equipar Armas / Escudos** | Solo desde su pantalla: colócalos en sus dos ranuras junto a su modelo. Hacerle clic derecho con un arma abre su pantalla. |
| **Equipar Mochila** | Clic derecho con un Cofre o Barril (mochila visible que recoge objetos cercanos). |
| **Encender Fuego (Nether)** | Clic derecho con Mechero o Carga Ígnea. |
| **Raspar Óxido / Cera** | Clic derecho con cualquier Hacha. |
| **Encerar Cobre** | Clic derecho con un Panal (Honeycomb). |
| **Subir a la Cabeza** | Clic derecho sobre el Blockmate con el Silbato en la mano principal (Nivel ≤ 4). |
| **Subir al Hombro** | Igual, con el Silbato en la mano secundaria y la principal vacía (hasta dos, uno por hombro). Agáchate para bajarlos. |
| **Empaquetar a Ítem** | `Shift + Clic derecho` sobre el Blockmate con el Silbato. |

---

## 🧰 Estaciones de Bloque

Abre su pantalla (clic derecho con la mano vacía o `B`) y pulsa el botón de su bloque, el primero bajo los modos. Se abre la pantalla normal del juego.

| Blockmate | Función |
|---|---|
| Maderas (también las del Nether) | Mesa de crafteo |
| Hierro | Yunque (cuesta experiencia, como el normal) |
| Obsidiana | Tu cofre de Ender |
| Netherite | Mesa de herrería |
| Diamante | Cortapiedras |
| Piedra | Horno: el mismo que el del juego (entrada, combustible y salida); sigue fundiendo aunque cierres la pantalla. No da experiencia |

**Pasivas:** Piedra da Resistencia a su dueño cercano, Hierro da Fuerza, la Obsidiana empuja a quien la golpea y el Diamante gasta la mitad de durabilidad.

---

## 🎺 Silbato de Blockmate

Crea el **Silbato de Blockmate** en la mesa de crafteo para convocar a todos tus compañeros domesticados en un radio de 32 bloques:
* Clic derecho normal: los despierta y los teletransporta a tu posición con partículas de portal.
* `Shift + Clic derecho`: alterna el modo de comportamiento de todos tus Blockmates a la vez.

---

## 📥 Requisitos e Instalación

1. **Minecraft 26.3**.
2. **[Fabric Loader](https://fabricmc.net/)** (versión `0.20.1` o superior).
3. **[Fabric API](https://modrinth.com/mod/fabric-api)** (obligatorio).
4. **Java 25**.
5. ¡Coloca el archivo `.jar` en tu carpeta `.minecraft/mods` y disfruta!

---

## 🤝 Créditos

* **BlueCube** — creó **Blokkit** (2014), el mod que empezó la idea de las mascotas-bloque. Blockmates no usa ningún archivo suyo.
* **WillR27** — creó **Blocklings** (GPL-3.0), el mod en el que se basa este proyecto. Varias texturas, el icono y el sonido del silbato vienen de ahí. ¡Gracias por la base!
* **Claude (Anthropic)** — programó el código del mod (reescritura para Minecraft 26.3 y Fabric 0.20.1, nuevas mecánicas, animaciones, GUI y documentación).
* **imkarlsanti** — idea, dirección del proyecto y pruebas (*vibe coding*).
* Parte de las texturas derivan de las texturas del propio Minecraft (© Mojang AB / Microsoft). Este proyecto no está afiliado a Mojang ni a Microsoft.

## 📜 Licencia

Licencia **GNU GPL v3.0** (ver `LICENSE` y `NOTICE.md`), la misma que Blocklings: software libre. Cualquiera puede usarlo, modificarlo, redistribuirlo e incluirlo en modpacks. Si distribuyes una versión modificada, debe llevar esta misma licencia, con su código y los créditos.
