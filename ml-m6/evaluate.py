"""Select an acceptance threshold using calibration rows only, then report held-out rows."""
from pathlib import Path
import json,csv,statistics

base=Path(__file__).parent
rows=[json.loads(line) for line in (base/'raw-results.jsonl').read_text(encoding='utf-8-sig').splitlines() if line.strip()]
assert len({r['sha256'] for r in rows})==len(rows),'Same source image repeated across splits'
def paper(r):return max((x['confidence'] for x in r['labels'] if x['text'].lower()=='paper'),default=0)
cal=[r for r in rows if r['split']=='calibration']
candidates=[.55,.60,.65,.70,.75,.80,.85,.90]
def score(t):
    tp=sum(r['expected']=='PAPER' and paper(r)>=t for r in cal)
    fp=sum(r['expected']=='OTHER' and paper(r)>=t for r in cal)
    return tp-5*fp,t  # Conservative tie-break; no validation values participate.
threshold=max(candidates,key=score)
def decision(r):
    if paper(r)>=threshold:return 'POSITIVE'
    if paper(r)>=.35:return 'UNCERTAIN'
    if any(x['text'].lower()!='paper' and x['confidence']>=.70 for x in r['labels']):return 'NEGATIVE'
    return 'UNCERTAIN'
summary={'threshold':threshold,'uncertain_threshold':.35,'other_threshold':.70,'selection':'calibration only; TP - 5*FP; highest threshold on ties','candidates':candidates,'splits':{}}
for split in ['calibration','validation']:
    data=[r for r in rows if r['split']==split]
    counts={actual:{d:sum(r['expected']==actual and decision(r)==d for r in data) for d in ['POSITIVE','NEGATIVE','UNCERTAIN','ERROR']} for actual in ['PAPER','OTHER']}
    positives=sum(r['expected']=='PAPER' for r in data);negatives=len(data)-positives
    counts.update(n=len(data),positives=positives,negatives=negatives,false_accepts=counts['OTHER']['POSITIVE'],false_rejects_strict=counts['PAPER']['NEGATIVE'],positive_not_accepted=positives-counts['PAPER']['POSITIVE'],mean_ms=round(statistics.mean(r['elapsed_ms'] for r in data),1))
    summary['splits'][split]=counts
flat=[]
for r in rows:
    flat.append(dict(id=r['id'],split=r['split'],expected=r['expected'],decision=decision(r),paper_confidence=round(paper(r),5),elapsed_ms=r['elapsed_ms'],top_labels='; '.join(f"{x['text']}={x['confidence']:.3f}" for x in r['labels'][:8])))
with (base/'wyniki.csv').open('w',encoding='utf-8-sig',newline='') as f:
    w=csv.DictWriter(f,fieldnames=flat[0]);w.writeheader();w.writerows(flat)
(base/'summary.json').write_text(json.dumps(summary,indent=2),encoding='utf-8')
print(json.dumps(summary,indent=2))
