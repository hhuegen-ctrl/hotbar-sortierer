import json,os,sys
L=3
base='/tmp/lt/data/minecraft/loot_table/entities/'
def num(p):
    if isinstance(p,(int,float)): return p
    if isinstance(p,dict):
        if p.get('type','').endswith('uniform'): return (num(p['min'])+num(p['max']))/2
        if p.get('type','').endswith('constant'): return num(p['value'])
        if p.get('type','').endswith('binomial'): return num(p['n'])*num(p['p'])
        if 'min' in p: return (num(p['min'])+num(p['max']))/2
        if 'value' in p: return num(p['value'])
    return 1
def cond(cs):
    pr=1.0
    if isinstance(cs,dict): cs=[cs]
    for c in cs or []:
        t=c.get('type',c.get('condition','')).replace('minecraft:','')
        if t=='all_of':
            pr*=cond(c.get('terms')); continue
        if t=='random_chance': pr*=num(c.get('chance',1))
        elif t=='random_chance_with_enchanted_bonus':
            e=c.get('enchanted_chance')
            pr*= min(1,num(e.get('base',0)) + num(e.get('per_level_above_first',0))*(L-1)) if isinstance(e,dict) and 'base' in e else 1
        elif t=='random_chance_with_looting': pr*=min(1,c['chance']+L*c['looting_multiplier'])
        elif t=='killed_by_player' or t=='killed_by_player': pass
        elif t=='entity_properties':
            pass
        elif t=='inverted': pass
    return pr
def funcs(fs):
    cnt=1.0
    if isinstance(fs,(dict,str)): fs=[fs]
    for f in fs or []:
        if isinstance(f,str): continue
        t=f.get('type',f.get('function','')).replace('minecraft:','')
        if t=='set_count': cnt=num(f['count'])
        elif t=='looting_enchant' or t=='enchanted_count_increase':
            cnt+= num(f.get('count',0))*L
    return cnt
def entryexp(e,item):
    t=e['type'].replace('minecraft:','')
    if t=='item':
        if e['name'].replace('minecraft:','')==item: return cond(e.get('condition',e.get('conditions')))*funcs(e.get('modifier',e.get('functions')))
        return 0
    if t=='alternatives' or t=='group' or t=='sequence':
        return sum(entryexp(c,item) for c in e.get('children',[])) if t!='alternatives' else max([entryexp(c,item) for c in e.get('children',[])]+[0])
    if t=='loot_table' or t=='tag' or t=='empty': return 0
    return 0
def mobexp(mob,item):
    p=base+mob+'.json'
    if not os.path.exists(p): return None
    d=json.load(open(p)); tot=0
    for pool in d.get('pools',[]):
        rolls=num(pool.get('rolls',1))*cond(pool.get('condition',pool.get('conditions')))
        es=pool.get('entries',[]); tw=sum(e.get('weight',1) for e in es) or 1
        # approximate: each entry chosen independently weight/tw (single-entry pools -> 1)
        pe=0
        for e in es:
            pe+=entryexp(e,item)*(e.get('weight',1)/tw if len(es)>1 else 1)
        tot+=rolls*pe
    return tot
if __name__=='__main__':
    for l in open('tools/mobs.txt'):
        if l.startswith('#') or not l.strip(): continue
        mob,item,r=l.split()
        x=mobexp(mob,item)
        print(f'{mob:18}{item:24}{r:>4}  erw/Mob={x if x is None else round(x,2)}')
