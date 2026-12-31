"""python3 hace.py tipo...   rehace piezas, planos, piezas.json y los datos del mundo"""
import sys,importlib,json,os
import guarda,mundo
for t in sys.argv[1:]:
    m=importlib.import_module(t); P=m.todo(); [p.dibuja(f'/tmp/plano_{p.id}.png') for p in P]
print('piezas',guarda.escribe(sys.argv[1:])); mundo.escribe()
