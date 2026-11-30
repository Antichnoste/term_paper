"""Package explicit deliverables; omit caches, local connections and QA scratch files."""
from pathlib import Path
from zipfile import ZipFile,ZIP_DEFLATED
import hashlib,json,shutil

ROOT=Path(__file__).resolve().parent.parent
OUTPUT=Path('C:/Users/anti/Documents/Codex/2026-11-30/new-chat/outputs')
FILES=['.gitignore','README.md','build.gradle','settings.gradle','gradlew','gradlew.bat',
       'gradle.lockfile','pathologic-stage3.jar','Pathologic_stages_1_2_3.docx']
files=[ROOT/p for p in FILES]
for directory in ['src','sql','gradle','scripts','docs']:
 files.extend(p for p in (ROOT/directory).rglob('*') if p.is_file() and '__pycache__' not in p.parts)
files=sorted(p for p in set(files) if p.relative_to(ROOT).as_posix()!='docs/delivery-manifest.json')
assert all(p.exists() for p in files)
jar=ROOT/'pathologic-stage3.jar'
jar_hash=hashlib.sha256(jar.read_bytes()).hexdigest()
assert jar_hash=='c617e6feedaaf0253e160885d270d4d92b5ed4b37226305b280ef85a9a9fcd80','JAR differs from the built and running helios artifact'
with ZipFile(jar) as z:
 assert z.testzip() is None
 for name in ['PathologicApplication','repository/CriticalOperations','config/PathologicNamingStrategy','service/TripService']:
  assert 'BOOT-INF/classes/ru/itmo/pathologic/'+name+'.class' in z.namelist()
 assert b'pathologic_change_quarantine' in z.read('BOOT-INF/classes/ru/itmo/pathologic/repository/CriticalOperations.class')
with ZipFile(ROOT/'Pathologic_stages_1_2_3.docx') as z:assert z.testzip() is None
manifest={'checkedOn':'2026-11-30','jarSha256':jar_hash,'jarMatchesHelios':True,
 'reportPages':20,'httpRequests':159,'apiAssertions':219,'sqlAssertions':56,
 'files':[{'path':p.relative_to(ROOT).as_posix(),'bytes':p.stat().st_size,
           'sha256':hashlib.sha256(p.read_bytes()).hexdigest()} for p in files]}
manifest_path=ROOT/'docs/delivery-manifest.json'
manifest_path.write_text(json.dumps(manifest,ensure_ascii=False,indent=2),encoding='utf-8')
files=[p for p in files if p!=manifest_path]+[manifest_path]
archive=ROOT/'Pathologic_stage_3.zip'
with ZipFile(archive,'w',ZIP_DEFLATED) as z:
 for p in files:z.write(p,p.relative_to(ROOT).as_posix())
with ZipFile(archive) as z:assert z.testzip() is None
OUTPUT.mkdir(parents=True,exist_ok=True)
for p in [archive,ROOT/'Pathologic_stages_1_2_3.docx',ROOT/'README.md',ROOT/'docs/class-architecture.svg']:
 shutil.copyfile(p,OUTPUT/p.name)
print(json.dumps({'archive':str(archive),'bytes':archive.stat().st_size,'files':len(files),
 'jarSha256':jar_hash,'outputs':str(OUTPUT)},ensure_ascii=False))
