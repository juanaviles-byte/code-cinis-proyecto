import random,sys,itertools,statistics as st
from collections import Counter
G='BFHON'; NOM=dict(B='Brondvar',F='Fjorvild',H='Haldrost',O='Ovrimir',N='Nokhvir'); BIEN=dict(B='hierro',F='paso',H='guardia',O='agua',N='credito')
# quien necesita -> quien entrega. Las cinco primeras son las tensiones ya escritas; las otras cinco completan las diez parejas
RED=[('B','F'),('F','N'),('N','O'),('O','H'),('H','B'),('B','O'),('O','F'),('F','H'),('H','N'),('N','B')]
P=dict(sobra=1.18,ini=6,cap=9,avisa=3.0,plazo=6,entrega=3.5,sube=3,baja=2,rota=28,cumple=15,base=30,esc=200,dura=(5,8),descanso=10,paz=20,ve=5,causa=.024,largo=(7,15),depende=.35)
def mundo(semilla,dias=120,juega=0.0,p=P,traza=None):
    r=random.Random(semilla); s={k:p['ini']+r.uniform(-1.5,1.5) for k in RED}; T={k:r.uniform(0,20) for k in RED}; prom={}; rota={}; causa={}; corte={}; guerra=None; libre=0; cansa=0.0; paz={}; corta={}; W=[]; rotas=0; cumpl=0; faltas=0
    clima={g:r.uniform(.5,1.6) for g in G}   # cada mundo castiga mas a unos que a otros
    for d in range(dias):
        cansa=max(0,cansa-.02)
        # causas: nacen de algo. La guardia floja y las promesas rotas traen bandas a los caminos
        floja=sum(s[k]<2 for k in RED if k[1]=='H'); malas=sum(d-x<15 for x in rota.values())
        for g in G:
            if g not in causa and r.random()<p['causa']*clima[g]: causa[g]=[d+r.randint(*p['largo']),r.uniform(.25,.6)]
            if g in causa and d>=causa[g][0]: del causa[g]
        for k in RED:
            if k not in corte and r.random()<.0018*(1+floja+malas): corte[k]=d+r.randint(5,11)
            if k in corte and d>=corte[k]: del corte[k]
        prod={}
        for g in G:
            falta=sum(max(0,1-s[k]/2) for k in RED if k[0]==g)/2; prod[g]=p['sobra']*(causa[g][1] if g in causa else 1)*(1-p['depende']*falta)
        enguerra=guerra['k'] if guerra else None
        for k in RED:
            ll=0 if k in corte or k==enguerra else prod[k[1]]; s[k]=max(0,min(p['cap'],s[k]+ll-1))
            if s[k]<1: T[k]=min(100,T[k]+p['sube']); corta.setdefault(k,d); faltas+=1
            elif s[k]<p['avisa']: corta.setdefault(k,d)
            elif s[k]>p['avisa']+.5: T[k]=max(0,T[k]-p['baja']); corta.pop(k,None)
            if s[k]<p['avisa'] and k not in prom and k!=enguerra and d-rota.get(k,-99)>10: prom[k]=d+p['plazo']
            if k in prom and d>=prom[k]:
                del prom[k]
                if k not in corte and prod[k[1]]>=.8: s[k]=min(p['cap'],s[k]+p['entrega']); T[k]=max(0,T[k]-p['cumple']); cumpl+=1
                else: rota[k]=d; T[k]=min(100,T[k]+p['rota']); rotas+=1
        if juega<0 and r.random()<-juega:   # quien azuza
            v=[k for k in RED if k in corta]; 
            if v: T[max(v,key=lambda k:T[k])]=min(100,T[max(v,key=lambda k:T[k])]+10)
        elif r.random()<juega:   # un acto del jugador, sobre lo que se ve peor
            v=[k for k in RED if k in corta and k!=enguerra]
            if v:
                k=max(v,key=lambda k:T[k]-5*s[k]); q=r.random()
                if k in corte and q<.5: del corte[k]
                elif q<.7: s[k]=min(p['cap'],s[k]+2.5); T[k]=max(0,T[k]-6)
                else: T[k]=max(0,T[k]-15); rota.pop(k,None)
        if guerra:
            if d>=guerra['fin']:
                k=guerra['k']; s[k]=4.5; T[k]=10; paz[k]=d+p['paz']; rota.pop(k,None); corta.pop(k,None); corte.pop(k,None); guerra=None; cansa+=1; libre=d+p['descanso']
        elif d>=libre:
            for k in sorted(RED,key=lambda k:-T[k]):
                if s[k]<1 and k in rota and d-rota[k]<=12 and d>=paz.get(k,0) and T[k]>p['base'] and d-corta.get(k,d)>=p['ve'] and r.random()<(T[k]-p['base'])/p['esc']/(1+2*cansa):
                    guerra=dict(k=k,fin=d+r.randint(*p['dura'])); W.append(dict(k=k,dia=d,dura=guerra['fin']-d,aviso=d-corta.get(k,d),rota=d-rota[k])); break
    return dict(W=W,rotas=rotas,cumpl=cumpl,falta=faltas/(dias*10))
def mide(n=3000,juega=0.0,p=P,dias=120,s0=0):
    R=[mundo(s0+i,dias,juega,p) for i in range(n)]; W=[w for x in R for w in x['W']]; c=Counter(len(x['W']) for x in R); par=Counter(w['k'] for w in W)
    q=lambda v,f:sorted(v)[int(f*(len(v)-1))] if v else None
    return dict(media=round(len(W)/n,2),sin=round(c[0]/n,3),max=max(c),reparto={k:round(c[k]/n,2) for k in sorted(c)},dias_guerra=round(sum(w['dura'] for w in W)/(n*dias),3),primera=[q([x['W'][0]['dia'] for x in R if x['W']],f) for f in(.1,.5,.9)],aviso=[q([w['aviso'] for w in W],f) for f in(0,.1,.5)],pares={a+b:round(par[(a,b)]/max(1,len(W)),3) for a,b in RED},rotas=round(st.mean(x['rotas'] for x in R),1),cumplidas=round(st.mean(x['cumpl'] for x in R),1),falta=round(st.mean(x['falta'] for x in R),3),iguales=round(sum(bool(a) and a==b for a,b in zip([tuple(w['k'] for w in x['W']) for x in R[::2]],[tuple(w['k'] for w in x['W']) for x in R[1::2]]))/(n/2),3))
if __name__=='__main__':
    for j in(0,.15,.3,.6,-.5): print('actua',j,mide(juega=j),flush=True)
    print('400 dias',mide(600,0,dias=400))
    print('400 dias, actua .15',mide(600,.15,dias=400))
