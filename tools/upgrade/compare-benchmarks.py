"""Compare identical HTTP and sandbox runs. Report the measured mix separately from each path."""
import argparse
import json
import math
from pathlib import Path


def load(directory):
    suite = (directory/'sha256.txt').read_text().splitlines()
    workload, = [line.split()[0] for line in suite if line.endswith('/benchmark.py')]
    metrics = json.loads((directory/'benchmark.json').read_text())
    checks = json.loads((directory/'results.json').read_text())
    events = (directory/'events.log').read_text().splitlines()
    reused = [line for line in events if 'stage=compile ' in line and 'outcome=reused' in line]
    runs = metrics.pop('workloads')
    return (workload, metrics, checks), runs, len(reused)


def rate(before, after):
    factor = after / before
    return dict(before_per_s=round(before, 3), after_per_s=round(after, 3), factor=round(factor, 3),
                increase_percent=round(100*(factor-1), 2), reached_triple=factor >= 3)


def compare(old, new):
    facts, a, old_hits = load(old)
    other, b, new_hits = load(new)
    if facts != other or a.keys() != b.keys():
        raise SystemExit('Different workload, configuration or returned data')
    total = 0
    elapsed = [0, 0]
    paths = {}
    for key, left in a.items():
        right = b[key]
        if any(left[k] != right[k] for k in ['samples', 'clients']):
            raise SystemExit('Mismatched concurrency or sample count')
        samples = left['samples']
        total += samples
        rates = []
        p95 = []
        for i, row in enumerate((left, right)):
            values = sorted(t for turn in row['runs'] for t in turn['latencies_ms'])
            if len(values) != samples or len(row['runs']) != 3:
                raise SystemExit('Incomplete sample')
            ms = sum(turn['ms'] for turn in row['runs'])
            elapsed[i] += ms
            rates.append(1000*samples/ms)
            p95.append(values[math.ceil(.95*samples)-1])
        paths[key] = dict(samples=samples, clients=left['clients'], **rate(*rates),
                          before_p95_ms=p95[0], after_p95_ms=p95[1])
    return dict(workload_sha256=facts[0], settings=facts[1], results_equal=True,
                reused_before=old_hits, reused_after=new_hits, workloads=paths,
                sequential_mix=dict(samples=total, before_ms=round(elapsed[0],2), after_ms=round(elapsed[1],2),
                                    **rate(*(total*1000/ms for ms in elapsed))))


parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('before', type=Path)
parser.add_argument('after', type=Path)
args = parser.parse_args()
print(json.dumps(compare(args.before,args.after), indent=2))
