from pathlib import Path
import os,subprocess,sys,time,json,re,xml.etree.ElementTree as ET
from PIL import Image,ImageDraw,ImageFont
sys.stdout.reconfigure(encoding='utf-8')
base=Path(__file__).resolve().parents[2]
adb=Path(os.environ.get('ANDROID_HOME',str(Path.home()/'AppData/Local/Android/Sdk')))/'platform-tools/adb.exe';serial='emulator-5584';pkg='pl.edu.pwr.penguin.ocrtest'
out=base/'evidence/ui';out.mkdir(exist_ok=True)
checks=[]
def call(*args):return subprocess.check_output([str(adb),'-s',serial,*args],stderr=subprocess.STDOUT,timeout=60)
def tree():
    for _ in range(8):
        value=call('shell','uiautomator','dump','/sdcard/ocr-ui.xml')
        if b'dumped to' in value:return ET.fromstring(call('exec-out','cat','/sdcard/ocr-ui.xml'))
        time.sleep(.5)
    raise AssertionError('Cannot read UI tree')
def labels():return [n.get('text') or n.get('content-desc') for n in tree().iter('node') if n.get('text') or n.get('content-desc')]
def tap(n):
    c=list(map(int,re.findall(r'\d+',n.get('bounds'))));call('shell','input','tap',str((c[0]+c[2])//2),str((c[1]+c[3])//2));time.sleep(.6)
def scroll():
    n=next((n for n in tree().iter('node') if n.get('scrollable')=='true'),None)
    if n is None:time.sleep(.5);return
    c=list(map(int,re.findall(r'\d+',n.get('bounds'))));x=(c[0]+c[2])//2
    call('shell','input','swipe',str(x),str(c[3]-30),str(x),str((c[1]+c[3])//2),'300')
def click(value,scrolling=False,partial=False):
    for _ in range(18 if scrolling else 8):
        for n in tree().iter('node'):
            text=n.get('text') or n.get('content-desc') or ''
            if text==value or (partial and value in text):tap(n);return
        if scrolling:scroll()
        else:time.sleep(.5)
    raise AssertionError('Missing '+value+': '+str(labels()))
def check(name,condition=True):
    assert condition,name
    checks.append({'scenario':name,'status':'PASS'})
    (out/'results.json').write_text(json.dumps(checks,ensure_ascii=False,indent=2),encoding='utf-8');print('PASS',name,flush=True)
def shot(name):(out/(name+'.png')).write_bytes(call('exec-out','screencap','-p'))
def pick(name):
    click('Galeria',True)
    time.sleep(1)
    for _ in range(4):
        file_node=next((n for n in tree().iter('node') if (n.get('content-desc') or '').startswith(name)),None)
        if file_node is not None:
            # Grid tile centre overlaps the separate preview icon on this Android image.
            c=list(map(int,re.findall(r'\d+',file_node.get('bounds'))))
            call('shell','input','tap',str(c[0]+25),str(c[3]-20));time.sleep(.7);return
        if name in labels():click(name);return
        ls=labels()
        if any(s in ls for s in ['Show roots','Open navigation drawer']):
            click(next(s for s in ['Show roots','Open navigation drawer'] if s in ls));click('Downloads')
        elif 'Downloads' in ls:click('Downloads')
        else:time.sleep(1)
    raise AssertionError('Gallery fixture not found: '+str(labels()))
def wait_result():
    for _ in range(25):
        ls=labels()
        if any(x in ls for x in ['Znaleziono wynik','Wybierz właściwy wynik','Tekst został odczytany','Tekst odczytany, wynik niejasny']):return
        time.sleep(.5)
    raise AssertionError(labels())
font=ImageFont.truetype('C:/Windows/Fonts/arial.ttf',62)
for name,lines in {
    'ocr-steps.jpg':['Steps','8432','Previous steps','6500','Goal 10000'],
    'ocr-sleep.jpg':['Total sleep','7h 30m','REM 1h 20m','Goal 8h'],
    'ocr-reading.jpg':['This is a page from a book.','Reading helps me build a habit.','A small step matters every day.']
}.items():
    im=Image.new('RGB',(1400,1000),'white');draw=ImageDraw.Draw(im)
    for i,line in enumerate(lines):draw.text((60,70+i*130),line,font=font,fill='black')
    p=out/name;im.save(p,quality=96);call('push',str(p),'/sdcard/Download/'+name)
    call('shell','am','broadcast','-a','android.intent.action.MEDIA_SCANNER_SCAN_FILE','-d','file:///sdcard/Download/'+name)
assert b'Success' in call('shell','pm','clear',pkg)
call('shell','wm','size','640x1280');call('shell','wm','density','320');call('shell','settings','put','system','font_scale','1.0')
call('shell','am','start','-n',pkg+'/pl.edu.pwr.penguin.MainActivity')
click('Rozpocznij',True);click('Spokojne wsparcie');click('Dalej');click('Zobacz propozycje',True);click('Zapisz mój plan',True)
check('OCR-UI01-onboarding')
click('Dodaj wynik: Kroki',True);pick('ocr-steps.jpg');wait_result()
check('OCR-UI02-galeria-i-wiele-wynikow','Wybierz właściwy wynik' in labels());shot('steps-choices')
click('Pokaż rozpoznany tekst',True);check('OCR-UI03-podglad-tekstu',any('Previous' in x for x in labels()));shot('text-preview');click('Ukryj rozpoznany tekst',True)
# Return to the top of the entry so a choice already passed by scrolling is reachable.
for _ in range(5):call('shell','input','swipe','320','400','320','1000','300')
click('Użyj: 8432 kroków',True)
for _ in range(8):
    boxes=[n for n in tree().iter('node') if n.get('class')=='android.widget.CheckBox' or (n.get('checkable')=='true' and n.get('checked')=='false')]
    if boxes:tap(boxes[0]);break
    scroll()
else:raise AssertionError('Confirmation checkbox missing')
shot('steps-confirm');click('Zapisz wynik z OCR',True);click('Historia')
check('OCR-UI04-status-i-liczba',any('OCR · odczyt potwierdzony' in x for x in labels()) and any('8432' in x for x in labels()));shot('steps-history')
click('Nawyki');click('Dodaj wynik: Sen',True);pick('ocr-sleep.jpg');wait_result();click('Użyj: 7 godz. 30 min',True)
for _ in range(5):call('shell','input','swipe','320','400','320','1000','300')
check('OCR-UI05-czas-snu','7:30' in labels());shot('sleep-choice')
click('Zapisz ręcznie bez OCR',True);click('Historia');check('OCR-UI06-reczny-zapis-nadal-dziala',any('Wpis ręczny' in x for x in labels()))
click('Nawyki');click('Dodaj wynik: Czytanie',True)
field=next(n for n in tree().iter('node') if n.get('class')=='android.widget.EditText');tap(field);call('shell','input','text','4');call('shell','input','keyevent','4')
pick('ocr-reading.jpg');wait_result();check('OCR-UI07-tekst-strony','Tekst został odczytany' in labels());shot('reading-ocr')
click('Zapisz wynik z OCR',True);click('Historia');check('OCR-UI08-uczciwy-status-czytania',any('liczba stron zadeklarowana' in x for x in labels()));shot('history-all')
call('shell','am','force-stop',pkg);call('shell','am','start','-n',pkg+'/pl.edu.pwr.penguin.MainActivity');click('Historia')
check('OCR-UI09-restart-zachowuje-historie',any('OCR' in x for x in labels()));shot('history-after-restart')
print('COMPLETE UI',len(checks),flush=True)
