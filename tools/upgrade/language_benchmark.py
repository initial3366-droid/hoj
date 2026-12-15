"""Real sandbox workloads. Only called by the disposable benchmark fixture."""

import json
import time


def run(mode, query, request, report, student, out):
    cpp = "#include<bits/stdc++.h>\nint main(){int a,b;std::cin>>a>>b;std::cout<<a+b;}"
    codes = {
        k + o: cpp
        for k in ("C++", "C++ 17", "C++ 20", "C++23")
        for o in ("", " With O2")
    }
    c = '#include<stdio.h>\nint main(){int a,b;scanf("%d%d",&a,&b);printf("%d",a+b);}'
    codes.update(
        {
            "C": c,
            "C With O2": c,
            "Python3": "a,b=map(int,input().split());print(a+b)",
            "Java": "import java.util.*;public class Main{public static void main(String[] args){Scanner s=new Scanner(System.in);System.out.println(s.nextInt()+s.nextInt());}}",
            "Ruby": "puts gets.split.map(&:to_i).sum",
            "PHP": '<?php echo array_sum(explode(" ",trim(fgets(STDIN))));',
            "JavaScript Node": "console.log(require('fs').readFileSync(0,'utf8').trim().split(' ').map(Number).reduce((a,b)=>a+b))",
            "C#": "using System; class MainClass{static void Main(){var a=Console.ReadLine().Split();Console.Write(int.Parse(a[0])+int.Parse(a[1]));}}",
            "Rust": 'fn main(){let mut s=String::new();std::io::stdin().read_line(&mut s).unwrap();print!("{}",s.split_whitespace().map(|v|v.parse::<i32>().unwrap()).sum::<i32>());}',
            "Golang": 'package main\nimport "fmt"\nfunc main(){ var a,b int;fmt.Scan(&a,&b);fmt.Print(a+b)}',
        }
    )
    codes["PyPy3"] = codes["Python3"]
    codes["Python2"] = codes["PyPy2"] = "a,b=map(int,raw_input().split());print(a+b)"
    codes["JavaScript V8"] = (
        'print(readline().split(" ").map(Number).reduce((a,b)=>a+b))'
    )
    selected = list(codes)
    ids = {}

    def submit(lang, i=None, override=None, status=0):
        code = override or codes[lang]
        if i is not None:
            code += "\n// " + str(i)
        sid = request(
            "submit-problem-judge",
            dict(cid=901, pid="A", language=lang, isRemote=False, code=code),
            student,
        )["submitId"]
        ids[sid] = [lang, i]
        end = time.monotonic() + 120
        while time.monotonic() < end:
            rows = query(
                "SELECT t.attempt,j.status,(SELECT COUNT(*) FROM judge_case WHERE submit_id=j.submit_id AND status=0) FROM judge_task t JOIN judge j USING(submit_id) WHERE submit_id=%s AND state='DONE'",
                (sid,),
            )
            if rows:
                assert rows == ((1, status, 2 if status == 0 else 0),), (
                    sid,
                    lang,
                    rows,
                    query(
                        "select left(error_message,240) from judge where submit_id=%s",
                        (sid,),
                    ),
                )
                return
            time.sleep(0.005)
        raise TimeoutError(sid)

    if mode == "distinct":
        report("all_cpp_distinct", lambda i: submit(selected[i % 8], i + 5000), 80, 24)
        (out / "ids.json").write_text(json.dumps(ids))
        assert query("select sum(task_number) from judge_server")[0][0] == 0
        print("Total", len(ids))
        return
    if mode == "all":
        import random

        assert len(selected) == 22
        schedule = selected * 30
        random.Random(20261215).shuffle(schedule)
        for lang in selected:
            submit(lang)
        report(
            "all22",
            lambda i: submit(
                schedule[i],
                i + 2000 if i % 3 == 0 and schedule[i].startswith("C") else None,
            ),
            220,
            24,
        )
        report("all_cpp_distinct", lambda i: submit(selected[i % 8], i + 5000), 80, 24)
        (out / "ids.json").write_text(json.dumps(ids))
        assert (
            query("select count(*) from judge_task where attempt<>1 or state<>'DONE'")[
                0
            ][0]
            == 0
        )
        assert query("select sum(task_number) from judge_server")[0][0] == 0
        print("Total", len(ids))
        return
    if mode == "core":
        selected = selected[:11]
    elif mode != "profiles":
        raise ValueError("Expected all, distinct, core or profiles")
    for lang in selected:
        submit(lang)
        if lang.startswith("C") and lang != "C#":
            report(lang + " distinct", lambda i: submit(lang, i), 4, 4)
        report(lang + " repeat", lambda i: submit(lang), 8, 8)
        (out / "ids.json").write_text(json.dumps(ids))
    if mode == "core":
        report(
            "mixed",
            lambda i: submit(
                selected[i % len(selected)],
                (
                    i + 100
                    if i % 5 == 0 and selected[i % len(selected)].startswith("C")
                    else None
                ),
            ),
            240,
            24,
        )
        submit("C++ 17", override="#define _GLIBCXX_DEBUG\n" + cpp)
        submit("C++ 17", override=cpp + "\n#error bad", status=-2)
        submit("C++ 17", override=cpp + "\n// recovered")
        (out / "ids.json").write_text(json.dumps(ids))
    assert (
        query('select count(*) from judge_task where attempt<>1 or state<>"DONE"')[0][0]
        == 0
    )
    assert query("select sum(task_number) from judge_server")[0][0] == 0
    print("Total", len(ids))
