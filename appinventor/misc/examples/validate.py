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
def units(e):
    yield e['id'], e['scm'], e['bky']
    for sc in e.get('screens', []):
      yield e['id'] + '/' + sc['name'], sc['scm'], sc['bky']
for e0 in EX:
  for eid, scm, b in units(e0):
    e={'id':eid}
    m={}; comps(scm['Properties'],m)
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
    for t, inst in re.findall(r'component_type="(\w+)"[^>]*?instance_name="(\w+)"', b):
        if m.get(inst) not in (None, t): print(e['id'], 'type', inst, t, '!=', m[inst]); errs += 1
    for pos, t, mn in re.findall(r'(<statement name="\w+">|<next>|<value name="\w+">)<block type="component_method" id="\w+"><mutation component_type="(\w+)" method_name="(\w+)"', b):
        rt = [x.get('returnType') for x in SC[t]['methods'] if x['name'] == mn]
        if rt and bool(rt[0]) != pos.startswith('<value'):
            print(e['id'], 'method', t, mn, 'used as', 'value' if pos.startswith('<value') else 'statement'); errs += 1
    # event params used via lget
print('examples',len(EX),'errs',errs)
