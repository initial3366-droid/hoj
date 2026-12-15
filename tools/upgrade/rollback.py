"""Exercise a real Redis/v1 submission after the durable queue drains."""
import json
import os
import pathlib
import subprocess
import time
import requests

work = pathlib.Path(os.environ['WORK'])
def sql(query):
    return subprocess.check_output(['mysql','--no-defaults','--host=localhost','--protocol=socket',
        '--socket='+str(work/'mysql.sock'),'-uroot','-BN','hoj','-e',query],
        env=dict(os.environ,MYSQL_PWD=os.environ['MYSQL_ROOT_PASSWORD']),text=True).strip()
assert sql('SELECT @@port')=='29306'
assert sql("SELECT COUNT(*) FROM judge_task WHERE state IN ('RUNNING','READY')")=='0'
pid=int((work/'DataBackup.pid').read_text())
assert os.environ['ROOT']+'/hoj-springboot/DataBackup/target/' in subprocess.check_output(['ps','-p',str(pid),'-o','args='],text=True)
os.kill(pid,15)
for _ in range(100):
    if subprocess.run(['ps','-p',str(pid)],stdout=subprocess.DEVNULL).returncode: break
    time.sleep(.1)
else: raise AssertionError('API did not stop')
subprocess.Popen(['bash',os.environ['ROOT']+'/tools/upgrade/start.sh','DataBackup'],
                 env=dict(os.environ,HOJ_DURABLE_ACCEPT='false',HOJ_PASSWORD_UPGRADE='false'),stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
base='http://127.0.0.1:29688/api/'
for _ in range(90):
    try:
        if requests.get(base+'get-website-config',timeout=2).json()['status']==200: break
    except requests.RequestException: pass
    time.sleep(.5)
r=requests.post(base+'login',json={'username':'student','password':'LocalFixture21'},timeout=8)
r=requests.post(base+'submit-problem-judge',headers={'Authorization':r.headers['Authorization']},
                json={'cid':0,'pid':'P1000','isRemote':False,'language':'C',
                      'code':'#include<stdio.h>\nint main(){int a,b;scanf("%d%d",&a,&b);printf("%d",a+b);}'}, timeout=10)
assert r.json()['status']==200, r.status_code
i=int(r.json()['data']['submitId'])
for _ in range(100):
    if sql(f'SELECT status FROM judge WHERE submit_id={i}')=='0': break
    time.sleep(.2)
else: raise AssertionError('Legacy judge did not reach AC')
assert sql(f'SELECT COUNT(*) FROM judge_task WHERE submit_id={i}')=='0'
assert sql(f'SELECT COUNT(*) FROM judge_case WHERE submit_id={i}')=='2'
(work/'evidence/rollback.json').write_text(json.dumps({'legacy_redis_v1':'AC','cases':2,'durable_rows':0}))
print('Rollback to Redis/v1 passed')
