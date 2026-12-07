"""Download a small, attributed public pilot set. Own camera photos remain a separate future set."""
from pathlib import Path
import urllib.request,urllib.parse,json,csv,hashlib,time
base=Path(__file__).parent
assets=base/'app/src/androidTest/assets/corpus'
assets.mkdir(parents=True,exist_ok=True)
report=base/'testy-ml'
report.mkdir(exist_ok=True)
def get(url):
    req=urllib.request.Request(url,headers={'User-Agent':'PenguinHabits-coursework/0.1 (local Android ML evaluation; educational)'})
    with urllib.request.urlopen(req,timeout=45) as response:return response.read()
titles=['Open book 1 (Unsplash).jpg','Newspapers2.jpg','Newspaper .jpg','Newspaper Titles.jpg','World newspaper.jpg','Newspaper.jpg']
rows=[]
for i,title in enumerate(titles):
    cache=report/f'metadata-{i}.json'
    try:
        if cache.exists():meta=json.loads(cache.read_text(encoding='utf-8'))
        else:
            query=urllib.parse.urlencode(dict(action='query',format='json',prop='imageinfo',titles='File:'+title,iiprop='url|extmetadata',iiurlwidth=1280))
            meta=json.loads(get('https://commons.wikimedia.org/w/api.php?'+query));cache.write_text(json.dumps(meta,ensure_ascii=False,indent=2),encoding='utf-8')
        info=next(iter(meta['query']['pages'].values()))['imageinfo'][0]
        name=f'paper-{i}.jpg';path=assets/name
        if not path.exists():path.write_bytes(get(info.get('thumburl',info['url'])))
        extra=info.get('extmetadata',{})
        rows.append(dict(id=f'paper-{i}',split='calibration' if i<3 else 'validation',expected='PAPER',file=name,source=info['descriptionurl'],author=extra.get('Artist',{}).get('value',''),license=extra.get('LicenseShortName',{}).get('value',''),sha256=hashlib.sha256(path.read_bytes()).hexdigest()))
        print('Downloaded',name)
    except Exception as e: print('FAILED',title,str(e));raise
    time.sleep(.5)
for i,name in enumerate(['coffee.png','astronaut.png','chelsea.png','rocket.jpg','camera.png','hubble_deep_field.jpg']):
    url='https://raw.githubusercontent.com/scikit-image/scikit-image/main/skimage/data/'+name
    path=assets/name
    if not path.exists():
        try:path.write_bytes(get(url))
        except Exception:path.write_bytes(get('https://raw.githubusercontent.com/scikit-image/scikit-image/v0.24.0/skimage/data/'+name))
    rows.append(dict(id=f'other-{i}',split='calibration' if i<3 else 'validation',expected='OTHER',file=name,source='https://scikit-image.org/docs/stable/api/skimage.data.html',author='See scikit-image data attribution',license='See SOURCES.md',sha256=hashlib.sha256(path.read_bytes()).hexdigest()))
    print('Downloaded',name)
with (report/'manifest.csv').open('w',encoding='utf-8',newline='') as f:
    w=csv.DictWriter(f,fieldnames=rows[0].keys());w.writeheader();w.writerows(rows)
(assets/'manifest.json').write_text(json.dumps(rows,ensure_ascii=False,indent=2),encoding='utf-8')
print('Prepared',len(rows),'independent source images; no transformed duplicates across splits.')
