"""Las piezas de vida y de comida de cada clase, 9x9. Las lee vida.py."""
H=[".kk...kk.","krrk.krrk","krrrkrrrk","krrrrrrrk","krrrrrrrk",".krrrrrk.","..krrrk..","...krk...","....k...."]
def rgb(h): return tuple(int(h[i:i+2],16) for i in (0,2,4))
K='1c1412'
# borde, y función del relleno
def cora(b,f,ex={}):
    g=[[None]*9 for _ in range(9)]
    for y in range(9):
        for x in range(9):
            c=H[y][x]
            if c=='k': g[y][x]=b(x,y) if callable(b) else b
            elif c=='r': g[y][x]=f(x,y)
    for (x,y),c in ex.items(): g[y][x]=c
    return g
R,D,L='d83028','9c1c1c','f47a68'
def rojo(x,y): return L if (x,y) in((1,1),(1,2),(2,1),(5,1+1)) else D if x+y>9 else R
C={}
C['Sin clase']=cora(K,lambda x,y:'e8b070' if x==4 and y%2 else ('b8432e' if x<4 else 'd86a3a') if y<5 else '8c3a34',{(3,3):'f0c890',(5,3):'f0c890',(3,5):'f0c890',(5,5):'f0c890'})
C['Heraldo de los Dioses']=cora('f0d9a8',lambda x,y:'ffe9a0' if (x,y) in((4,2),(4,3),(3,4)) else 'ff9c40' if (x,y) in((5,4),(4,4),(4,5)) else 'e2503c' if y<4 else 'c03028')
C['Monarca del Abismo']=cora('120a0e',lambda x,y:'f06a7c' if (x,y) in((2,2),(3,3)) else 'b01838' if (x+y)%3 else '780c24',{(1,0):'c02040',(4,1):'c02040',(7,0):'c02040'})
C['Gran Alquimista']=cora('8fa4a8',lambda x,y:'3a3230' if y<3 and not(y==2 and x in(2,6)) else 'ff9c8c' if (x,y) in((3,4),(5,5),(2,3)) else 'e02c30',{(1,1):'cfe0e2',(2,1):'56494a'})
C['Arquitecto del Sello']=cora('d8dce6',lambda x,y:'f0a8a0' if x-y in(-3,1) or x+y in(5,9) else 'cc3434')
C['Señor de los Elementos']=cora(K,lambda x,y:'f0702c' if x<4 and y<4 else '9cd4ec' if x>4 and y<4 else 'f2d040' if x<4 else '9a7a5c' if x>4 else 'd83028')
C['Campeón del Códice']=cora('aeb6c2',lambda x,y:'f4f6fa' if x-y==1 else 'b82a34' if x>y else '8c1c28')
C['Vigía del Horizonte']=cora('24305c',lambda x,y:'fff0b0' if (x,y) in((2,2),(5,4),(6,2),(4,6)) else 'c83c50' if y<4 else 'a02c48')
C['Invocador de Materia']=cora('6a4a30',lambda x,y:'7a2c22' if y%2==0 and False or (y in(2,4,6)) and False else ('8a2c24' if (y%2==1 and x%4==0) or (y%2==0 and x%4==2) else 'd05a40' if y%2 else 'b8442f'))
C['Sombra del Umbral']=cora(lambda x,y:None if (x*3+y)%5==0 else '3a2458',lambda x,y:'e03048' if abs(x-4)+abs(y-4)<2 else '7a3a9c' if abs(x-4)+abs(y-4)<4 else '4c2c6c')
C['Baluarte del Temple']=cora('55505c',lambda x,y:'f6c840' if (x,y) in((5,2),(4,3),(4,4),(3,5),(4,6)) else 'b04a40' if (x+y)%2 else '9c3c36')
C['Juez Crepuscular']=cora(lambda x,y:'efe6d6' if x<4 else '3c2a54',lambda x,y:'f0685c' if x<4 else '7c2450' if x>4 else 'fff4e0')
C['Botánico de Ceniza']=cora('5c1c14',lambda x,y:'f6806a' if (x,y) in((2,2),(2,3)) else 'cc3022' if x<6 else 'a02018',{(4,1):'5a3a20',(4,0):'5a3a20',(5,0):'58a03c',(6,0):'7cc850',(5,1):'58a03c',(3,6):'f0902c',(4,6):'ffc04c'})
C['Inquisidor del Umbral']=cora('4c5670',lambda x,y:'fff0a8' if x==4 and 2<y<6 else '4c5670' if x in(2,6) else 'e0483c')
C['Filo Tempestuoso']=cora('b0623c',lambda x,y:'a8f0ff' if (x,y) in((5,2),(4,3),(5,4),(4,5),(3,4)) else 'c83a30')
C['Cazador de Sombras']=cora('3a2a1c',lambda x,y:'f2e4c4' if (x,y) in((2,2),(3,3),(4,2),(5,3),(6,2)) else '9c4030' if (x+y)%2 else '8a3628')
C['Caballero del Alba']=cora('b88430',lambda x,y:['','f8a0a8','f58a88','f47060','f08a48','f6b048','ffd868','fff0a8'][y])
C['Caballero de la Deuda']=cora('3c3c44',lambda x,y:'2c2c34' if (y==4 and x%2==0) else 'ff8a50' if (y==4) else 'd02c24' if y<4 else 'a01c1c',{(1,4):'6c6c78',(7,4):'6c6c78'})
C['Alquimista Errante']=cora('6a4426',lambda x,y:'f0c070' if y==3 else 'e04838' if y<3 else ('d83828' if x<4 else 'e8743a'))
C['Guardia del Sello Vivo']=cora('3c8c94',lambda x,y:'c4fff4' if (x,y) in((4,2),(4,6),(2,4),(6,4)) else 'd23c3c' if abs(x-4)+abs(y-4)<3 else '8c2c38')
C['Maestro del Crisol']=cora('4a4246',lambda x,y:'ffd060' if y+ (x%2) ==4 else 'f0782c' if y>3 else 'b83428')
C['Nigromante de Escoria']=cora('d8ceb4',lambda x,y:'a4d850' if (x,y) in((3,3),(5,5),(6,2)) else '7c2a28' if (x*y)%3 else '5c2020')
C['Artillero de Forja']=cora('4a7a68',lambda x,y:'2c4840' if x==4 or y==1 else 'ffa040' if y==4 else 'd84028')
C['Boticario del Alba']=cora('a84c6c',lambda x,y:'ffe0a0' if (x,y)==(4,3) else 'ffb4c4' if (x+y)%3==0 else 'ee6484')
C['Segador del Pacto']=cora('9a8a6a',lambda x,y:'2a2c44' if y<3 and x!=4 else 'f0c080' if (x,y) in((4,3),(4,4)) else 'c02c3c')
C['Destilador Sombrío']=cora('5c8088',lambda x,y:'b08ad8' if y<3 else 'dce8f0' if (x,y)==(2,3) else 'b83050' if (x+y)%3 else 'd05878')
F={}
def com(rows,**p): return [[None if c=='.' else p.get(c,K) for c in r] for r in rows]
F['Sin clase']=com([".........","..kkkkk..",".kbbkbbk.","kbllbllbk","kblbbblbk","kbbbkbbbk",".kddkddk.","..kkkkk..","........."],b='d89a4c',l='f0c47c',d='a86a2c')
F['Heraldo de los Dioses']=com(["....g....","...gg....",".kkkkkk..","kpqkpqpk.","kppkpppk.",".kkpqkk..","..kppk...","...kk....","........."],g='6c8c3c',p='8c3c90',q='c884cc')
F['Monarca del Abismo']=com(["..k.k.k..","...kkk...","..krrrk..",".krrddrk.","krrdvdvrk","krrvdvdrk",".krrrrrk.","..kkkkk..","........."],r='981c34',d='3c0c1c',v='f04c68')
F['Gran Alquimista']=com(["...kkk...","..kwwwk..",".kwwwwwk.",".kwyyywk.","kwyoyywsk","kwyyyyssk",".kwyyssk.","..kkkkk..","........."],w='f6f0e2',y='f4b030',o='ffdc80',s='cfc4b0')
F['Arquitecto del Sello']=com([".........","kkkkkkkkk","kbbbkbbbk","kblbkblbk","kkkkkkkkk","kbbbkbbbk","kblbkblbk","kkkkkkkkk","........."],b='e0b878',l='b8804c')
F['Señor de los Elementos']=com(["......gg.",".....gg..","...kkkk..","..krrok..",".krrok...",".krrk....","krrk.....","krk......",".k......."],g='5c9c3c',r='d82c20',o='ff7c50')
F['Campeón del Códice']=com([".........","..kkkkk..",".kmmlmmk.","kmlmmmwmk","kmmmmwwmk","kmdmmmmdk",".kddmddk.","..kkkkk..","........."],m='b8483a',l='e07c60',w='f6e4d4',d='7c2a24')
F['Vigía del Horizonte']=com([".........","...kkk..k",".kksssksk","ksslsssdk","kssssssdk",".kksssksk","...kkk..k",".........","........."],s='6c94b8',l='1c2440',d='4c7098')
F['Invocador de Materia']=com([".........",".....kkk.","...kkyyk.",".kkyyyok.","kyyykyok.","kyoyyyok.","kyyyokyk.","kkkkkkkk.","........."],y='f4c44c',o='d89c30')
F['Sombra del Umbral']=com(["...gg....","..gkkkg..","..kpqpk..",".kpqpqpk.",".kqpqpqk.",".kpqpqpk.","..kqpqk..","...kkk...","........."],g='4c6c38',p='3c2458',q='7c50a4')
F['Baluarte del Temple']=com(["..w...w..","...w.w...","kkkkkkkkk","kgoogygok","kbbbbbbbk","kbcbbbcbk",".kbbbbbk.","..kkkkk..","........."],w='d8d0c8',g='6ca03c',o='f0983c',y='f4dc80',b='94482c',c='b8643c')
F['Juez Crepuscular']=com(["....k....","...kgk...","..kwkpk..",".kwwkppk.","kwrrkddpk","kwrrkddpk",".kwwkppk.","..kkkkk..","........."],g='5c7c3c',w='f4e6cc',r='f0887c',p='44305c',d='8c50a0')
F['Botánico de Ceniza']=com([".......kk",".....kkgk","...kkglgk","..kglglk.",".kgglggk.",".klgggk..","kklkkkkk.","kkkrkkrk.","..kkk.kk."],g='4c9434',l='98d85c',r='f04838')
F['Inquisidor del Umbral']=com(["..w..w...","...w..w..","kkkkkkk..","kcccccKKk".lower(),"kbbbbbk.k","kbbbbbkkk","kbbbbbk..",".kkkkk...","........."],w='d4d0d8',c='4c2c1c',b='7484a8')
F['Filo Tempestuoso']=com([".......kk",".....kkmk","...kkmdk.","..kmdmk..",".kmdmk...","kmdmk....","kmmk.....",".kk......","........."],m='8c3824',d='c06440')
F['Cazador de Sombras']=com([".........","...kkkk..","..kmmlmk.",".kmmmmlk.",".kmdmmmk.","..kmmmk..",".kwkkk...","kwwk.....",".kk......"],m='a05c2c',l='d8904c',d='783c1c',w='ece0c8')
F['Caballero del Alba']=com([".........","...kkk...","..kwwwk..",".kwpwpwk.","kwwwwwwwk","kboboobok","kbbbbbbbk",".kkkkkkk.","........."],w='fff0e4',p='f07c94',b='e0a458',o='f4c880')
F['Caballero de la Deuda']=com([".........","...kkkk..",".kkbblbk.","kbblbbbbk","kblbbbbbk","kdbdbdbdk",".kkkkkkk.",".........","........."],b='dc9c4c',l='f8d088',d='a8682c')
F['Alquimista Errante']=com(["....k....","....kgg..","...kyk...","...kyyk..","..kylyk..",".kylyydk.",".kyyyydk.","..kkkkk..","........."],g='5c9c3c',y='c8c840',l='f0f090',d='98982c')
F['Guardia del Sello Vivo']=com(["....k....","..kknkk..",".knndnnk.","knldndnnk","knldndnnk","knndndnnk",".knndnnk.","..kkkkk..","........."],n='b07c48',l='dcac74',d='7c4c28')
F['Maestro del Crisol']=com([".........","..kkkkk..",".kyyoyyk.","kyoyyyyok","kyyykyyyk","koyyyyoyk",".kyyoyyk.","..kkkkk..","........."],y='f0a83c',o='c87820')
F['Nigromante de Escoria']=com([".........","kk..k.k..","kwkkwkwkk","kwwwwwwwk","kwkkwkwkw".replace('w','w'),"kk..k.k.k",".........",".........","........."],w='d8d4b8')
F['Artillero de Forja']=com([".....kk..","....kyyk.","...kyoyk.","..kyoyyk.",".gkoyygk.",".ggyygk..",".kgggk...","..kkk....","........."],y='f8d040',o='d8a020',g='5c9c40')
F['Boticario del Alba']=com([".........","..kkkkk..","..kcccck.".replace('cccck.','ccckk.')[:9],".khhhhhk.",".khlhhhk.",".khhhhhk.",".khhhhhk.","..kkkkk..","........."],c='c88c9c',h='f4a828',l='ffe49c')
F['Segador del Pacto']=com(["....yy...","..yykyy..","...ykyk..","..yykyy..","...ykyk..","..yykyy..","....k....","....k....","....k...."],y='e8bc48',k='a07828')
F['Destilador Sombrío']=com(["....k....","....kgg..","..kkkkk..",".kpplppk.",".kplpppk.",".kpppppk.",".kppppdk.","..kkkkk..","........."],g='4c7c5c',p='5c3c84',l='a884cc',d='3c2460')

C['Canciller del Velo']=cora('1f5f61',lambda x,y:'f7e3b9' if (x//2+y//2)%2 and y>1 else 'ff8a70' if (x,y) in((2,1),(1,2)) else 'c9372e' if x+y<9 else 'a02820',{(1,0):'eed197',(7,0):'eed197',(4,1):'fff0cc',(4,0):'eed197',(4,8):'eed197'})
F['Canciller del Velo']=com([".........",".kkkkkkk.","kccckbbdk","kclckbbdk","kccckdddk","kkkkkkkkk","kbbdkccck","kbbdkclck","kkkkkkkkk"],c='f2dcae',l='fff4d8',b='7c4a2c',d='5c3420')
def _ing(x,y):
    if x==4: return 'bdeb7e' if y in(3,5) else '86c84a'
    if y==4: return '6a1c18'
    return 'f07a60' if (x,y) in((1,1),(1,2),(5,1)) else 'd03a2c' if x+y<8 else 'a02820'
C['Ingeniero']=cora('8a929c',_ing,{(0,3):'e9a56a',(8,3):'e9a56a',(4,8):'e9a56a'})
F['Ingeniero']=com([".........","..kkkkk..",".kmlmmmk.",".kddddwk.",".krbbrwk.",".kddddwk.",".kmmmmmk.","..kkkkk..","........."],m='656d78',l='a3adbf',d='7a4a24',r='c8502a',b='e9a56a',w='3e444c')
C[41]=cora('3e2229',lambda x,y:'a89a84' if (x,y) in((2,1),(2,2),(3,3),(4,4),(5,3),(6,2),(4,5),(4,6),(3,6)) else ('9c2438' if (x*3+y)%4 else '6a1428'),{(2,8):'6c6050',(6,7):'6c6050',(1,7):'6c6050'})
F[41]=com(["...kkk...",".kkababk.","kbavabbk.","kabbavabk","kkbabbabk",".klmlmlk.","..kcsck..","..kccsk..","...kkkk.."],a='1c4a4c',b='0c2628',v='78c8bc',l='6e5a46',m='2a1c14',c='9c8a6e',s='5e4c3a')
C[42]=cora('2a2636',lambda x,y:'e9a2ff' if (x,y) in((5,2),(4,3),(5,4),(4,5)) else 'a03cc8' if (x,y) in((6,1),(3,4),(5,3),(4,6)) else '8f88b4' if x in(1,3) and y<4 else '615b82' if x<4 else '47455a',{(1,0):'8f88b4',(7,0):'615b82',(0,2):'615b82'})
F[42]=com([".........",".kkkkkkk.",".kpvpvpk.",".kmlmmdk.","..kmmdk..","...kdk...","...kmk...","..klmdk..","..kkkkk.."],p='7c2ca8',v='e9a2ff',m='615b82',l='a7a1cc',d='3c3850')
C[45]=cora('c89a3c',lambda x,y:'fff6cc' if (x,y) in((2,2),(6,2),(4,4),(4,6)) else '8ab4f0' if (x,y) in((3,3),(5,3),(4,5)) else '2c3f8c' if x+y<7 else '1c2760',{(4,8):'ffe08a'})
F[45]=com(["...kkkk..","..kblbk..",".kbldk...","kbldk....","kblbk....","kbblbk..k",".kbblbkbk","..kbbbbk.","...kkkk.."],b='e0a04c',l='f8d48c',d='a8682c')
