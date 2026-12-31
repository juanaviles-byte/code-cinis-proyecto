"""python3 -I anida.py CODECINIS.jar SALIDA.jar MOD.jar...   mete otros mods nuestros dentro de Code Cinis (JarInJar de Forge), así se actualizan con él. No deben ir además sueltos en mods: el suelto manda."""
import json, os, re, sys, zipfile
base, sale, *otros = sys.argv[1:]; jars = []
with zipfile.ZipFile(base) as z, zipfile.ZipFile(sale, 'w', zipfile.ZIP_DEFLATED) as o:
    assert not [n for n in z.namelist() if n.startswith('META-INF/jarjar/')], 'ya trae algo adentro'
    for i in z.infolist(): o.writestr(i, z.read(i))
    for m in otros:
        t = zipfile.ZipFile(m).read('META-INF/mods.toml').decode(); d = re.search(r'modId\s*=\s*"([^"]+)"', t[t.index('[[mods]]'):]).group(1); v = re.search(r'^\s*version\s*=\s*"([^"]+)"', t[t.index('[[mods]]'):], re.M).group(1)
        n = f'META-INF/jarjar/{d}-{v}.jar'; o.write(m, n, zipfile.ZIP_STORED); jars.append({'identifier': {'group': 'codecinis.nuestros', 'artifact': d}, 'version': {'range': f'[{v},)', 'artifactVersion': v}, 'path': n, 'isObfuscated': False}); print('adentro:', d, v)
    o.writestr('META-INF/jarjar/metadata.json', json.dumps({'jars': jars}, indent=1))
