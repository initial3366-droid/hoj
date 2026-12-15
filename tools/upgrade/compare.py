"""Compare matching local runs. No measurements from outside the fixture are included."""
import json
import math
import pathlib
import statistics
import sys

def summarize(root, flag):
    folder=pathlib.Path(root)
    result=json.loads((folder/'verification.json').read_text())
    assert result['signal']==flag and (result['clients'],result['slots'])==(4,2)
    runs=result['four_clients_two_slots']
    values=sorted(t for row in runs for t in row['latencies_ms'])
    assert len(values)==24 and len(runs)==3
    return {
        'samples':len(values),
        'median_ms':statistics.median(values),
        'p95_ms':values[math.ceil(len(values)*.95)-1],
        'max_ms':max(values),
        'submissions_per_second':round(len(values)*1000/sum(r['elapsed_ms'] for r in runs),2)
    }

def hashes(root):
    return [line.split()[0] for line in (pathlib.Path(root)/'sha256.txt').read_text().splitlines()]

a,b=sys.argv[1:]
if hashes(a)!=hashes(b): raise SystemExit('Mismatched builds')
before=summarize(a,'false')
after=summarize(b,'true')
print(json.dumps({'clients':4,'slots':2,'poll_500ms':before,'signal_and_poll':after,
    'median_reduction_percent':round((1-after['median_ms']/before['median_ms'])*100,1)},indent=2))
