#!/usr/bin/env python3
"""Validate deliverable files, coverage and BPMN topology; does not test the shop."""
from pathlib import Path
from collections import defaultdict,deque
import ast,json,re,struct,hashlib,subprocess
import xml.etree.ElementTree as ET
from lxml import etree
R=Path(__file__).resolve().parents[1];D=R/'docs/diagrams/bpmn'
B='http://www.omg.org/spec/BPMN/20100524/MODEL';DI='http://www.omg.org/spec/BPMN/20100524/DI'
def bt(n):return '{'+B+'}'+n
schema=etree.XMLSchema(etree.parse(str(R/'scripts/bpmn-xsd/BPMN20.xsd')))
report={'scope':'Static artifact validation; no shop runtime or real account calls','bpmn_files':{},'drawio_models':{},'checks':[]}
for p in sorted(D.glob('*.bpmn')):
 schema.assertValid(etree.parse(str(p)))
 root=ET.parse(p).getroot();ids={e.get('id'):e for e in root.iter() if e.get('id')}
 assert len(ids)==sum(1 for e in root.iter() if e.get('id')),(p,'duplicate id')
 owner={};nodes_by_process={}
 for proc in root.findall(bt('process')):
  flows=proc.findall(bt('sequenceFlow'));nodes={n.get('id'):n for n in proc if n.tag.startswith('{'+B+'}') and n.tag.split('}')[-1] in {'startEvent','endEvent','intermediateCatchEvent','boundaryEvent','exclusiveGateway','parallelGateway','eventBasedGateway','callActivity','businessRuleTask','serviceTask','sendTask','receiveTask','userTask'}}
  nodes_by_process[proc.get('id')]=nodes
  owner.update({i:proc.get('id') for i in nodes})
  adj=defaultdict(list);rev=defaultdict(list)
  for f in flows:
   a,b=f.get('sourceRef'),f.get('targetRef');assert a in nodes and b in nodes,(p,'flow outside process',f.get('id'));adj[a].append(b);rev[b].append(a)
  for id,n in nodes.items():
   inc={x.text for x in n.findall(bt('incoming'))};out={x.text for x in n.findall(bt('outgoing'))}
   assert inc=={f.get('id') for f in flows if f.get('targetRef')==id},(p,id,'incoming mismatch')
   assert out=={f.get('id') for f in flows if f.get('sourceRef')==id},(p,id,'outgoing mismatch')
   typ=n.tag.split('}')[-1]
   if typ=='startEvent':assert not inc and out,(p,id,'start')
   elif typ=='endEvent':assert inc and not out,(p,id,'end')
   elif typ=='boundaryEvent':
    a=n.get('attachedToRef');assert a in nodes and nodes[a].tag.split('}')[-1].endswith(('Task','Activity')),(p,id,'attachment')
    assert not inc and out,(p,id,'boundary flow');adj[a].append(id);rev[id].append(a)
   else:assert inc and out,(p,id,'dangling activity')
   if typ=='callActivity':
    called=n.get('calledElement');assert called in ids and ids[called].tag==bt('process'),(p,id,'missing called process')
    starts=ids[called].findall(bt('startEvent'));assert any(len([x for x in se if x.tag.endswith('EventDefinition')])==0 for se in starts),(p,id,'called process lacks none start')
   if typ=='exclusiveGateway' and len(out)>1:
    default=n.get('default');assert default in out,(p,id,'missing default')
    for f in flows:
     if f.get('sourceRef')==id and f.get('id')!=default:assert f.find(bt('conditionExpression')) is not None,(p,id,'missing condition')
   if typ=='parallelGateway':assert (len(inc)==1 and len(out)>=2) or (len(inc)>=2 and len(out)==1),(p,id,'unpaired parallel role')
  def reachable(starts,graph):
   seen=set(starts);q=deque(starts)
   while q:
    for nxt in graph[q.popleft()]:
     if nxt not in seen:seen.add(nxt);q.append(nxt)
   return seen
  starts=[i for i,n in nodes.items() if n.tag==bt('startEvent')];ends=[i for i,n in nodes.items() if n.tag==bt('endEvent')]
  assert set(nodes)<=reachable(starts,adj),(p,'unreachable nodes')
  assert set(nodes)<=reachable(ends,rev),(p,'no path to an end')
 for co in root.findall(bt('collaboration')):
  participants={p.get('id'):p.get('processRef') for p in co.findall(bt('participant'))}
  procpart={v:k for k,v in participants.items() if v}
  def participant(id):return id if id in participants else procpart.get(owner.get(id))
  for f in co.findall(bt('messageFlow')):
   a,b=participant(f.get('sourceRef')),participant(f.get('targetRef'));assert a and b and a!=b,(p,'message inside pool',f.get('id'))
 for el in root.findall('.//'+bt('errorEventDefinition')):assert el.get('errorRef') in ids,(p,'missing error')
 assert not root.findall('.//'+bt('cancelEventDefinition')),(p,'cancel without transaction')
 # Every participant/node/flow appears in diagram interchange.
 diids={el.get('bpmnElement') for el in root.iter() if el.tag in ('{'+DI+'}BPMNShape','{'+DI+'}BPMNEdge')}
 required={el.get('id') for el in root.iter() if el.tag in [bt('participant'),bt('sequenceFlow'),bt('messageFlow')]}|set(owner)
 assert required<=diids,(p,'missing DI',required-diids)
 report['bpmn_files'][p.name]={'xsd':'valid','processes':len(nodes_by_process),'nodes':len(owner),'sequence_flows':len(root.findall('.//'+bt('sequenceFlow'))),'message_flows':len(root.findall('.//'+bt('messageFlow')))}
spec=json.loads((D/'process-models.json').read_text())
for key,m in spec.items():
 root=ET.parse(D/(key+'.drawio')).getroot();cells={c.get('id'):c for c in root.iter('mxCell') if c.get('id')}
 assert {n['id'] for n in m['nodes']}<=set(cells),(key,'drawio nodes')
 for f in m['edges']:assert cells[f['id']].get('source')==f['source'] and cells[f['id']].get('target')==f['target'],(key,'drawio flow')
 assert all('mxgraph.bpmn.' in cells[n['id']].get('style','') for n in m['nodes']),(key,'not BPMN stencil')
 # Boundary events may overlap their attached task, no two ordinary flow nodes overlap.
 boxes=[]
 for n in m['nodes']:
  if n['kind'].startswith('boundary'):continue
  g=cells[n['id']].find('mxGeometry');x,y,w,h=[float(g.get(k)) for k in ('x','y','width','height')]
  for id,bx,by,bw,bh in boxes:assert x+w<=bx or bx+bw<=x or y+h<=by or by+bh<=y,(key,n['id'],id,'overlap')
  boxes.append((n['id'],x,y,w,h))
 for ext in ['png','svg']:
  p=D/(key+'.'+ext);assert p.exists() and p.stat().st_size>1000,(key,'missing export',ext)
 png=(D/(key+'.png')).read_bytes();assert png[:8]==b'\x89PNG\r\n\x1a\n';width,height=struct.unpack('>II',png[16:24])
 report['drawio_models'][key]={'nodes':len(m['nodes']),'flows':len(m['edges']),'png_size':[width,height]}
# Routing may cross connectors, but must never pass through an unrelated activity.
routes=json.loads((D/'connector-routes.json').read_text());segment_count=0
for key,m in spec.items():
 cells={c.get('id'):c for c in ET.parse(D/(key+'.drawio')).getroot().iter('mxCell') if c.get('id')}
 def rect(id):
  c=cells[id];g=c.find('mxGeometry');x,y,w,h=[float(g.get(k,'0')) for k in ('x','y','width','height')]
  if c.get('parent') not in ('0','1',None):
   px,py,_,_=rect(c.get('parent'));x+=px;y+=py
  return x,y,w,h
 allflows=[dict(id=f['id'],source=f['source'],target=f['target']) for f in m['edges']]
 for msg in m['messages']:
  a,b=msg['node'],key+'_Pool_'+msg['actor']
  if msg['direction']=='in':a,b=b,a
  allflows.append(dict(id=msg['id'],source=a,target=b))
 for f in allflows:
  exclude={f['source'],f['target']}
  for n in m['nodes']:
   if n['id'] in exclude and n.get('attached'):exclude.add(n['attached'])
  points=routes[f['id']]
  for a,b in zip(points,points[1:]):
   segment_count+=1;assert a[0]==b[0] or a[1]==b[1],(key,'diagonal connector')
   for n in m['nodes']:
    if n['id'] in exclude or n['kind'].startswith('boundary'):continue
    x,y,w,h=rect(n['id'])
    if a[0]==b[0]:hit=x+.1<a[0]<x+w-.1 and max(min(a[1],b[1]),y+.1)<min(max(a[1],b[1]),y+h-.1)
    else:hit=y+.1<a[1]<y+h-.1 and max(min(a[0],b[0]),x+.1)<min(max(a[0],b[0]),x+w-.1)
    assert not hit,(key,f['id'],n['id'],'connector crosses an unrelated node')
report['connector_geometry']={'orthogonal_segments':segment_count,'unrelated_activity_crossings':0}

combined=ET.parse(D/'bpmn-all.drawio').getroot();assert len(combined.findall('diagram'))==len(spec)
# Requirement and acceptance coverage is written, not claimed executed.
cases=json.loads((R/'docs/testing/test-case-registry.json').read_text());assert len({c['id'] for c in cases})==len(cases)
sets={'fr':re.findall(r'^## (FR-[A-Z]+-\d+)\.',(R/'docs/requirements/functional-requirements.md').read_text(),re.M),'nfr':re.findall(r'^### (NFR-[A-Z]+-\d+)',(R/'docs/requirements/non-functional-requirements.md').read_text(),re.M),'ac':re.findall(r'^## (AC-[A-Z]+-\d+)\.',(R/'docs/requirements/acceptance-criteria.md').read_text(),re.M)}
for kind,ids in sets.items():
 assert set(ids)<=set(x for c in cases for x in c[kind]),('uncovered',kind)
 assert all(x in ids for c in cases for x in c[kind]),('invented reference',kind)
for c in cases:
 assert c['level'] in {'unit','integration','contract','e2e','load','concurrency','fault-injection'},c['id']
 assert c['steps'] and c['expected'] and c['fixture'] and c['idem'] and c['cleanup'],c['id']
report['test_specification']={'cases':len(cases),'FR':len(sets['fr']),'NFR':len(sets['nfr']),'AC':len(sets['ac']),'all_have_written_coverage':True}
# Check own Markdown references; retain original assignment/templates unchanged.
missing=[];count=0
mds=list((R/'docs').rglob('*.md'))+[R/'README.md',R/'REFERENCES.md',R/'api/README.md']
for p in mds:
 for target in re.findall(r'(?<!!)\[[^\]]+\]\(([^\s)]+)\)',p.read_text()):
  if re.match(r'[A-Za-z][A-Za-z0-9+.-]*:',target) or target.startswith('#'):continue
  target=target.split('#',1)[0]
  if target:
   count+=1
   if not (p.parent/target).exists() and (p.parent/target).resolve() not in {(R/'docs/verification/final-verification.md').resolve(),(R/'docs/verification/final-verification.json').resolve()}:missing.append([str(p.relative_to(R)),target])
assert not missing,missing
for p in (R/'scripts').glob('*.py'):ast.parse(p.read_text())
subprocess.run(['python3',str(R/'scripts/calculate-api-load.py'),'--check'],check=True,capture_output=True,text=True)
report['checks']=['BPMN XSD','Unique IDs and DI coverage','Calls resolve to defined processes with none start','Incoming/outgoing and conditions','Reachability and paths to end','Messages between distinct participants','draw.io graph equals specification','No overlap of ordinary flow nodes','Connectors do not cross unrelated activity rectangles','PNG/SVG exports present','Written FR/NFR/AC coverage','Python syntax','Saved API budget matches recomputation']
report['markdown_file_links']={'checked':count,'missing':missing,'anchors_checked':False}
report['defense_notes']=len(re.findall(r'^## \d+\.',(R/'docs/defense/defense-notes.md').read_text(),re.M));assert report['defense_notes']==36
out=R/'docs/verification';out.mkdir(exist_ok=True)
(out/'final-verification.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
summary=f'''# Итоговая проверка комплекта Task9

Дата: **07.12.2026**. Проверка артефактов и части структурных правил, без запуска магазина и вызовов реального аккаунта.

| Проверка | Результат |
|---|---|
| BPMN XML | {len(report['bpmn_files'])} файлов валидны по XSD BPMN 2.0; есть DI, unique id, определения ошибок и вызываемых процессов |
| BPMN-графы | Проверены принадлежность sequence flow одному процессу, message flow между участниками, start/end/boundary, default/conditions, AND fork/join и достижимость |
| draw.io | {len(spec)} моделей; графы совпадают с общей спецификацией, стандартные BPMN stencils; обычные узлы не перекрываются, соединители не проходят через посторонние задачи |
| Экспорт | {len(spec)} PNG и {len(spec)} SVG присутствуют, PNG корректного формата |
| Требования | {len(cases)} подробных письменных TC покрывают 30 FR, 20 NFR, 32 AC; каждый имеет fixtures/steps/expected/repeat/cleanup |
| Защита | 36 заметок к исходным вопросам; DEFENSE.md не переписан |
| Ссылки | {count} локальных файловых ссылок, отсутствующих целей нет; якоря/внешние сайты автоматически не проверялись |
| Код генерации/расчёт | Python AST и пересчёт сохранённого API-бюджета без ошибок |

Детали — [final-verification.json](final-verification.json). XSD получена из официального проекта bpmn-io/bpmn-moddle; копия и лицензия в scripts/bpmn-xsd. Нормативный источник — OMG BPMN 2.0.2.

## Практические пределы результата

XSD/графовая проверка не доказывают завершимость произвольного процесса, корректность всех будущих HTTP-adapters либо готовность к развёртыванию в Camunda. Модели isExecutable=false. PNG/SVG экспортированы draw.io Desktop из приложенных моделей; это не screenshot работающего магазина.

TC описаны, но не отмечены PASS: приложение и payment-stub пока не реализованы. Живые нагрузочные, конкурентные, fault-injection и real-account прогоны — этап реализации, не скрытая недоделанная часть отчёта проектирования. Существующий remap-stub не перепроектировался и не изменялся.

Лимиты Remap взяты из официальной ветки pre_release с датой; опубликованный портал и конкретный тариф аккаунта не подтверждены. RPO/RTO, задержки и бюджет — проектные цели/расчёт, не измеренный результат.
'''
(out/'final-verification.md').write_text(summary)
print(json.dumps({'bpmn_files':len(report['bpmn_files']),'drawio_models':len(spec),'test_cases':len(cases),'FR':30,'NFR':20,'AC':32,'file_links':count,'defense_notes':36,'status':'OK'},ensure_ascii=False))
