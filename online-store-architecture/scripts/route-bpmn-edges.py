#!/usr/bin/env python3
"""Route exported local draw.io/BPMN-DI edges around activity/label bounds.

This runs after the draw.io plugin has created the stencil models. It changes
only connector geometry/label positions, not BPMN nodes or logical flow.
"""
from pathlib import Path
import xml.etree.ElementTree as E
import json,math,heapq,re
R=Path(__file__).resolve().parents[1];D=R/'docs/diagrams/bpmn'
STEP=10;B='http://www.omg.org/spec/BPMN/20100524/MODEL';DI='http://www.omg.org/spec/BPMN/20100524/DI';DD='http://www.omg.org/spec/DD/20100524/DI';DC='http://www.omg.org/spec/DD/20100524/DC'
for a,b in [('bpmn',B),('bpmndi',DI),('di',DD),('dc',DC),('xsi','http://www.w3.org/2001/XMLSchema-instance')]:E.register_namespace(a,b)
def st(s):return {a.split('=',1)[0]:a.split('=',1)[1] for a in s.split(';') if '=' in a}
def style(d):return ';'.join(k+'='+str(v) for k,v in d.items())+';'
def intersects(a,b):return a[0]<b[0]+b[2] and b[0]<a[0]+a[2] and a[1]<b[1]+b[3] and b[1]<a[1]+a[3]
def grid_rect(r,pad=0):
 x,y,w,h=r
 return {(gx,gy) for gx in range(math.ceil((x-pad)/STEP),math.floor((x+w+pad)/STEP)+1) for gy in range(math.ceil((y-pad)/STEP),math.floor((y+h+pad)/STEP)+1)}
def simplify(points):
 out=[]
 for p in points:
  if out and p==out[-1]:continue
  if len(out)>1 and ((out[-2][0]==out[-1][0]==p[0]) or (out[-2][1]==out[-1][1]==p[1])):out[-1]=p
  else:out.append(p)
 return out

def route_model(key,m):
 p=D/(key+'.drawio');doc=E.parse(p);g=doc.getroot().find('diagram/mxGraphModel');root=g.find('root');cells={c.get('id'):c for c in root.findall('mxCell') if c.get('id')}
 def absolute(id):
  c=cells[id];geo=c.find('mxGeometry');x=float(geo.get('x','0'));y=float(geo.get('y','0'));w=float(geo.get('width','0'));h=float(geo.get('height','0'))
  if c.get('parent') not in ('0','1',None):
   px,py,_,_=absolute(c.get('parent'));x+=px;y+=py
  return x,y,w,h
 bounds={n['id']:absolute(n['id']) for n in m['nodes']};pool=absolute(key+'_Pool_shop')
 actors={key+'_Pool_'+a:absolute(key+'_Pool_'+a) for a in m['actors']};bounds.update(actors)
 obstacles=[];blocked=set();used={};routes={};label_rects=[]
 for n in m['nodes']:
  r=bounds[n['id']];obstacles.append(r);blocked|=grid_rect(r,8)
  if n['kind'] not in ('service','user','rule','call','send','receive'):
   w=60 if n['kind']=='boundary_error' else 145;h=20 if n['kind'].startswith('boundary') else 36
   rr=(r[0]+r[2]/2-w/2,r[1]+r[3]+5,w,h);obstacles.append(rr);blocked|=grid_rect(rr,2)
 for r in actors.values():obstacles.append(r);blocked|=grid_rect(r,6)
 node_by={n['id']:n for n in m['nodes']}
 def ports(id,other):
  x,y,w,h=bounds[id];ox,oy,ow,oh=bounds[other];cx,cy=x+w/2,y+h/2
  if id in actors:
   if id.endswith(('_buyer','_admin')):
    px=min(x+w-30,max(x+45,ox+ow/2));return [((px,y+h),(0,1),(px-x)/w,1)]
   py=min(y+h-25,max(y+25,oy+oh/2));return [((x,py),(-1,0),0,(py-y)/h),((x+w,py),(1,0),1,(py-y)/h)]
  result=[((x,cy),(-1,0),0,.5),((x+w,cy),(1,0),1,.5),((cx,y),(0,-1),.5,0),((cx,y+h),(0,1),.5,1)]
  return result
 def astar(a,b,region):
  if a in blocked or b in blocked:return None
  minx,miny,maxx,maxy=region;q=[(0,0,a[0],a[1],-1)];best={(a[0],a[1],-1):0};previous={}
  result=None
  while q:
   _,cost,x,y,d=heapq.heappop(q);state=(x,y,d)
   if cost!=best.get(state):continue
   if (x,y)==b:result=state;break
   for nd,(dx,dy) in enumerate([(1,0),(-1,0),(0,1),(0,-1)]):
    nx,ny=x+dx,y+dy
    if nx<minx or nx>maxx or ny<miny or ny>maxy or (nx,ny) in blocked:continue
    nc=cost+10+(9 if d!=-1 and d!=nd else 0)+used.get((nx,ny),0)
    ns=(nx,ny,nd)
    if nc<best.get(ns,1e30):
     best[ns]=nc;previous[ns]=state;h=(abs(nx-b[0])+abs(ny-b[1]))*10;heapq.heappush(q,(nc+h,nc,nx,ny,nd))
  if result is None:return None
  path=[];cur=result
  while cur in previous:path.append((cur[0],cur[1]));cur=previous[cur]
  path.append(a);path.reverse();return best[result],path
 def run(id,a,b,is_msg=False):
  region=(3,14,132,round((pool[1]+pool[3]-10)/STEP)) if is_msg else (round((pool[0]+40)/STEP),round((pool[1]+10)/STEP),round((pool[0]+pool[2]-10)/STEP),round((pool[1]+pool[3]-10)/STEP))
  candidates=[]
  for pa in ports(a,b):
   for pb in ports(b,a):
    sa=(round((pa[0][0]+pa[1][0]*15)/STEP),round((pa[0][1]+pa[1][1]*15)/STEP))
    tb=(round((pb[0][0]+pb[1][0]*15)/STEP),round((pb[0][1]+pb[1][1]*15)/STEP))
    dist=abs(sa[0]-tb[0])+abs(sa[1]-tb[1]);candidates.append((dist,pa,pb,sa,tb))
  candidates.sort(key=lambda c:c[0]);chosen=None
  for _,pa,pb,sa,tb in candidates:
   r=astar(sa,tb,region)
   if r is not None and (chosen is None or r[0]<chosen[0]):chosen=(r[0],r[1],pa,pb)
  if chosen is None:raise RuntimeError('No obstacle-free route: '+id)
  _,path,pa,pb=chosen
  for point in path:used[point]=min(8,used.get(point,0)+2)
  raw=[pa[0]]
  # Manhattan joins from the exact stencil port to the grid stub.
  first=(path[0][0]*STEP,path[0][1]*STEP);last=(path[-1][0]*STEP,path[-1][1]*STEP)
  if pa[1][0]:raw.extend([(first[0],pa[0][1]),first])
  else:raw.extend([(pa[0][0],first[1]),first])
  raw.extend((x*STEP,y*STEP) for x,y in path[1:-1]);raw.append(last)
  if pb[1][0]:raw.append((last[0],pb[0][1]))
  else:raw.append((pb[0][0],last[1]))
  raw.append(pb[0]);points=simplify(raw);routes[id]=points
  c=cells[id];sty=st(c.get('style',''));sty.update(edgeStyle='none',exitX=pa[2],exitY=pa[3],entryX=pb[2],entryY=pb[3],exitPerimeter='0',entryPerimeter='0',jettySize='0',rounded='0')
  geo=c.find('mxGeometry');parent=c.get('parent');px,py=(absolute(parent)[:2] if parent not in ('0','1',None) else (0,0))
  for child in list(geo):geo.remove(child)
  arr=E.SubElement(geo,'Array',{'as':'points'})
  for x,y in points[1:-1]:E.SubElement(arr,'mxPoint',{'x':str(x-px),'y':str(y-py)})
  label=c.get('value','')
  if label:
   widths=min(170,max(36,len(label)*6));height=22 if len(label)<24 else 34;total=sum(abs(x2-x1)+abs(y2-y1) for (x1,y1),(x2,y2) in zip(points,points[1:]));travel=0;opts=[]
   for (x1,y1),(x2,y2) in zip(points,points[1:]):
    length=abs(x2-x1)+abs(y2-y1)
    if length>=35:
     x,y=(x1+x2)/2,(y1+y2)/2
     for dx,dy in ((0,-14),(0,14),(widths/2+8,0),(-widths/2-8,0)):
      rect=(x+dx-widths/2,y+dy-height/2,widths,height)
      if not any(intersects(rect,o) for o in obstacles+label_rects):opts.append((length,-abs(travel+length/2-total/2),rect,(travel+length/2)/total,dx,dy))
    travel+=length
   if opts:
    _,__,rect,fraction,dx,dy=max(opts);geo.set('x',str(fraction*2-1));geo.set('y','0');E.SubElement(geo,'mxPoint',{'x':str(dx),'y':str(dy),'as':'offset'});label_rects.append(rect)
   else:geo.set('x','0');geo.set('y','0')
   sty.update(labelWidth=widths,whiteSpace='wrap',fontSize='12',labelBackgroundColor='#ffffff')
  c.set('style',style(sty))
 # Unlabeled backbone first, then conditional paths, then messages.
 flows=sorted(m['edges'],key=lambda f:bool(f['label']))
 for f in flows:run(f['id'],f['source'],f['target'])
 for msg in m['messages']:
  a,b=msg['node'],key+'_Pool_'+msg['actor']
  if msg['direction']=='in':a,b=b,a
  run(msg['id'],a,b,True)
 E.indent(doc,space='  ');doc.write(p,encoding='utf-8',xml_declaration=True)
 return routes

def main():
 spec=json.loads((D/'process-models.json').read_text());routes={}
 for key,m in spec.items():routes.update(route_model(key,m));print('routed',key,flush=True)
 # Keep all-pages draw.io and BPMN DI representations synchronized.
 combined=E.parse(D/'bpmn-all.drawio')
 for page in combined.getroot().findall('diagram'):
  key=page.get('id')
  for child in list(page):page.remove(child)
  page.append(E.parse(D/(key+'.drawio')).getroot().find('diagram/mxGraphModel'))
 E.indent(combined,space='  ');combined.write(D/'bpmn-all.drawio',encoding='utf-8',xml_declaration=True)
 for p in D.glob('*.bpmn'):
  doc=E.parse(p)
  for edge in doc.getroot().iter('{'+DI+'}BPMNEdge'):
   id=edge.get('bpmnElement')
   if id in routes:
    for child in list(edge):
     if child.tag=='{'+DD+'}waypoint':edge.remove(child)
    for x,y in routes[id]:E.SubElement(edge,'{'+DD+'}waypoint',{'x':str(x),'y':str(y)})
  E.indent(doc,space='  ');doc.write(p,encoding='utf-8',xml_declaration=True)
 (D/'connector-routes.json').write_text(json.dumps(routes,ensure_ascii=False,indent=2)+'\n')
if __name__=='__main__':main()
