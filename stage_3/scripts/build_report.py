"""Append stage 3 while retaining all unrelated DOCX package parts verbatim."""
from pathlib import Path
from zipfile import ZipFile,ZIP_DEFLATED
from copy import deepcopy
from lxml import etree as E
import hashlib,json

ROOT=Path(__file__).resolve().parent.parent
SOURCE=ROOT.parent/'stage_2/Pathologic_stages_1_2_final.docx'
TARGET=ROOT/'Pathologic_stages_1_2_3.docx'
W='http://schemas.openxmlformats.org/wordprocessingml/2006/main'
NS={'w':W,'a':'http://schemas.openxmlformats.org/drawingml/2006/main',
 'wp':'http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing',
 'pic':'http://schemas.openxmlformats.org/drawingml/2006/picture',
 'r':'http://schemas.openxmlformats.org/officeDocument/2006/relationships'}
def q(name):return '{'+W+'}'+name
def element(name,**attrs):
 e=E.Element(q(name))
 for k,v in attrs.items():e.set(q(k),str(v))
 return e
with ZipFile(SOURCE) as z:original={n:z.read(n) for n in z.namelist()}
document=E.fromstring(original['word/document.xml']);body=document.find(q('body'))
source_elements=[E.tostring(e) for e in body]
portrait=deepcopy(body[-1]);body.remove(body[-1])
landscape=deepcopy(portrait)
landscape.find(q('pgSz')).set(q('w'),'16838');landscape.find(q('pgSz')).set(q('h'),'11906');landscape.find(q('pgSz')).set(q('orient'),'landscape')
for side in ['top','bottom']:landscape.find(q('pgMar')).set(q(side),'794')
tables=body.findall(q('tbl'));table_templates={len(t.find(q('tr')).findall(q('tc'))):t for t in tables}

def paragraph(text='',style=None,pagebreak=False,center=False,code=False,keep=False):
 p=element('p');pr=element('pPr');p.append(pr)
 if style:pr.append(element('pStyle',val=style))
 if pagebreak:pr.append(element('pageBreakBefore'))
 if center:pr.append(element('jc',val='center'))
 if keep:pr.append(element('keepNext'))
 r=element('r');p.append(r)
 if code:
  pr.append(element('jc',val='left'))
  rp=element('rPr');rp.append(element('rFonts',ascii='Consolas',hAnsi='Consolas'));rp.append(element('sz',val='19'));r.append(rp)
 for i,line in enumerate(text.split('\n')):
  if i:r.append(element('br'))
  t=element('t');t.text=line;t.set('{http://www.w3.org/XML/1998/namespace}space','preserve');r.append(t)
 body.append(p);return p
def h1(text,breakpage=False):return paragraph(text,'1',pagebreak=breakpage)
def h2(text):return paragraph(text,'2')
def section(template):
 p=element('p');pr=element('pPr');s=deepcopy(template)
 t=s.find(q('type'))
 if t is None:t=element('type',val='nextPage');s.insert(0,t)
 else:t.set(q('val'),'nextPage')
 # The separator itself should not consume a full body line.
 pr.append(element('spacing',before='0',after='0',line='20',lineRule='exact'))
 pr.append(s);p.append(pr);body.append(p)

def table(headers,rows,widths):
 n=len(headers);tab=deepcopy(table_templates[n]);oldrows=tab.findall(q('tr'))
 head=deepcopy(oldrows[0]);row=deepcopy(oldrows[1])
 for tr in oldrows:tab.remove(tr)
 total=sum(widths);tab.find(q('tblPr')).find(q('tblW')).set(q('w'),str(total))
 grid=tab.find(q('tblGrid'))
 for c in list(grid):grid.remove(c)
 for width in widths:grid.append(element('gridCol',w=width))
 for i,values in enumerate([headers]+rows):
  tr=deepcopy(head if i==0 else row)
  for k in list(tr.attrib):tr.attrib.pop(k)
  props=tr.find(q('trPr'))
  if props is None:props=element('trPr');tr.insert(0,props)
  for height in props.findall(q('trHeight')):props.remove(height)
  if props.find(q('cantSplit')) is None:props.append(element('cantSplit'))
  for cell,value,width in zip(tr.findall(q('tc')),values,widths):
   cell.find(q('tcPr')).find(q('tcW')).set(q('w'),str(width))
   first=cell.find(q('p'));cp=deepcopy(first.find(q('pPr')))
   rp=deepcopy(first.find('.//'+q('rPr')))
   for e in list(cell):
    if e.tag!=q('tcPr'):cell.remove(e)
   p=element('p');cell.append(p)
   if cp is not None:p.append(cp)
   r=element('r');p.append(r)
   if rp is not None:r.append(rp)
   for j,line in enumerate(str(value).split('\n')):
    if j:r.append(element('br'))
    t=element('t');t.text=line;r.append(t)
  tab.append(tr)
 body.append(tab);paragraph()

# Keep the existing title geometry: change only one text node.
title=body[6].find('.//'+q('t'));title.text='Отчет по этапам 1, 2 и 3'
section(portrait)
h1('12 Общая архитектура классов')
paragraph('На третьем этапе реализованы уровень хранения и бизнес-логика системы. Для демонстрации операций используется REST API на Spring Boot. Приложение запускается на helios, а запросы отправляются с локальной машины через SSH-туннель. Пользовательский интерфейс будет реализован на четвертом этапе.')
paragraph('Код разделен по слоям. Контроллеры принимают команды и возвращают DTO, сервисы выполняют бизнес-процессы, репозитории обращаются к PostgreSQL. SQL-операции второго этапа вызываются через JDBC внутри транзакции сервиса.')
table(['Пакет','Назначение'],[
 ('controller','Восемь REST-контроллеров. Проверка структуры команд через Jakarta Validation, преобразование исключений в HTTP-ответы.'),
 ('service','AccountService, CatalogService, QuarantineService, ResearchService, MedicalService, ResourceService, TripService, RelocationService. Роли, владельцы записей, переходы состояний и границы транзакций.'),
 ('repository','20 интерфейсов Spring Data JPA для сущностей. CriticalOperations вызывает шесть операций PL/pgSQL; ViewRepository читает stock и public_map.'),
 ('entity','20 JPA-сущностей по модели второго этапа. RequestItemId и TripItemId представляют составные ключи позиций заявки и груза.'),
 ('dto','Commands — команды с ограничениями входных данных. Views — ответы без хешей паролей и внутреннего графа JPA-связей.'),
 ('config','Spring Security, серверная сессия, CSRF, BCrypt, общий DataSource и JpaTransactionManager, физические имена таблиц.'),
],[1600,7754])
h2('12.1 Общие компоненты')
paragraph('AccessPolicy получает текущего пользователя из серверной сессии, проверяет роль и принадлежность записи. Автор действия не передается клиентом. PersistenceSupport сохраняет и обновляет сущность из БД, чтобы вернуть актуальные значения времени и полей, измененных триггерами.')
paragraph('На диаграмме показаны классы контроллеров и сервисов и основные зависимости. Репозитории и сущности сгруппированы для читаемости. Все предметные сервисы используют JPA-репозитории, а пять сервисов критических процессов дополнительно обращаются к CriticalOperations.')

section(portrait)
h1('12.2 Диаграмма классов')
# Reuse an existing inline picture, replacing only geometry and relationship.
picparagraph=next(deepcopy(p) for p in body.findall(q('p')) if p.find('.//wp:inline',NS)is not None)
for child in list(picparagraph):
 if child.tag==q('pPr'):picparagraph.remove(child)
pr=element('pPr');pr.append(element('jc',val='center'));pr.append(element('spacing',after='0',before='0',line='240',lineRule='auto'));picparagraph.insert(0,pr)
rels=E.fromstring(original['word/_rels/document.xml.rels']);REL='{http://schemas.openxmlformats.org/package/2006/relationships}'
used={r.get('Id') for r in rels};index=1
while 'rId'+str(index) in used:index+=1
rid='rId'+str(index)
E.SubElement(rels,REL+'Relationship',Id=rid,Type=NS['r']+'/image',Target='media/stage3-class-architecture.png')
picparagraph.find('.//a:blip',NS).set('{'+NS['r']+'}embed',rid)
cx=9000000;cy=round(cx*960/1540)
for extent in picparagraph.findall('.//wp:extent',NS)+picparagraph.findall('.//a:ext',NS):extent.set('cx',str(cx));extent.set('cy',str(cy))
docid=max(int(p.get('id')) for p in body.findall('.//wp:docPr',NS))+1
for p in picparagraph.findall('.//wp:docPr',NS):p.set('id',str(docid));p.set('name','Stage 3 class architecture');p.set('descr','Общая архитектура классов: REST, сервисы, JPA и JDBC, PostgreSQL')
body.append(picparagraph)
paragraph('Рисунок 4: Общая архитектура классов реализованного приложения',center=True)
section(landscape)

h1('13 Реализация уровня хранения')
paragraph('Уровень хранения использует JPA и JDBC. Классы сущностей соответствуют 20 таблицам, 133 полям и 39 внешним ключам модели второго этапа. Первичные ключи serial генерируются PostgreSQL и отображаются как Integer с GenerationType.IDENTITY. Внешние ключи остаются Integer. Составные ключи двух таблиц реализованы через @EmbeddedId.')
paragraph('Модель сохранена: assessment.state имеет тип text; courier_trip.pickup_point обязателен; meat_batch.inspection_status принимает approved, rejected или NULL до решения врача. Результаты осмотра партии сохраняются вместе с врачом и заключением.')
h2('13.1 JPA и физические имена')
paragraph('JPA выполняет обычное сохранение и чтение записей. Связи отображены через @ManyToOne и @OneToOne; поля FK используются для записи, а ссылки на сущности доступны только для чтения. DTO содержат нужные скалярные поля. Время создания и обновления формируется БД. Для операций изменения состояния применяется пессимистическая блокировка lockById.')
paragraph('На аккаунте s466113 уже установлен другой проект с таблицей app_user, а создавать новые схемы нельзя. Курсовая размещена в существующей схеме s466113 с префиксом pathologic_ у объектов. PathologicNamingStrategy преобразует логическое имя app_user в pathologic_app_user. Имена столбцов и значения статусов сохраняются. Исходные SQL второго этапа лежат в sql, вариант для helios — в sql/helios.')
h2('13.2 Использование операций PL/pgSQL')
paragraph('CriticalOperations не реализует алгоритмы критических запросов заново. Он вызывает функции и процедуры второго этапа параметризованными JDBC-запросами. В таблице указаны логические имена; при развертывании ко всем шести добавляется префикс pathologic_.')
table(['Метод Java','Операция SQL','Назначение'],[
 ('changeQuarantine','change_quarantine','Версия приказа, актуальная оценка, уведомления и аудит.'),
 ('dispatchDelivery','dispatch_delivery','Выдача груза с центрального склада и смена статусов.'),
 ('finishTrip','finish_trip','Возврат с фактическим грузом или доставка на выбранный склад.'),
 ('receiveResource','receive_resource','Прием припасов или допущенного мяса на центральный склад.'),
 ('finishExpedition','finish_expedition','Отчет, завершение экспедиции и создание образцов.'),
 ('completeRelocation','complete_relocation','Проверка допуска, смена района и сброс разрешения.'),
],[2250,2450,4654])
paragraph('JpaTransactionManager и JdbcTemplate используют один DataSource. Перед вызовом SQL выполняется EntityManager.flush(), после успешного вызова — clear(). Ошибка процедуры откатывает транзакцию сервиса. Для массива меток образцов применяется Connection.createArrayOf("text", ...), включая пустой массив.')

h1('14 Реализация бизнес-логики',True)
paragraph('Каждый сервис проверяет роль исполнителя, доступ к записи, входные данные и допустимое состояние. Правила целостности, история и критические изменения дополнительно защищены средствами PostgreSQL. Контроллеры не содержат алгоритмов складского учета или переселения.')
table(['Код','Сервис','Реализованный процесс'],[
 ('UC-0','AccountService','Регистрация только жителя, вход и выход, просмотр собственного профиля. BCrypt, серверная HTTP-сессия и CSRF.'),
 ('UC-1','QuarantineService','Оценка врача и новая версия приказа координатора на основании последней рекомендации. Неизменяемая история и уведомления.'),
 ('UC-2','ResourceService, TripService','Заявка с позициями, назначение доставки, подготовка и выдача груза, доставка на выбранный склад либо отказ до отправления.'),
 ('UC-3','ResearchService','Планирование, отправление, отмена и завершение экспедиции. Отчет обязателен, отсутствие образцов допустимо.'),
 ('UC-4','ResearchService','Один эксперимент на образец завершенной экспедиции. Собственный результат врача и заключение сохраняются один раз.'),
 ('UC-5','MedicalService','Назначение, перенос, отмена и результат приема. Врач изменяет свои приемы; пациент видит свои записи и уведомления.'),
 ('UC-6','ResourceService','Партии фактического мясного груза. Решение врача неизменяемо. Приемка только после всех проверок и только допущенного мяса.'),
 ('UC-7','RelocationService','Индивидуальное разрешение независимо от заявки, планирование, завершение или отмена переселения. Проверки выполняет процедура БД.'),
 ('UC-8','TripService','Курьер принимает и выполняет назначенный рейс, сообщает фактический груз либо потерю. Отмена доступна до отправления.'),
 ('UC-9','CatalogService','Публичная карта карантина без медицинских сведений. Остатки, справочники и аудит доступны по ролям.'),
],[750,2180,6424])
h2('14.1 Доступ и переходы состояний')
paragraph('Медицинский результат доступен пациенту и назначенному врачу. Уведомление может отметить прочитанным только его получатель. Сотрудники сохраняют доступ к собственным приемам и уведомлениям независимо от служебной роли. Координатор завершает созданные им экспедиции и переселения, чтобы автор в аудите соответствовал исполнителю.')
paragraph('Рейс проходит planned → accepted → in_transit → returned для станции или бойни и → delivered для доставки в район. Отмена возможна до отправления, потеря — в пути. Экспедиция проходит planned → in_progress → completed; прием — scheduled → completed либо cancelled; переселение — planned → completed либо cancelled.')
paragraph('Повторные завершение, проверка партии и складская приемка отклоняются. Неизвестные поля команд не принимаются. Ошибки доступа дают 401/403, неверные данные — 400, отсутствующая запись — 404, конфликт состояния или ограничения БД — 409. Технические детали SQL остаются в серверном журнале.')

h1('15 Развертывание и демонстрация на helios',True)
paragraph('Сборка и запуск выполнены на helios под аккаунтом s466113. Проверенное окружение: FreeBSD 14.5-STABLE, OpenJDK 17.0.12, Gradle 8.6, Spring Boot 3.5.16 и PostgreSQL 18.3. В исходники включены Gradle Wrapper 8.14.3 с контрольной суммой и gradle.lockfile с версиями зависимостей.')
table(['Параметр','Значение'],[
 ('Каталог сервера','/home/studs/s466113/pathologic_stage3'),
 ('База и схема','pg:5432 / studs; пользователь и схема s466113; объекты pathologic_*.'),
 ('HTTP на helios','127.0.0.1:46113; встроенный Tomcat, REST API.'),
 ('Локальный адрес','127.0.0.1:8080 через SSH, порт SSH 2222. Проверка выполнена также через отдельный служебный локальный порт 18080.'),
 ('Настройки JVM','Heap 64–384 МБ, metaspace до 192 МБ, два процессора. Hibernate ddl-auto=validate, пул до пяти соединений.'),
 ('Сценарии запуска','scripts/install-helios.sh; start-helios.sh; stop-helios.sh; tunnel.ps1 и tunnel.sh.'),
],[2300,7054])
h2('15.1 Порядок запуска')
paragraph('1. Передать исходники или готовый pathologic-stage3.jar в каталог сервера. При первой установке выполнить install-helios.sh; на текущем аккаунте база уже установлена. Скрипт устанавливает объекты одной транзакцией и проверяет исходные демонстрационные данные.')
paragraph('2. Собрать bootJar с Java 17 и ограничениями памяти Gradle либо использовать приложенный JAR. Запустить sh scripts/start-helios.sh и ввести пароль PostgreSQL. Журнал находится в logs/application.log, PID — в application.pid. Личные пароли не записаны в файлы проекта.')
paragraph('3. На локальной машине открыть SSH-туннель в PowerShell:')
paragraph('ssh -p 2222 -N `\n  -L 127.0.0.1:8080:127.0.0.1:46113 `\n  -o ExitOnForwardFailure=yes `\n  -o ServerAliveInterval=30 s466113@se.ifmo.ru',code=True)
paragraph('4. Отправлять запросы на http://127.0.0.1:8080/api. GET /public/map не требует входа. Перед входом получить GET /auth/csrf и сохранить cookies; POST /auth/login принимает form-поля login и password. После входа получить новый CSRF-токен. Предметные команды передаются как JSON.')
h2('15.2 Материалы демонстрации')
paragraph('README.md содержит команды сборки, туннеля и входа в PowerShell. docs/API.md описывает маршруты, роли и состояния. Учебные аккаунты coordinator, doctor, keeper, courier и resident настроены отдельно от личных паролей SSH и БД. Скрипт api_smoke.py запускается локально и обращается к серверному приложению через туннель.')
paragraph('Исходные 20 таблиц курсовой имеют отдельный префикс. Таблицы прежнего проекта app_user, car, coordinates, human_being и import_history сохранены. Исходные скрипты создания и удаления отдельной базы из второго этапа на общем аккаунте не применялись.')

h1('16 Проверка реализации',True)
paragraph('Проверка выполнена 30 ноября 2026 года на реальном PostgreSQL helios. Приложение собрано серверным Gradle, запущено на порту 46113 и проверено HTTP-запросами с локальной машины. JPA при запуске успешно проверил отображение существующей схемы.')
table(['Проверка','Результат'],[
 ('Сборка на helios','bootJar: BUILD SUCCESSFUL. В JAR включены приложение и зависимости; для запуска используется Java 17.'),
 ('Структура БД','20 таблиц, 133 поля, 39 FK. state — text, pickup_point — NOT NULL, inspection_status допускает NULL. Прежние пять таблиц другого проекта присутствуют.'),
 ('Независимая SQL-установка','56 проверок второго этапа прошли с временными именами pathologic_verify_* в одной транзакции. После ROLLBACK временных таблиц нет.'),
 ('Сквозные REST-сценарии','159 HTTP-запросов, 219 успешных проверок. Пройдены UC-0–UC-9 и все шесть функций/процедур через JDBC.'),
 ('Проверка ролей','Нельзя назначить роль при регистрации, прочитать чужой прием, проверить мясо кладовщиком или изменить данные без CSRF. Хеши паролей не выдаются.'),
 ('Атомарность выдачи','Недостаток второго ресурса откатывает списание первого. Рейс остается accepted, заявка — assigned, остаток не меняется.'),
 ('Конкурентная выдача','Две независимые HTTP-сессии одновременно запрашивают по 60% одного остатка. Ровно одна выдача успешна: ответы 200 и 409. Остаток равен исходному минус одна выдача.'),
 ('Предметные ограничения','Проверены последний осмотр и допуск при переселении, сброс разрешения, выбранный склад доставки, непроверенное и отклоненное мясо, пустой массив образцов, повторные операции и уведомления.'),
],[2450,6904])
h2('16.1 Воспроизведение проверки')
paragraph('С локальной машины с открытым туннелем: python scripts/api_smoke.py --base-url http://127.0.0.1:8080. Скрипт использует стандартную библиотеку Python, создает отдельные сессии ролей и сохраняет результат в docs/api-verification.json. Он оставляет помеченные учебные записи и аудит для просмотра на защите.')
paragraph('SQL-проверка свежей установки воспроизводится через sql/helios/verify_fresh.sql; она не зависит от изменившихся остатков демонстрации и не удаляет рабочие данные. Подтверждение структуры БД сохранено в docs/database-verification.json, журнал сборки — в docs/helios-build.log.')
paragraph('Требования третьего этапа выполнены: общая диаграмма классов, уровень хранения с JPA и вызовами PL/pgSQL через JDBC, уровень бизнес-логики и запуск на helios. Материалы этапа сохранены в каталоге stage_3.')
body.append(deepcopy(portrait))

# The full previous body (except the title and its final section placement) is unchanged.
for i,expected in enumerate(source_elements[:-1]):
 if i!=6:assert E.tostring(body[i])==expected,('Unexpected modification',i)
changes={
 'word/document.xml':E.tostring(document,encoding='UTF-8',xml_declaration=True,standalone=True),
 'word/_rels/document.xml.rels':E.tostring(rels,encoding='UTF-8',xml_declaration=True,standalone=True),
 'word/media/stage3-class-architecture.png':(ROOT/'docs/class-architecture.png').read_bytes(),
}
with ZipFile(TARGET,'w',ZIP_DEFLATED) as z:
 for name,data in original.items():z.writestr(name,changes.pop(name,data))
 for name,data in changes.items():z.writestr(name,data)
with ZipFile(TARGET) as z:
 preserved=[name for name,data in original.items() if z.read(name)==data]
 changed=[name for name in original if name not in preserved]
assert set(changed)=={'word/document.xml','word/_rels/document.xml.rels'},changed
evidence={'source':str(SOURCE),'sourceSha256':hashlib.sha256(SOURCE.read_bytes()).hexdigest(),
 'target':str(TARGET),'unchangedPackageParts':len(preserved),'changedPackageParts':changed,
 'unchangedPreviousBodyElementsExceptTitle':len(source_elements)-2}
(ROOT/'docs/report-fidelity.json').write_text(json.dumps(evidence,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(evidence,ensure_ascii=False))
