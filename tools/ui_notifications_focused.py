from pathlib import Path
source=(Path(__file__).parent/'ui_scenarios.py').read_text(encoding='utf-8')
exec(source.split('# All destructive setup')[0])
assert api=='35'
checks=json.loads((out/'results.json').read_text(encoding='utf-8'))
for _ in range(6):
    if any('zablokowane' in t for t in texts()):break
    scroll_content()
check('UI15-odmowa-powiadomien-obsluzona',any('zablokowane' in t for t in texts()))
shot('notification-denied')
call('shell','am','force-stop',pkg);start();click('Ustawienia')
tap(reminder_switch())
click('Allow')
exec(source[source.index("click('Wyślij próbne przypomnienie',True)"):])
