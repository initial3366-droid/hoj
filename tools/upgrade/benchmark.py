"""HTTP workloads against disposable services, including fresh sandbox executions."""
import concurrent.futures, hashlib, json, os, pathlib, statistics, threading, time
import pymysql, requests

work=pathlib.Path(os.environ['WORK'])
local=threading.local()
out=work/'evidence'
base='http://127.0.0.1:29688/api/'
def client():
    if not hasattr(local,'http'):
        local.http=requests.Session()
    return local.http

def query(statement, args=None):
    if not hasattr(local,'db'):
        local.db=pymysql.connect(unix_socket=str(work/'mysql.sock'),user='root',password=os.environ['MYSQL_ROOT_PASSWORD'],
                                 database='hoj',autocommit=True)
    with local.db.cursor() as cursor:
        cursor.execute(statement,args)
        return cursor.fetchall()

def request(path, data=None, auth=None):
    headers={'Authorization':auth,'Url-Type':'general'} if auth else {}
    r=client().request('POST' if data else 'GET',base+path,headers=headers,json=data,timeout=35)
    assert r.status_code==200 and r.json()['status']==200, (path,r.status_code,r.json().get('msg','')[:90])
    return r.headers['Authorization'] if path=='login' else r.json()['data']

assert query('select @@port')[0][0]==29306
student,root=(request('login',{'username':u,'password':'LocalFixture21'}) for u in ('student','root'))
measurements={'clients':4,'slots':2,'poll_interval_ms':5,'workloads':{}}
def report(key, fun, n, clients):
    runs=[]
    with concurrent.futures.ThreadPoolExecutor(max_workers=clients) as pool:
        def timed(i):
            start=time.perf_counter()
            fun(i)
            return round((time.perf_counter()-start)*1000,2)
        for turn in range(3):
            start=time.perf_counter()
            samples=list(pool.map(timed,range(turn*n,(turn+1)*n)))
            runs.append(dict(ms=round((time.perf_counter()-start)*1000,2),latencies_ms=samples))
    vals=sorted(t for row in runs for t in row['latencies_ms'])
    data=dict(samples=len(vals),clients=clients,per_second=round(len(vals)*1000/sum(r['ms'] for r in runs),2),
              median_ms=statistics.median(vals),p95_ms=vals[(len(vals)*95-1)//100])
    print(key,data)
    measurements['workloads'][key]=dict(**data,runs=runs)
    (out/'benchmark.json').write_text(json.dumps(measurements,indent=2))

if os.environ.get('BENCH_LANGUAGES'):
    import language_benchmark
    measurements.update(clients=24, slots=int(os.environ['MAX_TASK_NUM']),
                        pch=os.environ.get('HOJ_CPP_PCH','false'), reuse=os.environ.get('HOJ_COMPILE_REUSE','false'))
    language_benchmark.run(os.environ['BENCH_LANGUAGES'],query,request,report,student,out)
    raise SystemExit(0)

if os.environ.get('BENCH_JUDGE_ONLY') == 'true':
    import judge_benchmark
    judge_benchmark.run(query, request, report, student, work)
    raise SystemExit(0)

def judge(i):
    code='#include<stdio.h>\nint main(){int a,b;scanf("%d%d",&a,&b);printf("%d",a+b);return 0;}'
    if i>=0: code=code.replace('return 0;',f'return a=={1000+i};')
    submit=request('submit-problem-judge',{'cid':901,'pid':'A','language':'C','isRemote':False,'code':code},student)['submitId']
    limit=time.monotonic()+25
    while time.monotonic()<limit:
        rows=query("SELECT t.attempt,j.status,(SELECT COUNT(*) FROM judge_case WHERE submit_id=j.submit_id AND status=0) "
                   "FROM judge_task t JOIN judge j USING(submit_id) WHERE submit_id=%s AND state='DONE'",(submit,))
        if rows:
            assert rows==((1,0,2),),rows
            return
        time.sleep(.005)
    raise AssertionError(submit)

for i in range(4): judge(5000+i)
report('distinct_c',judge,16,4)
report('repeated_c',lambda _:judge(-1),16,4)
assert query('SELECT SUM(task_number) FROM judge_server')[0][0]==0
assert query('SELECT COUNT(*), COUNT(DISTINCT submit_id) FROM contest_record WHERE status=1 AND cid=901')[0]==(100,100)

# Deterministic 100k-submission, 2000-user fixture. No production records.
query('SET SESSION cte_max_recursion_depth=100001')
query("""INSERT INTO user_info(uuid,username,password,gmt_create)
WITH RECURSIVE seq(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM seq WHERE n<2000)
SELECT CONCAT('u',n),CONCAT('u',n),'disabled',TIMESTAMPADD(SECOND,n,'2020-01-01') FROM seq""")
query("""INSERT INTO judge(pid,display_pid,uid,username,submit_time,gmt_create,status,language,code)
WITH RECURSIVE seq(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM seq WHERE n<100000)
SELECT 1000,'P1000',CONCAT('u',1+MOD(n,2000)),CONCAT('u',1+MOD(n,2000)),
TIMESTAMPADD(SECOND,-n*60,CURDATE()),TIMESTAMPADD(SECOND,-n*60,CURDATE()),IF(MOD(n,3)=0,-1,0),'C','fixture'
FROM seq""")
query('INSERT INTO user_acproblem(uid,pid,submit_id,gmt_create) SELECT uid,pid,submit_id,gmt_create FROM judge WHERE cid=0 AND status=0')
query('ANALYZE TABLE judge,user_acproblem,user_info')
measurements['history_rows']=100000
facts={}
for key,path,count,workers in [('submissions','get-submission-list?currentPage=1&limit=15',12,4),
                               ('weekly_rank','get-recent-seven-ac-rank',12,4),
                               ('statistics_refresh','get-last-week-submission-statistics?forceRefresh=true',4,1)]:
    def read(i):
        data=request(path,auth=root if key=='statistics_refresh' else None)
        if key=='submissions':
            assert data['total']==100000 and len(data['records'])==15
            return [(r['submitId'],r['status'],r['username']) for r in data['records']]
        if key=='weekly_rank':
            assert len(data)==10
            return [(r['uid'],r['ac']) for r in data]
        assert sum(data['totalCountList'])==8740 and sum(data['acCountList'])==5860, data
        return data
    expected=read(-1)
    facts[key]=expected
    def check(i):
        assert read(i)==expected
    report(key,check,count,workers)
(out/'results.json').write_text(json.dumps(facts,indent=2))

# Additional end-to-end operations, measured outside the original 180-operation workload.
extra = {}
for key,path,auth in [('account','get-user-auth-info',student),
                      ('statistics_cached','get-last-week-submission-statistics',None),
                      ('site_config','get-website-config',None)]:
    expected=request(path,auth=auth)
    def check(i):
        assert request(path,auth=auth)==expected
    report(key,check,int(os.environ.get('BENCH_EXTRA_BATCH', '12')),4)
    extra[key]=measurements['workloads'].pop(key)
(out/'additional.json').write_text(json.dumps(extra,indent=2))
(out/'benchmark.json').write_text(json.dumps(measurements,indent=2))
