# bash servidor.sh GUION.py [args]   levanta un Forge de verdad, sin pantalla y solo con nuestro mod, corre el guion y lo apaga
# La contraseña de la consola remota sale de CODECINIS_RCON y no se guarda aquí:  CODECINIS_RCON=loquesea bash servidor.sh GUION.py
export CODECINIS_RCON; [ -n "$CODECINIS_RCON" ] || { echo "FALTA: pon una contraseña en la variable CODECINIS_RCON"; exit 2; }
W=/home/claude/equipo/obra/n; S=/home/claude/equipo/obra/srv; mkdir -p $S/mods;  cp /tmp/m38/curios-forge-5.14.1+1.20.1.jar $S/mods/ 2>/dev/null
MUNDO=${MUNDO:-m$(date +%H%M%S)}; export MUNDO=$S/$MUNDO
printf 'online-mode=false\nserver-port=25798\nserver-ip=127.0.0.1\nenable-rcon=true\nrcon.port=25799\nrcon.password=%s\nlevel-name=%s\nlevel-seed=%s\nview-distance=4\nsimulation-distance=4\nmax-tick-time=-1\ndifficulty=normal\nspawn-protection=0\ngenerate-structures=true\nsync-chunk-writes=false\n' "$CODECINIS_RCON" "$(basename $MUNDO)" "${SEMILLA:-15}" > $S/server.properties
[ -n "$DENSO" ] && { mkdir -p $MUNDO/datapacks/denso/data/minecraft/worldgen/structure_set; echo '{"pack":{"pack_format":15,"description":"pruebas"}}' > $MUNDO/datapacks/denso/pack.mcmeta; python3 -c "
import sys,json
V=dict(llanura='minecraft:village_plains',desierto='minecraft:village_desert',sabana='minecraft:village_savanna',nieve='minecraft:village_snowy',taiga='minecraft:village_taiga')
print(json.dumps(dict(placement=dict(type='minecraft:random_spread',salt=10387312,separation=14,spacing=22),structures=[dict(structure=V.get(t,'codecinis:aldea_'+t),weight=1) for t in '$DENSO'.split(',')])))" > $MUNDO/datapacks/denso/data/minecraft/worldgen/structure_set/villages.json; }
[ -n "$DENSO" ] && { mkdir -p $MUNDO/datapacks/denso/data/codecinis/worldgen/structure_set; echo '{"placement":{"type":"minecraft:random_spread","salt":0,"spacing":1,"separation":0,"frequency":0.004,"frequency_reduction_method":"legacy_type_3","exclusion_zone":{"other_set":"minecraft:villages","chunk_count":12}},"structures":[{"structure":"codecinis:aldea_socavon","weight":1}]}' > $MUNDO/datapacks/denso/data/codecinis/worldgen/structure_set/socavones.json; }
exec 9>/tmp/servidor-chico.lock; flock 9; cp $W/out/jugar.jar $S/mods/jugar.jar;
MEM=1500M ESPERA=${ESPERA:-900} bash /home/claude/hoy/actualizador/taller/juega.sh server $S "" 9>&- & 
cd $W/taller-aldeas; python3 "$@"; pkill -f "gameDir $S" ; sleep 1; wait
