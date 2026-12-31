"""Escribe los seis objetos y la tapa abierta de cada clase en su archivo de aspecto. Uso: python herramientas/vestir.py
Los objetos caben en una caja de 9 de ancho y 12 de alto: x a la derecha, y hacia arriba, z hacia el que mira."""
import math, random, re
D = 'motor/recursos/aspectos/'
sal = []
def num(a): return ('%.2f' % a).rstrip('0').rstrip('.') if isinstance(a, float) else str(a)
def f(o, mat, tipo, color, luz, *n): sal.append(' '.join([o, mat, tipo, color, num(luz)] + [num(float(a)) if a != '' else '' for a in n]))
def caja(o, mat, c, x, y, z, ax, ay, az, luz=0, canto=.12, eje=None, g=0):
    f(o, mat, 'caja', c, luz, *([x, y, z, ax, ay, az] + ([canto, eje, g] if eje is not None else [canto] if canto != .12 else [])))
def torno(o, mat, c, x, y, z, *ry, luz=0, eje=0, lados=16): f(o, mat, 'torno', c, luz, x, y, z, eje, lados, *ry)
def aro(o, mat, c, x, y, z, r, grosor, plano=0, r2=None, luz=0): f(o, mat, 'aro', c, luz, x, y, z, r, r2 or r, grosor, plano)
def tubo(o, mat, c, grosor, *p, luz=0): f(o, mat, 'tubo', c, luz, grosor, *p)
def ob(n): return 'objeto ' + n
def ma(d, lado='*'): return 'marco %s %s' % (d, lado)
def ficha(n, alto, corre, tam, inc): sal.append('ficha %s %s %s %s %s' % (n, num(alto), num(corre), num(tam), num(inc)))
def titulo(t): sal.append('# ' + t)
PLANO = 42 # los objetos acostados se levantan un poco hacia el ojo
def eslabon(o, mat, c, x, y, z, a, b, g, plano='xz', luz=0):
    """Eslabón cuadrado de a por b."""
    if plano == 'xz':
        for s in (-1, 1): caja(o, mat, c, x + s * (a - g) / 2, y, z, g, g, b, luz); caja(o, mat, c, x, y, z + s * (b - g) / 2, a, g, g, luz)
    else:
        for s in (-1, 1): caja(o, mat, c, x + s * (a - g) / 2, y, z, g, b, g, luz); caja(o, mat, c, x, y + s * (b - g) / 2, z, a, g, g, luz)
def disco(o, mat, y, r, color, paso=.62, alto=.12, luz=None, cond=None):
    """Disco acostado hecho de filas de cuadritos; «color(x, z)» decide cada tramo."""
    k = int(r / paso) + 1
    for j in range(-k, k + 1):
        z = j * paso; fila = [(i * paso, color(i * paso, z)) for i in range(-k, k + 1) if math.hypot(i * paso, z) <= r]
        i = 0
        while i < len(fila):
            e = i
            while e < len(fila) and fila[e][1] == fila[i][1]: e += 1
            x0, x1 = fila[i][0], fila[e - 1][0]; caja(o, mat, fila[i][1], (x0 + x1) / 2, y, z, x1 - x0 + paso, alto, paso, 0, .02); i = e

# ---------------------------------------------------------------- libro inicial: solo la tapa
def inicial():
    titulo('tapa abierta: los mismos parches cosidos con hilo encendido que lleva por fuera')
    b = ma('borde/1.15'); caja(b, 'tela', 'ff8a1f', 0, .06, .46, .62, .10, .15, .5)
    for d, c1, c2, c3 in (('i', '8a4f2a', '7a2b38', '45434a'), ('d', '7a2b38', '45434a', '8a4f2a')):
        k = ma('columna', d)
        caja(k, 'cuero', c1, 0, .09, 2.6, 2.7, .2, 3.5, 0, .09); caja(k, 'cuero', c2, .1, .11, 6.1, 2.9, .24, 3.2, 0, .09); caja(k, 'cuero', c3, -.05, .09, 9.3, 2.7, .2, 2.9, 0, .09)
        for z in (4.42, 7.8):
            for i in range(4): caja(k, 'tela', 'ff8a1f', -1.02 + i * .68, .26, z, .2, .12, .62, .55)
        for i in range(2): caja(k, 'tela', 'ff8a1f', -.35 + i * .7, .24, 2.6, .85, .1, .18, .5, .05, 1, 45 - 90 * i)
    k = ma('entre')
    for i in range(4): caja(k, 'tela', 'ff8a1f', 0, .07, -1.4 + i * .6, .14, .1, .4, .5)

# ---------------------------------------------------------------- Gran Alquimista: cobre, vidrio y líquidos que brillan
CO, CC, CS = 'c8764a', 'e8a47c', '8a4a2c'
def alquimista():
    sal.append('cubierta cuero 2f2623 2f2623'); sal.append('farol ffa040'); sal.append('eje 0 5.6 2.5 2 1.5')
    titulo('Guía: un matraz que hierve sobre su mechero')
    o = ob('farol'); torno(o, 'metal', CO, 0, 0, 0, 3.9, 0, 3.9, .7, 3.0, 1.1, 1.5, 1.3, 1.3, 2.2)
    caja(o, 'llama', 'ffb52e', 0, 2.9, 0, 1.5, 1.3, 1.5, .9); caja(o, 'llama', 'ffe07a', 0, 3.8, 0, .8, .9, .8, 1)
    for s in (-1, 1): tubo(o, 'metal', CS, .32, s * 3.2, .8, 0, s * 3.4, 3, 0, s * 2.7, 5, 0)
    aro(o, 'metal', CC, 0, 4.9, 0, 2.5, .38, 1); aro(o, 'metal', CO, 0, 7.1, 0, 3.35, .3, 1)
    torno(o, 'llama', 'ff7a14', 0, 0, 0, 0, 4.2, 1.8, 4.6, 2.7, 5.8, 2.9, 7, 2.75, 7.7, 0, 7.75, luz=.62)
    for x, y, z in ((-1.2, 6, 2.4), (.9, 6.9, 2.5), (.1, 5.3, 2.4), (1.6, 5.9, 2)): caja(o, 'llama', 'ffe08a', x, y, z, .5, .5, .5, 1)
    torno(o, 'vidrio', 'd6ecf2', 0, 0, 0, 0, 4, 2, 4.4, 3, 5.6, 3.2, 7, 2.7, 8.5, 1.3, 9.7, 1.1, 11, 1.6, 11.3)
    torno(o, 'madera', 'b98a54', 0, 0, 0, .9, 10.6, 1.25, 12.3, 1.25, 12.3, 0, 12.3)
    titulo('Misión: un manómetro que apunta')
    ficha('brujula', .7, 0, .25, PLANO); o = ob('brujula'); torno(o, 'metal', CO, 0, 0, 0, 0, 0, 4.1, 0, 4.1, 0, 4.3, .5, 4.2, 1.4, 4.2, 1.4, 3.4, 1.5, 3.3, 1.1, lados=8)
    for i in range(8): a = math.pi * (i + .5) / 4; caja(o, 'metal', CC, 3.82 * math.sin(a), 1.5, 3.82 * math.cos(a), .6, .4, .6)
    torno(o, 'luz', 'f0dfb8', 0, 0, 0, 3.4, 1.1, 0, 1.1, lados=24)
    for i in range(13):
        g = -120 + i * 20; a = math.radians(g); c = '4aa86a' if i < 5 else 'f0932e' if i < 9 else 'c22431'; caja(o, 'luz', c, 2.65 * math.sin(a), 1.17, -2.65 * math.cos(a), .52, .1, .75, .35 if i > 7 else .2, .03, 1, -g)
    caja(o, 'metal', CO, 0, .7, -4.7, 1.5, 1.2, 1.2); caja(o, 'metal', CC, 0, .7, -5.3, 2.3, 1.5, .7)
    for k in range(7): caja(o, 'gira', '3a1a12', 0, 1.45, .5 - k * .42, .6 - k * .07, .2, .45, 0, .04)
    torno(o, 'gira', CC, 0, 0, 0, .6, 1.2, .6, 1.7, 0, 1.8)
    titulo('Dibujar: tinta violeta en un matraz y una pluma de cobre')
    ficha('tintero', 5.6, -1.2, .21, 0); o = ob('tintero'); torno(o, 'luz', '7a2cc0', 0, 0, 0, 3.4, .3, 3.3, .8, 2.1, 3.7, 0, 3.75, luz=.42)
    torno(o, 'vidrio', 'd6ecf2', 0, 0, 0, 0, 0, 3.7, .1, 3.8, .6, 1.5, 5.4, 1.3, 7, 1.9, 7.2); torno(o, 'metal', CO, 0, 0, 0, 4.1, 0, 4.1, .5, 3.6, .6, 3.6, 0); aro(o, 'metal', CO, 0, 5.8, 0, 1.55, .28, 1)
    tubo(o, 'metal', CC, .42, .1, 3.6, .2, 1.3, 7.2, 0, 3.4, 12.6, -.5); tubo(o, 'metal', CS, .62, 1.6, 8, 0, 2.3, 9.9, -.2); caja(o, 'luz', 'ffb43c', 3.6, 13, -.55, 1.2, 1.2, 1.2, .8, .2, 2, -20)
    titulo('Accesos: el maletín de los frascos')
    ficha('mochila', 4.9, 0, .2, 0); o = ob('mochila'); caja(o, 'madera', '6e4024', 0, 2.5, 0, 9.6, 5, 5, 0, .2); caja(o, 'madera', '8a5630', 0, 3.7, 2.55, 9.2, 1.5, .4); caja(o, 'madera', '8a5630', 0, 1.3, 2.55, 9.2, 1.5, .4)
    for s in (-1, 1): caja(o, 'metal', CO, s * 4.4, 2.5, 2.3, 1.1, 5.2, .9)
    for x, c in ((-2.9, 'ff7a14'), (0, '3fbf8a'), (2.9, 'a04ae0')):
        torno(o, 'luz', c, x, 0, .2, 1.25, 4.9, 1.25, 6.3, .55, 7, .5, 7.6, 0, 7.6, luz=.45); torno(o, 'madera', 'b98a54', x, 0, .2, .62, 7.6, .62, 8.4, 0, 8.4)
    caja(o, 'metal', CC, 0, 2.5, 2.8, 2.2, 2.2, .4); caja(o, 'luz', 'ff9a30', 0, 2.5, 3.05, 1.1, 1.1, .2, .7)
    tubo(o, 'metal', CO, .34, -4.6, 5, 0, -4.4, 8.3, 0, -3, 9.8, 0, 3, 9.8, 0, 4.4, 8.3, 0, 4.6, 5, 0)
    titulo('PC: una válvula de vapor')
    ficha('palanca', 5.4, 0, .22, 0); o = ob('palanca'); torno(o, 'metal', CS, 0, 5.6, 0, 1.3, -4.6, 1.3, 4.6, eje=2)
    for s in (-1, 1): torno(o, 'metal', CO, s * 3.9, 5.6, 0, 0, -.6, 1.9, -.6, 1.9, -.6, 1.9, .6, 1.9, .6, 0, .6, eje=2)
    torno(o, 'metal', CO, 0, 0, 0, 2.7, 0, 2.7, .9, 1.4, 1.2, 1.3, 5); torno(o, 'metal', CC, 0, 5.6, 0, 1.9, 0, 1.7, 1.5, .8, 1.6, .8, 2.6, eje=1)
    f(o, 'gira', 'aro', 'c4382a', .12, 0, 0, 0, 3.5, 3.5, .62, 0); torno(o, 'gira', CC, 0, 0, 0, 0, -.6, 1, -.6, 1, .6, 0, .75, eje=1)
    for g in (0, 90): caja(o, 'gira', 'b0342a', 0, 0, 0, 6.6, .75, .6, .1, .12, 2, g)
    titulo('Apoyar: un corcho sujeto con abrazadera')
    ficha('broche', .8, 0, .25, PLANO); o = ob('broche'); torno(o, 'metal', CO, 0, 0, 0, 0, 0, 3.9, 0, 3.9, 0, 3.9, 1, 3.4, 1.3, 3.1, 1.3); torno(o, 'luz', 'ff8a1f', 0, 0, 0, 3.2, .95, 0, .95, luz=.6)
    torno(o, 'madera', 'c49a60', 0, 0, 0, 2.5, .8, 2.4, 2.6, 2.1, 2.9, 0, 2.9); caja(o, 'metal', CC, 0, 3, 0, 9, .5, 1.1)
    for s in (-1, 1): caja(o, 'metal', CO, s * 4.2, 1.6, 0, .9, 2.6, 1.9)
    titulo('tapa abierta: cañerías de cobre, mirillas con líquido y relojes de presión')
    b = ma('borde/3.2'); torno(b, 'metal', CO, 0, .24, .24, .2, -1.6, .2, 1.6, eje=2, lados=8); torno(b, 'metal', CC, 0, .24, .24, 0, -.22, .33, -.22, .33, -.22, .33, .22, .33, .22, 0, .22, eje=2, lados=8)
    for d, c, luz in (('i', 'ff8420', .6), ('d', 'a04ae0', .62)):
        k = ma('columna', d); tubo(k, 'metal', CO, .36, -1.3, .4, 1.1, .1, .4, 1.1, .45, .4, 1.5, .45, .4, 3.2); tubo(k, 'metal', CO, .36, .45, .4, 6.7, .45, .4, 7.4, .1, .4, 7.8, 0, .4, 9)
        torno(k, 'luz', c, .45, .55, 4.95, 0, -1.6, .34, -1.5, .34, 1.5, 0, 1.6, eje=1, luz=luz); torno(k, 'vidrio', 'd6ecf2', .45, .55, 4.95, .5, -1.7, .5, 1.7, eje=1)
        for z in (3.2, 6.7): torno(k, 'metal', CC, .45, .5, z, 0, -.2, .68, -.2, .68, -.2, .68, .2, .68, .2, 0, .2, eje=1)
        tubo(k, 'metal', CS, .17, -.65, .25, 1.5, -.65, .25, 6.2, -.3, .25, 6.6, .45, .3, 7)
        for z in (2.3, 4, 5.6): caja(k, 'metal', CC, -.65, .3, z, .55, .3, .25)
        torno(k, 'metal', CO, 0, 0, 9.3, 1.15, 0, 1.15, .7, .95, .8, .9, .65); torno(k, 'luz', 'f0dfb8', 0, 0, 9.3, .92, .68, 0, .68); caja(k, 'luz', 'c22431', .16, .74, 9.15, .13, .06, .75, .2, .02, 1, -32)
    k = ma('alta'); caja(k, 'metal', CO, 1.25, .14, .62, 2.5, .28, 1.0); caja(k, 'metal', CO, .55, .14, 1.4, 1.0, .26, 1.6); caja(k, 'metal', CC, 2.1, .32, .75, .35, .2, .35); caja(k, 'metal', CC, .6, .32, 1.85, .35, .2, .35)
    k = ma('entre'); tubo(k, 'metal', CO, .15, 0, .22, -1.7, 0, .22, .95); torno(k, 'metal', CC, 0, .22, .95, 0, -.12, .27, -.12, .27, .12, 0, .12, eje=1, lados=8); torno(k, 'metal', CC, 0, .22, -1, 0, -.12, .27, -.12, .27, .12, 0, .12, eje=1, lados=8); torno(k, 'luz', 'ff8420', 0, .25, .35, 0, -.42, .2, -.4, .2, .4, 0, .42, eje=1, luz=.6)

# ---------------------------------------------------------------- Botánico de Ceniza: corteza, barro, hojas y brasa viva
TR, TC, HO, HC = '6b4527', '9c6b3c', '5f9a2e', '9bd23e'
def hoja(o, mat, x, y, z, largo, g, c, c2, eje=2, luz=.1):
    a = math.radians(g); dx, dy = (math.sin(a), math.cos(a))
    for t, w in ((.2, .55), (.5, 1), (.8, .55)):
        p = (x - dx * largo * t, y + dy * largo * t, z) if eje == 2 else (x - dx * largo * t, y, z - dy * largo * t)
        m = (w * largo * .5, largo * .34, .24) if eje == 2 else (w * largo * .5, .2, largo * .34); caja(o, mat, c if t < .7 else c2, *p, *m, luz, .05, eje, g)
def botanico():
    sal.append('cubierta corteza 5e4026 5e4026'); sal.append('farol ffb050'); sal.append('eje 0 2.6 0 2 .5')
    titulo('Guía: un hongo que alumbra')
    o = ob('farol'); torno(o, 'madera', TR, 0, 0, 0, 4, 0, 3.7, .9, 0, 1.1, lados=10)
    for x, z in ((-2.8, 1.8), (-1.2, 3), (.9, 3.1), (2.8, 1.9), (3.3, 0), (-3.4, 0)): caja(o, 'tela', HO, x, 1.1, z, 1.3, .7, 1.1)
    torno(o, 'papel', 'f0e2c0', 0, 0, 0, 1.6, .8, 1.1, 3, 1, 5.5, 1.5, 7.2); torno(o, 'llama', 'ffb545', 0, 0, 0, 1.2, 7.3, 4.2, 6.6, 4.5, 7, luz=.75)
    torno(o, 'cuero', 'c9521c', 0, 0, 0, 4.7, 6.7, 4.8, 7.5, 4.1, 9.2, 2.6, 10.7, 0, 11.4)
    for g, h, r in ((10, 8, 4.35), (-38, 8.7, 4.1), (55, 8.4, 4.2), (-5, 10, 3.1), (100, 8.5, 4.2), (-85, 8.2, 4.3), (30, 10.6, 2.3)): a = math.radians(g); caja(o, 'llama', 'ffe9a8', r * math.sin(a), h, r * math.cos(a), .95, .95, .95, .7, .2)
    torno(o, 'papel', 'f0e2c0', 3.1, 0, 1.6, .6, .8, .5, 3); torno(o, 'cuero', 'e07a24', 3.1, 0, 1.6, 1.6, 2.7, 1.5, 3.3, .8, 4.1, 0, 4.3)
    titulo('Misión: una rodaja de tronco con una hoja que apunta')
    ficha('brujula', .7, 0, .25, PLANO); o = ob('brujula')
    for i in range(12): a = math.pi * i / 6; caja(o, 'madera', '4e321c' if i % 2 else '6b4527', 3.85 * math.sin(a), .75, 3.85 * math.cos(a), 2.15, 1.5 + .2 * (i % 3), 1.0, 0, .12, 1, 30 * i)
    torno(o, 'madera', 'e0b87a', 0, 0, 0, 3.6, 1.2, 0, 1.2, lados=20)
    for r in (1.3, 2.1, 2.9): aro(o, 'madera', '9c6b3c', 0, 1.2, 0, r, .1, 1, r * .94)
    for x, z in ((-3.2, 2.4), (-3.7, 1.2), (3.6, -1.6)): caja(o, 'tela', HO, x, 1.7, z, 1.2, .5, 1)
    hoja(o, 'luz', 3.2, 1.8, 2.6, 1.9, -50, HO, HC, 1); hoja(o, 'luz', 3.2, 1.9, 2.6, 1.7, -130, HO, HC, 1)
    for k, w in enumerate((.35, .9, 1.25, 1.3, 1, .6, .3)): caja(o, 'gira', '3f8a24' if k < 4 else '6cc030', 0, 1.65, -.35 - k * .42, w, .22, .44, .2, .04)
    caja(o, 'gira', 'c9f07a', 0, 1.78, -1.4, .16, .1, 2.6, .3, .03); caja(o, 'gira', TR, 0, 1.6, .9, .3, .26, 1.6); torno(o, 'gira', 'ff8a24', 0, 0, 0, .5, 1.4, .5, 1.95, 0, 2.05, luz=.4)
    titulo('Dibujar: un macetero con tierra de brasa y una hoja de helecho por pluma')
    ficha('tintero', 5.8, -.6, .205, 0); o = ob('tintero'); torno(o, 'cuero', 'b8572c', 0, 0, 0, 0, 0, 2.5, 0, 2.5, 0, 3.4, 4.2, 3.4, 4.2, 4, 4.2, 4, 4.2, 4, 5.7, 4, 5.7, 3.4, 5.7, 3.3, 5); torno(o, 'roca', '2a201a', 0, 0, 0, 3.4, 5.2, 0, 5.4)
    for x, z in ((-1.6, 1.8), (1.4, 2), (2.2, .4), (-2.4, .2)): caja(o, 'luz', 'ff8a24', x, 5.5, z, .6, .4, .6, .75)
    for i in range(4): caja(o, 'luz', 'f2b05a', -2.4 + i * 1.6, 2.6 + .2 * (i % 2), 2.75 + .35 * (1 - abs(i - 1.5) / 1.5), .8, .5, .4, .05)
    tubo(o, 'tela', '4a7a22', .24, 0, 5, 0, -.4, 8, -.2, -1.3, 10.8, -.5, -2.6, 13.2, -.9)
    for i in range(6):
        t = i / 5; x, y, w = -.3 - 2 * t * t, 7 + 5.6 * t, 3 - 1.9 * t
        for s in (-1, 1): caja(o, 'tela', HC if (i + s) % 3 == 0 else HO, x + s * w * .45, y + w * .2, -.2 - t * .6, w, .85 - .3 * t, .24, .1, .06, 2, s * 28 + 12 * t)
    titulo('Accesos: un canasto tejido con brotes')
    ficha('mochila', 4.9, 0, .2, 0); o = ob('mochila'); caja(o, 'madera', '6e4a22', 0, 2.6, 0, 8.4, 5, 4.6, 0, .3)
    for r in range(4):
        for c in range(6): sa = (r + c) % 2; caja(o, 'madera', 'd9ab62' if sa else 'a87838', -3.6 + c * 1.45, .75 + r * 1.3, 2.35 + .22 * sa, 1.35, 1.15, .5, 0, .16)
        for s in (-1, 1): caja(o, 'madera', 'd9ab62' if r % 2 else 'a87838', s * 4.3, .75 + r * 1.3, 0, .5, 1.15, 4.4, 0, .16)
    caja(o, 'madera', 'e8c07a', 0, 5.6, 2.2, 9.6, .7, .8); caja(o, 'madera', 'e8c07a', 0, 5.6, -2.2, 9.6, .7, .8)
    for s in (-1, 1): caja(o, 'madera', 'e8c07a', s * 4.4, 5.6, 0, .8, .7, 4.8)
    tubo(o, 'madera', 'a87838', .4, -4.4, 5.6, 0, -4, 8.6, 0, -2, 10.4, 0, 2, 10.4, 0, 4, 8.6, 0, 4.4, 5.6, 0)
    for x, g, l in ((-2.4, 24, 2.9), (-.6, -6, 3.4), (1.2, 14, 2.8), (2.6, -26, 2.9)): hoja(o, 'tela', x, 5.4, .4, l, g, HO, HC)
    caja(o, 'luz', 'ff8a24', .4, 6.1, 1.2, 1.4, 1.2, 1.2, .5, .3); caja(o, 'luz', 'ffb84a', -1.6, 5.9, 1.3, 1, 1, 1, .5, .25)
    titulo('PC: un tocón con una rama que se mueve')
    ficha('palanca', 3.1, 0, .22, 12); o = ob('palanca'); torno(o, 'madera', TR, 0, 0, 0, 4.4, 0, 3.6, 1, 3.3, 2.8, lados=9); torno(o, 'madera', 'd2a468', 0, 0, 0, 3.35, 2.8, 0, 2.85, lados=18)
    for r in (1.7, 2.6): aro(o, 'madera', '9c6b3c', 0, 2.86, 0, r, .1, 1)
    for x, z, x2, z2 in ((-3, 1.4, -5, 2.4), (3, 1.4, 4.8, 2.6), (-.4, 3, -.9, 4.6)): tubo(o, 'madera', TR, .7, x, .9, z, (x + x2) / 2, .6, (z + z2) / 2, x2, .1, z2)
    caja(o, 'luz', 'ff8a24', 0, 2.95, 0, .9, .2, 4.8, .7); caja(o, 'tela', HO, -2.6, 2.9, 1.8, 1.5, .5, 1.2); caja(o, 'tela', HO, 3, 1.6, 2.2, 1.2, .6, 1)
    caja(o, 'giram', TC, 0, 2.6, 0, .95, 5.6, .95, 0, .2); caja(o, 'giram', TC, .7, 4.1, 0, .5, 1.9, .5, 0, .12, 2, -40); caja(o, 'giram', TC, 0, 5.6, 0, 1.4, 1, 1.4, 0, .25)
    hoja(o, 'giram', 0, 5.9, .2, 3, 22, HO, HC); hoja(o, 'giram', 0, 5.9, .2, 2.7, -32, HC, HC); hoja(o, 'giram', 1.2, 4.7, .2, 1.8, -62, HO, HC)
    titulo('Apoyar: un nudo de enredadera con su bellota')
    ficha('broche', .8, 0, .25, PLANO); o = ob('broche'); aro(o, 'madera', TR, 0, .8, 0, 3.6, .62, 1); aro(o, 'tela', HO, 0, 1.15, 0, 3.6, .34, 1, 3.1); aro(o, 'madera', TC, 0, 1.1, 0, 3.1, .3, 1, 3.8)
    for g in (45, 135, 225, 315): a = math.radians(g); hoja(o, 'tela', -3 * math.sin(a), 1.5, -3 * math.cos(a), 2.3, g, HO, HC, 1)
    torno(o, 'cuero', 'e59a48', 0, 1.6, -.3, 1.6, 0, 1.65, .9, 1.2, 2, .3, 2.7, 0, 2.8, eje=1); torno(o, 'madera', '8a5a2e', 0, 1.6, -.4, 0, -1.5, 1.2, -1.3, 2, -.5, 2, .3, 1.6, .4, eje=1, lados=10); caja(o, 'madera', TR, 0, 1.6, -2.3, .5, .5, 1.1); caja(o, 'luz', 'ffe0a0', -.5, 3, .6, .35, .3, .9, .4)
    titulo('tapa abierta: corteza, raíces que trepan, musgo, brotes y hongos con luz')
    b = ma('borde/2.3'); tubo(b, 'madera', TR, .19, -1.2, .16, .2, -.5, .26, .34, .2, .2, .2, .7, .28, .36, 1.2, .16, .2); b = ma('borde/2.3', '^'); hoja(b, 'tela', .35, .4, .5, .7, -140, HO, HC, 1); caja(b, 'tela', '4a7a22', -.6, .12, .4, .7, .2, .3)
    k = ma('columna'); tubo(k, 'madera', TR, .42, -.6, .2, .2, .3, .45, 1.8, .6, .4, 3.4, -.1, .5, 5, -.6, .4, 6.6, .1, .45, 8.2, .5, .3, 9.6, .2, .1, 11); tubo(k, 'madera', TC, .22, 1.1, .2, .3, .5, .7, 2, -.3, .5, 3.4, .5, .75, 5.2, .6, .4, 6.8, -.4, .7, 8.4, -.5, .2, 10)
    for x, z, a, c in ((-.8, 1.4, 1.1, .8), (.9, 5, 1, 1.3), (-.9, 8.9, 1, .9), (.9, 9, .8, 1.1), (-.8, 4.2, .8, .7)): caja(k, 'tela', '4f8226', x, .16, z, a, .34, c)
    for x, z, g, l in ((.8, 2.2, -60, 1.2), (-.2, 2.9, 60, 1.3), (.9, 6.4, -50, 1.2), (-.7, 7.4, 70, 1.1), (.4, 9.9, -80, 1.1), (-.7, 5.6, 110, 1)): hoja(k, 'tela', x, .75, z, l, g, HO, HC, 1)
    for x, z, r in ((-.75, 3.6, .5), (-.35, 4.3, .34), (.85, 7.7, .52), (.5, 8.5, .34)): torno(k, 'papel', 'f0e2c0', x, 0, z, r * .4, .2, r * .4, .7); torno(k, 'luz', 'd8521c', x, 0, z, r, .65, r * .85, .95, 0, 1.15, luz=.22); [caja(k, 'luz', 'ffe9a8', x + r * a, 1.08, z + r * b, r * .28, .16, r * .28, .6) for a, b in ((-.4, -.3), (.35, -.45), (.1, .3), (.6, .25))]
    k = ma('alta'); caja(k, 'metal', '6f8f78', .9, .1, .7, 1.7, .24, .9); caja(k, 'metal', '6f8f78', .5, .1, 1.3, .9, .22, 1.4); caja(k, 'tela', '4f8226', 1.4, .28, .8, .9, .25, .7)
    k = ma('entre'); tubo(k, 'madera', TR, .13, .1, .1, -1.8, -.12, .24, -.9, .12, .2, .1, -.05, .05, 1.0); hoja(k, 'tela', .05, .34, -.4, .62, -55, HO, HC, 1); hoja(k, 'tela', 0, .34, .4, .55, 60, HO, HC, 1)

# ---------------------------------------------------------------- Juez Crepuscular: mitad hueso y mitad noche, con filo de plata
PL, PC_, HU, NO, VI = 'ccd4de', 'eef2f6', 'f0e6da', '4a4266', '7d42a0'
def juez():
    sal.append('cubierta cuero 5d5262 33284c'); sal.append('farol ffd9a8'); sal.append('eje 0 3.4 0 2 .4')
    titulo('Guía: un farol partido en día y noche')
    o = ob('farol'); caja(o, 'cuero', HU, -2, .7, 0, 4, 1.4, 6); caja(o, 'cuero', NO, 2, .7, 0, 4, 1.4, 6); caja(o, 'metal', PL, 0, 1.7, 0, 7, .6, 5)
    for x in (-3, 3):
        for z in (-2, 2): caja(o, 'metal', PL if x < 0 else '6a6478', x, 5.2, z, .75, 6.6, .75)
    caja(o, 'llama', 'ffd98a', -1.45, 5, 0, 2.1, 4.6, 2.4, .72, .3); caja(o, 'llama', '8f5cf5', 1.45, 5, 0, 2.1, 4.6, 2.4, .8, .3); caja(o, 'metal', PC_, 0, 5.2, .3, .4, 6.6, 4.4)
    caja(o, 'metal', PL, 0, 8.9, 0, 7.8, .8, 5.6); caja(o, 'cuero', HU, -1.5, 9.8, 0, 3, 1.1, 4.4); caja(o, 'cuero', NO, 1.5, 9.8, 0, 3, 1.1, 4.4); caja(o, 'metal', PL, 0, 10.8, 0, 3.2, 1, 2.6); aro(o, 'metal', PL, 0, 12.3, 0, 1.15, .3)
    titulo('Misión: un eclipse con aguja de dos filos')
    ficha('brujula', .7, 0, .25, PLANO); o = ob('brujula'); torno(o, 'metal', PL, 0, 0, 0, 0, 0, 4, 0, 4, 0, 4.2, .4, 4.1, 1.2, 3.8, 1.4, 3.5, 1.35, 3.5, 1, lados=24)
    disco(o, 'luz', 1.05, 3.55, lambda x, z: 'efe5d8' if x < .35 * math.sin(z * 1.6) else '241f38')
    for g in range(0, 360, 45): a = math.radians(g); caja(o, 'metal', PC_ if g % 90 == 0 else PL, 3.95 * math.sin(a), 1, -3.95 * math.cos(a), .9 if g % 90 == 0 else .5, 1.3, 1.5 if g % 90 == 0 else .7, 0, .1, 1, -g)
    for k in range(7): caja(o, 'gira', '8f5cf5', 0, 1.6, -.2 - k * .42, .95 - k * .12, .26, .44, .5, .04); caja(o, 'gira', 'f0b040', 0, 1.6, .2 + k * .3, .85 - k * .11, .26, .32, .4, .04)
    torno(o, 'gira', PC_, 0, 0, 0, .65, 1.4, .65, 1.95, 0, 2.05)
    titulo('Dibujar: dos tintas, una clara y una oscura, y una pluma de cuervo')
    ficha('tintero', 5.8, -.5, .205, 0); o = ob('tintero'); caja(o, 'metal', PL, 0, .5, 0, 9.4, 1, 5.2)
    caja(o, 'cuero', HU, -2.3, 2.7, 0, 3.9, 3.4, 3.9, 0, .4); caja(o, 'cuero', NO, 2.3, 2.7, 0, 3.9, 3.4, 3.9, 0, .4)
    for x, c, l in ((-2.3, 'ffc85a', .5), (2.3, '8f5cf5', .55)): torno(o, 'metal', PL, x, 0, 0, 1.4, 4.3, 1.4, 5.4, 1.7, 5.4, 1.7, 5.9, 1.2, 5.9); torno(o, 'luz', c, x, 0, 0, 1.25, 5.7, 0, 5.75, luz=l); caja(o, 'luz', c, x, 2.7, 1.95, 1.1, 1.1, .3, l, .1, 2, 45)
    tubo(o, 'tela', 'd8d2e4', .2, 2.3, 5, 0, 1.4, 8, -.2, -.2, 11, -.5, -1.6, 13, -.8)
    for i in range(9):
        t = i / 8; x, y, w = 1.7 - 3.4 * t * t - .2 * t, 7 + 6.2 * t, (1.1, 1.8, 2.3, 2.6, 2.6, 2.4, 2, 1.4, .7)[i]; caja(o, 'tela', '6a45b0' if i > 6 else '2c2838' if i % 2 else '3a3450', x, y, -.2 - .7 * t, w, .95, .3, .3 if i > 6 else .05, .06, 2, 22 + 18 * t)
    titulo('Accesos: el cofre de las pruebas')
    ficha('mochila', 4.4, 0, .205, 0); o = ob('mochila'); caja(o, 'cuero', '9450ba', 0, 2.3, 0, 9.4, 4.6, 5, .16, .25); caja(o, 'cuero', 'b478d8', 0, 5.5, 0, 9.8, 1.9, 5.4, .16, .3); caja(o, 'cuero', 'b478d8', 0, 6.7, 0, 8.6, .9, 4.2, .16, .3)
    for s, c in ((-1, HU), (1, NO)):
        for y in (.6, 4): caja(o, 'cuero', c, s * 4.2, y, 2.1, 1.7, 1.4, 1.5)
        caja(o, 'metal', PL, s * 2.5, 3.5, .2, .8, 7.3, 5.6)
    torno(o, 'metal', PL, 0, 4.4, 2.4, 0, 0, 1.9, 0, 1.9, 0, 1.9, .7, 1.5, .8, 0, .8, eje=1, lados=8); caja(o, 'luz', 'ffe2a0', -.55, 4.4, 3.3, 1, 1.9, .3, .5); caja(o, 'luz', '8f5cf5', .55, 4.4, 3.3, 1, 1.9, .3, .65)
    tubo(o, 'metal', PL, .32, -2, 7, 0, -1.7, 8.4, 0, 1.7, 8.4, 0, 2, 7, 0)
    titulo('PC: un mazo que golpea a un lado o al otro')
    ficha('palanca', 3.9, 0, .19, 10); o = ob('palanca'); caja(o, 'cuero', HU, -2.2, .7, 0, 4.4, 1.4, 7.6, 0, .25); caja(o, 'cuero', NO, 2.2, .7, 0, 4.4, 1.4, 7.6, 0, .25); caja(o, 'metal', PC_, 0, .8, 0, .5, 1.6, 7.8)
    for s in (-1, 1): caja(o, 'metal', PL, s * 1.5, 2.6, 0, .8, 3, 2); torno(o, 'metal', PC_, s * 1.5, 3.4, 0, 0, -.6, .8, -.6, .8, -.6, .8, .6, 0, .6, eje=2)
    caja(o, 'gira', 'b478d8', 0, 2.4, 0, .95, 5.6, .95, .2); caja(o, 'gira', PL, 0, 4.4, 0, 1.3, .5, 1.3); caja(o, 'gira', '9450ba', 0, 6, 0, 4.2, 2.4, 2.4, .2, .25)
    for s in (-1, 1): caja(o, 'gira', PC_, s * 2.2, 6, 0, .5, 2.7, 2.7); caja(o, 'gira', 'f3eade', s * 3.1, 6, 0, 1.4, 2.8, 2.8, .1, .3)
    titulo('Apoyar: la base donde cae el mazo')
    ficha('broche', .8, 0, .25, PLANO); o = ob('broche'); torno(o, 'metal', PL, 0, 0, 0, 0, 0, 4.2, 0, 4.2, 0, 4.2, 1, 3.8, 1.3, 3.4, 1.3, 3.4, .9, lados=8)
    disco(o, 'cuero', 1.15, 3.5, lambda x, z: HU if x + z * .5 < 0 else NO, alto=.5); caja(o, 'metal', PC_, 0, 1.5, 0, .4, .4, 6.6, 0, .08, 1, 27); caja(o, 'luz', '8f5cf5', 0, 1.8, 0, 1.7, 1, 1.7, .7, .2, 1, 45); caja(o, 'metal', PL, 0, 1.45, 0, 2.6, .5, 2.6, 0, .12, 1, 45)
    titulo('tapa abierta: un lado de día y otro de noche, con incrustaciones de plata')
    for d, c in (('i', 'cfc2b8'), ('d', '3a2c56')): b = ma('borde/2.6', d); caja(b, 'cuero', c, 0, .1, .3, 2.4, .2, .5); caja(b, 'metal', PL, 1.3, .16, .3, .3, .3, .62)
    for d, pla, inc, c, luz in (('i', 'dccfc4', '9a8c98', 'ffcf70', .62), ('d', '191426', '4b2f78', '8f5cf5', .72)):
        k = ma('columna', d); caja(k, 'metal', PL, 0, .1, 5.7, 2.3, .2, 9.4); caja(k, 'cuero', pla, 0, .2, 5.7, 1.95, .24, 9.05)
        zs = [1.7, 2.6, 3.5, 7.9, 8.8, 9.7]
        for i, z in enumerate(zs): s = 1 if i % 2 else -1; caja(k, 'metal', PL, 0, .36, z, 1.55, .14, .2, 0, .04, 1, s * 35)
        caja(k, 'metal', PL, 0, .36, 5.7, 1.75, .3, 1.75, 0, .1, 1, 45); caja(k, 'luz', c, 0, .62, 5.7, 1.15, .6, 1.15, luz, .25, 1, 45)
        for z in (4.35, 7.05): caja(k, 'cuero', inc, 0, .36, z, .62, .2, .62, 0, .06, 1, 45)
    k = ma('alta', 'i'); caja(k, 'metal', PC_, 1.2, .16, .6, 2.4, .3, .95); caja(k, 'metal', PC_, .5, .16, 1.0, .95, .3, 1.5)
    k = ma('alta', 'd'); caja(k, 'metal', '6b5a80', 1.2, .16, .6, 2.4, .3, .95); caja(k, 'metal', '6b5a80', .5, .16, 1.0, .95, .3, 1.5)
    k = ma('entre'); caja(k, 'metal', PL, 0, .08, -.4, .12, .14, 2.6); caja(k, 'metal', PL, 0, .14, -.5, .5, .16, .5, 0, .05, 1, 45); caja(k, 'luz', '8f5cf5', 0, .24, -.5, .28, .16, .28, .7, .05, 1, 45)

# ---------------------------------------------------------------- Caballero de la Deuda: hierro, óxido, cadenas y rayas al rojo
HI, HL, OX, OS = '8a8d9a', 'b8bbc6', 'b5602f', '3a2f2b'
def remache(o, x, y, z, t=.8, c=HL): caja(o, 'metal', c, x, y, z, t, t * .7, t, 0, .18)
def deuda():
    sal.append('cubierta hierro 5a3427 5a3427'); sal.append('farol ff7a3c'); sal.append('eje 0 1.8 0 2 .42')
    titulo('Guía: un brasero enjaulado que cuelga de su cadena')
    o = ob('farol'); caja(o, 'metal', HI, 0, .7, 0, 8, 1.4, 6.4, 0, .2); caja(o, 'metal', OX, 0, 1.8, 0, 7, .9, 5.4)
    random.seed(3)
    for i in range(9): x, z = -2.4 + (i % 3) * 2.4, -1.4 + (i // 3) * 1.4; caja(o, 'roca', OS, x, 2.8 + .3 * (i % 2), z, 1.9, 1.5, 1.3, 0, .2, 1, random.uniform(-25, 25))
    for x, y, z, s in ((-1.2, 3.8, .9, 1.5), (1.3, 3.7, .7, 1.4), (0, 4.5, 0, 1.7), (-2.3, 3.4, 1.6, .9), (2.4, 3.4, 1.6, .9), (.2, 3.3, 1.9, 1)): caja(o, 'llama', 'ff5a1c', x, y, z, s, s, s, .8, .2)
    caja(o, 'llama', 'ffc04a', 0, 5.6, .1, .9, 1.1, .9, 1, .2)
    for x in (-3.2, -1.1, 1.1, 3.2): caja(o, 'metal', HI, x, 5, 2.4, .75, 6, .75)
    for x in (-3.2, 3.2): caja(o, 'metal', HI, x, 5, -2.2, .75, 6, .75); caja(o, 'metal', HI, x, 5, .1, .6, 6, .6)
    caja(o, 'metal', OX, 0, 5.2, 2.5, 7.4, .7, .9); caja(o, 'metal', HI, 0, 8.3, 0, 8, 1.1, 6, 0, .2); caja(o, 'metal', OX, 0, 9.2, 0, 4.4, .9, 3.6)
    for x in (-3.2, 3.2): remache(o, x, 8.4, 3, .9)
    eslabon(o, 'metal', HL, 0, 10.6, 0, 2, 2.4, .55, 'xy'); caja(o, 'metal', HL, 0, 12.3, 0, .55, 2.2, .55); caja(o, 'metal', HL, 0, 12.3, .8, .55, 2.2, .5); caja(o, 'metal', HL, 0, 13.2, .4, .55, .5, 1.3)
    titulo('Misión: una placa con las cuentas y un clavo que apunta')
    ficha('brujula', .7, 0, .25, PLANO); o = ob('brujula'); torno(o, 'metal', HI, 0, 0, 0, 0, 0, 4.4, 0, 4.4, 0, 4.4, 1.1, 4.0, 1.5, 3.5, 1.5, 3.5, 1.1, lados=6); torno(o, 'metal', OX, 0, 0, 0, 3.7, 1.15, 0, 1.15, lados=6)
    for i in range(6): a = math.pi * i / 3; remache(o, 3.75 * math.cos(a), 1.6, 3.75 * math.sin(a), .85)
    for i in range(16): g = i * 22.5; a = math.radians(g); caja(o, 'luz', 'ff5a1c' if i % 4 else 'ffc04a', 2.5 * math.sin(a), 1.25, -2.5 * math.cos(a), .26, .16, .9, .75, .04, 1, -g)
    caja(o, 'gira', 'c8ccd6', 0, 1.75, -.9, .55, .4, 3, .06); caja(o, 'gira', 'ff7a2c', 0, 1.75, -2.7, .34, .34, .9, .7); caja(o, 'gira', HL, 0, 1.75, .9, 1.7, .6, .7, 0, .12)
    titulo('Dibujar: hierro fundido y un punzón')
    ficha('tintero', 5.4, -.9, .212, 0); o = ob('tintero'); torno(o, 'metal', HI, 0, 0, 0, 0, 0, 3.8, 0, 3.8, 0, 3.8, 1, 3.1, 1.3, 3.1, 1.3, 3.5, 5, 3.9, 5, 3.9, 6, 3.2, 6, 3.1, 5.2, lados=8); torno(o, 'luz', 'ff5a1c', 0, 0, 0, 3.2, 5.5, 0, 5.5, luz=.72, lados=8)
    caja(o, 'luz', 'ffc04a', -.9, 5.6, 1.1, 1.1, .2, .7, .9); caja(o, 'metal', OX, 0, 3.1, 0, 7.2, 1, 5.6)
    for x in (-2, 0, 2): remache(o, x, 3.1, 3.1, .8)
    tubo(o, 'metal', HL, .55, .2, 5, .2, 1.4, 8.4, 0, 2.6, 11.4, -.3); caja(o, 'metal', HI, 3, 12.2, -.4, 2.2, 1.6, 1.8, 0, .2, 2, -21); caja(o, 'metal', OX, 1.75, 9.3, -.05, 1.6, .8, 1.6, 0, .15, 2, -21); caja(o, 'luz', 'ff7a2c', .35, 5.9, .2, 1.2, 1, 1.2, .8, .12, 2, -19)
    titulo('Accesos: un cofre con candado')
    ficha('mochila', 4.5, 0, .205, 0); o = ob('mochila'); caja(o, 'madera', '8a4a30', 0, 2.3, 0, 9.2, 4.6, 5, 0, .2); caja(o, 'madera', 'a35a38', 0, 5.4, 0, 9.4, 1.7, 5.2, 0, .25); caja(o, 'madera', 'a35a38', 0, 6.7, 0, 9.2, 1.1, 3.8, 0, .3)
    for x in (-3.7, 0, 3.7): caja(o, 'metal', HI, x, 2.3, .1, 1.2, 4.8, 5.4); caja(o, 'metal', HI, x, 5.5, .1, 1.2, 1.9, 5.6); caja(o, 'metal', HI, x, 6.9, 0, 1.2, 1.1, 4)
    for x in (-3.7, 3.7):
        for y in (1, 3.6, 5.5): remache(o, x, y, 2.9, .65)
    caja(o, 'metal', HI, 0, .4, .1, 9.8, .8, 5.6); eslabon(o, 'metal', HL, 0, 5, 3.3, 2.1, 2.2, .5, 'xy'); caja(o, 'metal', HL, 0, 3.1, 3.4, 3, 2.6, 1.1, 0, .25); caja(o, 'luz', 'ff5a1c', 0, 3.3, 4, .7, .7, .2, .85); caja(o, 'luz', 'ff5a1c', 0, 2.6, 4, .34, .9, .2, .8)
    titulo('PC: una tranca de hierro con su cadena')
    ficha('palanca', 3.2, 0, .22, 10); o = ob('palanca'); caja(o, 'metal', HI, 0, .6, 0, 8.8, 1.2, 7.4, 0, .2); caja(o, 'luz', 'ff5a1c', 0, 1.25, 0, 1.1, .2, 6, .8)
    for x in (-3.5, 3.5):
        for z in (-2.8, 2.8): remache(o, x, 1.4, z, 1)
    for s in (-1, 1): caja(o, 'metal', OX, s * 1.5, 2.1, 0, 1.2, 2.4, 3.6, 0, .2); remache(o, s * 1.5, 2.6, 1.9, .8)
    caja(o, 'gira', HI, 0, 2.6, 0, 1, 6.2, 1, 0, .15); caja(o, 'gira', OX, 0, 5.9, 0, 4.6, 1.5, 1.5, 0, .3)
    for s in (-1, 1): caja(o, 'gira', HL, s * 2.4, 5.9, 0, .7, 1.9, 1.9, 0, .2)
    for i in range(3): z = 2.6 + i * .5; eslabon(o, 'metal', HL, -3 + i * .2 + i * 1.35, 1.6 - .3 * i, 3.6 + .25 * i, 1.7, 1.2, .38)
    titulo('Apoyar: una cerradura entre dos grilletes')
    ficha('broche', .8, 0, .245, PLANO); o = ob('broche'); caja(o, 'metal', HI, 0, .5, 0, 7.4, 1, 7.4, 0, .25); caja(o, 'metal', OX, 0, 1.3, 0, 4.6, 1.2, 4.8, 0, .25)
    for x in (-2.9, 2.9):
        for z in (-2.9, 2.9): remache(o, x, 1.2, z, 1)
    caja(o, 'luz', 'ff5a1c', 0, 1.95, -.6, 1.3, .2, 1.3, .85); caja(o, 'luz', 'ff5a1c', 0, 1.95, .7, .6, .2, 1.8, .8)
    for s in (-1, 1): eslabon(o, 'metal', HL, s * 4.4, .9, 0, 2, 3, .65)
    titulo('tapa abierta: planchas remachadas, cadena y rayas de cuenta al rojo')
    b = ma('borde/2.1'); caja(b, 'metal', HI, 0, .1, .28, 1.95, .2, .52); remache(b, -.6, .26, .3, .3); remache(b, .6, .26, .3, .3)
    k = ma('columna'); caja(k, 'metal', HI, 0, .1, 5.7, 2.5, .2, 9.6); caja(k, 'metal', '4a3029', 0, .2, 5.7, 1.9, .16, 9)
    for z in (1.25, 4.1, 7.3, 10.15):
        caja(k, 'metal', OX, 0, .24, z, 2.5, .24, .7)
        for s in (-1, 1): remache(k, s * .95, .42, z, .42)
    k = ma('columna', 'i')
    for i in range(8):
        z = 1.7 + i * 1.02
        if i % 2 == 0: eslabon(k, 'metal', HL, 0, .62, z, .95, 1.4, .27)
        else: caja(k, 'metal', HL, 0, .62, z, .27, .8, 1.4, 0, .1)
    caja(k, 'metal', HI, 0, .7, 10, 1.7, .8, 1.5, 0, .2); caja(k, 'luz', 'ff5a1c', 0, 1.14, 9.9, .4, .1, .4, .85); caja(k, 'luz', 'ff5a1c', 0, 1.14, 10.25, .2, .1, .6, .8)
    k = ma('columna', 'd')
    for z0 in (2.65, 5.7, 8.7):
        for i in range(4): caja(k, 'luz', 'ff5a1c' if i % 2 else 'ff8a34', -.66 + i * .44, .32, z0, .2, .14, 1.7, .78, .04)
        caja(k, 'luz', 'ffb040', 0, .4, z0, .2, .14, 2.3, .85, .04, 1, 52)
    k = ma('alta'); caja(k, 'metal', HI, 1.3, .16, .6, 2.6, .32, 1.05); caja(k, 'metal', HI, .55, .16, 1.1, 1.05, .32, 1.7); remache(k, 2.1, .4, .62, .48); remache(k, .55, .4, .62, .48); remache(k, .55, .4, 1.6, .48)
    k = ma('entre')
    for i in range(4):
        z = -1.6 + i * .75
        if i % 2 == 0: eslabon(k, 'metal', HL, 0, .2, z, .5, 1.0, .14)
        else: caja(k, 'metal', HL, 0, .24, z, .14, .36, 1.0, 0, .05)

MARCA = '# ==== objetos y tapa abierta (los escribe herramientas/vestir.py) ===='
for nombre in ('inicial', 'alquimista', 'botanico', 'juez', 'deuda'):
    sal = []; globals()[nombre](); p = D + nombre + '.txt'; t = open(p, encoding='utf-8').read().split(MARCA)[0].rstrip('\n')
    open(p, 'w', encoding='utf-8', newline='\n').write(t + '\n' + MARCA + '\n' + '\n'.join(sal) + '\n'); print(nombre, len(sal), 'renglones')
