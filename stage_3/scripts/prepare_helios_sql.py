from pathlib import Path
import re,hashlib,json

ROOT=Path(__file__).resolve().parent.parent
sql=ROOT/'sql';target=sql/'helios';target.mkdir(exist_ok=True)
sources=[p for p in sql.glob('*.sql') if p.name not in ['create_database.sql','drop_database.sql']]
objects=set()
for p in sources:
 text=p.read_text(encoding='utf-8')
 objects.update(re.findall(r'CREATE (?:TABLE|VIEW|FUNCTION|PROCEDURE|TRIGGER|(?:UNIQUE )?INDEX)\s+(\w+)',text,re.I))
# Temp assertion helpers are not persistent project objects.
objects.discard('pg_temp')
names='|'.join(sorted(map(re.escape,objects),key=len,reverse=True))
pattern=re.compile(r"'(?:''|[^'])*'|--[^\n]*|/\*.*?\*/|\b(?:"+names+r')\b',re.S)
def prefix_sql(source):
 def token(match):
  value=match[0]
  if value.startswith("'"):
   content=value[1:-1].replace("''", "'")
   # The test suite has SQL statements inside format()/expect_failure().
   if re.match(r'^\s*(INSERT|UPDATE|DELETE|SELECT|CALL)\b',content,re.I):
    return "'"+prefix_sql(content).replace("'", "''")+"'"
   return value
  if value.startswith(('--','/*')):return value
  return 'pathologic_'+value
 return pattern.sub(token,source)
for p in sources:
 original=p.read_text(encoding='utf-8')
 # Preserve psql file names; transform only SQL source lines.
 transformed='\n'.join(line if line.startswith('\\') else prefix_sql(line) for line in original.splitlines())+'\n'
 if p.name=='06_test.sql':
  transformed=transformed.replace("table_schema=current_schema() AND table_type='BASE TABLE'", "table_schema=current_schema() AND table_type='BASE TABLE' AND table_name LIKE 'pathologic\\_%' ESCAPE '\\'")
  transformed=transformed.replace("column_name='updated_at'", "column_name='updated_at' AND table_name LIKE 'pathologic\\_%' ESCAPE '\\'")
  transformed=transformed.replace("column_default LIKE 'nextval(%'", "column_default LIKE 'nextval(%' AND table_name LIKE 'pathologic\\_%' ESCAPE '\\'")
  transformed=transformed.replace("contype='f' AND connamespace=current_schema()::regnamespace", "contype='f' AND connamespace=current_schema()::regnamespace AND conrelid IN (SELECT oid FROM pg_class WHERE relnamespace=current_schema()::regnamespace AND relname LIKE 'pathologic\\_%' ESCAPE '\\')")
 (target/p.name).write_text(transformed,encoding='utf-8',newline='\n')
# JDBC uses the same physical names as the generated SQL functions and views.
for filename in ['CriticalOperations.java','ViewRepository.java']:
 p=ROOT/'src/main/java/ru/itmo/pathologic/repository'/filename
 text=p.read_text(encoding='utf-8')
 for name in ['change_quarantine','dispatch_delivery','finish_trip','receive_resource','finish_expedition','complete_relocation','public_map','stock']:
  text=re.sub(r'(?<!pathologic_)\b'+name+r'\b','pathologic_'+name,text)
 text=text.replace('public List<Views.StockView> pathologic_stock()', 'public List<Views.StockView> stock()')
 p.write_text(text,encoding='utf-8')
(ROOT/'docs/physical-names.json').write_text(json.dumps({name:'pathologic_'+name for name in sorted(objects)},indent=2),encoding='utf-8')
print('Prepared isolated helios objects:',len(objects))
