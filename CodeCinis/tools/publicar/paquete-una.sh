#!/bin/bash
# bash tools/publicar/paquete-una.sh CARPETA-DE-MODS SALIDA.zip   Arma el paquete de la edicion de una sola clase, para entregar en mano.
# Usa lo ya publicado y firmado (build/publicado/instalar-codecinis.zip) y los mods de la lista guia/una-clase/mods.txt.
# Lleva mods de otros autores: NUNCA se sube a un lugar publico.
cd "$(dirname "$0")/../.." || exit 1; . tools/entorno.sh; [ $# = 2 ] || { sed -n 2p "$0"; exit 1; }
"$PY" -I - "$1" "$2" <<'P'
import sys, os, zipfile, hashlib
mods, sale = sys.argv[1:]; g = '../guia/una-clase/'; pub = 'build/publicado/instalar-codecinis.zip'
if not os.path.exists(pub): sys.exit('FALTA ' + pub + ': primero se publica la version.')
van = {}
def anda(r):
    for d, _, fs in os.walk(r):
        for f in fs: p = os.path.join(d, f); van[os.path.relpath(p, r).replace(os.sep, '/')] = open(p, 'rb').read()
anda(g + 'juego')
with zipfile.ZipFile(pub) as z:
    for i in z.namelist():
        if not i.endswith('/'): van[i] = z.read(i)
mal = []
for l in open(g + 'mods.txt', encoding='utf8').read().split('\n'):
    l = l.strip()
    if not l or l[0] == '#': continue
    q = sorted(f for f in os.listdir(mods) if f.startswith(l) and f.endswith('.jar'))
    if len(q) != 1: mal.append(f'{l}: hay {len(q)}')
    else: van['mods/' + q[0]] = open(os.path.join(mods, q[0]), 'rb').read()
if mal: sys.exit('ALTO, mods que no calzan: ' + '; '.join(mal))
if os.path.exists(sale): sys.exit('ALTO: ya existe ' + sale)
h = '"ruta","huella"\r\n' + ''.join('"%s","%s"\r\n' % (k.replace('/', '\\'), hashlib.sha256(van[k]).hexdigest().upper()) for k in sorted(van))
with zipfile.ZipFile(sale, 'w', zipfile.ZIP_DEFLATED) as z:
    for f in ('INSTALAR.cmd', 'instalar.ps1', 'LEEME.txt'): z.write(g + f, 'CodeCinis-Canciller/' + f)
    z.writestr('CodeCinis-Canciller/huellas.csv', h)
    for k in sorted(van): z.writestr('CodeCinis-Canciller/juego/' + k, van[k])
print(f'LISTO: {sale}, {len(van)} archivos, {os.path.getsize(sale) >> 20} MB')
P
