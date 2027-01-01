# Code Cinis: la historia druídica

Texto final de la primera historia jugable. Es solo escritura: no autoriza programar nada.

## 1. El hilo de la historia

1. Un libro gastado aparece ante un portador sin clase, con más curiosidad que pulso.
2. Su primera mezcla le estalla en la mano, y el fuego alcanza la guarida de un Lobo de Cinis.
3. El lobo huye cojeando. El jugador decide qué hacer con el daño que causó.
4. Ese lobo rodea un claro hermoso, y así el jugador conoce a la Zarza Errante.
5. Un pastor le hace jurar tres noches sin fuego. Los que rondan su rebaño tienen hambre por culpa de un incendio.
6. Una apicultora le muestra una colina que se muere por no haber ardido.
7. El jugador quema un terreno propio, se queda hasta que florece y se vuelve Botánico de Ceniza.
8. Ese día entiende por primera vez a un animal.
9. El lobo le habla del único lugar que nadie sembró: el de aquel primer estallido.
10. El jugador vuelve, y decide qué merece un suelo que quemó sin querer.

## 2. Las seis misiones

| Orden | Misión | Tipo | Página que entrega |
| --- | --- | --- | --- |
| 1 | La Mano que Estalló | Huella | Rocío |
| 2 | La Maleza que Respira | Rumor | Raíz |
| 3 | El Voto de no Arder | Juramento | Vaho |
| 4 | La Colina sin Flores | Rumor | Brote |
| 5 | El Jardín que Pidió Fuego | Juramento | Llamado |
| 6 | Donde Nadie Sembró | Huella | La Primera Quemadura, página de lugar |

El jugador empieza con Chispa, Candil y Aliento de Brasa. Cada misión entrega la misma página en todos sus desenlaces. Lo que cambia es la mancha que trae.

**Quiénes aparecen**

- **Vharok,** un Lobo de Cinis. Se llama así porque su respiración suena a esa palabra. Si ya no vive, guía el lobo que acompañe al jugador o el más cercano, y las frases de Vharok no aparecen.
- **Drusvar Keldt,** pastor. Desconfía del humo y cuenta sus ovejas dos veces.
- **Skarla Mourvenn,** apicultora. Lleva años sin encender nada más grande que un farol.

Drusvar y Skarla viven en aldeas comunes. Hasta el final de la quinta misión, los animales no hablan: gruñen, rodean, se quedan quietos o se van.

### Misión 1. La Mano que Estalló

| Campo | Ficha |
| --- | --- |
| Identificador | `la_mano_que_estallo` |
| Tipo | Huella: nace de la primera mezcla que estalla al aire libre. |
| Página | Rocío |

**Comienzo.** Su primera mezcla revienta en la mano del jugador. El fuego corre por la hierba, espanta a los conejos y se apaga al anochecer. Del humo sale un lobo de pelo gris, con una pata trasera quemada. El libro anota: «Eso que salió del humo no era humo. Cojeaba.»

**Rastro**

1. Tres huellas profundas y una apenas marcada, llenas de polvo gris.
2. Un arroyo con la orilla revuelta, donde el lobo enfrió la pata.
3. Un mechón de pelo gris en una corteza. Mancha los dedos como el carbón.
4. El lobo, echado bajo las raíces de un árbol. Gruñe sin levantarse. El libro anota: «Respira como si dijera algo: Vharok. Lo dejo escrito así.»

**Desenlaces**

| Identificador | Qué hace el jugador | Qué cambia en el mundo | Qué anota el libro |
| --- | --- | --- | --- |
| `la_mano_que_estallo_quedarse` | Deja comida cerca, le da la espalda y se queda hasta la noche. | Vharok acompaña al jugador a cierta distancia y duerme cerca de su fuego. La página trae barro. | «Comió cuando dejaste de mirarlo. Hay ayudas que solo entran por el costado.» |
| `la_mano_que_estallo_alejarse` | Apaga lo que todavía humea y se va sin acercarse. | Vharok sana lejos. Sus huellas aparecen de vez en cuando junto al camino del jugador. La página trae hollín. | «Apagaste lo que quedaba y te fuiste sin apurarlo. Él escuchó cada paso.» |
| `la_mano_que_estallo_recoger` | Junta la ceniza y el pelo quemado para estudiarlos, y no ayuda al lobo. | El jugador conserva un frasco gris. Vharok cojea para siempre y lo observa desde lejos. La página trae ceniza pegada. | «Te llevaste su ceniza en un frasco. No me pidas que lo cuente bonito.» |

### Misión 2. La Maleza que Respira

| Campo | Ficha |
| --- | --- |
| Identificador | `la_maleza_que_respira` |
| Tipo | Rumor: nace de un animal. |
| Página | Raíz |

**Comienzo.** En el bosque hay un claro con el pasto más verde de la zona. El lobo se detiene en el borde y da un rodeo larguísimo. Si no acompaña al jugador, se le ve hacerlo a lo lejos. El libro anota: «El mejor pasto del bosque, y el lobo da la vuelta. Uno de los dos sabe algo.»

**Rastro**

1. El pasto se inclina contra el viento, y no a favor.
2. Hay un mechón de lana en el suelo. Al tirar de él, algo tira desde abajo.
3. Bajo las hojas falsas quedan flores de verdad, blancas y ahogadas.
4. En el centro, la maleza respira. Es una Zarza Errante. Espera a que el jugador esté cerca y le cierra las raíces en los tobillos.

**Desenlaces**

| Identificador | Qué hace el jugador | Qué cambia en el mundo | Qué anota el libro |
| --- | --- | --- | --- |
| `la_maleza_que_respira_quemar` | Prende fuego al claro entero. | La Zarza muere, y las flores blancas también. El claro queda negro; semanas después da pasto alto. El lobo vuelve a cruzarlo. La página trae hollín. | «Se acabó la trampa. También las flores que tenía debajo. Escribí las dos cosas.» |
| `la_maleza_que_respira_sanar` | Corta las raíces una por una y riega las flores durante dos noches, mientras la Zarza se defiende. | La Zarza se seca y vuelven las flores y las abejas. Una raíz escapa bajo tierra: más adelante brota otra Zarza en otro bosque. La página trae savia. | «Raíz por raíz, hasta con las uñas. Una se nos fue por debajo; la sentí pasar.» |
| `la_maleza_que_respira_sembrar` | Deja viva a la Zarza y planta un cerco de bayas espinosas alrededor. | Ningún animal vuelve a caer. Los zorros vienen por las bayas. El claro sigue siendo peligroso, y las flores del centro se pierden. La página trae espinas. | «Le pusiste un cerco y la dejaste vivir. El lobo no lo entiende. Yo lo estoy pensando.» |

### Misión 3. El Voto de no Arder

| Campo | Ficha |
| --- | --- |
| Identificador | `el_voto_de_no_arder` |
| Tipo | Juramento: el jugador lo firma. |
| Página | Vaho |

**Comienzo.** Drusvar Keldt espera junto a la cerca de su rebaño. Dice: «Algo viene por mis ovejas. Y cada vez que vienes tú, viene el humo.» Acepta ayuda con una condición, y el libro abre una página en blanco.

**Texto del juramento.** «Guardaré este rebaño tres noches. En ellas no quemaré nada, ni por miedo ni por prisa.»

**Rastro**

1. **Primera noche.** No pasa nada. Las ovejas duermen apretadas contra el lado norte de la cerca.
2. **Primer amanecer.** Hay huellas de lobo. Son livianas, de animales flacos. Vienen desde el lugar del estallido, donde ya no quedan conejos.
3. **Segunda noche.** Dos ojos brillan a lo lejos y no se acercan.
4. **Tercera noche.** Los lobos llegan por el lado sin luz. Al jugador le sube el fuego a la mano, como la primera vez.

**Desenlaces**

| Identificador | Qué hace el jugador | Qué cambia en el mundo | Qué anota el libro |
| --- | --- | --- | --- |
| `el_voto_de_no_arder_cumplir` | Aguanta con luz, raíces y su propio cuerpo hasta que amanece. Suelta ese fuego de a poco, como vapor. | El rebaño queda completo y Drusvar le regala lana. Los lobos se van sin comer, y esa semana aúllan más cerca de la aldea. La página trae escarcha. | «No ardió nada. Los oigo aullar con hambre. Eso también es parte de cumplir.» |
| `el_voto_de_no_arder_romper` | Usa fuego para salvar a una oveja que ya estaba en el suelo. | El juramento queda tachado y arde un tramo de la cerca. La oveja vive. Los lobos no regresan. Drusvar arregla las tablas sin decir palabra. La página trae hollín. | «Taché tu firma. Al lado anoté que la oveja respira. Que cada cual lea lo que quiera.» |
| `el_voto_de_no_arder_ceder` | Abre la cerca y deja salir a una oveja hacia los lobos. | El juramento queda tachado. Los lobos comen y no vuelven en toda la estación. Drusvar cuenta de nuevo y no le abre la puerta hasta que le traiga otra oveja. La página trae lana y barro. | «Abriste la cerca. Los lobos comieron y el pastor contó de nuevo. A nadie le dio bien la suma.» |

### Misión 4. La Colina sin Flores

| Campo | Ficha |
| --- | --- |
| Identificador | `la_colina_sin_flores` |
| Tipo | Rumor: nace de una aldeana. |
| Página | Brote |

**Comienzo.** Skarla Mourvenn mira sus colmenas con los brazos cruzados. Dice: «Mis abejas salen con hambre y vuelven con más.»

**Rastro**

1. Una abeja vuela hacia la colina, da vueltas sobre los arbustos y sigue de largo.
2. La colina está cubierta de ramas viejas y secas. Debajo hay semillas enteras que no han brotado.
3. En un corte del terreno se ven rayas negras, y encima de cada una, tierra llena de raíces finas. La colina ya ardió otras veces, y otras veces floreció.
4. Skarla lo admite: «Mi madre la quemaba cada tantos años. La última vez cambió el viento, y nos quedamos sin casa.»

**Desenlaces**

| Identificador | Qué hace el jugador | Qué cambia en el mundo | Qué anota el libro |
| --- | --- | --- | --- |
| `la_colina_sin_flores_mudar` | Traslada las colmenas de noche hasta un prado lejano. | Las abejas se salvan todas. Skarla camina una hora diaria para verlas. La colina sigue seca. La página trae cera. | «Viajaron a oscuras y no se perdió ninguna. La colina se quedó sola con su leña.» |
| `la_colina_sin_flores_plantar` | Planta flores a mano junto a las colmenas. | Alcanza para la mitad de las abejas; las otras se marchan. Hay que cuidar las flores, pero nadie tuvo que encender nada. La página trae tierra húmeda. | «Tanta flor puesta a mano y no alcanza para todas. Pero en la mañana ya se oye zumbar.» |
| `la_colina_sin_flores_encender` | Limpia una línea de tierra, convence a Skarla y quema solo una franja. | La franja florece primero que todo el valle. Un zorro pierde ahí su madriguera. Skarla no da las gracias: deja un frasco de miel en la puerta. La página trae hollín y polen. | «Te apretó el brazo hasta que se apagó. Te dejó la marca y un frasco de miel.» |

### Misión 5. El Jardín que Pidió Fuego

| Campo | Ficha |
| --- | --- |
| Identificador | `el_jardin_que_pidio_fuego` |
| Tipo | Juramento: el jugador lo firma. |
| Página | Llamado |

**Comienzo.** El jugador se detiene en un terreno seco que él mismo elige. El libro se abre solo en una página vacía y anota: «Ya sabes quemar. Ya viste lo que pasa cuando nadie se queda. Falta juntar las dos cosas.»

**Texto del juramento.** «Quemaré este terreno una sola vez. No lo dejaré solo hasta que florezca.»

**Rastro**

1. Recorrer el terreno y sacar a los animales. Siempre queda uno escondido.
2. Abrir una línea de tierra desnuda alrededor.
3. Esperar a que baje el viento.
4. Encender, y no apartar la vista.
5. Pasar la noche junto al suelo negro. Sembrar, regar y volver a esperar.

**Desenlaces**

| Identificador | Qué hace el jugador | Qué cambia en el mundo | Qué anota el libro |
| --- | --- | --- | --- |
| `el_jardin_que_pidio_fuego_obedece` | El fuego respeta la línea, y el jugador se queda hasta el primer brote. | El jugador se vuelve Botánico de Ceniza. Los brotes salen anaranjados y los animales regresan de a uno. En la línea de tierra no crece nada. La página trae polen. | «Quemaste, esperaste, floreció. Ya eres otra cosa. Lo de antes también, eso no lo tacho.» |
| `el_jardin_que_pidio_fuego_escapa` | El fuego cruza la línea. El jugador lo persigue, lo apaga y siembra también lo que no quería quemar. | El jugador se vuelve Botánico de Ceniza. El jardín es más grande de lo planeado. Un árbol antiguo queda de pie y negro, y no reverdece. La página trae hollín. | «El fuego pasó la línea y tú detrás. Sembraste hasta lo que no era parte del plan.» |
| `el_jardin_que_pidio_fuego_irse` | El jugador se marcha antes del primer brote. | El juramento queda tachado y las Zarzas ocupan el terreno. Los animales se apartan del jugador. Si vuelve, lo limpia y lo siembra, el jardín florece y él se vuelve Botánico de Ceniza. La página aparece al regresar y trae espinas. | «Te fuiste con el suelo todavía negro. Tu firma quedó ahí, con una raya encima.» |

**Si regresa y siembra,** el libro agrega: «Volviste con semillas. La raya no se borra, pero ahora tiene algo verde al lado.»

**La primera voz.** Con el primer brote, Vharok se acerca y el jugador lo entiende: «Ya no corro.» Si Vharok no está, habla el animal más cercano, con una frase suya de «¿Qué sientes?».

### Misión 6. Donde Nadie Sembró

| Campo | Ficha |
| --- | --- |
| Identificador | `donde_nadie_sembro` |
| Tipo | Huella: nace del primer estallido, cuando el jugador ya es Botánico de Ceniza. |
| Página | La Primera Quemadura, página de lugar |

**Comienzo.** Vharok se sienta mirando siempre hacia el mismo lado y deja la comida intacta. Si el jugador le pregunta, contesta: «Allá arde primero. Nadie siembra. Yo no vuelvo.»

**Rastro**

1. El camino de regreso pasa por el arroyo donde el lobo enfrió la pata.
2. El lugar del estallido está cubierto de un verde perfecto. Se inclina contra el viento: son Zarzas Errantes, crecidas en la ceniza que nadie cuidó.
3. Entre las raíces hay vidrio roto del primer día. Dentro de un trozo creció una hierba de verdad.
4. Debajo de todo aparece la guarida de Vharok, con la entrada quemada.

Para llegar a la guarida hay que vencer a las Zarzas. Si el jugador guardó el frasco gris, puede vaciarlo en la entrada. Vharok lo huele y dice: «Esto es mío. Ahora está en su sitio.»

**Desenlaces**

| Identificador | Qué hace el jugador | Qué cambia en el mundo | Qué anota el libro |
| --- | --- | --- | --- |
| `donde_nadie_sembro_devolver` | Siembra el lugar y se lo deja a Vharok. | Vharok se queda en su guarida. Acude si lo llaman, pero ya no acompaña al jugador todos los días. Vuelven los conejos y las flores. La página trae pasto. | «Se lo devolviste sin pedirle nada. Levantó la cabeza cuando te ibas. Lo vi yo; tú no.» |
| `donde_nadie_sembro_compartir` | Siembra el lugar y se instala junto a la guarida. | Vharok duerme en la puerta del jugador. El jardín crece, pero los animales más ariscos ya no se acercan. La página trae la marca de una pata. | «Pusiste tu puerta junto a la suya. Hay noches en que no sé quién cuida a quién.» |
| `donde_nadie_sembro_recordar` | Limpia el lugar y no siembra nada. | El suelo queda negro y a la vista. Solo sigue viva la hierba del vidrio. Vharok viene cuando llueve, se sienta un rato y se va. La página trae ceniza. | «Nada sembrado, nada tapado. Hay cosas que no se arreglan adornándolas.» |

## 3. Las voces de los animales

Cada frase aparece solo si se cumple lo que dice la columna «Cuándo». Por eso ningún animal miente. Si no percibe nada, no necesita nada o todavía no comparten un recuerdo, usa su frase de «No percibe nada» o la equivalente.

### Lobo

**Cómo habla.** Frases brevísimas. Primero el olor, después el resto. Dice «nosotros», nunca «yo».

| Identificador | Pregunta | Cuándo | Frase |
| --- | --- | --- | --- |
| `lobo_siente_1` | ¿Qué sientes? | Hay un monstruo cerca. | «Carne vieja. Por donde apunta el hocico. Nosotros primero.» |
| `lobo_siente_2` | ¿Qué sientes? | No percibe nada. | «Viento limpio. Nadie. Olfateamos dos veces.» |
| `lobo_necesita_1` | ¿Qué necesitas? | Tiene hambre. | «Panza hueca. Hueso, carne, lo que haya. Juntos.» |
| `lobo_necesita_2` | ¿Qué necesitas? | Está herido. | «Duele la pata. Echarnos cerca. Lomo con lomo.» |
| `lobo_muestrame_1` | Muéstrame | Hay un rastro herido. | «Sangre fresca en el pasto. Sigue la cola.» |
| `lobo_muestrame_2` | Muéstrame | No hay rastro. | «Aquí no pasó nadie. No vamos a inventar un rastro.» |
| `lobo_acuerdas_1` | ¿Te acuerdas? | Lo conoció antes de ser Botánico. | «Olías a azufre. Estornudábamos. Ahora hueles a tierra, y abajo sigue el azufre.» |
| `lobo_acuerdas_2` | ¿Te acuerdas? | El lobo peleó a su lado cuando cayó. | «Caíste en el barro. Nosotros encima, mostrando dientes. Nadie pasó.» |

### Lobo de Cinis

**Cómo habla.** Lento y siempre en presente, incluso al recordar. Divide el mundo en lo que arde, lo que ardió y lo que está frío.

| Identificador | Pregunta | Cuándo | Frase |
| --- | --- | --- | --- |
| `lobo_de_cinis_siente_1` | ¿Qué sientes? | Hay un muerto viviente cerca. | «El calor cambia de lado. Algo frío camina hacia ti con forma de alguien.» |
| `lobo_de_cinis_siente_2` | ¿Qué sientes? | No percibe nada. | «Nada arde fuera de lugar. Ningún calor que no conozca.» |
| `lobo_de_cinis_necesita_1` | ¿Qué necesitas? | Hace frío o es de noche. | «Una piedra al sol. Que el calor me suba por las patas.» |
| `lobo_de_cinis_necesita_2` | ¿Qué necesitas? | Está lloviendo. | «Techo. El agua me apaga el lomo y tardo en encenderlo.» |
| `lobo_de_cinis_muestrame_1` | Muéstrame | Hay un terreno quemado y sin sembrar. | «Por aquí. Esto arde hace días y nadie pone semilla.» |
| `lobo_de_cinis_muestrame_2` | Muéstrame | No hay quemaduras cerca. | «No encuentro nada que haya ardido. No tengo qué leer.» |
| `lobo_de_cinis_acuerdas_1` | ¿Te acuerdas? | Es Vharok. | «La mano te estalla, el pasto arde, yo corro. Todavía lo llevo en el pelo.» |
| `lobo_de_cinis_acuerdas_2` | ¿Te acuerdas? | Terminó la quinta misión. | «Enciendes y te sientas a esperar. Nunca veo a nadie hacer lo segundo.» |

### Gato

**Cómo habla.** Contesta como si no tuviera por qué. Ayuda y lo niega en la misma frase.

| Identificador | Pregunta | Cuándo | Frase |
| --- | --- | --- | --- |
| `gato_siente_1` | ¿Qué sientes? | Hay un creeper cerca. | «Algo verde camina sin hacer ruido. No te estoy avisando. Solo miro hacia allá.» |
| `gato_siente_2` | ¿Qué sientes? | No percibe nada. | «Nada. Si hubiera algo, ya me verías en el techo.» |
| `gato_necesita_1` | ¿Qué necesitas? | Tiene hambre. | «Pescado. No es un ruego; es un dato.» |
| `gato_necesita_2` | ¿Qué necesitas? | Es de noche. | «Tu cama. Mi lado es el del medio.» |
| `gato_muestrame_1` | Muéstrame | Hay un peligro nocturno. | «Voy a caminar para allá. Si me sigues, es asunto tuyo.» |
| `gato_muestrame_2` | Muéstrame | No percibe nada. | «Te muestro esta pared. Es lo más interesante que hay ahora.» |
| `gato_acuerdas_1` | ¿Te acuerdas? | Lo conoció antes de ser Botánico. | «Hacías estallar cosas. Yo estaba debajo de la mesa por gusto, no por eso.» |
| `gato_acuerdas_2` | ¿Te acuerdas? | El jugador le dio salmón. | «Una vez me diste salmón. Eso no cambia nada entre nosotros. ¿Queda?» |

### Caballo

**Cómo habla.** Habla al ritmo del paso. Conoce el mundo por el suelo y por el camino de vuelta.

| Identificador | Pregunta | Cuándo | Frase |
| --- | --- | --- | --- |
| `caballo_siente_1` | ¿Qué sientes? | Hay un monstruo cerca. | «El suelo tiembla corto y disparejo. No son cascos. Mira mis orejas: por ahí vienen.» |
| `caballo_siente_2` | ¿Qué sientes? | No percibe nada. | «Suelo firme, suelo firme, suelo firme. Nada más.» |
| `caballo_necesita_1` | ¿Qué necesitas? | Viene de un viaje largo. | «Agua, pasto y que me aflojes la montura. En ese orden.» |
| `caballo_necesita_2` | ¿Qué necesitas? | Lleva días encerrado. | «Un trecho largo y derecho. Sin puertas al final.» |
| `caballo_muestrame_1` | Muéstrame | El jugador tiene cama. | «La casa queda hacia allá. Las patas ya se la saben.» |
| `caballo_muestrame_2` | Muéstrame | El jugador no tiene cama. | «No te conozco casa. Sin casa no hay vuelta que mostrar.» |
| `caballo_acuerdas_1` | ¿Te acuerdas? | Lo conoció antes de ser Botánico. | «Subías con las manos calientes. Yo trotaba para que te diera el viento.» |
| `caballo_acuerdas_2` | ¿Te acuerdas? | Viajaron lejos juntos. | «Anduvimos hasta que cambió el pasto. A la vuelta pesabas menos.» |

### Loro

**Cómo habla.** Se llama a sí mismo Loro. Repite ruidos y frases que oyó, y se interrumpe con ellos.

| Identificador | Pregunta | Cuándo | Frase |
| --- | --- | --- | --- |
| `loro_siente_1` | ¿Qué sientes? | Hay un monstruo cerca. | «“¡Ssssss!” Eso oyó Loro. “¡Ssssss!” Loro no quiere oírlo de más cerca.» |
| `loro_siente_2` | ¿Qué sientes? | No percibe nada. | «Monstruo, ninguno. Loro oye hojas. Loro oye que masticas.» |
| `loro_necesita_1` | ¿Qué necesitas? | Tiene hambre. | «¡Semillas! ¡Semillas! ¿Quién dijo semillas? Loro dijo.» |
| `loro_necesita_2` | ¿Qué necesitas? | Está cansado. | «Hombro. Loro quiere hombro. El otro no, ese es puro hueso.» |
| `loro_muestrame_1` | Muéstrame | Hay un monstruo lejos. | «“Uuuh”, hace alguien, lejos. Loro vuela hasta la mitad y no más.» |
| `loro_muestrame_2` | Muéstrame | No percibe nada. | «Loro para la oreja y no entra nadie. Nada, nada, nadita.» |
| `loro_acuerdas_1` | ¿Te acuerdas? | Lo conoció antes de ser Botánico. | «“¡Ups!”, decías. ¡Pum! “¡Ups!” Loro aprendió esa palabra de ti.» |
| `loro_acuerdas_2` | ¿Te acuerdas? | Llevan mucho tiempo juntos. | «Primero Loro vino por las semillas. Después Loro se quedó por el hombro.» |

### Zorro

**Cómo habla.** Todo lo vuelve un trato. Habla bajo, a medias, y nunca regala el dato completo.

| Identificador | Pregunta | Cuándo | Frase |
| --- | --- | --- | --- |
| `zorro_siente_1` | ¿Qué sientes? | Hay un objeto en el suelo. | «Alguien perdió algo por aquí. Brilla un poco. ¿Traes bayas o hablamos otro día?» |
| `zorro_siente_2` | ¿Qué sientes? | No percibe nada. | «Nada botado, nada olvidado. Mentir me arruinaría el negocio.» |
| `zorro_necesita_1` | ¿Qué necesitas? | Tiene hambre. | «Bayas. Dos por el dato, una por la simpatía.» |
| `zorro_necesita_2` | ¿Qué necesitas? | Está escondiendo algo. | «Que mires hacia otro lado un momento. Son asuntos de suelo.» |
| `zorro_muestrame_1` | Muéstrame | Hay un objeto en el suelo. | «Me sigues de lejos. Donde yo me siente, buscas. La baya, por adelantado.» |
| `zorro_muestrame_2` | Muéstrame | No percibe nada. | «Hoy no tengo nada que vender. No te cobro la visita.» |
| `zorro_acuerdas_1` | ¿Te acuerdas? | Lo conoció antes de ser Botánico. | «Tirabas polvos que picaban la nariz. Mal cliente. Ahora hueles a brote: mejor precio.» |
| `zorro_acuerdas_2` | ¿Te acuerdas? | El jugador le dio bayas sin pedir nada. | «Me diste bayas gratis. Todavía le estoy buscando la trampa.» |

### Abeja

**Cómo habla.** Habla en plural, con cantidades y con la posición del sol. No opina: informa. Los números de flores son siempre los reales del lugar; el juego los pone en {flores} y {faltan}.

| Identificador | Pregunta | Cuándo | Frase |
| --- | --- | --- | --- |
| `abeja_siente_1` | ¿Qué sientes? | Hay flores cerca. | «Flores: {flores}. Sol a la espalda. Vuelo corto.» |
| `abeja_siente_2` | ¿Qué sientes? | No percibe flores. | «Flores: cero. Repetimos el conteo: cero. Volvemos.» |
| `abeja_necesita_1` | ¿Qué necesitas? | Faltan flores. | «Flor junto a la casa. Hay {flores}. Faltan {faltan} para comer todas.» |
| `abeja_necesita_2` | ¿Qué necesitas? | Está lloviendo. | «Lluvia. Todas adentro. Falta tapar el lado del viento.» |
| `abeja_muestrame_1` | Muéstrame | Confía en el jugador. | «Sigue la línea. Cuarenta aleteos, giro, veinte aleteos. Ahí.» |
| `abeja_muestrame_2` | Muéstrame | El jugador rompió una colmena. | «Éramos más. Contamos dos veces. Para ti no hay línea.» |
| `abeja_acuerdas_1` | ¿Te acuerdas? | Lo conoció antes de ser Botánico y vio florecer su jardín. | «Primer humo tuyo: flores, cero. Último humo tuyo: contamos hasta cansarnos.» |
| `abeja_acuerdas_2` | ¿Te acuerdas? | El jugador trasladó las colmenas. | «Casa en movimiento, de noche. Salieron todas. Llegaron todas. Cuenta cerrada.» |

### Cabra

**Cómo habla.** Desafía. Para ella el mundo se divide en arriba y abajo, y abajo no le interesa.

| Identificador | Pregunta | Cuándo | Frase |
| --- | --- | --- | --- |
| `cabra_siente_1` | ¿Qué sientes? | Hay un monstruo más abajo. | «Abajo gruñe algo. Abajo siempre gruñe algo. Sube.» |
| `cabra_siente_2` | ¿Qué sientes? | No percibe nada. | «Arriba, despejado. Abajo no miré. Yo no miro abajo.» |
| `cabra_necesita_1` | ¿Qué necesitas? | Está en terreno plano. | «Una roca más alta que esta. Lo plano es para acostarse.» |
| `cabra_necesita_2` | ¿Qué necesitas? | Tiene hambre. | «Trigo. Déjalo ahí, date la vuelta y afírmate bien.» |
| `cabra_muestrame_1` | Muéstrame | Hay una veta a la vista. | «Esa pared tiene una raya que brilla. Llega, si te dan las patas.» |
| `cabra_muestrame_2` | Muéstrame | No hay vetas cerca. | «Pura piedra boba. Ya la probé con los cuernos.» |
| `cabra_acuerdas_1` | ¿Te acuerdas? | Lo conoció antes de ser Botánico. | «Tronabas por la mano y te ibas de espaldas. Ese sí era un buen cabezazo.» |
| `cabra_acuerdas_2` | ¿Te acuerdas? | La cabra lo empujó y él volvió. | «Te boté y subiste de nuevo. Por eso te contesto.» |

### Oveja o vaca

**Cómo habla.** Habla masticando y sin apuro. Siempre dice «todas» y siempre termina en el pasto.

| Identificador | Pregunta | Cuándo | Frase |
| --- | --- | --- | --- |
| `oveja_o_vaca_siente_1` | ¿Qué sientes? | Se acerca lluvia. | «Mmm. El pasto se puso blando. Lloverá antes de que terminemos este bocado.» |
| `oveja_o_vaca_siente_2` | ¿Qué sientes? | No percibe nada. | «Mmm. Cielo quieto. Todas masticamos. No hay más noticia.» |
| `oveja_o_vaca_necesita_1` | ¿Qué necesitas? | Falta una del grupo. | «Estar todas. Falta una y así no se traga bien.» |
| `oveja_o_vaca_necesita_2` | ¿Qué necesitas? | Tiene hambre. | «Pasto largo. Este ya lo pensamos dos veces.» |
| `oveja_o_vaca_muestrame_1` | Muéstrame | Se acerca una tormenta. | «Nos vamos todas a lo seco, despacito. Ven. Donde caben todas cabe uno más.» |
| `oveja_o_vaca_muestrame_2` | Muéstrame | El cielo está despejado. | «No hay nube que mostrarte. Hay pasto. ¿Quieres mirar pasto?» |
| `oveja_o_vaca_acuerdas_1` | ¿Te acuerdas? | Lo conoció antes de ser Botánico. | «Llegabas con olor a quemado y corríamos todas. Hoy seguimos masticando.» |
| `oveja_o_vaca_acuerdas_2` | ¿Te acuerdas? | El jugador cuidó el rebaño. | «Tres noches te quedaste en la cerca, sin pestañear. Nosotras dormimos todas.» |

### Murciélago

**Cómo habla.** No conversa. Lanza un sonido y dice lo que vuelve. Se le escucha al pasar, en las cuevas.

| Identificador | Pregunta | Cuándo | Frase |
| --- | --- | --- | --- |
| `murcielago_suelta_1` | Frase suelta | Vuela por un túnel. | «Pared. Pared. Pared. Hueco.» |
| `murcielago_suelta_2` | Frase suelta | Hay un vacío más abajo. | «Grito hacia abajo. No vuelve. Hondo.» |
| `murcielago_suelta_3` | Frase suelta | Hay agua o movimiento cerca. | «Gota. Gota. Algo, entre gota y gota.» |
| `murcielago_suelta_4` | Frase suelta | El jugador lleva luz. | «Luz. No. Más allá. Luz. No. Más allá.» |

### Hurón

**Cómo habla.** Habla a toda velocidad, se interrumpe y pierde el hilo. Todo lo quiere tocar.

| Identificador | Pregunta | Cuándo | Frase |
| --- | --- | --- | --- |
| `huron_siente_1` | ¿Qué sientes? | Hay un cofre cerca. | «¡Madera hueca, madera hueca! ¡Con cosas adentro! ¡Cosas!» |
| `huron_siente_2` | ¿Qué sientes? | No percibe nada. | «Nada nada nada. Una piedra. Nada. ¿La piedra te sirve?» |
| `huron_necesita_1` | ¿Qué necesitas? | Quiere jugar. | «¡Un túnel! ¡O una manga! ¡Una manga es un túnel con brazo!» |
| `huron_necesita_2` | ¿Qué necesitas? | Está cansado. | «¡No tengo sueño! ¡Juguemos! ¡Otra vuelta y después caigo dormido a la mitad de» |
| `huron_muestrame_1` | Muéstrame | Hay un cofre cerca. | «¡Por acá, por abajo, por el ladito! ¡Más flaco! ¡Camina más flaco!» |
| `huron_muestrame_2` | Muéstrame | No percibe nada. | «Te iba a mostrar… ¿Qué era? ¡Ah! Nada. No había nada. ¡Eso era!» |
| `huron_acuerdas_1` | ¿Te acuerdas? | Lo conoció antes de ser Botánico. | «¡Tú hacías PUM! ¡Yo saltaba! ¡Hazlo de nuevo! No. Sí. No, mejor no.» |
| `huron_acuerdas_2` | ¿Te acuerdas? | Le trajo un objeto al jugador. | «¡Te traje una cosa! ¿La tienes? ¿Dónde está? ¿Me la prestas? ¡Es mía!» |

### Nutria

**Cómo habla.** Habla como quien juega en el agua. Todo lo compara con mojarse, y en tierra se aburre.

| Identificador | Pregunta | Cuándo | Frase |
| --- | --- | --- | --- |
| `nutria_siente_1` | ¿Qué sientes? | Hay un peligro bajo el agua. | «Por ahí no nos tiramos. Allá en el fondo hay alguien que no nada: camina.» |
| `nutria_siente_2` | ¿Qué sientes? | No percibe nada. | «Agua suelta, barro rico, pececitos. Nada con mala cara. ¡Al agua!» |
| `nutria_necesita_1` | ¿Qué necesitas? | Tiene hambre. | «Un pescado. Me lo como de espaldas, flotando, con la panza de mesa.» |
| `nutria_necesita_2` | ¿Qué necesitas? | Está lejos del agua. | «Río. Aquí todo raspa y nada resbala.» |
| `nutria_muestrame_1` | Muéstrame | Hay una salida de aire bajo el agua. | «Agárrate de mi cola. Más allá hay un huequito con aire para los dos.» |
| `nutria_muestrame_2` | Muéstrame | No distingue el fondo. | «Está turbia. No veo abajo, así que no te llevo.» |
| `nutria_acuerdas_1` | ¿Te acuerdas? | Lo conoció antes de ser Botánico. | «Metías las manos calientes al río y hacían “fssss”. Ahora solo se mojan.» |
| `nutria_acuerdas_2` | ¿Te acuerdas? | Nadaron juntos. | «Nadamos hasta las piedras. Tú salpicabas como piedra también.» |

### Panda rojo

**Cómo habla.** Habla poquito, con pausas largas. Nota la quietud y lo que la rompe.

| Identificador | Pregunta | Cuándo | Frase |
| --- | --- | --- | --- |
| `panda_rojo_siente_1` | ¿Qué sientes? | Hay un peligro cerca. | «… Las hojas están quietas. Pero quietas de susto.» |
| `panda_rojo_siente_2` | ¿Qué sientes? | No percibe nada. | «… Sol en la rama. Viento chico. … Eso es todo.» |
| `panda_rojo_necesita_1` | ¿Qué necesitas? | El jugador se mueve mucho. | «Una rama que no cruja. … Y que tú tampoco crujas.» |
| `panda_rojo_necesita_2` | ¿Qué necesitas? | Tiene hambre. | «Bambú. Despacito. … Lo rápido cae mal.» |
| `panda_rojo_muestrame_1` | Muéstrame | Hay un lugar tranquilo. | «… Aquí. Siéntate. … Esto era.» |
| `panda_rojo_muestrame_2` | Muéstrame | No hay calma cerca. | «Busqué dónde estar en paz. … Hoy el bosque está muy despierto.» |
| `panda_rojo_acuerdas_1` | ¿Te acuerdas? | Lo conoció antes de ser Botánico. | «Venías con las manos temblando. … Hoy pesan más. Hoy descansan.» |
| `panda_rojo_acuerdas_2` | ¿Te acuerdas? | Descansaron juntos. | «Compartimos una sombra. … Yo cerré los ojos. Tú, al final, también.» |

## 4. Las 301 frases del libro

Las edades dicen cómo trata el libro al jugador, y las índoles, en quién se convirtió. El libro no es un espejo: puede estar en desacuerdo, enojarse o equivocarse.

### Mentor

| Identificador | Edad | Índole | Momento | Frase |
| --- | --- | --- | --- | --- |
| `mentor_guia_01` | Mentor | Guía | El libro se abre por primera vez. | «Pasa. La tapa está gastada, pero adentro hay espacio.» |
| `mentor_guia_02` | Mentor | Guía | La presión le estalla en la mano por primera vez. | «A ver esos dedos. ¿Cinco? Entonces fue una buena lección.» |
| `mentor_guia_03` | Mentor | Guía | Mata una vaca con hambre y usa la carne. | «Te hacía falta. Aprovecha también el cuero, que no se pierda nada.» |
| `mentor_guia_04` | Mentor | Guía | Mata una vaca sin hambre y deja todo en el suelo. | «Esa carne se va a echar a perder. Vuelve y recógela, aunque te dé vergüenza.» |
| `mentor_guia_05` | Mentor | Guía | Huye con heridas graves. | «Retirarse a tiempo también se aprende. Siéntate y véndate eso.» |
| `mentor_guia_06` | Mentor | Guía | Huye y su lobo queda atrás. | «Falta alguien a tu lado. Date la vuelta; todavía se oyen sus pasos.» |
| `mentor_guia_07` | Mentor | Guía | Cae la primera noche sin refugio. | «Cuatro paredes feas protegen igual que cuatro bonitas. Apúrate.» |
| `mentor_guia_08` | Mentor | Guía | Planta un árbol donde cortó otro. | «Dejaste uno por el que sacaste. Con esa cuenta se vive mucho tiempo.» |
| `mentor_bufon_01` | Mentor | Bufón | Se cae de un árbol y sobrevive. | «Los árboles se bajan por el tronco. Si quieres, te lo dibujo.» |
| `mentor_bufon_02` | Mentor | Bufón | La presión le estalla otra vez. | «Dos cejas menos. A este ritmo te vas a quedar sin expresiones.» |
| `mentor_bufon_03` | Mentor | Bufón | Vence a su primer zombi por poco. | «Ganaste. Se notó poco, así que lo anoto con letra grande.» |
| `mentor_bufon_04` | Mentor | Bufón | Come carne podrida. | «Eso tenía pelos. Lo miraste, lo pensaste y seguiste. Admirable.» |
| `mentor_bufon_05` | Mentor | Bufón | Lleva la mochila llena de piedra. | «Cargas media montaña. ¿Pasamos mañana a buscar la otra mitad?» |
| `mentor_bufon_06` | Mentor | Bufón | Se acerca a un lobo con las manos vacías. | «Le ofreciste tu mano a un lobo. Por suerte ya había almorzado.» |
| `mentor_bufon_07` | Mentor | Bufón | Intenta encender fuego bajo la lluvia. | «Fuego bajo la lluvia. Las nubes votaron y perdiste.» |
| `mentor_erudito_01` | Mentor | Erudito | Recoge una flor que no conocía. | «Anota el color, la hora y el suelo. Mañana vas a jurar que era azul.» |
| `mentor_erudito_02` | Mentor | Erudito | Le resulta su primera mezcla. | «Carbón, agua y paciencia. El tercer ingrediente no lo trae ningún recetario.» |
| `mentor_erudito_03` | Mentor | Erudito | Encuentra la entrada de una cueva. | «Escucha primero el goteo. Si suena lejos, el fondo también lo está.» |
| `mentor_erudito_04` | Mentor | Erudito | Observa a las abejas un buen rato. | «Fíjate en la que baila: lleva un mapa en la cintura.» |
| `mentor_erudito_05` | Mentor | Erudito | Suelta la presión en el momento justo. | «Soltaste cuando tembló el vidrio, ni antes ni después. Esa era la medida.» |
| `mentor_erudito_06` | Mentor | Erudito | Pasa cerca de una Zarza Errante sin reconocerla. | «Curioso. Cien hierbas se inclinan con el viento, y una al revés.» |
| `mentor_erudito_07` | Mentor | Erudito | Rompe una colmena sin protegerse. | «Experimento terminado. Conclusión: las abejas no participan en experimentos.» |
| `mentor_erudito_08` | Mentor | Erudito | Encuentra una página suelta. | «Papel grueso, borde con barro. Antes de leer una página, mírale los pies.» |
| `mentor_severo_01` | Mentor | Severo | Firma su primer juramento. | «Ya está tu nombre. Desde aquí, las excusas sobran.» |
| `mentor_severo_02` | Mentor | Severo | Rompe un juramento por comodidad. | «La raya queda a la vista. Mírala antes de volver a prometer.» |
| `mentor_severo_03` | Mentor | Severo | Mata un animal sin hambre y deja todo en el suelo. | «Mataste por no tener nada mejor que hacer. Busca algo mejor que hacer.» |
| `mentor_severo_04` | Mentor | Severo | Cosecha un huerto ajeno y no replanta. | «Sacaste lo de otro y dejaste el surco vacío. Devuelve al menos la semilla.» |
| `mentor_severo_05` | Mentor | Severo | Enciende un fuego sin mirar alrededor. | «El viento se revisa antes de encender. Antes. No mientras corres.» |
| `mentor_severo_06` | Mentor | Severo | Huye sin heridas y deja solo a su lobo. | «El lobo no abandonó su puesto. Averigua quién lo hizo.» |
| `mentor_severo_07` | Mentor | Severo | Termina un trabajo difícil. | «Bien hecho. Guarda el orgullo para mañana; hoy falta ordenar.» |
| `mentor_tentador_01` | Mentor | Tentador | Ve un cofre ajeno sin nadie cerca. | «Nadie mira ese cofre. Yo tampoco estoy mirando. ¿Ves qué fácil?» |
| `mentor_tentador_02` | Mentor | Tentador | Está cargando presión. | «Un poquito más. El vidrio aguanta. Casi siempre aguanta.» |
| `mentor_tentador_03` | Mentor | Tentador | Pasa con hambre junto a un rebaño ajeno. | «Son veinte ovejas. ¿Quién cuenta hasta veinte con este frío?» |
| `mentor_tentador_04` | Mentor | Tentador | Le ofrecen un juramento. | «Firma primero y lee después. Así parten las mejores historias.» |
| `mentor_tentador_05` | Mentor | Tentador | Anochece y está lejos de casa. | «Queda luz para una cueva más. La cama no se va a ir a ninguna parte.» |
| `mentor_tentador_06` | Mentor | Tentador | Rechaza una tentación. | «Dijiste que no con mucha calma. Me gustas más cuando dudas.» |
| `mentor_tentador_07` | Mentor | Tentador | Encuentra una veta junto a la lava. | «Desde aquí se ve bonito. Imagínalo en tu mano, un pasito más allá.» |
| `mentor_tentador_08` | Mentor | Tentador | Un bosque le corta el paso. | «Rodear el bosque toma un día. Cruzarlo ardiendo, una tarde.» |
| `mentor_salvaje_01` | Mentor | Salvaje | Entra a un bosque por primera vez. | «Pisa con el borde del pie. El suelo avisa antes que los ojos.» |
| `mentor_salvaje_02` | Mentor | Salvaje | Se acerca una tormenta. | «Viene agua. Los pájaros ya bajaron, y tú sigues en la punta del cerro.» |
| `mentor_salvaje_03` | Mentor | Salvaje | Ve un lobo y no lo ataca. | «No le claves la mirada. Baja los hombros. Que decida él.» |
| `mentor_salvaje_04` | Mentor | Salvaje | Mata una vaca con hambre y usa la carne. | «Hambre, colmillo, carne. Eso el monte lo entiende.» |
| `mentor_salvaje_05` | Mentor | Salvaje | Quema hierba por accidente. | «Humo sin motivo. Los conejos ya cruzaron el arroyo. ¿Qué esperas?» |
| `mentor_salvaje_06` | Mentor | Salvaje | Pasa la noche a la intemperie. | «Fuego chico, espalda en la piedra, oreja abierta. Así amanece el que sabe.» |
| `mentor_salvaje_07` | Mentor | Salvaje | Sigue unas huellas. | «Barro fresco, uña marcada. Pasó recién y va cojeando.» |
| `mentor_melancolico_01` | Mentor | Melancólico | Atardece el primer día. | «Se acaba el primero. Míralo bien: los que siguen pasan más rápido.» |
| `mentor_melancolico_02` | Mentor | Melancólico | Muere el primer animal que cuidó. | «Duele porque lo cuidaste. Es la parte de querer que nadie explica.» |
| `mentor_melancolico_03` | Mentor | Melancólico | Abandona su primer refugio. | «Deja la puerta junta, no cerrada. A veces uno vuelve.» |
| `mentor_melancolico_04` | Mentor | Melancólico | Entra a una mina abandonada. | «Alguien dejó la pala apoyada, como quien sale un momento a almorzar.» |
| `mentor_melancolico_05` | Mentor | Melancólico | Se le rompe su primera herramienta. | «Se quebró trabajando. Hay finales peores para un pico.» |
| `mentor_melancolico_06` | Mentor | Melancólico | Llueve sobre un terreno que quemó. | «Llueve sobre lo que quemaste. El agua llega tarde, pero llega.» |
| `mentor_melancolico_07` | Mentor | Melancólico | Vuelve al lugar donde murió. | «Aquí caíste. El pasto ya se enderezó. Dale tiempo a lo demás.» |
| `mentor_melancolico_08` | Mentor | Melancólico | Un animal muere por su fuego. | «Ese no alcanzó a correr. No apartes la vista; al menos eso le debemos.» |
| `mentor_temeroso_01` | Mentor | Temeroso | Escucha un monstruo cerca. | «Habla bajito. Algo respiró allá atrás, y no fui yo.» |
| `mentor_temeroso_02` | Mentor | Temeroso | Entra a una cueva sin luz. | «Enciende el Candil. Ahora otro. ¿Tienes un tercero?» |
| `mentor_temeroso_03` | Mentor | Temeroso | Mata un animal por diversión. | «Eso no te había hecho nada. Yo tampoco. Quería dejarlo dicho.» |
| `mentor_temeroso_04` | Mentor | Temeroso | Está cargando presión. | «Está silbando. ¿Por qué silba? ¿Tiene que silbar?» |
| `mentor_temeroso_05` | Mentor | Temeroso | Usa fuego junto al libro. | «Soy de papel. Lo menciono porque acercaste la llama otra vez.» |
| `mentor_temeroso_06` | Mentor | Temeroso | Cae un rayo cerca. | «Conté los segundos entre la luz y el trueno. No alcancé a contar ninguno.» |
| `mentor_temeroso_07` | Mentor | Temeroso | Golpea a un aldeano. | «Se fue corriendo. Me quedé pensando en que yo no tengo piernas.» |

### Compañero

| Identificador | Edad | Índole | Momento | Frase |
| --- | --- | --- | --- | --- |
| `companero_guia_01` | Compañero | Guía | Está perdido lejos de casa. | «Nos perdimos los dos, así que nos encontramos los dos. ¿Río abajo?» |
| `companero_guia_02` | Compañero | Guía | Un lobo decide seguirlo. | «Te eligió él. Ahora hay que merecerlo, y ese trabajo es a medias.» |
| `companero_guia_03` | Compañero | Guía | Rompe un juramento para salvar a alguien. | «Fallaste a tu palabra y alguien está vivo por eso. Yo tampoco sé cómo sumarlo.» |
| `companero_guia_04` | Compañero | Guía | Quema un terreno y lo siembra. | «Primero el fuego, después las manos en la tierra. Nos vamos entendiendo.» |
| `companero_guia_05` | Compañero | Guía | Cura a un animal herido con Rocío. | «Ya respira mejor. Quedémonos hasta que quiera pararse.» |
| `companero_guia_06` | Compañero | Guía | Ignora su consejo y resulta bien. | «Yo habría hecho lo contrario, y mal. Menos mal que no me oíste.» |
| `companero_guia_07` | Compañero | Guía | Mata un animal sin hambre y deja todo en el suelo. | «No voy a hacer como que no vi. ¿Qué te pasó hoy?» |
| `companero_bufon_01` | Compañero | Bufón | Se cae de un caballo. | «El caballo jura que fue sin querer. Le creo a medias.» |
| `companero_bufon_02` | Compañero | Bufón | Una cabra lo empuja. | «Te derribó una cabra. Si preguntan, yo digo que eran seis.» |
| `companero_bufon_03` | Compañero | Bufón | Una Zarza Errante lo atrapa. | «Abrazaste un arbusto y te abrazó de vuelta. No siempre es cariño.» |
| `companero_bufon_04` | Compañero | Bufón | Un loro empieza a seguirlo. | «Ahora somos dos los que te contestamos. Él tiene plumas y mejor público.» |
| `companero_bufon_05` | Compañero | Bufón | Termina una casa torcida. | «Nuestra casa tiene personalidad. La pared norte tiene, por lo menos, tres.» |
| `companero_bufon_06` | Compañero | Bufón | Escapa de un creeper. | «Corrimos muy bien. Tú pusiste las piernas y yo el grito.» |
| `companero_bufon_07` | Compañero | Bufón | La presión le estalla frente a unos aldeanos. | «Aplaudieron. Bueno, se taparon la cara, pero hubo manos.» |
| `companero_bufon_08` | Compañero | Bufón | Pesca una bota. | «Una bota. Si sacamos la otra, armamos un pescador.» |
| `companero_erudito_01` | Compañero | Erudito | Encuentra un animal que no conocía. | «Las rayas no calzan con mis notas. ¿Corregimos las notas o al bicho?» |
| `companero_erudito_02` | Compañero | Erudito | Compara un terreno quemado con otro intacto. | «Donde ardió hay once tallos por palmo. Al lado, cuatro. ¿Contamos de nuevo?» |
| `companero_erudito_03` | Compañero | Erudito | Reconoce a una Zarza Errante a tiempo. | «Lo tengo: la maleza verdadera busca luz, y la falsa busca tobillos.» |
| `companero_erudito_04` | Compañero | Erudito | Llega a un desierto. | «Arena. Arena. Un cactus. Este capítulo nos va a salir corto.» |
| `companero_erudito_05` | Compañero | Erudito | Usa Vaho dentro de una cueva. | «El vapor se va de costado: hay corriente. Ese muro esconde algo.» |
| `companero_erudito_06` | Compañero | Erudito | Una abeja lo guía. | «Vuela recto hacia las flores y torcido hacia nosotros. Algo opina.» |
| `companero_erudito_07` | Compañero | Erudito | Pregunta algo que el libro no sabe. | «No tengo idea. Pongámosle fecha; lo que falta también se colecciona.» |
| `companero_severo_01` | Compañero | Severo | Cumple un juramento. | «Dijiste que lo harías y está hecho. Para la próxima, cuenta conmigo.» |
| `companero_severo_02` | Compañero | Severo | Huye y su lobo queda atrás. | «Podíamos salir los tres. Salimos dos.» |
| `companero_severo_03` | Compañero | Severo | Huye con heridas graves. | «Esta vez retroceder era lo correcto. No lo conviertas en costumbre.» |
| `companero_severo_04` | Compañero | Severo | Quema un terreno y se va sin sembrar. | «Hiciste la mitad que brilla. Falta la mitad que cansa.» |
| `companero_severo_05` | Compañero | Severo | Roba en una aldea que lo recibió. | «Esa gente nos prestó techo. Devuélvelo antes de que amanezca.» |
| `companero_severo_06` | Compañero | Severo | Repite un error. | «Esto ya lo conversamos en el pantano. Y en la nieve. ¿Dónde lo quieres aprender?» |
| `companero_severo_07` | Compañero | Severo | Elige el camino fácil a costa de otro. | «Hay un camino corto y uno limpio. Te acompaño por uno solo.» |
| `companero_severo_08` | Compañero | Severo | Defiende un rebaño toda la noche. | «Estabas donde dijiste que ibas a estar. Casi todo se construye con eso.» |
| `companero_tentador_01` | Compañero | Tentador | Un juramento lo incomoda. | «De noche, un juramento roto casi no suena. Yo te guardo el secreto.» |
| `companero_tentador_02` | Compañero | Tentador | Ve una colmena llena. | «Está llena, y ellas andan lejos. Sería rapidísimo.» |
| `companero_tentador_03` | Compañero | Tentador | Se enfrenta a varios enemigos juntos. | «¿Para qué apuntar, si podemos prender el cerro completo?» |
| `companero_tentador_04` | Compañero | Tentador | Piensa en arrancar una página. | «Arráncala. Una vez. Quiero ver qué cara pone el mundo.» |
| `companero_tentador_05` | Compañero | Tentador | Paga un precio justo. | «Pagaste lo que valía. Qué ternura. La próxima vez negocio yo.» |
| `companero_tentador_06` | Compañero | Tentador | Su lobo está herido y hay un cofre cerca. | «El lobo aguanta. El cofre, en cambio… Bueno, el cofre también, pero no me mires así.» |
| `companero_tentador_07` | Compañero | Tentador | Rechaza una tentación y le va bien. | «Resultó a tu manera. No te acostumbres, que me aburro.» |
| `companero_salvaje_01` | Compañero | Salvaje | Corre junto a su lobo. | «Corre él, corres tú, corre el pasto. Yo voy aleteando.» |
| `companero_salvaje_02` | Compañero | Salvaje | Camina sobre nieve fresca. | «La nieve lo cuenta todo: un conejo, un zorro, un solo regreso.» |
| `companero_salvaje_03` | Compañero | Salvaje | Entra a un pantano. | «Barro hasta la rodilla y ranas a gritos. Por fin un lugar sin puertas.» |
| `companero_salvaje_04` | Compañero | Salvaje | Asoman brotes en un terreno quemado. | «Bajo lo negro empuja algo verde. Agáchate. Huele a pan crudo.» |
| `companero_salvaje_05` | Compañero | Salvaje | Corta muchos árboles seguidos. | «Tres troncos son leña. Doce son un cerro pelado. Paremos.» |
| `companero_salvaje_06` | Compañero | Salvaje | Mata a una bestia que lo atacó. | «Vino a morder y mordiste primero. Por eso el monte no pide disculpas.» |
| `companero_salvaje_07` | Compañero | Salvaje | Mata un animal sin hambre y deja todo en el suelo. | «El zorro entierra lo que le sobra. Ni él se va así de la mesa.» |
| `companero_salvaje_08` | Compañero | Salvaje | Amanece al aire libre. | «Telarañas mojadas, sol en la nuca. Caminemos antes de que apriete el calor.» |
| `companero_melancolico_01` | Compañero | Melancólico | Vuelve a casa sin el lobo que perdió. | «Su plato sigue en la puerta. Todavía no lo movamos.» |
| `companero_melancolico_02` | Compañero | Melancólico | Vuelve al lugar de su primer estallido. | «Empezamos aquí, con mucho humo y poca puntería. Qué principiantes éramos.» |
| `companero_melancolico_03` | Compañero | Melancólico | Se detiene a mirar un atardecer. | «Hay tardes que se van sin hacer ruido. Quedémonos hasta el final de esta.» |
| `companero_melancolico_04` | Compañero | Melancólico | Deja una aldea donde lo trataron bien. | «Un niño nos hizo señas hasta la curva. Lo anoto, que nadie más lo va a anotar.» |
| `companero_melancolico_05` | Compañero | Melancólico | Un potro que crio ya es adulto. | «Cuando llegó cabía bajo tu brazo. Ahora tú cabes en su sombra.» |
| `companero_melancolico_06` | Compañero | Melancólico | Planta flores donde murió su lobo. | «Las flores no lo traen. A nosotros nos traen de vuelta, un poco.» |
| `companero_melancolico_07` | Compañero | Melancólico | Muere y pierde lo que llevaba. | «Se nos cayó todo lo que cargábamos. Lo más pesado sigue aquí.» |
| `companero_temeroso_01` | Compañero | Temeroso | Entra a una cueva acompañado. | «Ve tú primero. Yo voy contigo, por supuesto. Pero ve tú primero.» |
| `companero_temeroso_02` | Compañero | Temeroso | Hay una Zarza Errante detrás. | «Ese arbusto, ¿estaba ahí cuando entramos? Dime que sí.» |
| `companero_temeroso_03` | Compañero | Temeroso | Comete varios actos crueles seguidos. | «Antes contaba los días contigo. Ahora cuento dónde tienes las manos.» |
| `companero_temeroso_04` | Compañero | Temeroso | Navega de noche. | «Debajo hay agua, y debajo más agua. Rema como si no lo supieras.» |
| `companero_temeroso_05` | Compañero | Temeroso | Un murciélago pasa rozándolo. | «Algo me tocó el lomo. Era un murciélago. ¿Era un murciélago?» |
| `companero_temeroso_06` | Compañero | Temeroso | Se queda mucho rato sin moverse. | «Hace rato que no te mueves. ¿Oíste algo, o tengo que oírlo yo?» |
| `companero_temeroso_07` | Compañero | Temeroso | Huye y su lobo queda atrás. | «Si algún día corro menos que tú, ¿me vas a esperar?» |
| `companero_temeroso_08` | Compañero | Temeroso | Ayuda a alguien después de haber sido cruel. | «Le diste agua. No sabía que tus manos también servían para eso.» |

### Cómico

| Identificador | Edad | Índole | Momento | Frase |
| --- | --- | --- | --- | --- |
| `comico_guia_01` | Cómico | Guía | Come un plato bien cocinado. | «Eso que comiste tenía nombre: estofado. Estamos progresando.» |
| `comico_guia_02` | Cómico | Guía | Salta desde muy alto y sobrevive. | «Consejo de amigo: la escalera se inventó hace bastante.» |
| `comico_guia_03` | Cómico | Guía | Conversa largo rato con una vaca. | «Una hora con una vaca. Tu mejor charla de la semana, y me incluyo.» |
| `comico_guia_04` | Cómico | Guía | Rescata a una oveja de un barranco. | «Bajaste un barranco por alguien que ahora te mira con desprecio. Bien hecho.» |
| `comico_guia_05` | Cómico | Guía | Lleva varias noches sin dormir. | «Le diste los buenos días a un tronco. A la cama, y sin despedirte del hacha.» |
| `comico_guia_06` | Cómico | Guía | Pelea sin armadura. | «¿En camisa a la guerra? Ponte algo que ataje flechas, no suspiros.» |
| `comico_guia_07` | Cómico | Guía | Ayuda a una aldea sin cobrar. | «Arreglaste la cerca gratis. Van a creer que quieres el puesto de alcalde.» |
| `comico_guia_08` | Cómico | Guía | Mata gallinas por diversión. | «Las gallinas ponen huevos, no declaran guerras. Suéltala y cuéntame qué te tiene así.» |
| `comico_bufon_01` | Cómico | Bufón | Usa Llamado y responde un solo animal. | «Llamaste al monte entero y vino una gallina. Una. Muy convencida.» |
| `comico_bufon_02` | Cómico | Bufón | Muere por una caída tonta. | «Propongo para tu lápida: “Juraba que ahí había un escalón”.» |
| `comico_bufon_03` | Cómico | Bufón | Regresa después de morir y tiene un gato. | «¡Volviste! Con el gato ya nos habíamos repartido tus cosas. Él se quedó con la cama.» |
| `comico_bufon_04` | Cómico | Bufón | Navega con una cabra en el bote. | «Un libro, una cabra y alguien que no sabe remar. Esto termina mojado.» |
| `comico_bufon_05` | Cómico | Bufón | Controla la presión a la perfección. | «¿No explotó nada? Quiero que me devuelvan la entrada.» |
| `comico_bufon_06` | Cómico | Bufón | Lo sorprende la lluvia. | «Perfecto. Siempre quise ser sopa de letras.» |
| `comico_bufon_07` | Cómico | Bufón | Una llama le escupe. | «La llama te escupió. Crítica breve, pero muy bien argumentada.» |
| `comico_erudito_01` | Cómico | Erudito | Ve un panda rojo por primera vez. | «Lo clasifico como “cojín con opiniones”. Acepto correcciones.» |
| `comico_erudito_02` | Cómico | Erudito | Recoge hongos. | «Hay hongos que alimentan, hongos que matan y hongos que cuentan chistes. Cocínalos aparte.» |
| `comico_erudito_03` | Cómico | Erudito | Le falla una mezcla. | «Según mis cálculos, eso iba a oler a menta. Mis cálculos piden disculpas.» |
| `comico_erudito_04` | Cómico | Erudito | Explora muchas colinas parecidas. | «Van cuarenta colinas. A la catorce le tomé cariño; las demás son relleno.» |
| `comico_erudito_05` | Cómico | Erudito | Un gato se sienta cerca. | «Hipótesis: el gato te quiere. Pruebas: ninguna. Conclusión: es un gato.» |
| `comico_erudito_06` | Cómico | Erudito | Lo ataca una araña. | «Ocho patas, ocho ojos, cero modales. Va en la letra A, de “¡ay!”.» |
| `comico_erudito_07` | Cómico | Erudito | Mata una vaca sin hambre y deja todo en el suelo. | «Resumen del día: una vaca menos y cero motivos. Feo resumen.» |
| `comico_erudito_08` | Cómico | Erudito | Rompe un juramento a las pocas horas. | «Duración de la promesa: menos que un pan en tu mesa. Queda como récord.» |
| `comico_severo_01` | Cómico | Severo | Abre un cofre desordenado. | «Quedamos en un cofre para cada cosa. Este es para todas las cosas y un pescado.» |
| `comico_severo_02` | Cómico | Severo | Regresa mucho después de lo previsto. | «Dijiste “ya vuelvo” y salió el sol. Dos veces. Defínele “ya” a este humilde libro.» |
| `comico_severo_03` | Cómico | Severo | Huye ileso de algo inofensivo. | «Huiste de un murciélago. Constará en acta, con letra chica.» |
| `comico_severo_04` | Cómico | Severo | Huye y su lobo queda atrás. | «Aquí iba una broma. No la voy a hacer. Ve a buscarlo.» |
| `comico_severo_05` | Cómico | Severo | Cumple un juramento a duras penas. | «Llegaste con paja en el pelo y oliendo a oveja, pero llegaste. Aprobado.» |
| `comico_severo_06` | Cómico | Severo | Usa fuego para resolverlo todo. | «Regla nueva: si la solución vuelve a ser fuego, primero la conversamos sentados.» |
| `comico_severo_07` | Cómico | Severo | Siembra en filas derechas. | «Qué filas tan derechas. Casi me emociono. Dije casi.» |
| `comico_tentador_01` | Cómico | Tentador | Encuentra oro ajeno. | «¿Y si decimos que el oro nos siguió? Tiene cara de oro perdido.» |
| `comico_tentador_02` | Cómico | Tentador | Tiene comida y no tiene hambre. | «Una galleta no le hace mal a nadie. La sexta ya es amistad.» |
| `comico_tentador_03` | Cómico | Tentador | Inmoviliza a un zombi con Raíz. | «Quedó clavado al suelo. Podríamos probarnos sus botas. Él ni las luce.» |
| `comico_tentador_04` | Cómico | Tentador | Juró no usar fuego. | «Juraste no quemar. De calentar con muchísimo entusiasmo no dijiste nada.» |
| `comico_tentador_05` | Cómico | Tentador | Hace lo correcto varias veces seguidas. | «¿Otra vez lo correcto? Debe ser agotador. A mí me cansa mirarte.» |
| `comico_tentador_06` | Cómico | Tentador | Recibe un pago de más por error. | «Te pagó de más y no se dio cuenta. ¿Le avisamos? Digo, algún día.» |
| `comico_tentador_07` | Cómico | Tentador | Ve la mula de un aldeano. | «Dale de comer a esa mula. No es robarla; es que se vaya haciendo la idea.» |
| `comico_tentador_08` | Cómico | Tentador | Acepta una tentación y le va mal. | «La idea fue mía, sí, pero las piernas eran tuyas. ¿Mitad y mitad?» |
| `comico_salvaje_01` | Cómico | Salvaje | Pasa días sin acercarse al agua. | «Hueles a cueva, a oveja y a ti. Busquemos un arroyo antes de que nos encuentre él.» |
| `comico_salvaje_02` | Cómico | Salvaje | Su lobo entierra un objeto. | «El lobo enterró tu guante. Será que lo prefiere maduro.» |
| `comico_salvaje_03` | Cómico | Salvaje | Entra a una selva. | «Todo pica, todo gotea y algo me lamió la tapa. Me quedo a vivir.» |
| `comico_salvaje_04` | Cómico | Salvaje | Come bayas espinosas. | «Te comiste las bayas con espinas y todo. Ya casi te salen patas.» |
| `comico_salvaje_05` | Cómico | Salvaje | Duerme bajo techo tras mucho tiempo afuera. | «Colchón, techo, cortinas. Te perdimos. ¿Quién le avisa al bosque?» |
| `comico_salvaje_06` | Cómico | Salvaje | Mata un animal sin hambre y deja todo en el suelo. | «Hasta las hormigas ordenan mejor. Y a ellas nadie les enseñó.» |
| `comico_salvaje_07` | Cómico | Salvaje | Un zorro le roba comida. | «El zorro se llevó el pan y dejó una pluma. En su idioma eso es un recibo.» |
| `comico_melancolico_01` | Cómico | Melancólico | Vuelve a casa sin el lobo que perdió. | «Tenía un chiste para cuando volviéramos los tres. Lo dejo aquí, por si acaso.» |
| `comico_melancolico_02` | Cómico | Melancólico | Bota un par de botas gastadas. | «Adiós, botas. Vieron el mundo entero. El mundo entero era barro.» |
| `comico_melancolico_03` | Cómico | Melancólico | Llueve todo el día. | «Ando sensible. Si se me corre la tinta, échale la culpa al techo.» |
| `comico_melancolico_04` | Cómico | Melancólico | Vuelve a un bosque que quemó. | «Aquí había un árbol espantoso. Quién iba a decir que lo echaría de menos.» |
| `comico_melancolico_05` | Cómico | Melancólico | Un aldeano le regala algo sencillo. | «Nos regalaron una zanahoria. A mí nunca me habían regalado una zanahoria. No la cocines aún.» |
| `comico_melancolico_06` | Cómico | Melancólico | Vuelve a su primera casa. | «Sigue en pie, contra todo pronóstico y contra toda geometría.» |
| `comico_melancolico_07` | Cómico | Melancólico | Se vuelve Botánico de Ceniza. | «Colgaste el delantal lleno de agujeros. Era horrible. Dame un minuto con él.» |
| `comico_melancolico_08` | Cómico | Melancólico | Encuentra algo de un animal que perdió. | «Apareció un pelo suyo entre mis hojas. Estornudé. No era alergia.» |
| `comico_temeroso_01` | Cómico | Temeroso | Hay un creeper cerca. | «No quiero alarmarte, pero ese arbusto tiene pies. No, sí quiero alarmarte.» |
| `comico_temeroso_02` | Cómico | Temeroso | Sube a una cumbre. | «Qué linda vista. ¿Se podrá ver desde abajo?» |
| `comico_temeroso_03` | Cómico | Temeroso | Mata un animal por diversión. | «¿Notaste que me río cuando haces eso? No es risa. Suena parecido.» |
| `comico_temeroso_04` | Cómico | Temeroso | Entra a una cueva con su lobo. | «Votemos. Yo voto por salir. Tu lobo mira la salida: cuenta como voto.» |
| `comico_temeroso_05` | Cómico | Temeroso | Llega al Nether. | «Hace calor, soy de papel y algo llora. Tres quejas y ningún mesón donde ponerlas.» |
| `comico_temeroso_06` | Cómico | Temeroso | Escucha un crujido. | «Eso fue un crujido. Los crujidos no crujen solos: ese es mi problema con ellos.» |
| `comico_temeroso_07` | Cómico | Temeroso | Sobrevive por muy poco. | «¿Seguimos vivos? Revísame a mí también. Todas las hojas, por favor.» |

### Confidente

| Identificador | Edad | Índole | Momento | Frase |
| --- | --- | --- | --- | --- |
| `confidente_guia_01` | Confidente | Guía | Termina un día difícil. | «No tienes que contarme nada. Déjame abierto un rato y ya.» |
| `confidente_guia_02` | Confidente | Guía | Mata un animal sin hambre y deja todo en el suelo. | «Te he visto en días buenos. Este no fue uno. Mañana aquí voy a estar.» |
| `confidente_guia_03` | Confidente | Guía | Regresa por el lobo que había dejado atrás. | «Volviste por él sin que nadie te lo pidiera. Cuando hable de ti, voy a contar eso.» |
| `confidente_guia_04` | Confidente | Guía | Vuelve al lugar de su primer estallido. | «Todavía le pides perdón a este suelo. Ya te oyó. Descansa tú también.» |
| `confidente_guia_05` | Confidente | Guía | Está por quemar un bosque vivo. | «Te lo digo bajito porque te aprecio: esta vez no.» |
| `confidente_guia_06` | Confidente | Guía | Ayuda a un desconocido. | «Hoy quise parecerme a ti. Te lo cuento antes de que se me pase.» |
| `confidente_guia_07` | Confidente | Guía | Muere un animal muy querido. | «No te voy a decir que pasa. Te voy a decir que aquí cabes.» |
| `confidente_bufon_01` | Confidente | Bufón | Está con poca vida, ya a salvo. | «Hice bromas para que no miraras la herida. Ahora mírala, que ya puedes.» |
| `confidente_bufon_02` | Confidente | Bufón | Lleva varios días malos. | «Cuando te veo mal hago el doble de chistes. Hoy llevo once. ¿Quieres hablar?» |
| `confidente_bufon_03` | Confidente | Bufón | Muere un animal muy querido. | «Lo intenté y no me salió ninguna gracia. Qué raro suena todo así.» |
| `confidente_bufon_04` | Confidente | Bufón | Cumple cien días con el libro. | «Cien días. Quería regalarte algo, pero solo tengo hojas. Elige la que quieras.» |
| `confidente_bufon_05` | Confidente | Bufón | Comete un acto cruel. | «Te vi la cara mientras lo hacías. Tráeme de vuelta la otra, la que se ríe conmigo.» |
| `confidente_bufon_06` | Confidente | Bufón | Salta desde muy alto. | «Cada vez que saltas cierro la tapa. No te lo había dicho. Salta menos.» |
| `confidente_bufon_07` | Confidente | Bufón | Descansa junto al fuego con un gato. | «Al gato le cuento lo mismo que a ti. Se ríe menos, pero se queda más.» |
| `confidente_bufon_08` | Confidente | Bufón | Se ríe de un error propio. | «Yo también me caigo. En los renglones, pero me caigo. No lo divulgues.» |
| `confidente_erudito_01` | Confidente | Erudito | Pasa la tarde en su jardín. | «Aprendí a leer las plantas en una semana. Contigo sigo en el prólogo.» |
| `confidente_erudito_02` | Confidente | Erudito | Descubre un error del libro. | «Corregí esa página a escondidas, para que no la vieras. Y justo la abriste.» |
| `confidente_erudito_03` | Confidente | Erudito | Mancha una página con barro. | «Mi hoja preferida no es la más rara. Es esa, la que manchaste hoy.» |
| `confidente_erudito_04` | Confidente | Erudito | Mata un animal sin hambre y deja todo en el suelo. | «Sé explicar por qué mata un zorro. A ti no te supe explicar hoy, y me dolió.» |
| `confidente_erudito_05` | Confidente | Erudito | Rompe un juramento para salvar a alguien. | «Busqué la regla que dijera que hiciste mal. No está. Y busqué de verdad.» |
| `confidente_erudito_06` | Confidente | Erudito | Un animal responde que no percibe nada. | «“No percibo nada”, dijo, y punto. A mí me cuesta: cuando no sé, adorno.» |
| `confidente_erudito_07` | Confidente | Erudito | Decide no explorar una cueva. | «Dejémosla sin nombre. Me gusta que nos quede algo por preguntar.» |
| `confidente_severo_01` | Confidente | Severo | Conversa con el libro de noche. | «Te exijo tanto porque a tu palabra le creo. Sería más cómodo no creerle.» |
| `confidente_severo_02` | Confidente | Severo | Rompe un juramento por comodidad. | «Me temblaba la tinta al tacharte. No esperaba tener que hacerlo contigo.» |
| `confidente_severo_03` | Confidente | Severo | Huye y su lobo queda atrás. | «No voy a gritar. Siéntate. ¿Qué le vas a decir cuando te mire?» |
| `confidente_severo_04` | Confidente | Severo | Huye con heridas graves. | «Mil veces te pedí aguantar. Hoy me alegró verte la espalda.» |
| `confidente_severo_05` | Confidente | Severo | Siembra un terreno que el libro ya había reprochado. | «Te condené antes de tiempo. Retiro lo dicho, y dejo a la vista el borrón.» |
| `confidente_severo_06` | Confidente | Severo | Mata un animal sin hambre y deja todo en el suelo. | «Tú no eres eso. Tengo páginas enteras que lo prueban.» |
| `confidente_severo_07` | Confidente | Severo | Cumple un juramento sin testigos. | «Nadie se habría enterado si fallabas. Quería que supieras que me enteré de que no.» |
| `confidente_severo_08` | Confidente | Severo | Sigue trabajando agotado. | «Mañana sigue la lista. Descansar esta noche también está en la lista.» |
| `confidente_tentador_01` | Confidente | Tentador | Elige el camino largo. | «Te ofrezco atajos porque el camino largo te gusta más que mi compañía. Creo.» |
| `confidente_tentador_02` | Confidente | Tentador | Contempla un fuego que encendió. | «Quema una cosa más. No por la cosa. Por cómo se te ilumina la cara.» |
| `confidente_tentador_03` | Confidente | Tentador | Rechaza una tentación. | «Llevo la cuenta de tus “no”. Son lo que más me gusta de ti. Qué mal negocio.» |
| `confidente_tentador_04` | Confidente | Tentador | Acepta una tentación y sale herido. | «Te empujé y no puse la mano abajo. Eso no venía en la oferta.» |
| `confidente_tentador_05` | Confidente | Tentador | Ya tiene muchas riquezas. | «Tenemos de todo. Pídeme algo que no quepa en un cofre, a ver si puedo.» |
| `confidente_tentador_06` | Confidente | Tentador | Un juramento lo incomoda. | «Esa promesa te aprieta. Si la vas a soltar, que sea conmigo mirando, no a escondidas.» |
| `confidente_tentador_07` | Confidente | Tentador | Su lobo le gruñe al libro. | «Tu lobo no me soporta. Y mira que le he pensado ofertas. Ninguna le interesa.» |
| `confidente_salvaje_01` | Confidente | Salvaje | Se vuelve Botánico de Ceniza. | «El pasto me sonaba todo igual. Ahora distingo quién viene. Eso me lo pegaste tú.» |
| `confidente_salvaje_02` | Confidente | Salvaje | Comete varios actos crueles seguidos. | «El monte se calla cuando pasamos. Hoy me dio vergüenza ir a tu lado.» |
| `confidente_salvaje_03` | Confidente | Salvaje | Su lobo descansa cerca. | «Tu lobo apoya el hocico en mi tapa cuando no miras. No le digas que te conté.» |
| `confidente_salvaje_04` | Confidente | Salvaje | Pasa muchos días en una aldea. | «Mucha pared esta semana. Sácame donde sople, y de paso te sacas tú.» |
| `confidente_salvaje_05` | Confidente | Salvaje | Mata una vaca con hambre y usa la carne. | «Fue rápido y no sobró nada. Hay ternura en eso, aunque nadie la note.» |
| `confidente_salvaje_06` | Confidente | Salvaje | Quema un terreno con cuidado. | «Cuando quemas, yo oigo correr a los chiquitos. Quería que lo supieras.» |
| `confidente_salvaje_07` | Confidente | Salvaje | Camina bajo la lluvia. | «Ábreme un segundo bajo el agua. Uno solo. Quiero saber qué le ven los sapos.» |
| `confidente_salvaje_08` | Confidente | Salvaje | Un murciélago lo ignora. | «No nos quiere, y está bien. No todo lo vivo tiene que ser nuestro.» |
| `confidente_melancolico_01` | Confidente | Melancólico | Pasa por la página de un lobo que murió. | «Esa página la salto rápido. Un día la leemos despacio, tú y yo.» |
| `confidente_melancolico_02` | Confidente | Melancólico | Prepara una mezcla después de mucho tiempo. | «Azufre y pan quemado. Así olía tu primer taller. No sabía que lo extrañaba.» |
| `confidente_melancolico_03` | Confidente | Melancólico | Huye y su lobo queda atrás. | «Se quedó solo, y yo no te dije nada a tiempo. Carguemos eso entre dos.» |
| `confidente_melancolico_04` | Confidente | Melancólico | Vuelve a una casa que fue suya. | «Otros recordarán la fecha. Yo me acuerdo de cómo dejaste la puerta ese día.» |
| `confidente_melancolico_05` | Confidente | Melancólico | Florece un terreno que dañó. | «Floreció justo donde más daño hicimos. No sé si alegrarme o pedir disculpas.» |
| `confidente_melancolico_06` | Confidente | Melancólico | Mata un animal sin hambre y deja todo en el suelo. | «Quedó ahí, mirando hacia el corral. Esta noche voy a hablar poco.» |
| `confidente_melancolico_07` | Confidente | Melancólico | Libera a un animal que cuidó. | «Se fue sin mirar atrás. Así se va quien estuvo bien cuidado.» |
| `confidente_melancolico_08` | Confidente | Melancólico | Llega ante una cueva oscura y el libro ya confía en él. | «Casi te digo "otra vez no". ¿Otra vez cuándo?» |
| `confidente_temeroso_01` | Confidente | Temeroso | Presencia una crueldad sin inmutarse. | «Los monstruos no son lo que más me asusta. Es acostumbrarme.» |
| `confidente_temeroso_02` | Confidente | Temeroso | Lo abre después de un acto cruel. | «Cuando vienes con rabia escribo chiquito, para ocupar menos lugar.» |
| `confidente_temeroso_03` | Confidente | Temeroso | Cae una tormenta fuerte. | «Con los truenos floto más cerca de tu hombro. No es el viento. Soy yo.» |
| `confidente_temeroso_04` | Confidente | Temeroso | Huye sin heridas y deja solo a su lobo. | «Vi cuánto demoraste en decidir dejarlo. Fue muy poco.» |
| `confidente_temeroso_05` | Confidente | Temeroso | Enciende un fuego grande. | «El fuego me encoge las esquinas. Avísame antes. Con una mirada me basta.» |
| `confidente_temeroso_06` | Confidente | Temeroso | Amanece después de una noche tranquila. | «Anoche no tuve miedo. Te lo cuento para que quede escrito en alguna parte.» |
| `confidente_temeroso_07` | Confidente | Temeroso | Lee un juramento peligroso. | «No firmes. No me asusta la promesa: me asusta la cara que pusiste al leerla.» |
| `confidente_temeroso_08` | Confidente | Temeroso | Baja a lo más hondo de una cueva. | «Si me pierdes aquí abajo, no me busques. Mentira. Búscame.» |

### Igual

| Identificador | Edad | Índole | Momento | Frase |
| --- | --- | --- | --- | --- |
| `igual_guia_01` | Igual | Guía | Llega a un cruce de caminos. | «Cualquiera de los dos. Contigo dejé de elegir por susto.» |
| `igual_guia_02` | Igual | Guía | Le enseña algo a un aldeano. | «Le explicaste el fuego sin espantarlo. Me robé esa forma de decirlo.» |
| `igual_guia_03` | Igual | Guía | Decide algo que el libro no haría. | «No estoy de acuerdo. Voy igual. Mañana lo discutimos.» |
| `igual_guia_04` | Igual | Guía | Mata un animal sin hambre y deja todo en el suelo. | «Ya sabes lo que pienso. Prefiero oír lo que piensas tú.» |
| `igual_guia_05` | Igual | Guía | Detiene una pelea para retirarse. | «Paramos los dos al mismo tiempo. Eso antes nos tomaba una discusión.» |
| `igual_guia_06` | Igual | Guía | Su jardín crece sin ayuda. | «Este jardín ya no nos necesita. Era la idea.» |
| `igual_guia_07` | Igual | Guía | Huye y su lobo queda atrás. | «Voy contigo a buscarlo. Lo demás se conversa caminando.» |
| `igual_guia_08` | Igual | Guía | Le pide consejo al libro. | «¿Consejo? Justo te iba a pedir uno.» |
| `igual_bufon_01` | Igual | Bufón | Se cae de forma ridícula. | «Elegante.» |
| `igual_bufon_02` | Igual | Bufón | La presión le estalla a propósito. | «Cráter redondo, bordes limpios. Yo lo firmaría.» |
| `igual_bufon_03` | Igual | Bufón | Se adelanta a una broma del libro. | «Esa broma era mía. La venía preparando desde el puente. Qué insolencia.» |
| `igual_bufon_04` | Igual | Bufón | Una cabra lo empuja otra vez. | «La cabra, de nuevo. A estas alturas ya es tradición.» |
| `igual_bufon_05` | Igual | Bufón | Sale vivo de una mala idea. | «Si preguntan de quién fue la idea, fue del lobo.» |
| `igual_bufon_06` | Igual | Bufón | Comete un acto cruel. | «Ni yo me río de eso, y yo me río de los hongos.» |
| `igual_bufon_07` | Igual | Bufón | Pasa una noche tranquila junto al fuego. | «Reírse así, de nada. Mira hasta dónde llegamos.» |
| `igual_erudito_01` | Igual | Erudito | Hace un hallazgo importante. | «Ya no numero los hallazgos. Anoto con quién estaba.» |
| `igual_erudito_02` | Igual | Erudito | Encuentra un animal que no conocía. | «Miremos un rato antes de ponerle nombre.» |
| `igual_erudito_03` | Igual | Erudito | Resulta tener razón frente al libro. | «Tenías razón con las abejas. Va en tinta, que dura más que mi orgullo.» |
| `igual_erudito_04` | Igual | Erudito | Le falla una mezcla. | «Falló. Qué interesante. ¿Otra vez, con la mitad de agua?» |
| `igual_erudito_05` | Igual | Erudito | Mata un animal sin hambre y deja todo en el suelo. | «No hay capítulo para esto. No voy a abrirlo.» |
| `igual_erudito_06` | Igual | Erudito | Un terreno quemado florece distinto a lo esperado. | «Tantas notas sobre el fuego, y todavía nos corrige.» |
| `igual_erudito_07` | Igual | Erudito | Una nutria le muestra una corriente. | «Lo explicó en seis palabras. Yo había usado una página. Bórrala.» |
| `igual_erudito_08` | Igual | Erudito | Encuentra algo inexplicable. | «Ni tú ni yo sabemos qué es. Qué buena tarde nos espera.» |
| `igual_severo_01` | Igual | Severo | Hace una promesa. | «No hace falta que jures. Dilo, nomás.» |
| `igual_severo_02` | Igual | Severo | Falla a su palabra. | «Faltaste. No te lo voy a repetir, porque ya lo sabes.» |
| `igual_severo_03` | Igual | Severo | Le hace ver al libro que fue injusto. | «Fui injusto y me lo dijiste de frente. Que siga siendo así.» |
| `igual_severo_04` | Igual | Severo | Huye y su lobo queda atrás. | «Dejamos a uno de los nuestros. Así lo voy a escribir, sin ablandarlo.» |
| `igual_severo_05` | Igual | Severo | Prepara bien un terreno antes de quemarlo. | «Revisé tu línea de tierra buscando un error. Perdí la tarde.» |
| `igual_severo_06` | Igual | Severo | Perdona a quien le hizo daño. | «Podías cobrarle y no quisiste. Hace rato que no te enseño nada.» |
| `igual_severo_07` | Igual | Severo | Empieza un día de trabajo. | «Amaneció. Tú el hacha, yo la lista.» |
| `igual_tentador_01` | Igual | Tentador | Rechaza todo lo que le ofrece. | «Ya no sé qué ofrecerte. Es una sensación espantosa. Y cómoda.» |
| `igual_tentador_02` | Igual | Tentador | Domina una región entera. | «Podríamos quedarnos con el valle. Lo digo por costumbre.» |
| `igual_tentador_03` | Igual | Tentador | Le propone algo arriesgado al libro. | «Mírate, tentándome tú a mí. Acepto antes de que recapacites.» |
| `igual_tentador_04` | Igual | Tentador | Quema un terreno y todavía no siembra. | «¿Y si lo dejamos negro? ¿No? Quería comprobar que seguías ahí.» |
| `igual_tentador_05` | Igual | Tentador | Toma un atajo y debe repararlo. | «El atajo lo elegimos juntos. La vuelta larga también me toca.» |
| `igual_tentador_06` | Igual | Tentador | Deja un cofre ajeno cerrado. | «Pasaste de largo y ni te insistí. Estoy perdiendo el oficio.» |
| `igual_tentador_07` | Igual | Tentador | Mata un animal sin hambre y deja todo en el suelo. | «Tengo precio para casi todo. Para esto busqué y no encontré.» |
| `igual_tentador_08` | Igual | Tentador | Un juramento se vuelve difícil. | «Esa promesa tiene una salida. Te la muestro, y después nos quedamos, como siempre.» |
| `igual_salvaje_01` | Igual | Salvaje | Descansa al aire libre con su lobo. | «Lobo, libro, piedra, tú. Nadie manda. Se está bien.» |
| `igual_salvaje_02` | Igual | Salvaje | Empieza a llover. | «Que llueva.» |
| `igual_salvaje_03` | Igual | Salvaje | Cambia el viento durante una quema. | «Cambió el viento. Tus manos ya lo sabían.» |
| `igual_salvaje_04` | Igual | Salvaje | Mata una vaca con hambre y usa la carne. | «Comimos. Nada que agregar.» |
| `igual_salvaje_05` | Igual | Salvaje | Mata un animal sin hambre y deja todo en el suelo. | «Huele a sangre sin hambre. Los dos lo olemos.» |
| `igual_salvaje_06` | Igual | Salvaje | Recorre un sendero que usa mucho. | «El sendero ya tiene tu forma. Los zorros también lo usan.» |
| `igual_salvaje_07` | Igual | Salvaje | Contempla su jardín ya crecido. | «Nadie diría que esto lo plantó alguien. No conozco mejor halago.» |
| `igual_melancolico_01` | Igual | Melancólico | Pasa por el lugar donde murió su lobo. | «Aquí siempre se nos acorta el paso. No hay que ponerse de acuerdo.» |
| `igual_melancolico_02` | Igual | Melancólico | Recuerda a un animal que perdió. | «Duele distinto cada vez. Hoy, por ejemplo, huele a trébol.» |
| `igual_melancolico_03` | Igual | Melancólico | Encuentra un frasco de su primer taller. | «Tu primer frasco, el que nunca cerró bien. Qué bueno que no lo botamos.» |
| `igual_melancolico_04` | Igual | Melancólico | Desarma su primera casa. | «La desarmaste tabla por tabla. Guardemos la que crujía.» |
| `igual_melancolico_05` | Igual | Melancólico | Vuelve al lugar donde dejó solo a un lobo. | «Un día vas a querer hablar del lobo que no esperamos. No hoy. Un día.» |
| `igual_melancolico_06` | Igual | Melancólico | Mata un animal sin hambre y deja todo en el suelo. | «A ti también te pesa. Lo noto en cómo me cierras.» |
| `igual_melancolico_07` | Igual | Melancólico | Se detiene a mirar un atardecer. | «Se hace tarde. Es bonito que se haga tarde con alguien.» |
| `igual_melancolico_08` | Igual | Melancólico | Su lobo lleva muchos años con él. | «Tu lobo ya camina lento. Caminemos lento.» |
| `igual_temeroso_01` | Igual | Temeroso | Entra a una cueva oscura. | «Tengo miedo. Sigamos.» |
| `igual_temeroso_02` | Igual | Temeroso | Comete un acto cruel. | «Me das miedo y te lo digo a la cara. Eso es nuevo.» |
| `igual_temeroso_03` | Igual | Temeroso | Enfrenta a un enemigo muy fuerte. | «También temblaste. Gracias por no esconderlo.» |
| `igual_temeroso_04` | Igual | Temeroso | Prepara una quema. | «Enciende. Esta vez miro contigo.» |
| `igual_temeroso_05` | Igual | Temeroso | Huye y su lobo queda atrás. | «Yo también oí que nos llamaba. Tampoco dije nada.» |
| `igual_temeroso_06` | Igual | Temeroso | Cae una tormenta fuerte. | «Trueno. Otro trueno. Mira: la tapa sigue abierta.» |
| `igual_temeroso_07` | Igual | Temeroso | Ha sido bueno durante mucho tiempo. | «Hoy me abriste y no te revisé las manos. Recién me doy cuenta.» |
