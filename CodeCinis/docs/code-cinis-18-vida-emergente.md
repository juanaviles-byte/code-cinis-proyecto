> Fuente de la 18, limpia. Mandan `code-cinis-18-orden.md` y la bitácora: diez clases, duelos por turnos también entre personas y la mesa con la regla del terreno primero.

**01 / ORDEN AL DIRECTOR • EDICIÓN ACUMULATIVA**

**Code Cinis y el Juego de la Vida en Minecraft**

Una aldea lleva semanas reforzando los dos ramales que alimentan su compuerta. Cuanto más se parecen, peor funciona. Un jugador levanta tres bloques sobre una de las orillas. La campana vuelve a sonar.

**Encargo** Hacer que este descubrimiento sea posible en cualquier construcción equivalente. El servidor debe calcular qué ocurre mirando las caras vecinas de cada bloque marcado. El jugador decide qué construir y aprende al observar lo que cambia.

**Decisión de diseño** Usar el Juego de la Vida del video en una mesa de experimentación. Llevar su principio de reglas locales al terreno con una variante tridimensional propia. La geometría decide si una señal avanza, se divide, desaparece o vuelve a pasar.

> **Prueba decisiva** Retirar la misión, los nombres y el molino. Construir el mismo trazado en una cueva, girarlo y cambiar la salida por una lámpara. Debe conservar su comportamiento. Si requiere reconocer el plano, el diseño ha fallado.

## Orden de lectura y ejecución

| **Páginas** | **Trabajo del Director**                                       | **Resultado solicitado**                                                 |
|-------------|----------------------------------------------------------------|--------------------------------------------------------------------------|
| **2 a 5**   | Reproducir las reglas y construir los dos planos.              | Explicar el silencio y producir un ritmo sin programar la secuencia.     |
| **6 a 10**  | Conectar supervivencia, Micelio, clases y duelos.              | Una decisión útil para cualquier jugador y una ventaja propia por clase. |
| **11 a 14** | Implementar por etapas y contrastar resultados.                | Evidencia de guardado, rendimiento, privacidad y reversión.              |
| **15 a 33** | Conservar la campaña y la comparativa del manifiesto anterior. | Reutilizar el río, los oficios y las rutas personales como pruebas.      |

## Alcance de esta entrega

Documento interno. La revisión incluye una maqueta matemática probada fuera del juego. Las mecánicas nuevas son especificaciones para el Director. Verificar el código instalado antes de clasificar cualquier integración como jugable.

Base de trabajo Minecraft Java 1.20.1 · Forge 47.4.28 · Java 17. Mantener un solo paquete y mundos independientes. La cooperación simultánea depende de una sesión compartida compatible.

**02 / EXPERIMENTO DE REFERENCIA**

# **La mesa de las cinco brasas**

En el Pedestal, una aprendiz dejó cinco granos de ceniza sobre una cuadrícula de piedra. El dibujo cambió cuatro veces mientras su mano permanecía quieta. Cuando abrió el libro, encontró una pregunta escrita al margen. «¿Cuál de los cinco hizo todo el viaje?»

## Regla exacta del video

Presentar un campo lógico de 9 × 9 casillas en el libro abierto junto al Pedestal. Cada casilla cuenta las ocho posiciones que la rodean, incluidas las diagonales. Leer la generación completa antes de escribir la siguiente. El exterior se considera vacío.

| **Estado actual**       | **Vecinas vivas**              | **Estado siguiente**    |
|-------------------------|--------------------------------|-------------------------|
| **Vacía**               | Exactamente 3                  | Nace una casilla viva.  |
| **Viva**                | 2 o 3                          | Sigue viva.             |
| **Cualquier otro caso** | Fuera de su condición anterior | La casilla queda vacía. |

## El viajero aparece sin una orden de movimiento

|     |       |       |       |     |     |     |     |     |     |     |       |       |       |     |     |     |     |     |     |     |     |       |       |       |     |     |     |     |
|-----|-------|-------|-------|-----|-----|-----|-----|-----|-----|-----|-------|-------|-------|-----|-----|-----|-----|-----|-----|-----|-----|-------|-------|-------|-----|-----|-----|-----|
|     |       | **•** |       |     |     |     |     |     |     |     |       |       |       |     |     |     |     |     |     |     |     |       |       |       |     |     |     |     |
|     |       |       | **•** |     |     |     |     |     |     |     |       |       | **•** |     |     |     |     |     |     |     |     |       | **•** |       |     |     |     |     |
|     | **•** | **•** | **•** |     |     |     |     |     |     |     | **•** |       | **•** |     |     |     |     |     |     |     |     |       |       | **•** |     |     |     |     |
|     |       |       |       |     |     |     |     |     |     |     |       | **•** | **•** |     |     |     |     |     |     |     |     | **•** | **•** | **•** |     |     |     |     |
|     |       |       |       |     |     |     |     |     |     |     |       |       |       |     |     |     |     |     |     |     |     |       |       |       |     |     |     |     |
|     |       |       |       |     |     |     |     |     |     |     |       |       |       |     |     |     |     |     |     |     |     |       |       |       |     |     |     |     |
|     |       |       |       |     |     |     |     |     |     |     |       |       |       |     |     |     |     |     |     |     |     |       |       |       |     |     |     |     |
|     |       |       |       |     |     |     |     |     |     |     |       |       |       |     |     |     |     |     |     |     |     |       |       |       |     |     |     |     |

| **Generación 0** | **Generación 2** | **Generación 4** |
|------------------|------------------|------------------|

Origen (0, 0) arriba a la izquierda. X crece a la derecha y Z hacia abajo. Al cuarto paso, la figura se desplazó una casilla en cada eje. El borde finito puede detenerla más adelante.

**Descubrimiento** Dejar que el jugador quite una brasa, haga una predicción y avance un paso. Guardar el antes y el después en el Cuaderno. Un cuadrado de 2 × 2 se conserva. Una fila aislada de tres alterna entre horizontal y vertical lejos del borde.

**En Minecraft sin el mod** Marcar dos pisos de 9 × 9 con lana. Usar alfombras para las casillas vivas y calcular el segundo piso mirando solo el primero. Alternar los pisos. Esta versión manual permite comprobar la regla sin comandos, descargas ni reloj de redstone.

Referencia de trabajo Grabación aportada, 00:04–00:23. Las ocho vecinas pertenecen a la mesa lógica. Los granos físicos del mundo conservan sus seis vecinos por cara.

**03 / REGLA DEL TERRENO**

# **Cómo viaja una señal por la veta**

En el mundo, una celda representa un bloque admitido y marcado dentro de un trazado. Dos celdas se conectan solo cuando comparten cara. Así se puede construir una subida vertical, cruzar caminos a distinta altura o aislar una rama dejando aire.

## Variante tridimensional propuesta

| **Estado al comenzar** | **Condición local**                    | **Estado al terminar**                                   |
|------------------------|----------------------------------------|----------------------------------------------------------|
| **Reposo**             | Una sola cara vecina en señal          | Señal durante un paso.                                   |
| **Reposo**             | Cero o entre dos y seis caras en señal | Reposo. Dos llegadas simultáneas se anulan en esa celda. |
| **Señal**              | Cualquier vecindad                     | Reposo forzado durante un paso.                          |
| **Reposo forzado**     | Cualquier vecindad                     | Reposo. Podrá recibir en la transición siguiente.        |

**Semilla** Con la red quieta, la activación coloca una sola celda en señal en el paso 0. El modo dirigido permite dejar además una vecina contigua en reposo forzado solo al inicio. Mostrar ambas antes de confirmar. Una activación normal deja las demás en reposo.

**Tiempo** La onda avanza una cara por paso. Cada paso lee el mismo estado anterior en toda la red. El reposo forzado impide que la señal rebote inmediatamente hacia el punto de partida. Un bloque diagonal nunca cuenta como vecino.

**Límites** La mesa aplica la regla clásica de Conway. Esta variante de tres estados se ha diseñado para los seis vecinos de Code Cinis. La compuerta, las lámparas y la música escuchan la llegada de una señal. Ninguna decide cómo se propaga.

## Qué pertenece a cada escala

El grano físico cae, se pega o resbala según su material. La celda lógica transmite la señal. Una región recuerda un resultado que cambió una decisión. La simulación conserva estas escalas separadas para que reducir las partículas nunca cambie el resultado.

> **Regla para el Director** Prohibir en el cálculo del paso cualquier consulta a misión, clase, dueño, modelo de bloque o nombre de patrón. Determinar permisos y soportes al preparar la red. Aplicar los efectos de juego una vez resuelto el paso.

**Una veta natural** En una cueva conocida, el goteo sobre un trazado natural propio de Code Cinis inicia una onda al entrar en la zona. Usar las mismas transiciones, sin premios automáticos. Solo el primer goteo del encuentro activa el ensayo. Al volver después de una excavación, el trayecto puede ser distinto.

**04 / PLANO JUGABLE • EL RÍO PERDIDO**

# **La compuerta que callaba**

Construir sobre terreno propio dos franjas paralelas de cinco bloques a la misma altura. Unir sus extremos con un bloque de entrada y otro de salida. Marcar solo esas doce posiciones. El suelo de apoyo queda fuera del trazado.

## Vista superior del cauce

| **1** | **2** | **3** | **4** | **5** |     | **1** | **2** |       | **4** | **5** |     | **1** | **↑** | **↑** | **↑** | **5** |
|-------|-------|-------|-------|-------|-----|-------|-------|-------|-------|-------|-----|-------|-------|-------|-------|-------|
| **E** |       |       |       | **S** |     | **E** |       |       |       | **S** |     | **E** |       |       |       | **S** |
| **1** | **2** | **3** | **4** | **5** |     | **1** | **2** | **3** | **4** | **5** |     | **1** | **2** | **3** | **4** | **5** |

| **A Dos rutas iguales** | **B Un corte central** | **C Un paso elevado** |
|-------------------------|------------------------|-----------------------|

E inicia la señal y S lo recibe. Los números indican la llegada en A. En B y C identifican las posiciones originales. El fondo claro queda sin marcar. Las flechas señalan la fila superior de tres bloques añadidos en C.

| **Prueba**        | **Construcción exacta**                                                                         | **Lo que ocurre**                                                                                       |
|-------------------|-------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------------|
| **A · 12 celdas** | E = (0,0,0), S = (4,0,0). Para x de 0 a 4, marcar (x,0,−1) y (x,0,1).                           | En el paso 5 laten los dos extremos. S recibe dos señales y queda en reposo en el paso 6.               |
| **B · 11 celdas** | Desmarcar (2,0,−1). Conservar el soporte si pertenece al puente.                                | S entra en señal en el paso 6. El agua del ramal interrumpido queda sin aviso.                          |
| **C · 14 celdas** | Partir de B. Añadir (1,1,−1), (2,1,−1) y (3,1,−1). Conservar los apoyos en x = 1 y 3 a nivel 0. | S se activa en 6. En 7 se anulan en (4,0,−1) el retorno de S y el frente elevado. No hay segundo aviso. |

## Una decisión que pertenece al jugador

La pescadora dice «Cuando el molino se quedó mudo, las dos orillas brillaron juntas». Dejar que el jugador ensaye. Cortar una marca resuelve la urgencia. Elevar una rama conserva el paso para otro uso. Una solución imprevista vale si entrega el aviso y mantiene los accesos que el jugador prometió.

> **Criterio de misión** El aviso habilita la palanca del mecanismo propio de la misión. El jugador decide si la acciona. Distinguir las rutas con una prueba de conectividad en el trazado y una comprobación independiente del paso físico. Nunca comparar el plano con una plantilla.

**05 / PLANO JUGABLE • INGENIERÍA**

# **Un reloj de siete bloques**

Una mina necesita avisar cuándo pasar bajo un martillo. Una señal aislado sirve una vez. El minero puede producir cuatro avisos con la misma construcción si deja una cara en reposo forzado al encenderla. El ritmo nace del camino disponible.

## Montaje visto desde arriba

| **A** | **B** | **1** | **2** | **S** |
|-------|-------|-------|-------|-------|
| **D** | **C** |       |       |       |

Plano en Y = 0. A es el origen. B, 1, 2 y S se extienden hacia el este. D está al sur de A y C al sur de B. Solo se marcan las siete posiciones rotuladas.

**Arranque normal** Activar A. B y D reciben juntos. En el paso siguiente, C recibe dos señales y permanece apagada. La salida S recibe un única señal en 4. El resto se extingue.

**Arranque dirigido** Activar A y dejar D en reposo forzado en el paso 0. La señal viaja por B, C y D antes de regresar a A. Al pasar por B, una copia avanza por la salida. El circuito sigue funcionando mientras dure el ensayo.

| **Paso**   | **Celdas en señal con arranque dirigido**            | **Lectura en la salida**     |
|------------|------------------------------------------------------|------------------------------|
| **0 a 2**  | 0 → A 1 → B 2 → C y 1                                | S sigue en reposo.           |
| **3 a 5**  | 3 → D y 2 4 → A y S 5 → B                            | Primer aviso en 4.           |
| **6 a 16** | Se repite el recorrido del anillo cada cuatro pasos. | Nuevos avisos en 8, 12 y 16. |

## Un uso distinto de la misma regla

Conectar dos entradas a una salida en reposo, sin otras vecinas activas. Probar las cuatro combinaciones. Ambas apagadas dan 0. Cualquiera por separado da 1. Las dos a la vez dan 0. Esta compuerta lógica XOR sirve para avisar si solo una de dos galerías está ocupada en el momento de muestreo.

> **Evitar una fábrica infinita** Una onda puede dividirse. La recompensa, el daño y los materiales jamás se copian con ella. El reloj produce información. Cualquier acción que consuma recursos conserva su propio coste y autorización.

**De la demostración al oficio** Guardar en el Cuaderno un plano dibujado por el jugador, con la orientación inicial y el intervalo observado. Copiarlo sobre otro lugar solo muestra la guía de construcción. La nueva salida se calcula allí y puede cambiar si el terreno interrumpe el recorrido.

**06 / MINECRAFT • SUPERVIVENCIA Y REDSTONE**

# **De la mesa a la construcción libre**

Conservar el placer de probar una idea con bloques que ya están en el inventario. Una persona sin clase debe poder fabricar un avisador, desmontarlo y reutilizar el material. Las vetas dibujan el trazado sin sustituir el bloque de soporte.

## Primera sesión con el mando

**Preparar** En el Cuaderno, abrir Caminos y elegir Trazar veta junto al Pedestal. Proponer la misma acción en la rueda si hay espacio. Confirmar la entrada, la salida y cada bloque con el uso contextual de L2. Al repetir una marca propia se retira. Conservar R2 para picar y respetar las interacciones vanilla fuera del modo.

**Construir** Admitir al principio piedra y tablones comunes en una parcela de ensayo autorizada. Excluir contenedores, camas, bloques con datos, mecanismos, estructuras protegidas y soportes ajenos. Si no consta permiso, ofrecer la mesa. El modo de edición muestra marcas mates, sin iluminar la veta.

**Probar** La mesa y la vista previa permiten avanzar paso a paso sin coste ni efecto exterior. Al lanzar en el mundo, proponer 5 de Brasa por una sesión de hasta 16 pasos. Mostrar el coste al confirmar. Si falta Brasa, permitir solo la previsualización. Los conjuros de combate mantienen su economía propia.

**Retirar** Salir del modo desde el libro. Retirar el trazado elimina solo marcas y asociaciones creadas por Code Cinis. Si un soporte se rompe, respetar el botín, el desgaste y la absorción del libro. Cancelar el ensayo antes de leer el siguiente paso.

## Puente opcional con redstone

Primero mostrar la salida en el libro. En una segunda etapa, estudiar un puerto propio sobre un soporte compatible. Ofrecer lectura de intensidad 0 o 15 mediante un comparador orientado a la salida solo si el propietario la habilita. Ordenar una actualización cuando cambie la señal y al cerrar la sesión. Si el Pedestal ya comunica otro dato, preservar su función.

Ensayar primero con una lámpara aislada. No conectar bases existentes de forma automática. Una entrada externa necesita flanco ascendente, retorno a cero y rearme explícito. Una salida propia nunca inicia otra sesión por sí sola.

> **Sin depender de otros mods** La lámpara y el comparador son opcionales. La misión admite campana, indicador de la compuerta y lectura en el Cuaderno. Create puede escuchar la misma salida una vez verificada su compatibilidad.

**07 / MICELIO • ESCALA REGIONAL**

# **Cómo aprende una quebrada**

El primera señal dura segundos. El sendero que alguien decide conservar puede durar estaciones. El Micelio aprende de cruces comprobados y de sus consecuencias. Una máquina que pulsa veinte veces en un lugar vacío no enseña que por allí necesita pasar una manada.

## Otro proceso local para la recuperación

Probar una red pequeña de refugios ya descubiertos. Registrar un enlace solo si existe un paso válido recorrido en el mundo. Cada refugio dispone de una reserva entera de 0 a 3. El valor inicial de ensayo es 2 en un refugio sano y 0 en uno herido.

| **Momento**      | **Regla aplicable a cada refugio**                                                                                                                | **Señal para quien juega**                                             |
|------------------|---------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------|
| **Al descansar** | Un refugio cuidado y con agua recupera una unidad, hasta 3. Un mismo cuidado cuenta una vez por día.                                              | Aparece un brote junto a la reserva atendida.                          |
| **Al repartir**  | Con al menos 2 unidades se puede ceder 1 a un vecino en 0 por una ruta transitada. Priorizar la ruta útil más reciente y después el ID estable.   | Una línea de hifas señala el destino. El origen conserva al menos 1.   |
| **Al aceptar**   | Cada destino acepta una sola oferta por ronda, del origen con mayor reserva y luego menor ID. Descontar solo la aceptada. Resolver todo a la vez. | El refugio receptor vuelve a dar cobijo. No reenvía en la misma ronda. |

## La diferencia entre cuidar y someter

Con A = 2, B = 0 y C = 2, ambos extremos ofrecen ayuda al centro. Si A gana el desempate, quedan 1, 1 y 2. Cortar el paso A–B da 2, 1 y 1. Cada resultado conserva cuatro unidades. Una orden excepcional de extracción puede dejar al donante en 0, previa advertencia y confirmación. El registro conserva quién asumió el coste.

**Persistencia** Resolver una ronda por episodio de cuidado o visita válida, como máximo una por zona y día. Al regresar de otra dimensión calcular una sola oportunidad pendiente. Conservar el día decidido y el resultado. Nunca cargar terreno remoto para ponerse al día.

**Reparación** Tras cruces útiles en dos días distintos, proponer un paso lateral o una señal. Si el jugador ya construyó un puente, reconocerlo. En terreno dudoso limitarse a huellas y encargos. Dejar intacta la cantera y respetar Twilight Forest.

> **La historia sin intervención** Una vez atendidos dos refugios, una oferta puede alcanzar al tercero en una visita posterior. El jugador vuelve y encuentra huellas pequeñas donde antes había silencio. El libro distingue la última cesión comprobada de la hipótesis de que la manada regresó.

**08 / CLASES • USOS DEL MISMO TERRENO**

# **Trece decisiones ante una veta**

Propuestas para las primeras trece visibles del registro base. Aplicar cada ventaja al preparar la red, leerla o responder. Todas conservan la transición de la página 3. La vía común de construir, observar y corregir permanece disponible sin clase.

| **Clase**                  | **Oportunidad propia**                                                | **Coste o respuesta**                                                 |
|----------------------------|-----------------------------------------------------------------------|-----------------------------------------------------------------------|
| **Heraldo de los Dioses**  | Vincula el aviso a su voto de custodiar un paso.                      | Si se retira, el aviso se apaga para él también.                      |
| **Monarca del Abismo**     | Un vencido ya vinculado ocupa el puesto de observación.               | Queda fuera de la primera línea hasta regresar.                       |
| **Gran Alquimista**        | Prueba qué mezcla revela la última bifurcación activa.                | Consume una muestra y conserva la fórmula del mundo.                  |
| **Arquitecto del Sello**   | Registra el primer cruce bajo una ley visible.                        | Quien dicta la ley también queda sujeto a ella.                       |
| **Señor de los Elementos** | Prepara un apoyo de hielo temporal sobre un hueco.                    | Si el hielo se funde se invalida el trazado antes del paso siguiente. |
| **Campeón del Códice**     | Relaciona una embestida ya vista con el intervalo del aviso.          | Una pausa del rival invalida la predicción.                           |
| **Vigía del Horizonte**    | Lee la salida desde un puesto elevado con visión directa.             | La cobertura interrumpe la lectura.                                   |
| **Invocador de Materia**   | Recupera de un bloque autorizado el último señal registrado en él.    | Al retirarlo para animarlo interrumpe la ruta.                        |
| **Sombra del Umbral**      | Cruza entre dos avisos sin dejar una pista adicional de clase.        | Un testigo directo aún puede recordar el cruce.                       |
| **Baluarte del Temple**    | Mantiene firme un apoyo temporal mientras guarda posición.            | Moverlo obliga a repetir la prueba de soporte.                        |
| **Juez Crepuscular**       | Prepara una lectura al cruzar el límite entre luz y sombra.           | Una iluminación constante impide obtenerla.                           |
| **Botánico de Ceniza**     | Usa la salida para abrir un refugio en terreno ya recuperado.         | Consume un brote. Nunca exige fuego junto a viviendas.                |
| **Inquisidor del Umbral**  | Contrasta el relato de un saboteador con una interrupción registrada. | La hora de un corte por sí sola no identifica al responsable.         |

> **Control de diseño** Una clase debe cambiar la decisión disponible y pagar un coste reconocible. Si su única aportación es acortar la espera, revisar el diseño con la comparativa de las páginas 25 y 26.

**09 / CLASES • OFICIOS Y ESPECIALIDADES**

# **Trece respuestas y tres rutas internas**

| **Clase**                  | **Aplicación al trazado**                                    | **Límite verificable**                                          |
|----------------------------|--------------------------------------------------------------|-----------------------------------------------------------------|
| **Filo Tempestuoso**       | Sincroniza el remate con la salida.                          | Perder el ritmo consume la ventana.                             |
| **Cazador de Sombras**     | Distingue una pisada reciente de un eco repetido.            | Necesita una muestra del rastro.                                |
| **Caballero del Alba**     | Prepara un relevo cuando suena el aviso de auxilio.          | Gasta su reacción y acepta el peligro de la posición.           |
| **Caballero de la Deuda**  | Sostiene un apoyo mientras aplaza el agotamiento.            | El coste pendiente sigue las reglas del combate.                |
| **Alquimista Errante**     | Guarda una lectura del suelo en un frasco de viaje.          | Para tomar otra debe gastar o sustituir la anterior.            |
| **Guardia del Sello Vivo** | Avanza su frontera al ritmo de una señal acordada.           | Cambiar de frente deja un flanco abierto.                       |
| **Maestro del Crisol**     | Elige el instante de temple según el ritmo aprendido.        | El metal se consume en un solo golpe.                           |
| **Nigromante de Escoria**  | Gasta una pieza rota para recuperar la última señal perdida. | La pieza desaparece una vez y no repite la recompensa.          |
| **Artillero de Forja**     | Usa la salida para anunciar el disparo preparado.            | El rival también ve el aviso. El disparo requiere confirmación. |
| **Boticario del Alba**     | Reserva una cura para la llegada al refugio.                 | Paga al aplicarla a un objetivo válido.                         |
| **Segador del Pacto**      | Hace visible su plazo en campanadas.                         | Silenciar el aviso nunca altera el plazo real.                  |
| **Destilador Sombrío**     | Compara la señal con el avance de una nube.                  | Si cambia el viento debe volver a medir.                        |
| **Ingeniero de lo Arcano** | Conecta su armadura a una salida autorizada.                 | Desconecta otro módulo durante el ensayo.                       |

## Pruebas reservadas al Director

41 puede enseñar a un compañero a señalar la ruta atendida. 42 compara dos estados observados sin deshacer el mundo. 44 presta una conexión temporal y pierde su uso defensivo. Probar por separado. De 25 a 39, completar la misma ficha tras leer cada registro privado. Nunca inferir desbloqueos por afinidad.

Extensiones El Resonante lee el intervalo. El Paleomante busca el paso de la manada. El Convergente cambia un soporte. El Canciller pacta el mantenimiento. Mantener la ley recíproca mientras se evalúa su migración.

**10 / COMBATE • RONDAS Y CARTAS**

# **El mismo señal bajo dos relojes**

En la aventura, el tiempo depende de los pasos acordados por el servidor. En un duelo, la red solo avanza en una fase anunciada. El jugador puede leer la situación y pensar sin que una animación, una pausa o una conexión lenta hagan avanzar el peligro.

## Duelo de grimorios

**Preparación** Copiar un trazado autorizado a la arena de combate. Delimitar qué casillas conducen. Mostrar las celdas que van a cambiar según la información pública. Un rival conserva sus acciones ocultas.

**Resolución** Resolver órdenes, reacciones y cambios de terreno según las reglas del duelo. Efectuar un solo paso al cierre de la ronda. Aplicar las entradas de ese paso una vez y cerrar la fase. Un nuevo disparador de red espera al siguiente cierre. Las reacciones ordinarias a hechizos conservan su prioridad.

**Contrajuego** Una capa de hielo puede unir dos frentes. Si el rival la derrite antes del cierre, retirar ese apoyo de la arena, recalcular vecinos y mostrar el efecto. El modo de construcción libre, en cambio, detiene el ensayo al perder un soporte.

## Escenario de cartas con tres apoyos

| **Fase**        | **Jugada pública**                                                                                          | **Resultado**                                                                                                   |
|-----------------|-------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------|
| **Preparación** | La carta de escenario presenta una salida central en reposo y dos apoyos laterales a una cara de distancia. | Se ve un refugio que cubre una unidad al recibir una señal. El escenario paga una sola protección.              |
| **Respuesta**   | Un apoyo se enciende. La contraparte puede activar el segundo con una respuesta legal.                      | Después de dos pases, resolver la cadena desde la última respuesta. Comprobar objetivos y costes.               |
| **Cierre**      | Un solo apoyo activo enciende el centro. Dos lo silencian. Cero lo deja quieto.                             | Registrar protección o silencio. Descartar el efecto usado. La mano privada y las trampas conservan su secreto. |

## Consecuencia y memoria

La carta guarda el trazado permitido y su procedencia. Reproducir una memoria crea una proyección independiente. Al terminar, retirar soportes de la arena, salidas y órdenes. Guardar el desenlace autorizado y el testimonio de quienes asistieron. Ninguna salida de duelo enciende redstone real.

**Evolución continua en pantalla** Al cambiar de estado, interpolar la densidad visual entre caras cercanas. Los granos siguen moviéndose en los tres ejes. La fluidez de la última parte del video inspira el acabado. El cambio lógico sigue ocurriendo por pasos, incluso en calidad máxima.

**11 / INTEGRACIÓN TÉCNICA • FORGE**

# **Cálculo y autoridad del servidor**

Localizar primero la materia viva, la veta, el Pedestal, el registro de clases, el historial de hechos y los mensajes del grimorio. Registrar ruta y símbolo reales. Los nombres de datos siguientes describen responsabilidades propuestas. No presuponen una API del proyecto.

## Contrato mínimo

| **Registro** | **Contenido**                                                                                                      | **Invariante**                                                                                                       |
|--------------|--------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------|
| **Trazado**  | Mundo, dimensión, ID local, revisión, propietario, permisos, celdas relativas, entrada, salida y soporte esperado. | Una posición pertenece a una sola red de ensayo. Rechazar solapamientos y accesos no autorizados.                    |
| **Ensayo**   | ID de activación, regla y versión, paso, límite, señales, reposos forzados, estado y revisión de origen.            | La topología permanece fija en supervivencia durante cada ensayo. Señales y reposos forzados son disjuntos.           |
| **Llegada**  | Ensayo, paso, posición, receptor y tipo de efecto.                                                                 | Una llegada por clave. Para premio único usar el ID del episodio y el objetivo, independiente del número de ensayos. |
| **Recuerdo** | Hecho, lugar, fecha de juego, observadores, fuente, causa conocida, consecuencia y acceso.                         | Partida y dimensión forman parte de la identidad. Una hipótesis nunca se convierte por sí sola en testimonio.        |

## Secuencia de un paso

**1 Validar** El cliente envía intención, posición y revisión. Programar la validación en el hilo del servidor lógico. Comprobar alcance, dimensión, permiso, chunks ya cargados, soporte, cuota y coste antes de aceptar. Rechazar solicitudes repetidas o caducadas.

**2 Resolver** Tomar una instantánea. Acumular los vecinos de los señales en un contador temporal limitado a 2, pues todo valor superior produce el mismo resultado. Excluir las celdas ocupadas o en reposo forzado. Intercambiar los dos estados al final.

**3 Confirmar** Registrar el nuevo paso y los efectos pendientes antes de notificar. Procesar solo entradas verificadas. Distribuir cambios autorizados y el número de revisión. Ante un salto, pedir una instantánea filtrada. El cliente interpreta imagen y sonido.

Documentación técnica de Forge 1.20.1 para revisar la integración en la rama activa

[<u>Servidor lógico y cliente</u>](https://docs.minecraftforge.net/en/1.20.1/concepts/sides/) • [<u>Mensajería y validación</u>](https://docs.minecraftforge.net/en/1.20.1/networking/simpleimpl/) • [<u>Persistencia con SavedData</u>](https://docs.minecraftforge.net/en/1.20.1/datastorage/saveddata/)

Codificación sugerida Un índice de celda por coordenada relativa. Precargar sus seis adyacencias al editar. Para 64 posiciones, dos máscaras de 64 bits bastan para P y R. El trazado, los permisos y el historial se contabilizan aparte.

**12 / OPERACIÓN • SEGURIDAD DEL MUNDO**

# **Presupuesto y recuperación**

## Valores iniciales de ensayo

| **Control** | **Propuesta configurable**                                                                                      | **Al superar el límite**                                                                               |
|-------------|-----------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------|
| **Espacio** | Hasta 64 celdas en un volumen de 9 × 9 × 9 por red. Dos trazados guardados por persona en el prototipo.         | Mostrar el límite al marcar. No aceptar media red ni borrar una anterior.                              |
| **Tiempo**  | 16 transiciones como máximo, una cada 5 ticks de juego. Hasta 4 ensayos activos por mundo en total.             | Poner nuevos ensayos en espera sin cobrar. Si el estado se vacía, terminar antes.                      |
| **Trabajo** | Hasta 384 consultas de cara por paso de una red de 64 señales. Es una cota de conteo, no una medición de tiempo. | Escalonar redes enteras. Nunca saltar una generación. En duelo, esperar al resultado antes de avanzar. |
| **Dibujo**  | Respetar los límites compartidos de 300 píxeles en Normal y 900 en HD. Reducir detalle bajo 40 FPS.             | Sustituir partículas por marcas de estado y conservar el aviso en el libro.                            |

**Cierre** Al terminar el paso 16, dejar visible su salida durante el intervalo acordado y pasar a cero incluso si era positiva. Al cancelar, descargar o invalidar, cerrar la salida de forma segura. Revalidar el cero al cargar antes de aceptar otra entrada.

**Guardado** Preferir el mecanismo existente de mundo. Si se usa SavedData por dimensión, marcar setDirty al cambiar. Guardar trazado, versión, paso confirmado y efectos pendientes. El guardado diferido no garantiza una transacción con el inventario. Reconciliar mediante el registro de operaciones de Code Cinis. Si hay duda, suspender el cobro o premio en disputa.

**Pausa** Al descargarse parte de la red, pausar la red completa sin forzar chunks. Al volver, verificar la revisión y reanudar por confirmación desde el paso siguiente. Nunca repetir la última salida. Si falta un soporte, conservar el plano para reparar sin nuevo cobro por reanudar.

**Presentación** Reservar los píxeles sueltos para cambios. Mostrar señal con frente continuo, reposo forzado con muesca y cruce fallido con dos trazos. Usar el color de la acción y sonido opcional, máximo cuatro repeticiones por segundo. El mando permanece sin vibración.

En una veta natural, seleccionar únicamente la subred de encuentro ya registrada. El goteo no consume Brasa, no acciona redstone ni puede repetirse por entrar y salir del mismo encuentro.

El presupuesto original de libro y efectos es de 0,25 ms por cuadro y el de colecciones es de 4 KB por jugador. Medir el conjunto. Guardar las redes en el mundo y solo referencias mínimas en el libro. No aumentar límites por disponer de una RTX 4060.

**13 / REFERENCIA REPRODUCIBLE • FUERA DEL JUEGO**

# **Prueba independiente del motor**

Este ejemplo ejecutable en Python 3 permite comparar la futura implementación Java con un cálculo sencillo. G contiene los bloques marcados. P y R agrupan, respectivamente, los señales y los reposos forzados. Una prueba que finaliza sin error valida los cinco trazados indicados.

<table>
<colgroup>
<col style="width: 100%" />
</colgroup>
<thead>
<tr class="header">
<th>from itertools import product<br />
caras = [v for v in product((-1, 0, 1), repeat=3)<br />
if sum(map(abs, v)) == 1]<br />
<br />
def paso(G, P, R):<br />
def n(c):<br />
x, y, z = c<br />
return sum((x+i, y+j, z+k) in P for i,j,k in caras)<br />
return {c for c in G - P - R if n(c) == 1}, P.copy()<br />
<br />
def avisos(G, P, R, salida):<br />
lista = []<br />
for t in range(1, 17):<br />
P, R = paso(G, P, R)<br />
if salida in P:<br />
lista.append(t)<br />
return lista<br />
<br />
a, s = (0,0,0), (4,0,0)<br />
g = {a, s} | {(x,0,z) for x in range(5) for z in (-1,1)}<br />
corte = g - {(2,0,-1)}<br />
alto = corte | {(x,1,-1) for x in (1,2,3)}<br />
assert avisos(g, {a}, set(), s) == []<br />
assert avisos(corte, {a}, set(), s) == [6]<br />
assert avisos(alto, {a}, set(), s) == [6]<br />
<br />
d = (0,0,1)<br />
aro = {(x,0,0) for x in range(5)} | {d, (1,0,1)}<br />
assert avisos(aro, {a}, set(), s) == [4]<br />
assert avisos(aro, {a}, {d}, s) == [4,8,12,16]</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

## Qué se comprobó

En una maqueta adicional se compararon el recuento por celdas y el recuento desde los señales en 1.000 redes de prueba de 5 × 3 × 4, durante 16 pasos. Coincidieron las 16.000 transiciones. En las 1.000 redes se serializó el estado en JSON tras el paso 8 y se reprodujeron los ocho restantes sin divergencias.

También se comprobaron el cuadrado, el oscilador, el viajero y las cuatro entradas de XOR. Quedan pendientes las pruebas en Forge, los archivos reales del mundo, los periféricos, el rendimiento y la red multijugador.

**14 / PRUEBAS DE ENTREGA • DIRECCIÓN**

# **Cuándo ampliar el sistema**

Entregar primero la mesa, la compuerta y el reloj con un interruptor de configuración desactivado por defecto en mundos existentes. Seguir con la memoria regional. Incorporar clases y duelos después de asegurar que la misma semilla da el mismo resultado en cada perfil gráfico.

| **Ensayo**       | **Procedimiento**                                                                                                                                 | **Condición de aprobación**                                                                                                             |
|------------------|---------------------------------------------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------|
| **Geometría**    | Rotar y reflejar los dos planos. Repetirlos en una pared con otro material admitido.                                                              | Mismas llegadas. Una diagonal aislada no conduce. El coste se descuenta una vez.                                                        |
| **Juego libre**  | Retirar la misión y toda referencia narrativa. Permitir un trazado nuevo de la persona que prueba.                                                | La señal funciona sin guion. Se puede explicar un cambio del resultado por una modificación local.                                      |
| **Persistencia** | Salir en 3, 4 y 16. Descargar un borde, romper un soporte permitido y reingresar.                                                                 | Sin duplicar cobros ni premios. Salida segura, pausa visible y reparación posible.                                                      |
| **Campaña**      | Completar el río sin clase, sin fósiles externos y con los efectos apagados. Probar también la escena con 41 o 42.                                | Tres cierres accesibles. Solo una recompensa por resolución. Ningún dato privado llega a la otra partida.                               |
| **Equidad**      | Probar dos clientes con distinta calidad y un espectador. Desconectar antes del cierre de ronda.                                                  | Mismo estado permitido, mismo daño y ninguna trampa privada filtrada.                                                                   |
| **Rendimiento**  | Repetir 3 veces 60 segundos tras calentar la escena. Comparar apagado, una red y cuatro. Registrar mediana y p95 de tiempo por tick y por cuadro. | Entregar diferencias, memoria y coste aislado del libro y efectos. Si supera su presupuesto, reducir dibujo y repetir antes de activar. |

## Entregable del Director

Devolver inventario de rutas y símbolos comprobados, cambios por etapa, pruebas ejecutadas con su evidencia, fallos pendientes y procedimiento de reversión. Al desactivar, poner todas las salidas en cero, conservar datos versionados y habilitar la alternativa manual del río. Trabajar sobre copias. No publicar ni distribuir desde esta orden.

**Regresión narrativa** Una señal ausente por interferencia solo demuestra que el receptor guardó silencio. El Director conserva sus secretos. Ni una falla del circuito ni la falta de datos autorizan un contacto reservado, una acusación automática o una decisión sobre el final de la partida.

Fuentes del proyecto Grabación Screenrecorder del 02 de enero, 00:00–00:53, en especial reglas y patrones entre 00:04 y 00:30. Manifiesto base §§ 1–10, bitácora 127, manifiesto integrado y directrices de Micelio, Memoria 42, Duelos y Canciller del Velo. La variante tridimensional y sus valores son propuestas de esta edición.

