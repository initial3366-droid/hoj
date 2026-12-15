"""Exercise fresh services through public HTTP and use MySQL only to observe or inject faults."""
import json
import os
import pathlib
import subprocess
import time
import requests

work = pathlib.Path(os.environ['WORK'])
base = 'http://127.0.0.1:29688/api/'
out = work / 'evidence'
out.mkdir(exist_ok=True)
observations = {'signal':os.environ.get('HOJ_DURABLE_SIGNAL','true'), 'clients':4, 'slots':2}

def sql(statement):
    return subprocess.check_output(['mysql','--no-defaults','--protocol=socket','--host=localhost',
        '--socket='+str(work/'mysql.sock'),'-uroot','-BN','hoj','-e',statement],
        env=dict(os.environ, MYSQL_PWD=os.environ['MYSQL_ROOT_PASSWORD']),text=True).strip()

if sql('SELECT @@port') != '29306':
    raise SystemExit('Expected disposable database')

def record(name, value):
    observations[name] = value
    (out/'verification.json').write_text(json.dumps(observations,indent=2,ensure_ascii=False))
    print(name, value, flush=True)

def until(read, expected, seconds=35):
    end = time.monotonic()+seconds
    while time.monotonic() < end:
        current = read()
        if current == expected: return
        time.sleep(.1)
    raise AssertionError((expected,current))

def login(name,password='LocalFixture21',admin=False,denied=False):
    kind = 'admin' if admin else 'general'
    r = requests.post(base+('admin/' if admin else '')+'login',headers={'Url-Type':kind},
                      json={'username':name,'password':password},timeout=8)
    assert 'password' not in (r.json().get('data') or {})
    if denied:
        assert r.json()['status']!=200 and 'Authorization' not in r.headers
        return
    assert r.json()['status']==200, (r.status_code,r.json().get('msg'))
    return {'Authorization':r.headers['Authorization'], 'Url-Type':kind}

def api(path, h, body=None):
    r = requests.request('GET' if body is None else 'POST',base+path,headers=h,json=body,timeout=12)
    data = r.json()
    assert data.get('status')==200, (path,r.status_code,data.get('msg','')[:80])
    return data['data']

login('student','WrongFixture',denied=True)
login('student',admin=True,denied=True)
assert sql("SELECT length(password) FROM user_info WHERE uuid='fixture'")=='32'
student = login('student')
root = login('root',admin=True)
api('admin/user/insert-batch-user',root,{'users':[['sampleuser','LocalFixture21']]})
assert sql("SELECT count(DISTINCT password) FROM user_info WHERE username IN ('student','root','sampleuser') "
           "AND password LIKE '{pbkdf2-sha256-v1}%'")=='3'
session=login('sampleuser')
another=login('sampleuser')
api('get-user-auth-info',session)
changed=api('change-password',another,{'oldPassword':'LocalFixture21','newPassword':'ChangedFixture22'})
assert changed['code']==200
login('sampleuser',denied=True)
new=login('sampleuser','ChangedFixture22')
api('get-user-auth-info',new)
def rejected(headers):
    response=requests.get(base+'get-user-auth-info',headers=headers,timeout=5)
    assert response.status_code==401 or response.json()['status']==401,response.status_code
rejected(session)
api('logout',new)
current=login('sampleuser','ChangedFixture22')
rejected(new)
# Seed only the mail delivery token in the disposable Redis. No external mail is sent.
redis_id=(work/'redis.id').read_text().strip()
subprocess.run(['docker','exec','-e','REDISCLI_AUTH',redis_id,'redis-cli','SET','reset-password:sampleuser',
                json.dumps('reset-fixture'),'EX','120'],env=dict(os.environ,REDISCLI_AUTH=os.environ['REDIS_PASSWORD']),
               check=True,stdout=subprocess.DEVNULL)
reset={'username':'sampleuser','code':'reset-fixture','password':'ResetFixture23'}
api('reset-password',{},reset)
assert requests.post(base+'reset-password',json=reset,timeout=5).json()['status']!=200
login('sampleuser','ResetFixture23')
rejected(current)
info=requests.get('http://127.0.0.1:29088/version',timeout=5).json()['data']
assert info['version']!='20240102' and info.get('builtAt')
record('judge_build',{'version':info['version'],'builtAt':info['builtAt'],'languages':info['languages']})
record('account_upgrade',['bad password and non-admin denied before migration','independent salted passwords',
                          'admin import','password change','single-use reset','preceding sessions stay invalid after login and logout'])
ac = '#include<stdio.h>\nint main(){int a,b;scanf("%d%d",&a,&b);printf("%d",a+b);}'
wa = ac.replace('a+b','3')
tle = ac.replace('printf','while(1){}printf')
ce = ac.replace('a+b','x+y')
def submit(cid,code):
    return api('submit-problem-judge',student,{'pid':'A' if cid else 'P1000','cid':cid,
        'isRemote':False,'language':'C','code':code})['submitId']

def task(i):
    return sql(f"SELECT CONCAT(state,':',generation,':',attempt) FROM judge_task WHERE submit_id={i}")

def admin(op,i):
    return api('admin/judge/'+op+'?submitId='+str(i),root)

def rank(cid):
    return api('get-contest-rank',student,{'cid':cid,'limit':10,'currentPage':1,'forceRefresh':False,
        'removeStar':False,'containsEnd':False})['records']

def completed(i,status,generation=0,attempt=1):
    until(lambda: task(i),f'DONE:{generation}:{attempt}')
    actual = sql(f'SELECT status FROM judge WHERE submit_id={i}')
    assert actual==str(status),(i,status,actual)
    assert int(sql(f'SELECT count(*) FROM judge_case WHERE submit_id={i}')) == (0 if status==-2 else 2)
    return i

first = completed(submit(0,ac),0)
record('ordinary_ac',first)
for headers,expected in [({},401),(student,403)]:
    res=requests.get(base+'admin/judge/rejudge?submitId='+str(first),headers=headers,timeout=5)
    assert res.status_code==expected, res.status_code
public=api('get-submission-detail?submitId='+str(first),{})['submission']
assert not public.get('ip') and not public.get('code')
assert api('get-submission-list?currentPage=1&limit=5',{})['records'][0]['submitId']==first
record('permissions',['anonymous 401','student 403','private code and IP hidden'])
admin('rejudge',first)
completed(first,0,1)
assert sql(f'SELECT count(*) FROM user_acproblem WHERE submit_id={first}')=='1'
record('rejudge',task(first))
wrong=completed(submit(901,wa),-1)
assert rank(901)[0]['submissionInfo']['A']['errorNum']==1
record('ACM_wrong_answer',wrong)
partial=completed(submit(902,wa),8)
assert rank(902)[0]['totalScore']==50
record('OI_partial',50)
assert api('check-submissions-status',{}, {'submitIds':[partial]})=={}
sql('UPDATE contest SET seal_rank=1, seal_rank_time=NOW()-INTERVAL 5 MINUTE WHERE id=902')
assert api('get-submission-detail?submitId='+str(partial),student)['submission']['status']==-5
assert not api('check-contest-submissions-status',student,{'cid':902,'submitIds':[partial]})
assert not any(r.get('totalScore')==50 for r in rank(902))
sql('UPDATE contest SET seal_rank=0 WHERE id=902')
assert rank(902)[0]['totalScore']==50
record('sealed_rank','hidden and restored')
record('compile_error',completed(submit(901,ce),-2))
record('time_limit',completed(submit(901,tle),1))
cancelled=submit(901,tle)
until(lambda:task(cancelled),'RUNNING:0:1')
admin('cancel-judge',cancelled)
time.sleep(1.5)
assert sql(f'SELECT status FROM judge WHERE submit_id={cancelled}')=='-4'
assert sql(f'SELECT count(*) FROM judge_case WHERE submit_id={cancelled}')=='0'
record('cancel_during_execution',task(cancelled))
late=submit(901,tle)
until(lambda:task(late),'RUNNING:0:1')
admin('rejudge',late)
completed(late,1,1)
record('late_result_fenced',task(late))
# A temporary failure in the final SQL statement must roll back all preceding writes.
sql("DELIMITER //\nCREATE TRIGGER fixture_abort BEFORE UPDATE ON judge_task FOR EACH ROW BEGIN IF NEW.state='DONE' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='fixture abort'; END IF; END//")
retry=submit(901,ac)
until(lambda:task(retry),'READY:0:1')
assert sql(f'SELECT count(*) FROM judge_case WHERE submit_id={retry}')=='0'
assert sql(f'SELECT status IS NULL FROM contest_record WHERE submit_id={retry}')=='1'
sql('DROP TRIGGER fixture_abort')
completed(retry,0,0,2)
record('transaction_rollback_retry',task(retry))
assert rank(901)[0]['ac']==1
record('ACM_after_retry',rank(901)[0]['submissionInfo']['A'])
assert sql('SELECT SUM(task_number) FROM judge_server')=='0'
# Kill only the disposable API process, never a process found by a port scan.
running=submit(901,tle)
until(lambda:task(running),'RUNNING:0:1')
pid=int((work/'DataBackup.pid').read_text())
cmd=subprocess.check_output(['ps','-p',str(pid),'-o','args='],text=True)
assert os.environ['ROOT']+'/hoj-springboot/DataBackup/target/' in cmd
os.kill(pid,9)
until(lambda:sql(f"SELECT state FROM judge_task WHERE submit_id={running}"),'RUNNING')
sql(f'UPDATE judge_task SET lease_until=NOW(3)-INTERVAL 1 SECOND WHERE submit_id={running}')
subprocess.Popen(['bash',os.environ['ROOT']+'/tools/upgrade/start.sh','DataBackup'],
                 stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
completed(running,1,0,2)
record('restart_after_lease_expiry',task(running))
assert sql('SELECT SUM(task_number) FROM judge_server')=='0'
assert sql("SELECT COUNT(*) FROM judge_task WHERE state IN ('READY','RUNNING')")=='0'
record('outstanding_tasks_and_slots',0)
# Repeat a small fixed burst. This measures the isolated deployment, not production.
import concurrent.futures
import statistics
bursts=[]
for run in range(3):
    start=time.monotonic()
    def timed(_):
        t=time.monotonic()
        i=submit(901,ac)
        until(lambda: task(i),'DONE:0:1')
        assert sql(f'SELECT status FROM judge WHERE submit_id={i}')=='0'
        return round(1000*(time.monotonic()-t))
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        durations=list(pool.map(timed,range(8)))
    bursts.append({'elapsed_ms':round((time.monotonic()-start)*1000), 'latencies_ms':durations,
                   'median_ms':statistics.median(durations),'max_ms':max(durations)})
assert sql('SELECT SUM(task_number) FROM judge_server')=='0'
assert sql("SELECT count(*) FROM judge_task WHERE state NOT IN ('CANCELLED','DONE')")=='0'
record('four_clients_two_slots',bursts)
# Rejudge the whole problem, preserving one record per submission.
api('admin/judge/rejudge-contest-problem?cid=902&pid=1001',root)
completed(partial,8,1)
assert sql('SELECT COUNT(*) FROM contest_record WHERE cid=902')=='1'
assert rank(902)[0]['totalScore']==50
record('batch_rejudge_oi', 'one record, 50 points')


# Run two independent backend JVMs against the same queue and the same judge.
def stop_fixture(label):
    pid = int((work/(label+'.pid')).read_text())
    name = label.removesuffix('-peer')
    command = subprocess.check_output(['ps','-p',str(pid),'-o','args='],text=True)
    if os.environ['ROOT']+'/hoj-springboot/'+name+'/target/' not in command:
        raise RuntimeError('Not the fixture process')
    os.kill(pid,15)
    until(lambda:subprocess.run(['ps','-p',str(pid)],stdout=subprocess.DEVNULL).returncode,1,25)

def start_fixture(name, url, **overrides):
    p = subprocess.Popen(['bash',os.environ['ROOT']+'/tools/upgrade/start.sh',name],
        env=dict(os.environ,**overrides),stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
    for _ in range(100):
        if p.poll() is not None: raise RuntimeError('Startup failed: '+name)
        try:
            if requests.get(url,timeout=2).ok: return
        except requests.RequestException: pass
        time.sleep(.5)
    raise RuntimeError('Service unavailable: '+name)

start_fixture('DataBackup','http://127.0.0.1:29689/api/get-website-config',
              BACKEND_SERVER_PORT='29689', INSTANCE_SUFFIX='-peer', HOJ_DURABLE_WORKERS='1', HOJ_DURABLE_POLL_MS='100')
sql('UPDATE judge_server SET max_task_number=0,task_number=1')
# Distinct sources keep the backlog active across both JVM polling intervals.
backlog=[submit(901,ac.replace('a+b',f'a+b+{i}-{i}')) for i in range(12)]
time.sleep(2.5)
sql('UPDATE judge_server SET task_number=0')
assert all(task(i)=='READY:0:0' for i in backlog)
record('zero_capacity',len(backlog))
# One worker in each JVM forces both to participate with two slots.
stop_fixture('DataBackup')
start_fixture('DataBackup',base+'get-website-config',HOJ_DURABLE_WORKERS='1', HOJ_DURABLE_POLL_MS='100')
redis = (work/'redis.id').read_text().strip()
subprocess.run(['docker','pause',redis],check=True,stdout=subprocess.DEVNULL)
try:
    sql('UPDATE judge_server SET max_task_number=2')
    for i in backlog:
        completed(i,0)
        assert sql(f'SELECT COUNT(*) FROM contest_record WHERE cid=901 AND status=1 AND submit_id={i}')=='1'
    assert sql('SELECT SUM(task_number) FROM judge_server')=='0'
finally:
    subprocess.run(['docker','unpause',redis],check=True,stdout=subprocess.DEVNULL)
owners={}
for label in ('DataBackup','DataBackup-peer'):
    log=(work/'logs'/label/'application.log').read_text()
    owners[label]=[i for i in backlog if f'submit={i} stage=ready ' in log]
assert all(owners.values()), owners
assert sorted(owners['DataBackup']+owners['DataBackup-peer'])==backlog, owners
record('redis_paused_two_dispatchers',owners)
stop_fixture('DataBackup-peer')
# Retain the static node registration, fail three HTTP attempts, then recover by rejudge.
stop_fixture('JudgeServer')
offline=submit(0,ac)
until(lambda:task(offline),'FAILED:0:3')
assert sql(f'SELECT status FROM judge WHERE submit_id={offline}')=='10'
assert sql(f'SELECT COUNT(*) FROM judge_case WHERE submit_id={offline}')=='0'
assert sql('SELECT SUM(task_number) FROM judge_server')=='0'
start_fixture('JudgeServer','http://127.0.0.1:29088/version')
admin('rejudge',offline)
completed(offline,0,1)
record('offline_judge_recovery','FAILED:0:3 -> '+task(offline))


languages={
    'C++ 17':'#include<iostream>\nint main(){int a,b;std::cin>>a>>b;std::cout<<a+b;}',
    'Python3':'a,b=map(int,input().split())\nprint(a+b)\n',
    'Java':'public class Main { public static void main(String[] args) { java.util.Scanner s=new java.util.Scanner(System.in); System.out.println(s.nextInt()+s.nextInt()); } }',
}
for language,source in languages.items():
    sid=api('submit-problem-judge',student,{'pid':'A','cid':901,'isRemote':False,
            'language':language,'code':source})['submitId']
    record(language,completed(sid,0))

if os.environ.get('HOJ_COMPILE_REUSE')=='true':
    # Deliberately cold source following the judge restart. Check compile trace and real verdicts.
    sample=ac+'\n/* same solution */'
    first_id=completed(submit(901,sample),0)
    hit=completed(submit(901,sample),0)
    other=login('sampleuser','ResetFixture23')
    cross_user=completed(api('submit-problem-judge',other,{'pid':'A','cid':901,'isRemote':False,
                         'language':'C','code':sample})['submitId'],0)
    cross_contest=completed(submit(902,sample),0)
    timed='#define CLOCK __TIME__\n'+sample
    completed(submit(901,timed),0)
    variable=completed(submit(901,timed),0)
    admin('rejudge',hit)
    completed(hit,0,1)
    trace=(work/'logs/JudgeServer/application.log').read_text().splitlines()
    def outcomes(i):
        return [line.split('outcome=')[-1].strip() for line in trace if f'submit={i} stage=compile ' in line]
    assert outcomes(hit)==['reused','ok'], outcomes(hit)
    for key in (first_id,cross_user,cross_contest,variable):
        assert outcomes(key)==['ok'], (key,outcomes(key))
    record('compile_pool',{'reused':hit,'rejudge':'fresh','cross_user':cross_user,
                           'cross_contest':cross_contest,'time_macro':variable})

    # Cold concurrent submissions must share only the executable, never a verdict.
    def burst(source, expected):
        def run(_):
            sid=api('submit-problem-judge',student,{'pid':'A','cid':901,'isRemote':False,
                    'language':'C++ 17','code':source})['submitId']
            return completed(sid,expected)
        with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
            return list(pool.map(run, range(4)))

    cpp='#include <bits/stdc++.h>\nint main(){int a,b;std::cin>>a>>b;std::cout<<a+b;}'
    errors=burst(cpp+'\n#error invalid',-2)
    cold=burst(cpp,0)
    trace=(work/'logs/JudgeServer/application.log').read_text().splitlines()
    assert all(outcomes(sid)==['failed'] for sid in errors)
    assert sorted(outcomes(sid)[0] for sid in cold)==['ok','reused','reused','reused']
    assert sql('SELECT SUM(task_number) FROM judge_server')=='0'
    record('concurrent_compile',dict(failed=errors,accepted=cold,builds=1,cases=8))
