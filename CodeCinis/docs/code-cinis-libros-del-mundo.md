# Code Cinis: los libros del mundo

**1 de enero de 2027. El autor pidió más libros y más lectura en el mundo.** Cómo funciona es propuesta de la dirección. No está construido.

## La idea

Como en los grandes juegos de rol, el mundo está lleno de libros que nadie obliga a leer. Están donde alguien los dejó: una mesa, una repisa, un bolsillo, un cofre. Cuentan cosas distintas de lo mismo, y a veces uno sirve para algo.

**Lo nuestro: el mundo también escribe.** Después de una guerra, un trato roto o una crisis aparecen libros nuevos sobre eso, y cada lado cuenta su versión.

## Cinco clases de libro

| Clase | Largo | Qué es | Para qué sirve |
| --- | --- | --- | --- |
| **Cuaderno** | 40 a 90 palabras | La vida de alguien: una receta, una lista, una queja | Conocer el lugar. A veces trae un dato cierto |
| **Carta** | 40 a 100 | Alguien le escribe a alguien | Marca un lugar o abre un encargo |
| **Tratado** | 100 a 180 | Alguien que sabe, explica y discute | Da un saber: una pregunta nueva para alguien, o una receta |
| **Tomo** | 3 partes de hasta 150 | Una historia larga, repartida | Al juntar las tres se entiende otra cosa |
| **Papel del mundo** | 40 a 90 | Parte de guerra, acta, lista de precios, aviso | Lo escribe el juego según lo que pasó de verdad |

## Cómo se usan

- **Se leen en el lugar,** sin llevárselos. También se pueden tomar.
- **Lo leído queda en el Cuaderno** para siempre, aunque el libro se pierda.
- **El libro comenta al margen,** una vez y en corto. Si algo no calza con otro libro ya leído, lo dice: «Esto no es lo que contó la posadera».
- **Hilos:** dos o más libros que hablan de lo mismo se juntan solos en el Cuaderno. El juego no dice cuál tiene razón.
- **Llevar un libro a alguien** cambia lo que esa aldea o gremio sabe. Puede calmar una guerra o empezarla.
- **Una repisa propia** muestra los que se guardan. Una copia se puede regalar.

## De dónde salen

- **El lugar manda:** en la nieve no aparece la carta de un pescador.
- **Lo que pasó pesa:** cerca de una guerra hay más papeles de guerra.
- **No se repiten** hasta que se acaban los de ese lugar.
- **Nunca en lo que construyó el jugador.**
- **Uno cada tanto:** en una casa normal, uno o ninguno. Una biblioteca es un hallazgo.

## Los que escribe el mundo

Son moldes con espacios que el juego llena con datos de la partida: el gremio, el lugar, qué faltó, quién prometió y qué hizo el jugador. Cada hecho tiene **dos moldes, uno por lado.**

| Hecho | Quiénes lo escriben |
| --- | --- |
| Un camino cortado | Quien lo cortó y quien esperaba |
| Una promesa rota | Quien la hizo y quien la creyó |
| Una guerra que empieza | Los dos gremios |
| Una batalla en la mesa de mando | Quien ganó y quien perdió |
| Una guerra que termina | Los dos, y una aldea que quedó al medio |
| Una banda que pasó por una aldea | La aldea y alguien de la banda |

## Reglas

- **Todo se entiende sin leer nada.** Un libro ayuda; nunca es la única puerta.
- **Ningún libro promete algo que el juego no tiene.**
- **Nadie explica el origen** de las nueve, del vacío, de la máscara ni de los grimorios.
- **Español e inglés, siempre juntos.**
- **Se lee con el mando y en pantalla chica:** párrafos cortos.

## La ficha de cada libro

| Campo | Qué lleva |
| --- | --- |
| `id` | Sin tildes ni espacios |
| `clase` | Cuaderno, carta, tratado, tomo o papel |
| `titulo` y `titulo_en` | Dice qué busca su autor |
| `autor` | Nombre, oficio y qué quiere conseguir |
| `edad` | En cuál de las cuatro se escribió |
| `lugar` | Dónde aparece, y un segundo lugar de Minecraft |
| `texto` y `texto_en` | Según el largo de su clase |
| `cree` | Lo que su autor da por cierto |
| `calla` | Lo que se guarda |
| `hilo` | Con qué otros libros se junta |
| `choca` | Con cuál se contradice, y en qué |
| `saber` | Qué permite, o «ninguno» |
| `margen` y `margen_en` | Comentario del libro, hasta 140 letras |

## Orden propuesto

1. La mecánica, con los libros que ya están escritos.
2. Los papeles que escribe el mundo, junto con los gremios.
3. La repisa y las copias.
