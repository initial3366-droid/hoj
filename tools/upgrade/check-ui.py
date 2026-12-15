"""Record the original UI files and optionally verify them against a pre-upgrade checkout."""
import gzip
import hashlib
import json
import os
from pathlib import Path

work = Path(os.environ['WORK'])
site = work/'site'
app = Path(os.environ['ROOT'])/'hoj-vue'
if not (site/'index.html').is_file() or (site/'submissions').exists():
    raise SystemExit('Expected a single hoj-vue application')
if any(b'modern-status' in f.read_bytes() for f in (site/'assets'/'js').glob('*.js')):
    raise SystemExit('Unexpected preview link in the site')

def digest(p):
    return hashlib.sha256(p.read_bytes()).hexdigest()

def ui(root):
    files = {}
    for folder in ('src','public'):
        for path in (root/folder).rglob('*'):
            if not path.is_file() or path.name == '.DS_Store':
                continue
            name = path.relative_to(root).as_posix()
            # Only API organization and the compatibility redirect may differ.
            if name in ('src/common/api.js','src/router/ojRoutes.js') or name.startswith('src/common/api/'):
                continue
            files[name] = digest(path)
    return files

def assets(root):
    for archive in root.rglob('*.gz'):
        if gzip.decompress(archive.read_bytes()) != archive.with_suffix('').read_bytes():
            raise SystemExit('Invalid gzip copy: '+archive.name)
    return {name:sorted(digest(p) for p in (root/'assets'/name).rglob('*') if p.is_file() and p.name != '.DS_Store' and p.suffix != '.gz')
            for name in ('css','img','fonts')}

files = ui(app)
summary = {'app':'hoj-vue','vue_components':sum(p.endswith('.vue') for p in files),
           'source_files':len(files),'preview_app':False}
if os.environ.get('UI_BASELINE'):
    original = ui(Path(os.environ['UI_BASELINE']))
    changed = [p for p in sorted(original.keys() | files.keys()) if original.get(p)!=files.get(p)]
    if changed:
        raise SystemExit('UI source differences: '+str(changed))
    summary['source_match']=True
if os.environ.get('UI_BASELINE_SITE'):
    current = assets(site)
    original = assets(Path(os.environ['UI_BASELINE_SITE']))
    if os.environ.get('UI_REBUNDLE') == '1':
        if not summary.get('source_match'):
            raise SystemExit('Rebundled UI requires matching original sources')
        if original['fonts'] != current['fonts'] or original['img'] != current['img']:
            raise SystemExit('Font/image content differs from baseline')
        summary['css_rebundled'] = {'before':len(original.pop('css')), 'after':len(current.pop('css'))}
    if original!=current:
        raise SystemExit('Asset differences: '+str([k for k in current if original[k]!=current[k]]))
    summary['matched_build_assets']={k:len(v) for k,v in current.items()}
(work/'evidence'/'ui-files.sha256').write_text(''.join(f'{files[name]}  {name}\n' for name in sorted(files)))
(work/'evidence'/'ui.json').write_text(json.dumps(summary,indent=2)+'\n')
print(summary)
