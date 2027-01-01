"""Hornea todo lo de los minerales de la primera etapa: dibujos, modelos, botin, vetas en el mundo, etiquetas, recetas y textos.
python3 tools/objetos/hornea.py   Se puede repetir: siempre deja lo mismo."""
import json,os,re
from dibujos import *
C=R+'data/codecinis/'; A=R+'assets/codecinis/'
def pon(p,o): os.makedirs(os.path.dirname(p),exist_ok=True); open(p,'w',encoding='utf-8').write(json.dumps(o,ensure_ascii=False,indent=1)+'\n')
MIN=['cinisita','vigilita','umbrio','ambar_de_raiz','glosita','lunaria']; PIE=['barra_templada','vidrio_de_vigilia','pano_umbrio','resina_cocida','peon_de_glosita','tinta_de_luna']; COM=['cordel_de_fibra','fieltro','chapa_de_retazo','mesa_de_viaje']
os.makedirs(A+'textures/item',exist_ok=True)
for n in MIN:
    bruto(n).save(A+f'textures/item/{n}.png'); v='veta_de_'+n; veta(n).save(A+f'textures/block/{v}.png')
    pon(A+f'blockstates/{v}.json',{'variants':{'':{'model':'codecinis:block/'+v}}}); pon(A+f'models/block/{v}.json',{'parent':'block/cube_all','textures':{'all':'codecinis:block/'+v}}); pon(A+f'models/item/{v}.json',{'parent':'codecinis:block/'+v})
    pon(C+f'loot_tables/blocks/{v}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:alternatives','children':[{'type':'minecraft:item','name':'codecinis:'+v,'conditions':[{'condition':'minecraft:match_tool','predicate':{'enchantments':[{'enchantment':'minecraft:silk_touch','levels':{'min':1}}]}}]},{'type':'minecraft:item','name':'codecinis:'+n,'functions':[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':1,'max':2}},{'function':'minecraft:apply_bonus','enchantment':'minecraft:fortune','formula':'minecraft:ore_drops'},{'function':'minecraft:explosion_decay'}]}]}]}]})
for n in PIE: pieza(n).save(A+f'textures/item/{n}.png')
for n in COM: comun(n).save(A+f'textures/item/{n}.png')
for n in MIN+PIE+COM: pon(A+f'models/item/{n}.json',{'parent':'item/generated','textures':{'layer0':'codecinis:item/'+n}})
# ---- donde estan. blanco: que reemplaza; ve: cuantas por trozo; y: entre que alturas; en: que biomas. Con a y b entre -20 y 0 se cuenta desde la superficie hacia abajo
def tag(t): return {'predicate_type':'minecraft:tag_match','tag':t}
def blo(b): return {'predicate_type':'minecraft:block_match','block':b}
MU={'cinisita':(5,.0,3,-52,8,'#minecraft:is_overworld',[tag('minecraft:deepslate_ore_replaceables')]),
'vigilita':(4,.0,10,84,220,'#minecraft:is_overworld',[tag('minecraft:stone_ore_replaceables')]),
'umbrio':(4,.6,3,-62,-14,'#minecraft:is_overworld',[tag('minecraft:deepslate_ore_replaceables')]),
'ambar_de_raiz':(7,.0,3,-3,-1,'#codecinis:con_raices',[blo('minecraft:dirt'),blo('minecraft:rooted_dirt'),blo('minecraft:coarse_dirt')]),
'glosita':(6,.0,3,8,72,'#minecraft:is_overworld',[tag('minecraft:stone_ore_replaceables')]),
'lunaria':(4,.0,3,-14,-4,'#codecinis:cielo_abierto',[tag('minecraft:stone_ore_replaceables'),blo('minecraft:sandstone'),blo('minecraft:red_sandstone'),blo('minecraft:terracotta')])}
for n,(tam,aire,ve,a,b,bio,bl) in MU.items():
    v='veta_de_'+n; pon(C+f'worldgen/configured_feature/{v}.json',{'type':'minecraft:ore','config':{'size':tam,'discard_chance_on_air_exposure':aire,'targets':[{'target':t,'state':{'Name':'codecinis:'+v}} for t in bl]}})
    pon(C+f'worldgen/placed_feature/{v}.json',{'feature':'codecinis:'+v,'placement':[{'type':'minecraft:count','count':ve},{'type':'minecraft:in_square'},*(({'type':'minecraft:heightmap','heightmap':'OCEAN_FLOOR_WG'},{'type':'minecraft:random_offset','xz_spread':0,'y_spread':{'type':'minecraft:uniform','value':{'min_inclusive':a,'max_inclusive':b}}}) if b<0 and a>-20 else ({'type':'minecraft:height_range','height':{'type':'minecraft:trapezoid','min_inclusive':{'absolute':a},'max_inclusive':{'absolute':b}}},)),{'type':'minecraft:biome'}]})
    pon(C+f'forge/biome_modifier/{v}.json',{'type':'forge:add_features','biomes':bio,'features':'codecinis:'+v,'step':'underground_ores'})
o=lambda i:{'id':i,'required':False}
pon(C+'tags/worldgen/biome/con_raices.json',{'values':['#minecraft:is_forest','#minecraft:is_jungle','#minecraft:is_taiga',o('#forge:is_swamp')]})
pon(C+'tags/worldgen/biome/cielo_abierto.json',{'values':['#minecraft:is_savanna','#minecraft:is_badlands','#minecraft:is_beach','minecraft:desert','minecraft:plains','minecraft:sunflower_plains','minecraft:snowy_plains','minecraft:ice_spikes','minecraft:meadow','minecraft:snowy_slopes','minecraft:windswept_hills','minecraft:windswept_gravelly_hills']})
# ---- con que se pican
B=R+'data/minecraft/tags/blocks/'; vs=['codecinis:veta_de_'+n for n in MIN]
pon(B+'mineable/pickaxe.json',{'replace':False,'values':['codecinis:percha','codecinis:pila','codecinis:cuenco']+[v for v in vs if 'ambar' not in v]}); pon(B+'mineable/shovel.json',{'replace':False,'values':['codecinis:veta_de_ambar_de_raiz']})
pon(B+'needs_stone_tool.json',{'replace':False,'values':['codecinis:veta_de_'+n for n in('cinisita','vigilita','glosita','lunaria')]}); pon(B+'needs_iron_tool.json',{'replace':False,'values':['codecinis:veta_de_umbrio']}); pon(R+'data/forge/tags/blocks/ores.json',{'replace':False,'values':vs})
# ---- lo que vale por lo mismo: asi las recetas no dependen de un solo material
I=C+'tags/items/'; c=lambda *n:['codecinis:'+x for x in n]; m=lambda *n:['minecraft:'+x for x in n]
ET={'fibra':m('vine','sugar_cane','bamboo','wheat','kelp','hanging_roots','weeping_vines','twisting_vines'),'cuerda':m('string')+c('cordel_de_fibra'),'pano':m('leather')+c('fieltro','pano_umbrio'),'chapa':m('iron_ingot')+c('chapa_de_retazo','barra_templada'),'pepita':m('iron_nugget','gold_nugget'),
'chapa_clara':m('copper_ingot')+c('chapa_de_retazo','barra_templada'),'seña_de_vigilia':m('amethyst_shard')+c('vidrio_de_vigilia','peon_de_glosita'),'seña_de_sombras':m('ink_sac')+c('umbrio','tinta_de_luna'),'seña_de_oficio':['#minecraft:saplings']+c('resina_cocida'),'seña_de_alquimia':m('glass_bottle')+c('tinta_de_luna'),'seña_de_temple':m('polished_deepslate')+c('barra_templada'),'seña_de_corrupcion':m('bone')+c('umbrio'),'seña_de_virtud':['#minecraft:candles']+c('resina_cocida'),'corazon_de_altar':m('copper_block')+c('lunaria')}
ET={k.replace('ñ','n'):v for k,v in ET.items()}
for k,v in ET.items(): pon(I+k+'.json',{'replace':False,'values':v})
# ---- recetas
def ing(x): return {'tag':x[1:]} if x[0]=='#' else {'item':x if ':' in x else 'minecraft:'+x}
def sale(x,n): return {'item':x if ':' in x else 'codecinis:'+x,'count':n} if n>1 else {'item':x if ':' in x else 'codecinis:'+x}
def forma(f,pat,key,que,n=1): pon(C+f'recipes/{f}.json',{'type':'minecraft:crafting_shaped','pattern':pat,'key':{k:ing(v) for k,v in key.items()},'result':sale(que,n)})
def suelta(f,L,que,n=1): pon(C+f'recipes/{f}.json',{'type':'minecraft:crafting_shapeless','ingredients':[ing(x) for x in L],'result':sale(que,n)})
q='codecinis:'
forma('objeto/cordel_de_fibra',['#','#','#'],{'#':'#codecinis:fibra'},'cordel_de_fibra',3); # en columna: en fila taparia el pan y el papel
 suelta('objeto/fieltro',['#minecraft:wool','#minecraft:wool','#codecinis:cuerda'],'fieltro',3)
forma('objeto/chapa_de_retazo',['NN','NC'],{'N':'#codecinis:pepita','C':'copper_ingot'},'chapa_de_retazo',2); forma('objeto/mesa_de_viaje',['PCP'],{'P':'crafting_table','C':'#codecinis:cuerda'} if False else {'P':'#minecraft:planks','C':'#codecinis:cuerda'},'mesa_de_viaje')
suelta('objeto/barra_templada',[q+'cinisita',q+'cinisita','#codecinis:chapa_clara' if False else 'copper_ingot'],'barra_templada',2); suelta('objeto/barra_templada_hierro',[q+'cinisita',q+'cinisita','iron_ingot'],'barra_templada',3)
forma('objeto/vidrio_de_vigilia',[' G ','GVG',' G '],{'G':'glass','V':q+'vigilita'},'vidrio_de_vigilia',4); suelta('objeto/pano_umbrio',[q+'umbrio','#codecinis:pano','#codecinis:pano'],'pano_umbrio',3)
suelta('objeto/resina_cocida',[q+'ambar_de_raiz','bowl','#minecraft:coals'],'resina_cocida',3); forma('objeto/peon_de_glosita',['G','P'],{'G':q+'glosita','P':'#minecraft:stone_crafting_materials'},'peon_de_glosita',2); suelta('objeto/tinta_de_luna',[q+'lunaria','glass_bottle','ink_sac'],'tinta_de_luna',3)
# las armaduras: el cuerpo y la seña aceptan mas de un material
DURA={'vigilia':'chapa','temple':'chapa','corrupcion':'chapa','virtud':'chapa','alquimia':'chapa_clara','sombras':'pano','oficio':'pano'}; PAT={'casco':['XPX','X X'],'peto':['X X','XPX','XXX'],'pantalones':['XPX','X X','X X'],'botas':['X X','XPX']}
for p,d in DURA.items():
    for t,pa in PAT.items():
        f=C+f'recipes/armadura/{t}_de_{p}.json'; j=json.load(open(f)); j['key']={'X':{'tag':'codecinis:'+d},'P':{'tag':'codecinis:sena_de_'+p}}; assert j['pattern']==pa; pon(f,j)
# los instrumentos de las clases en juego: cada una, de lo suyo
CU,PA,CH='#codecinis:cuerda','#codecinis:pano','#codecinis:chapa'
forma('cazador_de_sombras',['HCH',' H ','PPP'],{'H':CU,'C':q+'pano_umbrio','P':'cobblestone'},'cazador_de_sombras'); forma('caballero_de_la_deuda',['IK ','CK ','I  '],{'I':CH,'K':'chain','C':q+'pano_umbrio'},'caballero_de_la_deuda')
forma('guardia_del_sello_vivo',[' P ','PIP',' S '],{'P':q+'vidrio_de_vigilia','I':CH,'S':'stick'},'guardia_del_sello_vivo'); forma('maestro_del_crisol',['I I','CIC','B B'],{'I':CH,'C':q+'barra_templada','B':'brick'},'maestro_del_crisol')
forma('botanico_de_ceniza',['HBH','CKC',' C '],{'H':CU,'B':'#minecraft:saplings','C':PA,'K':q+'resina_cocida'},'botanico_de_ceniza'); forma('boticario_del_alba',[' K ','GFG',' M '],{'K':'chain','G':q+'resina_cocida','F':'glass_bottle','M':'#minecraft:small_flowers'},'boticario_del_alba')
forma('arquitecto_del_sello',[' C ','IHI','I I'],{'C':q+'peon_de_glosita','I':CH,'H':CU},'arquitecto_del_sello')
forma('percha',[' I ','CIC','PPP'],{'I':CH,'C':'chain','P':'polished_deepslate'},'percha'); forma('pila',['IRI','ICI',' P '],{'I':CH,'R':'redstone_block','C':'cauldron','P':'polished_deepslate'},'pila'); forma('mazo',['L','B','L'],{'L':PA,'B':q+'carta_en_blanco'},'mazo')
forma('altar_de_arcanos',['DDD',' C ','DDD'],{'D':'polished_deepslate','C':'#codecinis:corazon_de_altar'},'altar_de_arcanos'); forma('objeto/cartas_con_tinta_de_luna',['PPP','PIP','PPP'],{'P':'paper','I':q+'tinta_de_luna'},'carta_en_blanco',16)
# ---- textos
ES={'cinisita':('Cinisita','Mineral. Arde por dentro. Está en la piedra honda; se saca con pico de piedra.'),'vigilita':('Vigilita','Mineral. Deja a la vista lo que se esconde. Está en las cumbres y en lo alto de los cerros.'),'umbrio':('Umbrío','Mineral. Guarda lo oscuro. Está en lo más hondo, casi siempre encerrado en piedra; pide pico de hierro.'),'ambar_de_raiz':('Ámbar de Raíz','Mineral. Savia vieja que se hizo piedra. Está en la tierra, bajo los bosques; se saca con pala.'),'glosita':('Glosita','Mineral. Piedra en hojas, como un libro. Está a media altura, en la piedra común.'),'lunaria':('Lunaria','Mineral. Cambia de fuerza con la luna. Está cerca de la superficie, donde el cielo se ve entero: llanos, desiertos, playas y sabanas.'),
'barra_templada':('Barra templada','Cinisita con cobre o hierro. Sirve donde se pide una chapa. Es el material del Maestro del Crisol.'),'vidrio_de_vigilia':('Vidrio de vigilia','Vidrio con una veta de vigilita. Es el material del Guardia del Sello Vivo.'),'pano_umbrio':('Paño umbrío','Tela teñida con umbrío. Sirve donde se pide cuero. Es el material del Cazador de Sombras y del Caballero de la Deuda.'),'resina_cocida':('Resina cocida','Ámbar de Raíz derretido en un cuenco. Es el material del Botánico de Ceniza y del Boticario del Alba.'),'peon_de_glosita':('Peón de glosita','Una pieza tallada para quien piensa la jugada antes de moverse. Es el material del Canciller del Velo.'),'tinta_de_luna':('Tinta de luna','Lunaria molida en tinta. Con ella salen dieciséis cartas en blanco en vez de ocho.'),
'cordel_de_fibra':('Cordel de fibra','Con tres fibras cualquiera: enredadera, caña, bambú, trigo, algas o raíces. Sirve donde se pide hilo.'),'fieltro':('Fieltro','Lana apretada. Sirve donde se pide cuero.'),'chapa_de_retazo':('Chapa de retazo','Tres pepitas y un lingote de cobre. Sirve donde se pide hierro o cobre.'),'mesa_de_viaje':('Mesa de viaje','Se usa en la mano: abre una mesa de trabajo donde estés.')}
EN={'cinisita':('Cinisite','Ore. It burns inside. Found in deep stone; needs a stone pickaxe.'),'vigilita':('Vigilite','Ore. It shows what hides. Found on peaks and high hills.'),'umbrio':('Umbrite','Ore. It keeps the dark. Found at the very bottom, mostly sealed in stone; needs an iron pickaxe.'),'ambar_de_raiz':('Root Amber','Ore. Old sap turned to stone. Found in the dirt under forests; dig it with a shovel.'),'glosita':('Glossite','Ore. Stone in leaves, like a book. Found halfway down, in common stone.'),'lunaria':('Lunarite','Ore. Its strength follows the moon. Found near the surface under open sky: plains, deserts, beaches and savannas.'),
'barra_templada':('Tempered Bar','Cinisite with copper or iron. Works as a plate. The material of the Crucible Master.'),'vidrio_de_vigilia':('Vigil Glass','Glass with a vein of vigilite. The material of the Guard of the Living Seal.'),'pano_umbrio':('Umbral Cloth','Cloth dyed with umbrite. Works as leather. The material of the Shadow Hunter and the Knight of Debt.'),'resina_cocida':('Cooked Resin','Root Amber melted in a bowl. The material of the Ash Botanist and the Dawn Apothecary.'),'peon_de_glosita':('Glossite Pawn','A piece carved for those who think before they move. The material of the Chancellor of the Veil.'),'tinta_de_luna':('Moon Ink','Lunarite ground into ink. It makes sixteen blank cards instead of eight.'),
'cordel_de_fibra':('Fiber Cord','Any three fibers: vines, cane, bamboo, wheat, kelp or roots. Works as string.'),'fieltro':('Felt','Pressed wool. Works as leather.'),'chapa_de_retazo':('Patched Plate','Three nuggets and a copper ingot. Works as iron or copper.'),'mesa_de_viaje':('Travel Table','Use it in your hand: it opens a crafting table wherever you are.')}
for f,D,vt in(('es_es',ES,'Veta de %s'),('en_us',EN,'%s Ore')):
    p=A+f'lang/{f}.json'; s=open(p,encoding='utf-8').read(); ya=json.loads(s); N={}
    for k,(n,d) in D.items():
        if k in MIN: n=ES[k][0]
        N['item.codecinis.'+k]=n; N['codecinis.jei.'+k]=d
        if k in MIN: N['block.codecinis.veta_de_'+k]=vt%n
    N['codecinis.objeto.pide']='Para fabricar' if f=='es_es' else 'For crafting'
    for k,v in N.items():
        if k in ya: s=re.sub(r'("%s": )"(?:[^"\\]|\\.)*"'%re.escape(k),lambda m:m.group(1)+json.dumps(v,ensure_ascii=False),s)
    nu=[f'  {json.dumps(k)}: {json.dumps(v,ensure_ascii=False)}' for k,v in N.items() if k not in ya]
    if nu: s=s.rstrip(); assert s.endswith('}'); s=s[:-1].rstrip()+',\n'+',\n'.join(nu)+'\n}'
    json.loads(s); open(p,'w',encoding='utf-8').write(s)
