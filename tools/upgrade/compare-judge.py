"""Aggregate judge-only E2E runs. Keep settings, sample counts and correctness checks comparable."""
import argparse
import collections
import json
import math
import re
from pathlib import Path


def read(folder):
    def load(name):
        return json.loads((folder / name).read_text())

    perf = load('benchmark.json')
    data = perf.pop('workloads')
    checks = load('results.json')
    labels = load('submissions.json')
    signatures = [line.split()[0] for line in (folder/'sha256.txt').read_text().splitlines()]
    if len(signatures) != 4 or checks['submissions'] != len(labels):
        raise ValueError(f'Incomplete judge workload in {folder}')
    stages = collections.defaultdict(collections.Counter)
    seen = set()
    for line in (folder/'events.log').read_text().splitlines():
        match = re.search(r'submit=(\d+) stage=compile ms=\d+ outcome=(\S+)', line)
        if match:
            sid, result = match.groups()
            if sid in seen:
                raise ValueError(f'Repeated compile for {sid}')
            stages[labels[sid]][result] += 1
            seen.add(sid)
    if seen != set(labels):
        raise ValueError(f'Incomplete compile trace in {folder}')
    settings = dict(jars=signatures[:2], sandbox=(folder/'sandbox.txt').read_text().strip(),
                    reuse=(folder/'reuse.txt').read_text().strip())
    facts = dict(workload=signatures[2:], config=perf, results=checks,
                 clients={k:v['clients'] for k,v in data.items()}, samples={k:v['samples'] for k,v in data.items()})
    return settings, facts, data, stages


def aggregate(folders):
    runs = [read(p) for p in folders]
    settings, facts = runs[0][:2]
    if any(run[:2] != (settings, facts) for run in runs):
        raise ValueError('Each group must use identical binaries, sandbox, policies and workloads')
    result = {}
    total, elapsed = 0, 0
    for key, n in facts['samples'].items():
        rounds = [r for _, _, data, _ in runs for r in data[key]['runs']]
        samples = sorted(ms for r in rounds for ms in r['latencies_ms'])
        times = sum(r['ms'] for r in rounds)
        outcomes = sum((stages[key] for _, _, _, stages in runs), collections.Counter())
        if len(rounds) != len(runs)*3 or len(samples) != len(runs)*n or outcomes.total() != len(samples):
            raise ValueError(f'Incomplete samples for {key}')
        total += len(samples)
        elapsed += times
        result[key] = dict(samples=len(samples), per_second=1000*len(samples)/times,
                           p95_ms=samples[math.ceil(.95*len(samples))-1], compiles=outcomes)
    result['mix'] = dict(samples=total, per_second=1000*total/elapsed)
    return settings, facts, result


parser = argparse.ArgumentParser(description=__doc__)
for flag in ('--before','--after'):
    parser.add_argument(flag, type=Path, nargs='+', required=True)
args = parser.parse_args()
old, facts, a = aggregate(args.before)
new, check, b = aggregate(args.after)
if facts != check or len(args.before) != len(args.after):
    raise ValueError('Unequal workload, concurrency, rounds or results')
ratios = {key:b[key]['per_second']/a[key]['per_second'] for key in a}
print(json.dumps(dict(before=old, after=new, checks=facts, workloads={
    k:dict(before=a[k], after=b[k], factor=v, increase_percent=100*(v-1), reached_11x=v>=11)
    for k,v in ratios.items()}), indent=2))
