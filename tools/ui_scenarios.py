from pathlib import Path
import subprocess,time,re,json,sys,xml.etree.ElementTree as ET,sqlite3,os
sys.stdout.reconfigure(encoding='utf-8')
base=Path(__file__).resolve().parent.parent
adb=Path(os.environ.get('ANDROID_HOME',str(Path.home()/'AppData/Local/Android/Sdk')))/'platform-tools/adb.exe'
pkg='pl.edu.pwr.penguin.m7test'
serial=sys.argv[1];api=sys.argv[2]
assert serial in ['emulator-5582','emulator-5584']
out=base/'evidence'/f'api{api}';out.mkdir(exist_ok=True)
checks=[]
def call(*args):
    for attempt in range(3):
        try:return subprocess.check_output([str(adb),'-s',serial,*args],stderr=subprocess.STDOUT,timeout=60)
        except subprocess.CalledProcessError as e:
            if e.returncode!=137 or attempt==2:raise
            time.sleep(1)
def tree():
    for _ in range(5):
        result=call('shell','uiautomator','dump','/sdcard/m7-ui.xml')
        if b'dumped to' in result:return ET.fromstring(call('exec-out','cat','/sdcard/m7-ui.xml'))
        time.sleep(.5)
    raise AssertionError(result)
def texts():return [n.get('text') or n.get('content-desc') for n in tree().iter('node') if n.get('text') or n.get('content-desc')]
def tap(node):
    c=list(map(int,re.findall(r'\d+',node.get('bounds'))));call('shell','input','tap',str((c[0]+c[2])//2),str((c[1]+c[3])//2));time.sleep(.6)

def scroll_content():
    nodes=[n for n in tree().iter('node') if n.get('scrollable')=='true']
    if not nodes:
        time.sleep(.5)
        return
    c=list(map(int,re.findall(r'\d+',nodes[0].get('bounds'))))
    x=(c[0]+c[2])//2
    call('shell','input','swipe',str(x),str(c[3]-30),str(x),str(max(c[1]+60,c[3]-(c[3]-c[1])//2)),'350')
def click(text,scroll=False):
    for _ in range(12 if scroll else 3):
        for n in tree().iter('node'):
            if text in [n.get('text'),n.get('content-desc')]:tap(n);return
        if scroll:scroll_content()
        else:time.sleep(.5)
    raise AssertionError('Missing '+text+': '+str(texts()))
def back():call('shell','input','keyevent','4');time.sleep(.3)
def shot(name):(out/(name+'.png')).write_bytes(call('exec-out','screencap','-p'))
def check(name,condition=True):
    assert condition,name
    checks.append({'scenario':name,'status':'PASS','api':int(api),'device':serial})
    (out/'results.json').write_text(json.dumps(checks,ensure_ascii=False,indent=2),encoding='utf-8')
    print('PASS',api,name,flush=True)

def reminder_switch():
    for _ in range(10):
        switches=[n for n in tree().iter('node') if n.get('content-desc')=='Codzienne przypomnienie' and n.get('checkable')=='true']
        if switches:return switches[0]
        scroll_content()
    raise AssertionError('Reminder switch missing')
def start():call('shell','am','start','-n',pkg+'/pl.edu.pwr.penguin.MainActivity');time.sleep(1)
def network(enabled):
    if int(api)==26:
        # This API 26 image kills the legacy svc wifi process (exit 137).
        # Toggle the actual system switch instead of treating that as offline.
        call('shell','am','start','-a','android.settings.WIFI_SETTINGS');time.sleep(.5)
        switches=[n for n in tree().iter('node') if n.get('class')=='android.widget.Switch']
        assert switches,'Wi-Fi system switch missing: '+str(texts())
        switch=switches[0]
        if (switch.get('checked')=='true')!=enabled:tap(switch)
        time.sleep(1);back()
    else:
        call('shell','cmd','connectivity','airplane-mode','disable' if enabled else 'enable')
        call('shell','svc','wifi','enable' if enabled else 'disable')
        call('shell','svc','data','enable' if enabled else 'disable')
    if not enabled:
        for _ in range(20):
            info=call('shell','dumpsys','connectivity').decode('utf-8','replace')
            if 'Active default network: none' in info:break
            time.sleep(.5)
        (out/'offline-connectivity.txt').write_text(info,encoding='utf-8')
        assert 'Active default network: none' in info,'Device is not offline'
def amount(value):
    field=next(n for n in tree().iter('node') if n.get('class')=='android.widget.EditText')
    tap(field);call('shell','input','text',value);back()

# All destructive setup applies only to our isolated package on test emulators.
try:(out/'ml-evaluation.jsonl').write_bytes(call('exec-out','run-as',pkg,'cat','files/ml-evaluation.jsonl'))
except subprocess.CalledProcessError:pass
assert b'Success' in call('shell','pm','clear',pkg)
call('shell','wm','size','640x1280');call('shell','wm','density','320')
call('shell','settings','put','system','font_scale','1.0')
network(False)
ml=call('shell','am','instrument','-w','-e','class','pl.edu.pwr.penguin.Milestone6InstrumentedTest#evaluateBundledModelOnSeparatePilotSplits',pkg+'.test/androidx.test.runner.AndroidJUnitRunner')
(out/'model-offline-test.txt').write_bytes(ml);assert b'OK (1 test)' in ml,ml
(out/'ml-evaluation.jsonl').write_bytes(call('exec-out','run-as',pkg,'cat','files/ml-evaluation.jsonl'))
start();shot('welcome');click('Rozpocznij',True);check('UI01-czysta-instalacja-offline','Co pomaga Ci wrócić?' in texts())
click('Spokojne wsparcie');click('Dalej')
click('Nie wiem');click('8 lub więcej');back();click('Dalej')
check('UI02-ankieta-zachowana-po-powrocie','8 lub więcej' in texts())
click('Zobacz propozycje',True);check('UI03-propozycje-na-podstawie-ankiety',any(n.get('text')=='8' for n in tree().iter('node')))
click('Zapisz mój plan',True);check('UI04-zapis-trzech-nawykow','Twój dzień' in texts());shot('home')
click('Dodaj wynik: Czytanie',True);amount('4')
click('Włącz noc');check('UI05-motyw-zachowuje-formularz',any(n.get('text')=='4' for n in tree().iter('node')))
click('Włącz dzień');click('Zrób zdjęcie',True)
for _ in range(8):
    labels=texts()
    if any('location' in t.lower() for t in labels) and 'DENY' in labels:click('DENY')
    elif 'ALLOW' in labels:click('ALLOW')
    elif 'Allow' in labels:click('Allow')
    elif 'While using the app' in labels:click('While using the app')
    elif 'No thanks' in labels:click('No thanks')
    elif 'NEXT' in labels:click('NEXT')
    elif 'GOT IT' in labels:click('GOT IT')
    else:break
activity=call('shell','dumpsys','activity','activities').decode('utf-8','replace')
check('UI06-aparat-systemowy','camera' in activity.lower())
back();check('UI07-anulowanie-aparatu-zachowuje-wynik',any(n.get('text')=='4' for n in tree().iter('node')))
click('Zapisz ręcznie bez weryfikacji zdjęciem',True);click('Historia')
check('UI08-historia-status-i-punkty',any('bez weryfikacji' in t for t in texts()) and any('8 pkt' in t for t in texts()));shot('history-offline')
call('shell','am','force-stop',pkg);start();click('Historia')
check('UI09-restart-offline-zachowuje-historie',any('8 pkt' in t for t in texts()))
click('Nawyki');click('Dodaj wynik: Sen',True);amount('7');click('Zapisz wynik',True)
click('Ustawienia');click('Sposób motywowania');click('Konkretny cel');click('Wróć')
check('UI10-anulowanie-motywacji','Spokojne wsparcie' in texts())
click('Sposób motywowania');click('Konkretny cel');click('Zapisz wybór')
check('UI11-zapis-motywacji','Konkretny cel' in texts())
click('Nawyki');click('Archiwizuj',True);check('UI12-potwierdzenie-archiwizacji','Archiwizować nawyk?' in texts());click('Zostaw')
click('Archiwizuj',True);buttons=[n for n in tree().iter('node') if n.get('text')=='Archiwizuj'];tap(buttons[-1])
click('Historia');click('Archiwum');check('UI13-archiwalna-historia-zachowana',any('8 pkt' in t for t in texts()))
network(True)
call('shell','am','force-stop',pkg)
dbfile=out/'local-check.db';dbfile.write_bytes(call('exec-out','run-as',pkg,'cat','databases/penguin.db'))
for suffix in ['-wal','-shm']:
    try:Path(str(dbfile)+suffix).write_bytes(call('exec-out','run-as',pkg,'cat','databases/penguin.db'+suffix))
    except subprocess.CalledProcessError:pass
with sqlite3.connect(dbfile) as db:
    entries=db.execute('SELECT COUNT(*) FROM entries').fetchone()[0]
    pending=db.execute('SELECT COUNT(*) FROM pending_operations WHERE status="WAITING_FOR_BACKEND"').fetchone()[0]
    check('UI14-powrot-sieci-bez-utraty-i-bez-pozorowanej-synchronizacji',entries==2 and pending==2)
start();click('Ustawienia')
for _ in range(5):
    switches=[n for n in tree().iter('node') if n.get('content-desc')=='Codzienne przypomnienie' and n.get('checkable')=='true']
    if switches:break
    call('shell','input','swipe','320','1000','320','550','300')
assert switches,'Reminder switch missing: '+str(texts())
switch=switches[0]
tap(switch)
if int(api)>=33:
    labels=texts()
    deny=next((x for x in ["Don't allow","Don’t allow","Nie zezwalaj"] if x in labels),None)
    assert deny,labels
    click(deny)
    for _ in range(6):
        if any('zablokowane' in t for t in texts()):break
        scroll_content()
    check('UI15-odmowa-powiadomien-obsluzona',any('zablokowane' in t for t in texts()))
    call('shell','am','force-stop',pkg);start();click('Ustawienia')
    tap(reminder_switch())
    labels=texts();allow=next((x for x in ['Allow','Zezwól'] if x in labels),None)
    assert allow,labels
    click(allow)
click('Wyślij próbne przypomnienie',True)
check('UI16-prawdziwe-powiadomienie', 'Chwila na Twoje nawyki' in call('shell','dumpsys','notification','--noredact').decode('utf-8','replace'))
call('shell','settings','put','system','font_scale','1.8');time.sleep(1)
for label,name in [('Nawyki','home-large-text'),('Historia','history-large-text'),('Grupa','group-large-text'),('Ustawienia','settings-large-text')]:
    click(label);check('UI17-duzy-tekst-'+label,any(label==t or (label=='Nawyki' and t=='Twój dzień') for t in texts()));shot(name)
click('Godzina · 19:00',True);click('Anuluj');check('UI18-duzy-tekst-dialog-godziny')
call('shell','settings','put','system','font_scale','1.0')
call('shell','am','force-stop',pkg);start();click('Nawyki')
print('COMPLETE',api,len(checks),'scenarios',flush=True)
