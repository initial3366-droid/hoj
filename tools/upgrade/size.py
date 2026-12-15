"""Non-blank source lines in a checkout, including tooling, tests, configs and SQL."""
import collections, json, pathlib, subprocess, sys
root=pathlib.Path(sys.argv[1] if len(sys.argv)>1 else '.').resolve()
if (root/'.git').exists():
    names=subprocess.check_output(['git','ls-files','-co','--exclude-standard','-z'],cwd=root)
    paths=[root/name for name in names.decode().split('\0') if name]
else:
    paths=root.rglob('*')
stats=collections.Counter()
suffixes=set('.java .vue .js .ts .xml .sql .css .html .yml .yaml .json .sh .py .less .scss .properties'.split())
for path in paths:
    rel=path.relative_to(root)
    if not path.is_file() or path.name=='package-lock.json' or not (path.suffix in suffixes or path.name.startswith('Dockerfile')): continue
    if {'node_modules','target','dist','.git'} & set(rel.parts) or rel.as_posix().startswith('hoj-scrollBoard/bootstrap/'): continue
    lines=sum(1 for line in path.read_bytes().splitlines() if line.strip())
    module=rel.parts[0] if rel.parts[0]!='hoj-springboot' else '/'.join(rel.parts[:2])
    stats[module]+=lines
print(json.dumps(dict(total=sum(stats.values()),modules=stats),indent=2,sort_keys=True))
