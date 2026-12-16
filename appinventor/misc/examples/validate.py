import os
import json,re,sys
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from examples import EX
SC={c['name']:c for c in json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'build', 'components', 'simple_components.json')))}
errs=0
def comps(c,out):
    out[c['$Name']]=c['$Type']
    t=SC[c['$Type']]; names={p['name'] for p in t['properties']}
    for k in c:
        if k.startswith('$') or k=='Uuid': continue
        if k not in names: print('PROP?',c['$Type'],k); 
    for ch in c.get('$Components',[]): comps(ch,out)
for e in EX:
    m={}; comps(e['scm']['Properties'],m)
    b=e['bky']
    for mm in re.finditer(r'component_type="(\w+)"[^>]*?(?:method_name|event_name|property_name)="(\w+)"|component_type="(\w+)" (method_name|set_or_get="\w+" property_name)="(\w+)"',b): pass
    for mt in re.finditer(r'<mutation component_type="(\w+)"([^>]*)>',b):
        t=mt.group(1); a=mt.group(2); s=SC[t]
        for kind,key in (('method_name','methods'),('event_name','events'),('property_name','blockProperties')):
            x=re.search(kind+r'="(\w+)"',a)
            if x:
                if x.group(1) not in {i['name'] for i in s[key]}: print(e['id'],'MISSING',t,kind,x.group(1)); errs+=1
                if key!='blockProperties':
                    pass
    for inst in set(re.findall(r'instance_name="(\w+)"',b)):
        if inst not in m: print(e['id'],'no comp',inst); errs+=1
    # event params used via lget
print('examples',len(EX),'errs',errs)
