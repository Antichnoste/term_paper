"""Exercise the application on helios through a local SSH tunnel. Python stdlib only."""
import argparse,json,urllib.request,urllib.parse,urllib.error,http.cookiejar,os,time
from datetime import datetime,timedelta,timezone
from decimal import Decimal
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

parser=argparse.ArgumentParser()
parser.add_argument('--base-url',default='http://127.0.0.1:8080')
parser.add_argument('--report',default='docs/api-verification.json')
args=parser.parse_args()
PASSWORD=os.environ.get('PATHOLOGIC_DEMO_PASSWORD','Pathologic-demo-2026!')
RUN=str(time.time_ns())[-12:]
trace=[];checks=[]

def check(ok,label):
 if not ok:raise AssertionError(label)
 checks.append(label)

class API:
 def __init__(self):
  self.opener=urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
  self.csrf=None
 def call(self,method,path,body=None,expected=(200,),token=True,form=False):
  headers={'Accept':'application/json'}
  if method not in ['GET','HEAD'] and token and self.csrf:headers[self.csrf['headerName']]=self.csrf['token']
  data=None
  if body is not None:
   data=(urllib.parse.urlencode(body) if form else json.dumps(body,ensure_ascii=False)).encode()
   headers['Content-Type']='application/x-www-form-urlencoded' if form else 'application/json'
  request=urllib.request.Request(args.base_url+path,data=data,headers=headers,method=method)
  try:
   with self.opener.open(request,timeout=45) as response:status=response.status;raw=response.read()
  except urllib.error.HTTPError as e:status=e.code;raw=e.read()
  value=json.loads(raw.decode('utf-8')) if raw else None
  trace.append({'method':method,'path':path,'status':status})
  if expected is not None:
   if status not in expected:raise AssertionError(f'{method} {path}: expected {expected}, got {status}: {value}')
   check(True,f'{method} {path}: expected {expected}, got {status}')
  if status>=400:
   check(not any(word in raw.decode('utf-8') for word in ['org.hibernate','jdbc:postgresql','SELECT ','PSQLException']),f'No technical error disclosure: {path}')
  return value if expected is not None else (status,value)
 def token(self):self.csrf=self.call('GET','/api/auth/csrf');return self.csrf
 def login(self,login):
  self.token();self.call('POST','/api/auth/login',{'login':login,'password':PASSWORD},form=True);self.token();return self
 def get(self,path):return self.call('GET',path)
 def post(self,path,body=None,expected=(200,)):return self.call('POST',path,body,expected)

def amount(resource,quantity):return {'resourceTypeId':resource,'quantity':str(quantity)}
def balance(api,warehouse,resource):
 return next((Decimal(str(x['quantity'])) for x in api.get('/api/stock') if x['warehouseId']==warehouse and x['resourceTypeId']==resource),Decimal(0))

report={'target':'helios via SSH tunnel','baseUrl':args.base_url,'run':RUN}
try:
 guest=API();districts=guest.get('/api/public/districts');guest.get('/api/public/map')
 guest.call('GET','/api/me',expected=(401,));guest.token()
 guest.call('POST','/api/auth/register',{'login':'forbidden_'+RUN,'name':'Тест','password':PASSWORD,'districtId':districts[0]['districtId']},expected=(403,),token=False)
 d1=next(d['districtId'] for d in districts if d['name']=='Кожевенный')
 d2=next(d['districtId'] for d in districts if d['name']=='Заводской')
 d3=next(d['districtId'] for d in districts if d['name']=='Каменный')
 login='api_demo_'+RUN
 registered=guest.post('/api/auth/register',{'login':login,'name':'Проверка API '+RUN,'password':PASSWORD,'districtId':d1},expected=(201,))
 resident_id=registered['userId'];check(registered['role']=='resident' and 'passwordHash' not in registered,'Registration fixes role and hides password hash')
 guest.call('GET','/api/me',expected=(401,))
 guest.post('/api/auth/register',{'login':login,'name':'Дубль','password':PASSWORD,'districtId':d1},expected=(409,))
 guest.post('/api/auth/register',{'login':'role_'+RUN,'name':'Тест','password':PASSWORD,'districtId':d1,'role':'coordinator'},expected=(400,))
 bad=API();bad.token();bad.call('POST','/api/auth/login',{'login':login,'password':'incorrect-password'},expected=(401,),form=True);bad.call('GET','/api/me',expected=(401,))
 resident=API().login(login)
 actors={name:API().login(name) for name in ['coordinator','doctor','keeper','courier']}
 coord,doctor,keeper,courier=[actors[name] for name in ['coordinator','doctor','keeper','courier']]
 ids={name:api.get('/api/me')['userId'] for name,api in actors.items()}
 resources=coord.get('/api/resources');warehouses=coord.get('/api/warehouses')
 med=next(r['resourceTypeId'] for r in resources if r['name']=='Лекарства')
 protection=next(r['resourceTypeId'] for r in resources if r['name']=='Средства защиты')
 meat=next(r['resourceTypeId'] for r in resources if r['isMeat'])
 central=next(w['warehouseId'] for w in warehouses if w['isCentral'])
 targets=[w['warehouseId'] for w in warehouses if w['districtId']==d1 and not w['isCentral']]
 target,other=targets[-1],targets[0]
 for path in ['/api/stock','/api/resources','/api/warehouses','/api/users','/api/audit','/api/requests','/api/trips','/api/experiments','/api/expeditions','/api/quarantine/assessments','/api/relocations']:
  resident.call('GET',path,expected=(403,))
 coord.get('/api/me/visits');check(True,'Employees retain personal resident capabilities')

 def trip(kind,items,request=None,warehouse=None):
  return coord.post('/api/trips',{'kind':kind,'pickupPoint':'Центральный склад' if kind=='district' else ('Бойня' if kind=='abattoir' else 'Железнодорожная станция'),
   'courierId':ids['courier'],'requestId':request,'toWarehouseId':warehouse,'items':items},expected=(201,))
 def depart(value):
  courier.post(f"/api/trips/{value['tripId']}/accept");courier.post(f"/api/trips/{value['tripId']}/depart")
 def request(lines):return doctor.post('/api/requests',{'districtId':d1,'reason':'API '+RUN,'items':lines},expected=(201,))

 # UC-8 and UC-2: pickup, factual quantities and receipt via PL/pgSQL.
 station=trip('station',[amount(med,100)]);sid=station['tripId']
 courier.post(f'/api/trips/{sid}/accept');courier.post(f'/api/trips/{sid}/accept',expected=(409,));courier.post(f'/api/trips/{sid}/depart')
 courier.post(f'/api/trips/{sid}/finish',{'confirmation':'Получено','items':[]},expected=(400,))
 check(courier.get(f'/api/trips/{sid}')['status']=='in_transit','Invalid return does not change trip')
 courier.post(f'/api/trips/{sid}/finish',{'confirmation':'Припасы получены','items':[amount(med,100)]})
 before=balance(keeper,central,med);keeper.post(f'/api/trips/{sid}/resources/{med}/receive')
 check(balance(keeper,central,med)==before+100,'Station receipt adds factual quantity')
 keeper.post(f'/api/trips/{sid}/resources/{med}/receive',expected=(409,))

 req=request([amount(med,7),amount(protection,3)]);delivery=trip('district',[],req['requestId'],target);tid=delivery['tripId']
 keeper.call('PUT',f'/api/trips/{tid}/items',{'items':[amount(med,7),amount(protection,3)]})
 courier.post(f'/api/trips/{tid}/accept')
 before=balance(keeper,central,med);target_before=balance(keeper,target,med);other_before=balance(keeper,other,med)
 keeper.post(f'/api/trips/{tid}/dispatch')
 check(balance(keeper,central,med)==before-7,'dispatch_delivery debits central warehouse')
 check(courier.get(f'/api/trips/{tid}')['status']=='in_transit','JPA sees state written by JDBC procedure')
 courier.post(f'/api/trips/{tid}/finish',{'confirmation':'Груз передан','items':[]})
 check(balance(keeper,target,med)==target_before+7 and balance(keeper,other,med)==other_before,'Delivery credits only chosen warehouse')
 check(next(r for r in doctor.get('/api/requests') if r['requestId']==req['requestId'])['status']=='delivered','Delivery completes request')
 courier.post(f'/api/trips/{tid}/finish',{'confirmation':'Повтор','items':[]},expected=(409,))
 invalid_req=request([amount(med,1)])
 coord.post('/api/trips',{'kind':'district','pickupPoint':'Центральный склад','courierId':ids['courier'],'requestId':invalid_req['requestId'],'toWarehouseId':central,'items':[]},expected=(400,))
 check(next(r for r in doctor.get('/api/requests') if r['requestId']==invalid_req['requestId'])['status']=='new','Invalid route does not assign request')
 keeper.post(f"/api/requests/{invalid_req['requestId']}/reject",{'reason':'Проверка отказа'})

 # UC-6: all batches inspected, rejected meat excluded, immutable result.
 abattoir=trip('abattoir',[amount(meat,30)]);aid=abattoir['tripId'];depart(abattoir)
 courier.post(f'/api/trips/{aid}/finish',{'confirmation':'Мясо получено','items':[amount(meat,30)]})
 batch1=keeper.post('/api/batches',{'tripId':aid,'resourceTypeId':meat,'batchNumber':'API-A-'+RUN,'quantity':'10'},expected=(201,))
 batch2=keeper.post('/api/batches',{'tripId':aid,'resourceTypeId':meat,'batchNumber':'API-B-'+RUN,'quantity':'20'},expected=(201,))
 keeper.post(f"/api/batches/{batch1['batchId']}/inspect",{'inspectionStatus':'approved','conclusion':'Попытка кладовщика'},expected=(403,))
 doctor.post(f"/api/batches/{batch2['batchId']}/inspect",{'inspectionStatus':'rejected','conclusion':'Брак'})
 keeper.post(f'/api/trips/{aid}/resources/{meat}/receive',expected=(409,))
 doctor.post(f"/api/batches/{batch1['batchId']}/inspect",{'inspectionStatus':'approved','conclusion':'Допущена'})
 doctor.post(f"/api/batches/{batch1['batchId']}/inspect",{'inspectionStatus':'rejected','conclusion':'Повтор'},expected=(409,))
 before=balance(keeper,central,meat);keeper.post(f'/api/trips/{aid}/resources/{meat}/receive')
 check(balance(keeper,central,meat)==before+10,'Only approved meat reaches stock')

 # UC-3 and UC-4, including the empty PostgreSQL text[] case.
 expedition=coord.post('/api/expeditions',{'districtId':d1,'responsibleId':ids['doctor'],'goal':'API '+RUN},expected=(201,));eid=expedition['expeditionId']
 coord.post(f'/api/expeditions/{eid}/complete',{'report':'Рано','labels':[]},expected=(409,))
 coord.post(f'/api/expeditions/{eid}/start');coord.post(f'/api/expeditions/{eid}/complete',{'report':'Образцы собраны','labels':['A-'+RUN,'B-'+RUN]})
 samples=doctor.get(f'/api/expeditions/{eid}/samples');check(len(samples)==2,'finish_expedition atomically creates samples')
 experiment=doctor.post('/api/experiments',{'sampleId':samples[0]['sampleId'],'goal':'Проверка'},expected=(201,));xid=experiment['experimentId']
 doctor.post('/api/experiments',{'sampleId':samples[0]['sampleId'],'goal':'Повтор'},expected=(409,))
 doctor.post(f'/api/experiments/{xid}/complete',{'result':'positive','conclusion':'Обнаружен возбудитель'})
 doctor.post(f'/api/experiments/{xid}/complete',{'result':'negative','conclusion':'Повтор'},expected=(409,))
 empty=coord.post('/api/expeditions',{'districtId':d2,'responsibleId':ids['doctor'],'goal':'Без находок'},expected=(201,));empty_id=empty['expeditionId']
 coord.post(f'/api/expeditions/{empty_id}/start');coord.post(f'/api/expeditions/{empty_id}/complete',{'report':'Ничего не найдено','labels':[]})
 check(doctor.get(f'/api/expeditions/{empty_id}/samples')==[],'Empty sample list supported by JDBC array binding')

 # UC-5 and UC-7: staff/personal permissions, notifications and relocation.
 appointment=(datetime.now(timezone.utc)+timedelta(days=1,microseconds=int(RUN[-6:]))).isoformat()
 visit=doctor.post('/api/medical/visits',{'patientId':resident_id,'scheduledAt':appointment},expected=(201,));vid=visit['visitId']
 resident.call('GET','/api/medical/visits',expected=(403,));coord.call('GET',f'/api/medical/visits/{vid}',expected=(403,))
 rescheduled=(datetime.fromisoformat(appointment)+timedelta(hours=1)).isoformat()
 doctor.call('PATCH',f'/api/medical/visits/{vid}',{'scheduledAt':rescheduled})
 doctor.post(f'/api/medical/visits/{vid}/complete',{'symptoms':'Нет','healthState':'healthy','prescription':'Наблюдение'})
 check(resident.get(f'/api/medical/visits/{vid}')['healthState']=='healthy','Patient sees own examination')
 doctor.post(f'/api/medical/visits/{vid}/complete',{'symptoms':'Иное','healthState':'ill','prescription':'Повтор'},expected=(409,))
 personal=resident.get('/api/me/notifications');check(len(personal)>=3,'Scheduling, rescheduling and result create notifications')
 resident.post(f"/api/me/notifications/{personal[0]['notificationId']}/read")
 check(resident.get('/api/me/notifications')[0]['readAt'] is not None,'Notification read timestamp persisted')
 seed_visits=doctor.get('/api/medical/visits');foreign=next(v for v in seed_visits if v['patientId']!=resident_id)
 resident.call('GET',f"/api/medical/visits/{foreign['visitId']}",expected=(403,))
 relocation=coord.post('/api/relocations',{'residentId':resident_id,'toDistrictId':d2,'reason':'API '+RUN},expected=(201,));rid=relocation['relocationId']
 coord.post(f'/api/relocations/{rid}/complete',expected=(409,))
 coord.call('PUT',f'/api/residents/{resident_id}/exit-permission',{'allowed':True,'reason':'Осмотр пройден'})
 coord.post(f'/api/relocations/{rid}/complete')
 profile=resident.get('/api/me');check(profile['districtId']==d2 and profile['exitAllowed'] is False and profile['permissionReason'] is None,'Relocation changes district and resets permission')

 # UC-1 and UC-9: current recommendations, versions and public map.
 a=doctor.post('/api/quarantine/assessments',{'districtId':d3,'state':'infected','recommendation':'quarantine','reason':'API '+RUN},expected=(201,))
 order=coord.post('/api/quarantine/orders',{'districtId':d3,'assessmentId':a['assessmentId'],'action':'create','restrictions':'Ограничение входа','reason':'API '+RUN},expected=(201,))
 check(next(d for d in guest.get('/api/public/map') if d['districtId']==d3)['quarantine'],'Public map reflects active order')
 latest=doctor.post('/api/quarantine/assessments',{'districtId':d3,'state':'infected','recommendation':'quarantine','reason':'Уточнение'},expected=(201,))
 coord.post('/api/quarantine/orders',{'districtId':d3,'assessmentId':a['assessmentId'],'action':'change','restrictions':'Иное','reason':'Старая оценка'},expected=(409,))
 coord.post('/api/quarantine/orders',{'districtId':d3,'assessmentId':latest['assessmentId'],'action':'change','restrictions':'Дополнительные ограничения','reason':'Новая оценка'},expected=(201,))
 clear=doctor.post('/api/quarantine/assessments',{'districtId':d3,'state':'safe','recommendation':'clear','reason':'Безопасно'},expected=(201,))
 coord.post('/api/quarantine/orders',{'districtId':d3,'assessmentId':clear['assessmentId'],'action':'close','restrictions':'Ограничения сняты','reason':'Безопасно'},expected=(201,))
 check(len(coord.get(f"/api/quarantine/orders/{order['orderId']}/versions"))==3,'Three immutable quarantine versions')
 check(not next(d for d in guest.get('/api/public/map') if d['districtId']==d3)['quarantine'],'Public map reflects closed order')

 # Prove rollback across the JPA service transaction and a JDBC procedure.
 failed_req=request([amount(med,1),amount(protection,999999)])
 failed=trip('district',[amount(med,1),amount(protection,999999)],failed_req['requestId'],target);fid=failed['tripId'];courier.post(f'/api/trips/{fid}/accept')
 before=balance(keeper,central,med);keeper.post(f'/api/trips/{fid}/dispatch',expected=(409,))
 check(balance(keeper,central,med)==before,'A later stock failure rolls back an earlier debit')
 check(courier.get(f'/api/trips/{fid}')['status']=='accepted','Failed JDBC procedure keeps trip accepted')
 check(next(r for r in doctor.get('/api/requests') if r['requestId']==failed_req['requestId'])['status']=='assigned','Failed procedure keeps request assigned')
 coord.post(f'/api/trips/{fid}/cancel',{'reason':'Проверка завершена'})

 # True concurrent HTTP requests, handled by distinct database connections on helios.
 before=balance(keeper,central,med);quantity=(before*Decimal('0.6')).quantize(Decimal('0.001'))
 competing=[]
 for _ in range(2):
  r=request([amount(med,quantity)]);t=trip('district',[amount(med,quantity)],r['requestId'],target);courier.post(f"/api/trips/{t['tripId']}/accept");competing.append(t['tripId'])
 sessions=[API().login('keeper'),API().login('keeper')]
 def dispatch(pair):api,id=pair;return api.call('POST',f'/api/trips/{id}/dispatch',expected=None)
 with ThreadPoolExecutor(max_workers=2) as pool:results=list(pool.map(dispatch,zip(sessions,competing)))
 check(sorted(r[0] for r in results)==[200,409],'Concurrent overspending: exactly one dispatch succeeds')
 check(balance(keeper,central,med)==before-quantity,'Concurrent dispatch preserves nonnegative correct balance')
 for id,(status,_) in zip(competing,results):
  if status==200:courier.post(f'/api/trips/{id}/finish',{'confirmation':'Конкурентная проверка завершена','items':[]})
  else:coord.post(f'/api/trips/{id}/cancel',{'reason':'Остаток занят другим рейсом'})
 coord.get('/api/audit')
 resident.post('/api/auth/logout',expected=(204,));resident.call('GET','/api/me',expected=(401,))
 report.update({'result':'passed','assertions':len(checks),'httpRequests':len(trace),'checks':checks,'requests':trace,
                'proceduresCovered':['change_quarantine','dispatch_delivery','finish_trip','receive_resource','finish_expedition','complete_relocation'],
                'concurrentDispatchStatuses':[r[0] for r in results]})
except Exception as e:
 report.update({'result':'failed','error':str(e),'assertions':len(checks),'httpRequests':len(trace),'checks':checks,'requests':trace})
 Path(args.report).parent.mkdir(parents=True,exist_ok=True);Path(args.report).write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
 print(json.dumps({'result':'failed','error':str(e),'assertions':len(checks)},ensure_ascii=False));raise
Path(args.report).parent.mkdir(parents=True,exist_ok=True);Path(args.report).write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps({k:report[k] for k in ['result','assertions','httpRequests','concurrentDispatchStatuses']},ensure_ascii=False))
