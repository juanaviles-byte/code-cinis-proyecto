"""Simulacion del mundo por causas. 200 mundos de 90 dias, con seis maneras de jugar. Cada suceso nace de una tension que alguien provoco.
La tension entre dos fuerzas sube por actos y se enfria sola; la probabilidad diaria de que algo pase sale de ella, nunca de un calendario."""
import itertools,random,collections,statistics as st,math,sys
N=["Heraldo","Monarca","Gran Alquimista","Canciller","Señor Elementos","Campeón","Vigía","Invocador Materia","Sombra Umbral","Baluarte","Juez","Botánico","Inquisidor","Filo","Cazador","Cab.Alba","Cab.Deuda","Alq.Errante","Guardia Sello","Crisol","Nigromante","Artillero","Boticario","Segador","Destilador"]
P={0:"V",1:"C",2:"A",3:"G",4:"A",5:"T",6:"G",7:"OA"[0],8:"S",9:"T",10:"GS",11:"OA",12:"GS",13:"TA",14:"OS",15:"TV",16:"TC",17:"AO",18:"TG",19:"AO",20:"CO",21:"OA",22:"VA",23:"SC",24:"SA",43:"OT"}
T={"VC":-2,"GS":-2,"OC":-1,"TS":-1,"AG":-1,"VT":1,"VG":1,"AO":1,"SC":1,"GT":1}
def tr(a,b):
    n=1 if set(P[a])&set(P[b]) else 0
    for x in P[a]:
        for y in P[b]:
            if x!=y: n+=T.get(x+y,T.get(y+x,0))
    return max(-2,min(2,n))
D={0:0,1:3,2:2,3:2,4:3,5:1,6:1,7:1,8:2,9:0,10:2,11:0,12:2,13:3,14:1,15:1,16:2,17:0,18:1,19:2,20:2,21:3,22:0,23:4,24:1,43:4}
nom=lambda i:N[i] if i<25 else "Ingeniero"
P[41]="OA";P[42]="CS";P[45]="SA"
NM={3:'Canciller',11:'Botanico',14:'Cazador',16:'Deuda',18:'Guardia',19:'Crisol',22:'Boticario',45:'Tarotista'}
C=list(NM); PAR=[(a,b) for i,a in enumerate(C) for b in C[i+1:]]
MAT={19:'cinisita',18:'vigilita',14:'umbrio',16:'umbrio',11:'ambar',22:'ambar',3:'glosita',45:'lunaria'}
# que le importa a cada quien: lo que un acto del jugador le hace (a la tierra, a la gente, a la ley, al secreto, a la fragua)
IMP={3:dict(ley=1,gente=.4,secreto=-.6),11:dict(tierra=1,fragua=-.6),14:dict(secreto=.8,tierra=.4,ley=-.5),16:dict(ley=.5,fragua=.3,gente=-.4),18:dict(ley=.9,gente=.6,secreto=-.9),19:dict(fragua=1,tierra=-.6),22:dict(gente=1,tierra=.6),45:dict(secreto=.6,gente=.3,ley=-.6)}
JUEGA={'minero':dict(fragua=5,tierra=-4),'sanador':dict(gente=5,tierra=3),'ley':dict(ley=5,gente=2,secreto=-2),'sombra':dict(secreto=5,ley=-4),'mixto':dict(fragua=2,gente=2,secreto=2,ley=1),'casi nada':dict(gente=.5)}
FORMA={'roce':(.0,8),'pedido':(8,16),'disputa':(16,26),'crisis':(26,99)}
def mundo(j,sem,dias=90,dos=None):
    r=random.Random(sem); afin={c:0. for c in C}; ten={p:max(0,-tr(*p))*4. for p in PAR}; son=[]; ult=-9; abierto=None; hist=collections.Counter(); causa=[]; grado={}; des={}
    for d in range(dias):
        act=dict(JUEGA[j if not dos or d%2==0 else dos]); act={k:v*r.uniform(.3,1.6) for k,v in act.items()}
        for c in C:
            q=sum(IMP[c].get(k,0)*v for k,v in act.items()); afin[c]=max(-50,min(50,afin[c]*.985+q*.45))
        for (a,b) in PAR:
            choque=max(0,-(afin[a]*afin[b])/900); n=tr(a,b); ten[a,b]=min(60,max(0,ten[a,b]*.93+choque+min(1.4,max(0,-n))*.4-max(0,n)*.5))
        # un asunto a la vez, y dos dias de aire entre uno y otro
        if abierto:
            abierto[2]-=1
            if abierto[2]<=0:
                (a,b),f,_=abierto; hacia=1/(1+math.exp(-(afin[a]-afin[b])/9)); gana=a if r.random()<hacia else b; pierde=b if gana==a else a; pacta=r.random()<.18+.25*(abs(afin[a]-afin[b])<6)
                afin[gana]+=0 if pacta else 5; afin[pierde]-=0 if pacta else 6; ten[a,b]*=.25 if pacta else .5
                for c in C:   # los demas miran: amigos del que pierde se tensan con el que gana
                    if c in(gana,pierde) or pacta: continue
                    if tr(c,pierde)>0: k=(min(c,gana),max(c,gana)); k=k if k in ten else (k[1],k[0]); ten[k]+=5*{'pedido':.4,'disputa':1,'crisis':1.8}[f]; causa.append((d,(a,b),k))
                hist['pacto' if pacta else 'gana']+=1; grado[a,b]=0 if pacta else grado[a,b]; abierto=None; ult=d; des[a,b]=d+12
            continue
        if d-ult<2: continue
        cand=[(p,t) for p,t in ten.items() if t>5 and d>=des.get(p,0)]
        if not cand: continue
        # quien ya tuvo lo suyo espera doce dias
        p,t=r.choices(cand,[t for _,t in cand])[0]
        if r.random()<1-math.exp(-t/22):
            ORD=['pedido','disputa','crisis']; quiere=0 if t<14 else 1 if t<24 else 2; f=ORD[min(quiere,grado.get(p,0))]; grado[p]=min(2,max(grado.get(p,0),ORD.index(f)+1)); de=next((x for x in reversed(causa) if x[2]==p and d-x[0]<14),None); son.append((d,p,f,de is not None)); abierto=[p,f,{'pedido':2,'disputa':4,'crisis':7}[f]]
    return son,hist,afin
if __name__=='__main__':
    print('%-22s sucesos  dias entre  pedido/disputa/crisis  parejas distintas  nacen de otro  pactos'%'manera')
    todos=collections.Counter()
    for j,dos in [(x,None) for x in JUEGA]+[('sanador','sombra'),('minero','ley')]:
        N=[mundo(j,s,dos=dos) for s in range(200)]; n=[len(x[0]) for x in N]; f=collections.Counter(e[2] for x in N for e in x[0]); TT=max(1,sum(f.values())); pr=st.mean(len({e[1] for e in x[0]}) for x in N); en=sum(e[3] for x in N for e in x[0])/TT; pa=sum(x[1]['pacto'] for x in N)/max(1,sum(sum(x[1].values()) for x in N))
        for x in N: todos.update(e[1] for e in x[0])
        ig=len({tuple(e[1] for e in x[0][:4]) for x in N})
        print('%-22s %5.1f   %5.1f       %2d/%2d/%2d %%            %4.1f              %2d %%          %2d %%   comienzos distintos %d de 200'%(j+(' y '+dos if dos else ''),st.mean(n),90/max(1,st.mean(n)),*(100*f[k]/TT for k in('pedido','disputa','crisis')),pr,100*en,100*pa,ig))
    print([(NM[a]+'-'+NM[b],n) for (a,b),n in todos.most_common(8)]); cl=collections.Counter()
    for (a,b),n in todos.items(): cl[NM[a]]+=n; cl[NM[b]]+=n
    print('participa',cl.most_common()); print('nunca',[NM[a]+'-'+NM[b] for a,b in PAR if (a,b) not in todos])
