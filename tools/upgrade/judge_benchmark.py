"""End-to-end judge workloads. Called only after benchmark.sh creates an isolated fixture."""
import json
import os
import time


def run(query, request, report, student, work):
    c = '#include<stdio.h>\nint main(){int a,b;scanf("%d%d",&a,&b);printf("%d",a+b);return 0;}'
    cpp = '#include<bits/stdc++.h>\nint main(){int a,b;std::cin>>a>>b;std::cout<<a+b;}'
    groups = 10
    count = 40
    checks = {}
    ids = {}

    def submit(code, language='C', contest=901, n=2, status=0, score=None):
        sid = request('submit-problem-judge', {'cid':contest, 'pid':'A', 'language':language,
                      'isRemote':False, 'code':code}, student)['submitId']
        deadline = time.monotonic()+60
        while time.monotonic() < deadline:
            rows = query("SELECT t.state,t.attempt,j.status,j.score FROM judge_task t JOIN judge j USING(submit_id) "
                         "WHERE submit_id=%s AND state NOT IN ('READY','RUNNING')", (sid,))
            if rows:
                assert rows[0][:3] == ('DONE',1,status), (sid,rows)
                if score is not None:
                    assert rows[0][3] == score, (sid,rows)
                cases = query("SELECT seq,status,group_num FROM judge_case WHERE submit_id=%s ORDER BY seq", (sid,))
                assert len(cases) == n and [x[0] for x in cases] == list(range(1,n+1)), (sid,cases)
                if not status:
                    assert all(x[1] == 0 for x in cases), (sid,cases)
                if contest == 902:
                    assert [x[2] for x in cases] == [i%groups+1 for i in range(n)], cases
                ids[sid] = name
                return cases
            time.sleep(.005)
        raise TimeoutError(sid)

    def distinct(i):
        return c.replace('return 0;', f'return a=={i+1000};')

    name = 'warmup'
    for i in range(4):
        submit(distinct(5000+i))
    for name,fn,batch,clients in [
        ('single_c',lambda i: submit(distinct(100+i)),4,1),
        ('distinct_c',lambda i: submit(distinct(i)),16,4),
        ('repeated_c',lambda i: submit(c),16,4),
        ('distinct_cpp',lambda i: submit(cpp.replace('a+b;',f'a+b+(a=={1000+i});'),'C++ 17'),2,2),
        ('repeated_cpp',lambda i: submit(cpp,'C++ 17'),16,4)]:
        report(name,fn,batch,clients)

    name = 'cpp_fallback'
    submit('#define _GLIBCXX_DEBUG\n'+cpp,'C++ 17')
    submit(cpp,'C++ 17 With O2')
    assert submit(cpp+'\n#error fixture','C++ 17',n=0,status=-2) == ()
    submit(cpp+'\n// recovered','C++ 17')

    # Round-robin group IDs detect incorrect reordering and skips outside the failing group.
    for pid,mode in [(1000,'default'),(1001,'subtask_lowest')]:
        query('DELETE FROM problem_case WHERE pid=%s',(pid,))
        for i in range(count):
            query('INSERT INTO problem_case(pid,input,output,score,group_num) VALUES (%s,%s,%s,10,%s)',
                  (pid,f'{i+1} 2',str(i+3),i%groups+1))
        query("UPDATE problem SET case_version='many',judge_case_mode=%s WHERE id=%s",(mode,pid))
    name = 'many_warmup'
    submit(distinct(9000),n=count)
    submit(distinct(9001),contest=902,n=count,score=100)
    for name,cid,clients in [('many_c',901,4),('group_single',902,1),('group_parallel',902,4)]:
        report(name,lambda i:submit(distinct(300+i),contest=cid,n=count,
                                    score=100 if cid==902 else None),4,clients)
    name = 'short_circuit'
    wrong = c.replace('a+b','a+b+(a==1)')
    partial = submit(wrong,contest=902,n=count,status=8,score=90)
    assert [s for _,s,_ in partial] == [-1 if i==0 else -4 if i%groups==0 else 0 for i in range(count)],partial
    query("UPDATE problem SET judge_case_mode='ergodic_without_error' WHERE id=1000")
    assert submit(wrong,n=1,status=-1)[0][1] == -1
    assert query("SELECT COUNT(*), COUNT(DISTINCT submit_id) FROM contest_record WHERE cid IN (901,902)")[0] == (len(ids),len(ids))
    assert query('SELECT SUM(task_number) FROM judge_server')[0][0] == 0
    assert query("SELECT COUNT(*) FROM judge_task WHERE state!='DONE' OR attempt!=1")[0][0] == 0
    checks.update(submissions=len(ids),group_partial=90,early_stop=1,slots_remaining_in_use=0)
    (work/'evidence/results.json').write_text(json.dumps(checks,indent=2))
    (work/'evidence/submissions.json').write_text(json.dumps(ids,indent=2))
    (work/'evidence/reuse.txt').write_text(os.environ.get('HOJ_COMPILE_REUSE','false')+'\n')
