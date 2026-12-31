"""Todo lo que la clase 45 necesita fuera del codigo: instrumento, libro, lapida, barras, camino, oficio, tablas y textos. Los textos son provisorios."""
import os,json,random,colorsys,collections
from PIL import Image
A=os.path.dirname(os.path.abspath(__file__)); R=A+'/../../src/main/resources/'; C=R+'assets/codecinis/'; D=R+'data/codecinis/'; N='tarotista'; S='destilador_sombrio'
def lee(p): return json.load(open(p,encoding='utf-8'),object_pairs_hook=collections.OrderedDict)
def pon(p,o,i=1): os.makedirs(os.path.dirname(p),exist_ok=True); open(p,'w',encoding='utf-8').write(json.dumps(o,ensure_ascii=False,indent=i)+'\n')
rgb=lambda s:tuple(int(s[i:i+2],16) for i in(0,2,4))
# ---- la textura del instrumento: ocho tonos de 8 por 8
T=[('1d2850','141b3c'),('c89a3c','a87a2c'),('fff0cc','e6d2a4'),('8ab4f0','5f8ad0'),('fff6cc','ecc964'),('33467f','2a3a6e'),('5a3a24','432516'),('c9372e','9a241e')]; r=random.Random(45); im=Image.new('RGBA',(32,32))
for k,(a,b) in enumerate(T):
    for y in range(8):
        for x in range(8): im.putpixel((k%4*8+x,k//4*8+y),rgb(a if r.random()<.72 else b)+(255,))
im.save(C+'textures/item/tarotista.png')
NOCHE,ORO,PAPEL,AZUL,LUZ,CIELO,CUERO,ROJO=range(8)
def caja(a,b,m,giro=None):
    u,v=m%4*4,m//4*4; e={'from':a,'to':b}; 
    if giro: e['rotation']=giro
    d=[abs(b[i]-a[i]) for i in range(3)]; f={}
    for n,(w,h) in {'north':(d[0],d[1]),'south':(d[0],d[1]),'east':(d[2],d[1]),'west':(d[2],d[1]),'up':(d[0],d[2]),'down':(d[0],d[2])}.items(): f[n]={'uv':[u,v,u+max(.5,min(4,round(w)/2)),v+max(.5,min(4,round(h)/2))],'texture':'#0'}
    e['faces']=f; return e
def naipe(ang,z,dib):
    """Una carta parada, girada desde abajo. El dibujo va en pixeles sueltos."""
    g={'origin':[8,3,8],'axis':'z','angle':ang} if ang else None; l=[caja([5.2,4,z],[10.8,13,z+.35],PAPEL,g),caja([6,4.8,z-.08],[10,12.2,z+.1],CIELO,g),caja([6,4.8,z+.3],[10,12.2,z+.45],NOCHE,g),caja([7.3,7.6,z+.4],[8.7,9.4,z+.55],ORO,g)]
    for x,y,w,h,m in dib: l.append(caja([6+x*.5,4.8+y*.528,z-.22],[6+(x+w)*.5,4.8+(y+h)*.528,z],m,g))
    return l
LUNA=[(3,9,3,1,ORO),(2,8,2,1,ORO),(1,5,2,3,ORO),(2,4,2,1,ORO),(3,3,3,1,ORO),(5,6,1,1,LUZ),(1,1,1,1,AZUL),(6,1,1,1,AZUL),(6,12,1,1,AZUL)]
SOL=[(3,5,2,4,ORO),(2,6,4,2,ORO),(3,6,2,2,LUZ),(3,11,2,1,ORO),(3,2,2,1,ORO),(0,6,1,2,ORO),(7,6,1,2,ORO)]
EST=[(1,2,1,1,LUZ),(3,5,1,1,LUZ),(6,4,1,1,LUZ),(5,9,1,1,LUZ),(2,11,1,1,LUZ),(2,3,1,1,ORO),(4,5,2,1,ORO),(6,6,1,2,ORO),(3,10,2,1,ORO)]
VER={'gui_light':'side','textures':{'0':'codecinis:item/tarotista','particle':'codecinis:item/tarotista'}}
MANO={'thirdperson_righthand':{'rotation':[70,180,0],'translation':[0,3,.5],'scale':[.62]*3},'firstperson_righthand':{'rotation':[4,190,0],'translation':[-1,2.6,-1],'scale':[.5]*3},'ground':{'translation':[0,3,0],'scale':[.5]*3},'fixed':{'rotation':[0,0,0],'scale':[.8]*3},'gui':{'rotation':[12,200,0],'translation':[0,-.6,0],'scale':[1.12]*3}}
MANO['thirdperson_lefthand']=MANO['thirdperson_righthand']; MANO['firstperson_lefthand']=MANO['firstperson_righthand']
mazo=[caja([4.6,1,6.2],[11.4,4.2,10.2],CUERO),caja([4.4,1.6,6],[11.6,2.2,10.4],ORO),caja([5,4.1,6.8],[11,4.7,9.6],PAPEL),caja([7.2,1.4,5.8],[8.8,3.4,6.1],ORO),caja([7.6,2,5.65],[8.4,2.8,6],AZUL)]
for k in(1,2,3):
    e=list(mazo)+naipe(22.5,8.4,SOL)+naipe(-22.5,7.9,EST)+naipe(0,7.3,LUNA)
    if k>1: e+=[caja([4.1,3.6,5.8],[4.9,4.4,10.6],LUZ),caja([11.1,3.6,5.8],[11.9,4.4,10.6],LUZ)]+naipe(-45,8.9,SOL)
    if k>2: e+=naipe(45,9.3,EST)+[caja([7.5,13.4,7.2],[8.5,14.4,7.8],LUZ),caja([6.9,13.7,7.3],[9.1,14.1,7.7],ORO),caja([7.8,12.9,7.3],[8.2,14.9,7.7],ORO)]
    m=dict(VER,elements=e,display=MANO)
    if k==1: m['overrides']=[{'predicate':{'codecinis:aspecto':.5},'model':'codecinis:item/tarotista_2'},{'predicate':{'codecinis:aspecto':1.0},'model':'codecinis:item/tarotista_3'}]
    pon(C+f'models/item/tarotista{"" if k==1 else "_"+str(k)}.json',m,None)
# ---- el libro que se ve en el mundo
b=lee(C+f'libros/{S}.json'); b.update(nombre='Libro del Tarotista',orden=45,clase=45); m=b['materiales']; liso=lambda a,c:{'colores':[a],'patron':'liso','encendido':[c]}
b['materiales']=collections.OrderedDict(c0={'colores':['#1D2850','#18224A','#26335F','#141B3C']},c1={'colores':['#C89A3C','#B98B32','#D6AA4C','#A87A2C']},c2={'colores':['#141B3C','#10162F','#1B2550','#0C1024']},c3={'colores':['#2A3A6E','#24325F','#34467E','#1D2850']},c4=liso('#FFF6CC','#FFFFFF'),c5=liso('#8AB4F0','#C8DCFF'),lomo_c={'colores':['#18224A','#141B3C','#1D2850','#10162F']},costilla_c={'colores':['#C89A3C','#A87A2C','#D6AA4C']},esquina_c={'colores':['#C89A3C','#A87A2C','#D6AA4C']},**{k:m[k] for k in('pagina','mancha','tinta') if k in m}); b['leyenda']={'A':'c0','B':'c1','C':'c2','D':'c3'}
b['portada']=['B'+'A'*14+'B']+['A'*16]+['AADDDDDDDDDDDDAA']+['AADCCCCCCCCCCDAA']*14+['AADDDDDDDDDDDDAA']+['A'*16]+['B'+'A'*14+'B']
q=[]; k=lambda x,z,w,d,mat,alto=.5,luz=False: q.append(dict({'de':[x,.25,z],'a':[x+w,alto,z+d],'mat':mat},**({'brillo':'fijo'} if luz else {})))
for x,z,w,d in((6.6,4.6,3,.8),(5.6,5.2,2,.9),(5,6,1.4,2.4),(5.6,8.2,2,.9),(6.6,8.8,3.4,.8),(9.4,8.2,1,.7)): k(x,z,w,d,'c1',.75)
for x,z in((9,6.6),(4.4,12),(7,13.4),(9.6,11.8),(11.6,14),(8.6,16.2)): k(x-.4,z-.4,.8,.8,'c4',.8,True)
P=[(4.4,12),(7,13.4),(9.6,11.8),(11.6,14),(8.6,16.2)]
for a,c in zip(P,P[1:]):
    for i in range(1,6): k(a[0]+(c[0]-a[0])*i/6-.15,a[1]+(c[1]-a[1])*i/6-.15,.3,.3,'c1',.42)
for x,z in((3.8,3.8),(12,4.6),(11.4,8.4),(3.9,15.6),(12.2,17)): k(x,z,.4,.4,'c5',.5,True)
b['piezas']=[{'nombre':'cielo','en':'frente_tapa','pivote':[8,0,10],'cajas':q}]; pon(C+'libros/tarotista.json',b)
# ---- la lapida: una carta de piedra con su luna
def pie(n,a,c,t): return {'name':n,'from':a,'to':c,'faces':{x:{'texture':'#'+t} for x in('north','south','west','east','up','down')}}
pon(C+'models/block/tumba/tarotista.json',{'credit':'Code Cinis','ambientocclusion':True,'render_type':'minecraft:solid','textures':{'0':'minecraft:block/deepslate_tiles','1':'minecraft:block/lapis_block','2':'minecraft:block/polished_deepslate','3':'minecraft:block/gold_block','4':'minecraft:block/quartz_block_side','6':'codecinis:block/tumba/placa','7':'codecinis:block/tumba/gema','particle':'minecraft:block/deepslate_tiles'},'elements':[pie('base',[0,0,0],[16,2,16],'0'),pie('carta',[3,2,3.5],[13,16,6],'4'),pie('noche',[3.8,6.6,5.6],[12.2,15.2,6.4],'1'),pie('l1',[7,13,6],[10,14,7],'3'),pie('l2',[6,12,6],[8,13,7],'3'),pie('l3',[5.4,9.6,6],[7,12,7],'3'),pie('l4',[6,8.6,6],[8,9.6,7],'3'),pie('l5',[7,7.6,6],[10.4,8.6,7],'3'),pie('estrella',[9.4,10.4,6],[10.4,11.4,6.9],'3'),pie('placa',[1.5,2,8],[14.5,5.85,9],'6'),pie('naipe',[9,2,10.4],[14,2.3,14.4],'4'),pie('naipe2',[3,2,11],[7,2.3,14.6],'1')]},None)
# ---- las barras de brasa y de experiencia: las mismas formas, de noche y oro
def tine(f,g):
    i=Image.open(C+f'textures/gui/{f}/{S}.png').convert('RGBA'); p=i.load()
    for y in range(i.height):
        for x in range(i.width):
            a=p[x,y]
            if a[3]: p[x,y]=g(*a)
    i.save(C+f'textures/gui/{f}/{N}.png')
def cielo(r,g,b,a):
    h,l,s=colorsys.rgb_to_hls(r/255,g/255,b/255)
    if s<.12 or l<.06: return r,g,b,a
    if l>.72: h,s=.13,.85
    elif l>.5 and .7<h<.95: h,s=.6,.75
    else: h,s=.625,min(.55,s)
    c=colorsys.hls_to_rgb(h,l,s); return tuple(round(v*255) for v in c)+(a,)
tine('barra',cielo); tine('experiencia',cielo)
def tabla(p,donde,k,v,i=1): j=lee(p); (j if not donde else j[donde])[k]=v; pon(p,j,i)
tabla(C+'barras.json','clases',N,{'nombre':'Tarotista','dibujo':N,'pilares':['sombras','alquimia'],'lomo':'apilar','rango':None,'adorno':None,'mala_senda':None})
tabla(C+'experiencia.json','clases',N,{'nombre':'Tarotista','dibujo':N,'datos':N,'clase_anterior':None,'deidad':None,'mala_senda':None}); open(C+'experiencia/tarotista.txt','w').write('# Tarotista: estrellas que se unen\nid tarotista\nmaterial experiencia gas color=1d2850,3f5696,8ab4f0,fff6cc\ngesto apaga\nnumero ecc964\n')
tabla(C+'tumbas.json','tumbas',N,{'modelo':'codecinis:block/tumba/tarotista','placa':{'x':8.0,'y':4.25,'z':9,'ancho':12.0},'pilares':['sombras','alquimia']})
tabla(C+'interfaz.json','clases','45','n45',2); j=lee(C+'interfaz.json'); j['menu']=sorted(set(j['menu'])|{45}); pon(C+'interfaz.json',j,2)
j=lee(C+'interfaz/n24.json'); j.update(granos=['141b3c','2a3a6e','c89a3c','fff6cc','8ab4f0'],luz='2a3a6e',aprieta='0c1024'); j['adorno']=[['7a482c','c89a3c','a87a2c','6b4a1c','0a0c18'],['5f3620','141b3c','141b3c','fff6cc','141b3c'],['7a482c','141b3c','c89a3c','141b3c','8ab4f0'],['5f3620','1d2850','fff6cc','1d2850','1d2850'],['7a482c','1d2850','1d2850','c89a3c','1d2850'],['452616','e9d5b2','f6e8cd','e9d5b2','d8bf98']]; pon(C+'interfaz/n45.json',j,None)
tabla(C+'armadura/vetas.json',None,'45',{'dib':lee(C+'armadura/vetas.json')['24']['dib'],'a':'8AB4F0','b':'FFF6CC','brilla':True})
# ---- el camino, el oficio y los numeros
pon(D+'caminos/tarotista.json',{'clase':45,'dificultad':1,'pilares':['sombras','alquimia'],'habitos':['NOCHE','ESTUDIO','BUSCA'],'eje':lee(D+f'caminos/{S}.json')['eje'],'oferta':'Miras para arriba antes de decidir. Yo también. Hagamos algo con eso.','frase':'El cielo no manda. Propone.','objeto':'Las Tres a la Vista','lugar':'Un claro desde donde se vea todo el cielo','vivencia':{'hecho':'VENCE','veces':3,'dias':2,'cuando':['noche','a_cielo_abierto']},'gesto':{'nombre':'gesto','pasos':[{'gesto':'TOCA','que':'#minecraft:candles','veces':3,'dice':'Toca tres velas: son tres estrellas'},{'gesto':'ESPERA','ticks':80,'margen':24,'dice':'Mira cómo se acomodan'},{'gesto':'MANTEN','ticks':24,'dice':'Únelas'}],'sale':'instrumento','lejos':12,'dura':120},'primerActo':{'hecho':'VENCE','veces':1,'cuando':['noche','lejos']},'otra':{'hecho':'PERDONA','veces':1,'cuando':['noche']},'eco':{'dice':'De noche, bajo el cielo abierto, corres un poco más.','hecho':'CORRE','cuando':['noche','a_cielo_abierto'],'efecto':'rapidez','cuanto':1,'descanso':600},'despide':'Guardaré las cartas boca abajo. Por si vuelves.','recibe':'Corta el mazo. No importa dónde: importa que seas tú.'},2)
tabla(D+'caminos_guia.json',None,N,{'clase':45,'nota':'Lee el cielo y pelea de lejos.','vive':'De noche y bajo el cielo, vence a 3 enemigos, en 2 días.','acto':'De noche, vence a un enemigo desde lejos.','otra':'De noche, deja ir a un enemigo que ya habías herido.','a':'Une tres estrellas y cierra una figura','b':'Vence a uno con una carta'})
pon(D+'oficios/tarotista.json',{'recetas':[{'nombre':'pinta','pasos':[{'gesto':'PON','que':'minecraft:paper','cuantos':3,'dice':'Pon el papel'},{'gesto':'PON','que':'codecinis:tinta_de_luna','dice':'Ahora la tinta de luna'},{'gesto':'MANTEN','ticks':32,'margen':9,'dice':'Dibuja: mantén y suelta cuando brille'}],'sale':'codecinis:carta_en_blanco','cuantos':12,'raroDeCada100':8,'raro':'codecinis:tinta_de_luna'},{'nombre':'muele','pasos':[{'gesto':'PON','que':'codecinis:lunaria','dice':'Pon la lunaria'},{'gesto':'TOCA','veces':3,'dice':'Muélela: tres toques'}],'sale':'codecinis:tinta_de_luna','cuantos':2}]})
j=lee(D+'niveles.json'); n=collections.OrderedDict(j['clases']['botanico_de_ceniza']); j['clases'][N]=n; pon(D+'niveles.json',j)
j=lee(D+'vivas_numeros.json'); j[N]={'golpe':4.0,'cada':14,'especial':8.0,'descansa':100,'derecha':120,'invierte':100,'presta':60,'tirada':400}; pon(D+'vivas_numeros.json',j)
tabla(D+'objetos/lista.json','instrumentos',N,45); j=lee(D+'objetos/lista.json'); j['encaje'][N]=[0,0,0,.8]; pon(D+'objetos/lista.json',j)
pon(D+'recipes/tarotista.json',{'type':'minecraft:crafting_shaped','category':'equipment','pattern':[' L ','CTC',' H '],'key':{'L':{'item':'codecinis:lunaria'},'C':{'item':'codecinis:carta_en_blanco'},'T':{'item':'codecinis:tinta_de_luna'},'H':{'item':'minecraft:leather'}},'result':{'item':'codecinis:tarotista'}})
j=json.loads(json.dumps(lee(D+f'advancements/recipes/{S}.json')).replace(S,N).replace('minecraft:fermented_spider_eye','codecinis:lunaria')); pon(D+'advancements/recipes/tarotista.json',j)
for i,(k,p,mar,co) in enumerate((('tres_a_la_vez','sombras','lejos',12),('estrella_que_guia','alquimia','lejos',6))): pon(D+f'pages/{k}.json',{'id':'codecinis:'+k,'index':890+i,'type':'conjuro','pillar':p,'margin':mar,'cost':co,'effect':'codecinis:'+k,'sources':[{'from':'la_clase','mark':'ceniza'}]},2)
j=lee(D+'armadura.json'); j['45']='noche|yo:speed:0:5 cerca:glowing:0:6'; pon(D+'armadura.json',j); tabla(D+'traje.json',None,'45','minecraft:amethyst_shard')
raw=open(D+'carga.json').read(); j=json.loads(raw,object_pairs_hook=collections.OrderedDict); q=json.loads(json.dumps(j['24'])); q.update(costo='',ventaja='aviso',gana='ANOCHECE;;1',reabre='QUIETO;;1',suena='tela',cajas=[[3.8,3.4,.4,4,6.4,4,'1d2850'],[3.6,8.6,.2,4.4,1.4,4.4,'141b3c'],[4.8,5.2,-.2,2,2,.6,'c89a3c'],[5.4,5.8,-.4,.8,.8,.6,'fff6cc'],[3.6,6,.2,4.4,.6,4.4,'a87a2c']]); j['45']=q; open(D+'carga.json','w').write(json.dumps(j,ensure_ascii=False,separators=(',',':')))
# ---- sonidos: suenan los del juego, cristal y papel
raw=open(D+'sonidos.json',encoding='utf-8').read(); s=json.loads(raw,object_pairs_hook=collections.OrderedDict); son={'brasa':[.03,['minecraft:block.candle.extinguish',.6,.8,0]],'cambia':[.03,['minecraft:block.amethyst_block.chime',.5,1.3,0]],'especial':[.05,['minecraft:block.amethyst_block.chime',.8,.7,0],['minecraft:block.amethyst_cluster.break',.6,.9,9]],'espera':[.03,['minecraft:item.book.page_turn',.5,.7,0]],'golpe':[.07,['minecraft:item.book.page_turn',.8,1.6,0],['minecraft:block.amethyst_block.hit',.4,1.4,1]],'l2':[.05,['minecraft:block.enchantment_table.use',.5,1.3,0]],'objeto':[.03,['minecraft:item.book.put',.6,.9,0]],'oficio':[.07,['minecraft:ui.cartography_table.take_result',.7,1.1,0]],'pide':[.03,['minecraft:block.amethyst_block.chime',.6,.6,0]],'termina':[.02,['minecraft:block.amethyst_cluster.place',.9,1,0],['minecraft:block.amethyst_block.chime',.7,1.2,4]]}
fuera=[l for l in raw.rstrip().split('\n') if '"clase.tarotista.' not in l]; i=next(k for k,l in enumerate(fuera) if l.startswith('"clase.destilador_sombrio.brasa"')); fuera[i:i]=['"clase.tarotista.%s": %s,'%(k,json.dumps(v)) for k,v in son.items()]; t='\n'.join(fuera)+'\n'; json.loads(t); open(D+'sonidos.json','w',encoding='utf-8').write(t)
# ---- las tablas por numero
def fila(f,l):
    p=C+'dos_libros/'+f; t=[x for x in open(p,encoding='utf-8').read().rstrip('\n').split('\n') if not x.startswith('45|')]; k=max(i for i,x in enumerate(t) if x[:3] in('24|','43|','42|','41|') or x[:2].isdigit() and '|' in x[:3]); t.insert(k+1,l); open(p,'w',encoding='utf-8').write('\n'.join(t)+'\n')
fila('viajes.txt','45|salto|Clava una carta y la deja como marca|Va de una estrella a la siguiente|Un cielo dibujado, con una estrella por lugar')
fila('portadores.txt','45|1|8|llano,noche/loma,noche/montana,noche|1.02|CIRCULO:13:3.2:34:6:220:lento=30+debil=40|Figura cerrada|Sal del dibujo antes de que se cierre.|De noche, en llanos, lomas y montañas.|Clava sus cartas alrededor tuyo y después las une. No te quedes en el centro.')

# ---- los textos, en los dos idiomas a la vez
V='codecinis.viva.tarotista.'; X=[
('item.codecinis.tarotista','Baraja del Cielo','Deck of the Sky'),
(V+'golpe.hace','Lanza una carta. Donde cae, queda como estrella','Throws a card. Where it lands, it stays as a star'),(V+'golpe.falta','Aquí no hay dónde clavarla','Nowhere to pin it here'),
(V+'especial.hace','Une las estrellas: 3, 4 o 5','Joins the stars: 3, 4 or 5'),(V+'especial.falta','Faltan estrellas: hacen falta tres','Not enough stars: three are needed'),
(V+'oficio.hace','Pinta cartas o muele lunaria','Paints cards or grinds lunaria'),(V+'oficio.falta','Mesa de cartografía o atril','Cartography table or lectern'),
(V+'l2_enemigo.hace','Le da vuelta lo que más lo ayuda','Turns over what helps it most'),(V+'l2_enemigo.falta','Descansa un momento','Rest a moment'),
(V+'l2_aliado.hace','Le presta tu primera carta, derecha','Lends your first card, upright'),(V+'l2_aliado.falta','Descansa un momento','Rest a moment'),
(V+'l2_bloque.hace','','',),(V+'l2_bloque.falta','Mira al aire o a alguien','Look at the air or at someone'),
(V+'l2_aire.hace','La tirada: antes, ahora y después','The spread: before, now and after'),(V+'l2_aire.falta','Todavía no: deja reposar el mazo','Not yet: let the deck rest'),
(V+'cambia.hace','Cambia de casa: luna, sol o estrellas','Changes house: moon, sun or stars'),(V+'cambia.falta','Ahora no','Not now'),
(V+'ordena.hace','Mira qué se viene en el cielo','Looks at what is coming in the sky'),(V+'ordena.falta','Aquí no se ve el cielo','The sky is not visible here'),
(V+'casa','Casa de %1$s. Hoy pesa %2$s','House of %1$s. Today it weighs %2$s'),(V+'casa.luna','la luna','the moon'),(V+'casa.sol','el sol','the sun'),(V+'casa.estrellas','las estrellas','the stars'),
(V+'pesa.0','poco','little'),(V+'pesa.1','lo justo','just enough'),(V+'pesa.2','mucho','a lot'),(V+'manda','Ahora manda %s','Now %s rules'),
(V+'falta.suelo','Aquí no hay dónde clavarla','Nowhere to pin it here'),(V+'falta.estrellas','Te faltan %s estrellas','You need %s more stars'),(V+'falta.espera','Descansa un momento','Rest a moment'),(V+'falta.tirada','El mazo reposa: %s segundos','The deck rests: %s seconds'),(V+'falta.cielo','Desde aquí no se ve el cielo','You cannot see the sky from here'),
(V+'figura.lanza','La Lanza, de %s','The Spear, of %s'),(V+'figura.casa','La Casa, de %s','The House, of %s'),(V+'figura.corona','La Corona, de %s','The Crown, of %s'),
(V+'invierte','%s, al revés','%s, reversed'),(V+'invierte.apagado','Se le olvidó estallar','It forgot to burst'),(V+'invierte.otro','Ahora su enemigo es otro','Now its enemy is someone else'),(V+'invierte.fuerza','Su fuerza, al revés','Its strength, reversed'),
(V+'presta','Le prestaste %s','You lent %s'),(V+'guia','Tu cama está a %s bloques','Your bed is %s blocks away'),(V+'guia.no','Desde aquí ninguna estrella la conoce','From here no star knows the way'),
(V+'carta.marea','La Marea','The Tide'),(V+'carta.velo','El Velo','The Veil'),(V+'carta.pozo','El Pozo','The Well'),(V+'carta.ascua','El Ascua','The Ember'),(V+'carta.mediodia','El Mediodía','High Noon'),(V+'carta.espejo','El Espejo','The Mirror'),(V+'carta.rueda','La Rueda','The Wheel'),(V+'carta.puente','El Puente','The Bridge'),(V+'carta.semilla','La Semilla','The Seed'),
(V+'hace.marea','Empuja. Derecha: corres más','Pushes. Upright: you run faster'),(V+'hace.velo','Ciega. Derecha: no te ven','Blinds. Upright: unseen'),(V+'hace.pozo','Hunde. Derecha: resistes','Sinks. Upright: you resist'),(V+'hace.ascua','Quema. Derecha: no te quemas','Burns. Upright: you do not burn'),(V+'hace.mediodia','Pega más. Derecha: tú pegas más','Hits harder. Upright: you hit harder'),(V+'hace.espejo','Debilita. Derecha: te cubre','Weakens. Upright: covers you'),(V+'hace.rueda','Pega de una a tres veces. Derecha: suerte','Hits one to three times. Upright: luck'),(V+'hace.puente','Salta a otro. Derecha: saltas más','Leaps to another. Upright: you jump higher'),(V+'hace.semilla','Envenena. Derecha: sana','Poisons. Upright: heals'),
(V+'tirada.0','Antes','Before'),(V+'tirada.1','Ahora','Now'),(V+'tirada.2','Después','After'),
(V+'pregunta.0','¿Qué estás cuidando?','What are you looking after?'),(V+'pregunta.1','¿Qué puedes soltar?','What can you let go?'),(V+'pregunta.2','¿A quién le pedirías ayuda?','Who would you ask for help?'),(V+'pregunta.3','¿Qué harías si no hubiera apuro?','What would you do without the rush?'),(V+'pregunta.4','¿Qué ya sabes y no has dicho?','What do you already know and have not said?'),(V+'pregunta.5','¿Por dónde no has mirado?','Where have you not looked?'),
(V+'cielo.nada','El cielo está quieto. Manda %s','The sky is still. %s rules'),(V+'cielo.ya','Ya empezó: %1$s y %2$s','It has begun: %1$s and %2$s'),(V+'cielo.0','Quizás, algún día: %1$s y %2$s','Perhaps, someday: %1$s and %2$s'),(V+'cielo.1','Puede ser pronto: %1$s y %2$s','It could be soon: %1$s and %2$s'),(V+'cielo.2','Está cerca: %1$s y %2$s','It is close: %1$s and %2$s'),
('codecinis.page.tres_a_la_vez','Tres a la vez','Three at Once'),('codecinis.page.tres_a_la_vez.text','Lanzas de una vez las tres cartas que tienes a la vista.','You throw the three cards in sight all at once.'),('codecinis.page.tres_a_la_vez.facing','',''),('codecinis.page.tres_a_la_vez.hace','Lanza tus tres cartas a los más cercanos','Throws your three cards at the nearest'),('codecinis.page.tres_a_la_vez.falta','Ningún enemigo cerca','No enemy nearby'),
('codecinis.page.estrella_que_guia','Estrella que guía','Guiding Star'),('codecinis.page.estrella_que_guia.text','Una hilera de estrellas apunta hacia donde duermes.','A row of stars points to where you sleep.'),('codecinis.page.estrella_que_guia.facing','',''),('codecinis.page.estrella_que_guia.hace','Muestra hacia dónde queda tu cama','Shows which way your bed lies'),('codecinis.page.estrella_que_guia.falta','Ahora no','Not now'),
('codecinis.camino.nota.45','Lee el cielo y pelea de lejos.','Reads the sky and fights from afar.'),('codecinis.armadura.hace.45','de noche te da rapidez, y los enemigos cercanos quedan a la vista','at night it gives you speed, and nearby enemies stay in sight'),
('codecinis.brebaje.clase.45',None,'24'),('codecinis.formas.via.45',None,'24'),
('codecinis.carga.nombre.45','El estuche de las cartas','The Card Case'),('codecinis.carga.abre.45','Cortas el mazo.','You cut the deck.'),('codecinis.carga.costo.45','','' ),('codecinis.carga.ventaja.45',None,'0'),('codecinis.carga.gana.45','Pasa un atardecer con él.','Spend a nightfall with it.'),('codecinis.carga.reabre.45',None,'24'),
('codecinis.portador.golpe.clase.45','Figura cerrada','Closed Figure'),('codecinis.portador.golpe.clase.45.que','Sal del dibujo antes de que se cierre.','Leave the drawing before it closes.'),('codecinis.portador.donde.45','De noche, en llanos, lomas y montañas.','At night, on plains, hills and mountains.'),('codecinis.portador.como.45','Clava sus cartas alrededor tuyo y después las une. No te quedes en el centro.','Pins cards around you and then joins them. Do not stay in the middle.')]
for L,k in(('es_es',1),('en_us',2)):
    p=C+f'lang/{L}.json'; j=lee(p)
    for x in X:
        if x[1] is None:
            o=x[0][:-2]+x[2]
            if o in j: j[x[0]]=j[o]
        else: j[x[0]]=x[k]
    pon(p,j,2)
pon(C+'viva/textos/tarotista.json',collections.OrderedDict((x[0],x[1]) for x in X if x[1] is not None and (x[0].startswith(V) or '.page.' in x[0])),2)
# ---- las nueve cartas y su dorso: 16 por 24 cada una, dibujos propios
F={'marea':["..........","....zz....","..zz..z...",".z....z.z.","....zz..zz","..zz..zz..",".z......z.","zzzzzzzzzz","mzzmmzzmmz","mmmmmmmmmm"],
'velo':["....aa....","...a..a...","..a....a..",".bbbbbbbb.",".b.b.b.bb.",".bb.b.b.b.",".b.b.b.bb.",".bb.b.b.b.","..b.bb.b..","...b..b..."],
'pozo':["..dddddd..",".dbbbbbbd.","dbkkkkkkbd","dbkkkkkkbd","dbkkzkkkbd","dbkkkkkkbd",".dbbbbbbd.",".dcdcdcdc.",".cdcdcdcd.","..dddddd.."],
'ascua':[".....r....","....rr....","...rcr..r.","..rccrr.r.","..rcbccrr.",".rccbbccr.",".rcbabbcr.",".rcbaabcr.","..rcbbcr..","...rrrr..."],
'mediodia':["....b.....",".b..b..b..","..b...b...","...ccc....","bb.cac.bb.","...ccc....","..b...b...",".b..b..b..","....b.....","dddddddddd"],
'espejo':["...bbbb...","..bzzzab..",".bzzzaazb.",".bzzaazzb.",".bzaazzzb.","..baazzb..","...bbbb...","....cc....","....cc....","...cccc..."],
'rueda':["...bbbb...",".bb.b..bb.",".b..b...b.","b...b....b","bbbbabbbbb","b....b...b",".b...b..b.",".bb..b.bb.","...bbbb...","..d....d.."],
'puente':["a........a","b........b","b..cccc..b","b.c....c.b","bc......cb","cccccccccc","d.d.d.d.d.","..........","zz.zz.zz.z",".zz.zz.zz."],
'semilla':["......gg..",".....ggg..","..g..gg...",".gg.g.....",".ggg......","...gg.....","...bb.....","..bccb....","..bccb....","dddbbddddd"]}
Q={'a':'fff6cc','b':'ecc964','c':'c89a3c','d':'6b4a1c','z':'8ab4f0','m':'3f5696','k':'0c1024','r':'d8502c','g':'7fb069'}; t=Image.new('RGBA',(160,24))
for n in range(10):
    x0=n*16
    for y in range(24):
        for x in range(16):
            e=min(x,15-x,y,23-y); esq=(x in(0,15)) and (y in(0,23))
            if esq: continue
            t.putpixel((x0+x,y),rgb('0a0c18' if e==0 else 'f2e2bc' if e==1 else 'c89a3c' if e==2 else ('141b3c' if (x*7+y*5)%11 else '1d2850'))+(255,))
    if n==9:
        for y in range(4,20):
            for x in range(4,12):
                if (x+y)%4==0 or (x-y)%4==0: t.putpixel((x0+x,y),rgb('2a3a6e')+(255,))
        for a,b in((7,11),(8,11),(7,12),(8,12),(6,11),(9,12),(7,10),(8,13)): t.putpixel((x0+a,b),rgb('ecc964')+(255,))
        continue
    for j,f in enumerate(list(F.values())[n]):
        for i,c in enumerate(f):
            if c!='.': t.putpixel((x0+3+i,6+j),rgb(Q[c])+(255,))
    casa=n//3; m=[[(7,3),(8,3),(7,4),(8,5)],[(7,3),(8,3),(7,4),(8,4)],[(7,4),(8,3),(9,4)]][casa]
    for a,b in m: t.putpixel((x0+a,b+15),rgb(['8ab4f0','ecc964','fff6cc'][casa])+(255,))
t.save(C+'textures/gui/tarot.png')
