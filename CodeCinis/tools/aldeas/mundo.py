"""Donde nace cada aldea. Solo se escribe la que ya tiene planos."""
import json,os,glob
from plano import DATOS
V={'llanura':'plains','desierto':'desert','sabana':'savanna','nieve':'snowy','taiga':'taiga'}
OP=lambda *L:[{'id':x,'required':False} for x in L]
B=dict(hongal=None,copas=None,islas=None,herreros=None,palafitos=['minecraft:swamp','minecraft:mangrove_swamp'],caleta=['minecraft:beach'],cerro=['minecraft:windswept_hills','minecraft:windswept_forest','minecraft:meadow','minecraft:stony_peaks','minecraft:cherry_grove'],cascada=['minecraft:windswept_hills','minecraft:windswept_forest','minecraft:jungle','minecraft:sparse_jungle','minecraft:old_growth_pine_taiga','minecraft:old_growth_spruce_taiga','minecraft:forest'],socavon=['#minecraft:has_structure/mineshaft'])
def js(p,d): p=os.path.join(DATOS,p); os.makedirs(os.path.dirname(p),exist_ok=True); json.dump(d,open(p,'w'),indent=1,ensure_ascii=False)
def escribe():
    H=sorted({os.path.basename(p).rsplit('_',1)[0] for p in glob.glob(DATOS+'aldeas/planos/*.json')}); PASO=dict(herreros='top_layer_modification',socavon='top_layer_modification'); CIM=dict(copas=40,palafitos=40,caleta=30,islas=30)
    for t in H:
        pl=sorted(os.path.basename(p)[:-5] for p in glob.glob(DATOS+f'aldeas/planos/{t}_?.json')); v=V.get(t)
        d={'type':'codecinis:aldea_firme','biomes':f'#minecraft:has_structure/village_{v}' if v else f'#codecinis:aldea/{t}','planos':pl,'respaldo':bool(v),'size':6 if v else 3,'spawn_overrides':{},'start_height':{'absolute':0},'start_pool':f'minecraft:village/{v}/town_centers' if v else 'minecraft:empty','step':PASO.get(t,'surface_structures'),'terrain_adaptation':'none','sobre_el_suelo':True,'radio':0,'desnivel':0,'agua':True,'cimientos':CIM.get(t,0)}
        if t=='socavon': d['cerca_de']='mina'
        js(f'../minecraft/worldgen/structure/village_{v}.json' if v else f'worldgen/structure/aldea_{t}.json',d)
        if B.get(t): js(f'tags/worldgen/biome/aldea/{t}.json',{'replace':False,'values':B[t]})
    propias=[t for t in('hongal','copas','islas','herreros','palafitos','caleta','cerro','cascada') if t in H or t in('hongal','copas','islas','herreros')]
    js('../minecraft/worldgen/structure_set/villages.json',{'placement':{'type':'minecraft:random_spread','salt':10387312,'separation':8,'spacing':34},'structures':[{'structure':f'minecraft:village_{b}','weight':1} for b in V.values()]+[{'structure':f'codecinis:aldea_{n}','weight':1} for n in propias]})
    if 'socavon' in H: js('worldgen/structure_set/socavones.json',{'placement':{'type':'minecraft:random_spread','salt':0,'spacing':1,'separation':0,'frequency':.004,'frequency_reduction_method':'legacy_type_3','exclusion_zone':{'other_set':'minecraft:villages','chunk_count':12}},'structures':[{'structure':'codecinis:aldea_socavon','weight':1}]})
    js('../minecraft/tags/worldgen/structure/village.json',{'replace':False,'values':[f'codecinis:aldea_{n}' for n in propias+(['socavon'] if 'socavon' in H else [])]})
    js('worldgen/configured_feature/remate_de_aldea.json',{'type':'codecinis:remate_de_aldea','config':{}}); js('worldgen/placed_feature/remate_de_aldea.json',{'feature':'codecinis:remate_de_aldea','placement':[]})
    js('forge/biome_modifier/remate_de_aldea.json',{'type':'forge:add_features','biomes':'#minecraft:is_overworld','features':'codecinis:remate_de_aldea','step':'top_layer_modification'})
