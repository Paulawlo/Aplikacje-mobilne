from pathlib import Path
import os,subprocess,sys,time,xml.etree.ElementTree as ET,re
base=Path(__file__).resolve().parents[2]
adb=Path(os.environ.get('ANDROID_HOME',str(Path.home()/'AppData/Local/Android/Sdk')))/'platform-tools/adb.exe'
serial=sys.argv[1];api=int(sys.argv[2]);pkg='pl.edu.pwr.penguin.ocrtest'
assert (serial,api) in [('emulator-5582',26),('emulator-5584',35)]
out=base/'ocr/evidence'/f'api{api}';out.mkdir(exist_ok=True)
def call(*args):return subprocess.check_output([str(adb),'-s',serial,*args],stderr=subprocess.STDOUT,timeout=120)
for _ in range(90):
    if call('shell','getprop','sys.boot_completed').strip()==b'1':break
    time.sleep(1)
for apk in ['app/build/outputs/apk/debug/app-debug.apk','app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk']:
    assert b'Success' in call('install','-r',str(base/apk))
assert b'Success' in call('shell','pm','clear',pkg)
if api>=33:call('shell','pm','grant',pkg,'android.permission.POST_NOTIFICATIONS')
call('shell','settings','put','system','font_scale','1.0')
for key in ['window_animation_scale','transition_animation_scale','animator_duration_scale']:call('shell','settings','put','global',key,'0')
call('emu','gsm','data','unregistered')
if api==26:
    call('shell','am','start','-a','android.settings.WIFI_SETTINGS');time.sleep(1)
    call('shell','uiautomator','dump','/sdcard/ocr-wifi.xml')
    tree=ET.fromstring(call('exec-out','cat','/sdcard/ocr-wifi.xml'))
    switch=next(n for n in tree.iter('node') if n.get('class')=='android.widget.Switch')
    if switch.get('checked')=='true':
        c=list(map(int,re.findall(r'\d+',switch.get('bounds'))));call('shell','input','tap',str((c[0]+c[2])//2),str((c[1]+c[3])//2))
    call('shell','input','keyevent','4')
else:
    call('shell','cmd','connectivity','airplane-mode','enable');call('shell','svc','wifi','disable');call('shell','svc','data','disable')
for _ in range(30):
    network=call('shell','dumpsys','connectivity').decode('utf-8','replace')
    if 'Active default network: none' in network:break
    time.sleep(.5)
assert 'Active default network: none' in network
(out/'offline-connectivity.txt').write_text(network,encoding='utf-8')
print('OFFLINE confirmed',api,flush=True)
result=call('shell','am','instrument','-w',pkg+'.test/androidx.test.runner.AndroidJUnitRunner')
(out/'instrumentation.txt').write_bytes(result)
print(result.decode('utf-8','replace'),flush=True)
assert b'OK (21 tests)' in result
(out/'ocr-tests.jsonl').write_bytes(call('exec-out','run-as',pkg,'cat','files/ocr-tests.jsonl'))
print('COMPLETE',api,flush=True)
