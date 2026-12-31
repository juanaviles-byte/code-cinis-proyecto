"""python3 -I oculta.py ENTRA.jar SALE.jar NOMBRES.txt [CUADRO.txt]
Cambia dentro del JAR los nombres internos de NOMBRES.txt (uno por línea: identificador en minúsculas; «clase:Palabra» para un trozo de nombre de clase de Java; «=vieja» para una palabra que no debe quedar) por otros sin significado.
Cada nombre nuevo tiene el mismo largo y el mismo hashCode de Java que el viejo: así los «switch» de texto ya compilados siguen sirviendo y ningún archivo cambia de forma. Sale siempre igual: la misma lista da los mismos nombres.
También vacía los comentarios de los datos («_» y las líneas con #). CUADRO.txt queda con nuevo=viejo: es privado, nunca va en el paquete."""
import itertools, json, re, sys, zipfile
AB = 'abcdefghijklmnopqrstuvwxyz0123456789_'; M = 1 << 32
def h(s):
    x = 0
    for c in s: x = (x * 31 + ord(c)) % M
    return x
def gemelo(v, i, clase):
    """Otro texto del mismo largo y hash. Los tres del final se buscan en una tabla y el resto se recorre en orden."""
    letras = 'abcdefghijklmnopqrstuvwxyz' if not clase else 'abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ'
    n = len(v); meta = h(v); fijo = '' if n < 13 else ('o%02d' % i + 'x' * n)[:n - 8]; libre = n - len(fijo); cola = min(3, libre - 1); ab = letras if clase else AB
    T = {}
    for t in itertools.product(ab, repeat=cola): T.setdefault(h(t), ''.join(t))
    P = pow(31, cola, M)
    for c in itertools.product(ab, repeat=libre - cola):
        a = fijo + ''.join(c)
        if a[0] not in letras or clase and not a[0].isupper(): continue
        r = T.get((meta - h(a) * P) % M)
        if r and a + r != v and not r.endswith('_') and '__' not in a + r: return a + r
    sys.exit(f'sin gemelo: {v}')
def cuadro(lineas):
    q = []
    for i, l in enumerate(lineas): clase = l.startswith('clase:'); v = l[6:] if clase else l; q.append((v, gemelo(v, i, clase), clase))
    return sorted(q, key=lambda x: -len(x[0]))
def main():
    entra, sale, lista = sys.argv[1:4]; L = [l.strip() for l in open(lista, encoding='utf-8') if l.strip() and l[0] != '#']; veta = [l[1:] for l in L if l[0] == '=']; Q = cuadro([l for l in L if l[0] != '='])
    assert len({b for _, b, _ in Q}) == len(Q)
    if len(sys.argv) > 4: open(sys.argv[4], 'w').write(''.join(f'{b}={a}\n' for a, b, _ in Q))
    def cambia(s, clases):
        for a, b, c in Q:
            if c and not clases: continue
            s = s.replace(a.encode(), b.encode())
        return s
    def limpia(o):
        if isinstance(o, dict): return {k: '' if k == '_' and isinstance(v, str) else 'Reservado' if k == 'nombre' and isinstance(v, str) and any(x.lower() in v.lower() for x in veta) else limpia(v) for k, v in o.items()}
        return [limpia(x) for x in o] if isinstance(o, list) else o
    nuevos = {}; n = 0
    with zipfile.ZipFile(entra) as z, zipfile.ZipFile(sale, 'w', zipfile.ZIP_DEFLATED) as o:
        for i in z.infolist():
            if i.filename.startswith('fernflower'): continue
            b = z.read(i); nombre = i.filename; java = nombre.endswith('.class'); toca = any(a.lower().encode() in nombre.encode() + b'\n' + b.lower() for a in veta + [x for x, _, c in Q if not c]); propio = 'codecinis' in nombre
            if java: b2 = cambia(b, True)
            elif nombre.endswith(('.json', '.txt', '.toml', '.properties', '.MF', '.mcmeta')) and propio:
                if nombre.endswith('.json') and toca or nombre.endswith('secretos.json'):
                    d = limpia(json.loads(b)); 
                    b = json.dumps(d, ensure_ascii=False, indent=1).encode()
                if nombre.endswith('.txt') and toca: b = b'\n'.join(b'#' if l.startswith(b'#') else l for l in b.split(b'\n'))
                b2 = cambia(b, False)
            else: b2 = b
            m = cambia(nombre.encode(), java).decode(); assert m not in nuevos, m; nuevos[m] = 1; n += b2 != b or m != nombre; o.writestr(m, b2)
    malos = []
    with zipfile.ZipFile(sale) as z:
        for x in z.namelist():
            t = (x + '\n').encode() + (b'' if x.endswith(('.ogg', '.png', '/')) else z.read(x)); t = t.lower()
            for a in [a for a, _, c in Q if not c] + veta:
                if a.lower().encode() in t: malos.append((x, a))
    if malos: sys.exit('TODAVÍA QUEDA: ' + '; '.join(f'{x} ({L.index(a) + 1 if a in L else "=" + str(veta.index(a) + 1)})' for x, a in malos[:20]))
    print(n, 'archivos cambiados. No queda ningún nombre de la lista.')
main()
