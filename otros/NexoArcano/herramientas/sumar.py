"""Un libro terminado pasa de pendientes a la lista, que leen las dos vistas y el simulador: python herramientas/sumar.py <id>"""
import sys
A = 'motor/recursos/aspectos/'
def lee(p): return open(p, encoding='utf-8', newline='').read()
def pon(p, s): open(p, 'w', encoding='utf-8', newline='').write(s)
si, no = lee(A + 'lista.txt').split(), lee(A + 'pendientes.txt').split()
for i in sys.argv[1:]:
    if i in no: no.remove(i)
    if i not in si: si.append(i)
pon(A + 'lista.txt', '\n'.join(si) + '\n'); pon(A + 'pendientes.txt', '\n'.join(no) + '\n')
print(len(si), 'libros;', len(no), 'pendientes')
