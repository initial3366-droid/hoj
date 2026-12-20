"""Run against the disposable tools/upgrade/infra.sh environment after seed.sql."""
import json
import os
from pathlib import Path
import subprocess
import time
from urllib.parse import urlsplit

import requests
from playwright.sync_api import sync_playwright

work = Path(os.environ['WORK'])
out = work / 'evidence'
out.mkdir(exist_ok=True)
base = 'http://127.0.0.1:29688'
assert (work / 'mysql.sock').is_socket() and os.environ['HOJ_TEST_CASE_DIR'] == str(work / 'cases')


def sql(statement):
    return subprocess.check_output(
        ['mysql', '--no-defaults', '--host=localhost', '--protocol=socket', '--socket=' + str(work / 'mysql.sock'),
         '-uroot', '-BN', 'hoj', '-e', statement],
        env=dict(os.environ, MYSQL_PWD=os.environ['MYSQL_ROOT_PASSWORD']), text=True).strip()


def get(path, **params):
    result = requests.get(base + '/api/' + path, params=params, timeout=8).json()
    assert result['status'] == 200, result.get('msg')
    return result['data']


assert sql('SELECT @@port') == '29306'
auth = requests.post(base + '/api/admin/login', headers={'Url-Type': 'admin'},
                     json={'username': 'root', 'password': 'LocalFixture21'}, timeout=8)
headers = {'Authorization': auth.headers['Authorization'], 'Url-Type': 'admin'}
now = int(time.time()) * 1000
day = 86400000
languages = get('languages', all='false')
for name, title, visibility in [('H01', '校园助手的记忆', 1), ('H02', '自习室预约', 1), ('H03', '隐藏题', 2)]:
    if sql("SELECT id FROM problem WHERE problem_id='%s'" % name):
        continue
    problem = dict(problemId=name, title=title, author='root', type=1, isHeuristic=True,
                   heuristicIntro='欢迎参加' + title + '挑战。', ioScore=100,
                   heuristicStartTime=now-day, heuristicEndTime=now+day,
                   description='输出一个不超过容量的非负整数，数值越大得分越高。',
                   hint='可尝试 $$ x$$ 和 $y$。', input='一个正整数表示容量。', output='输出一个整数。', examples='<input>100</input><output>100</output>',
                   timeLimit=1000, memoryLimit=256, stackLimit=128, difficulty=1, auth=visibility,
                   judgeMode='spj', judgeCaseMode='default', isUploadCase=False, spjLanguage='C',
                   spjCode='''#include <stdio.h>
int main(int argc, char **argv) {
    int n, x;
    if (fscanf(fopen(argv[1],"r"),"%d",&n)!=1 || n<=0) return 1;
    if (fscanf(fopen(argv[2],"r"),"%d",&x)!=1 || x<0 || x>n) return 102;
    if (x==n) return 0;
    printf("%.8f",100.0*x/n);
    return 99;
}''')
    body = dict(problem=problem, languages=languages, samples=[dict(input='100', output='100', score=100)],
                isUploadTestCase=False, judgeMode='spj', tags=[dict(name='记忆优化', color='#287ac2', oj='ME')] if name == 'H01' else [], codeTemplates=[])
    if name == 'H02':
        problem.update(isFileIO=True, ioReadFileName='fixture.in', ioWriteFileName='fixture.out')
        body['codeTemplates'] = [dict(lid=languages[0]['id'], code='template fixture', status=True)]
    if name == 'H01':
        template = body
        fractional = dict(body, problem=dict(problem, judgeCaseMode='subtask_average', ioScore=2),
                          samples=[dict(groupNum=1, input=str(i), output=str(i), score=i) for i in (1, 2)])
        assert requests.post(base+'/api/admin/problem', headers=headers, json=fractional, timeout=8).json()['status'] != 200
        for change in [dict(type=0), dict(heuristicIntro=' '), dict(heuristicEndTime=now-day),
                       dict(heuristicStartTime=None), dict(ioScore=0)]:
            invalid = dict(body, problem=dict(problem, **change))
            rejected = requests.post(base + '/api/admin/problem', headers=headers, json=invalid, timeout=8)
            assert rejected.json()['status'] != 200, change
    result = requests.post(base + '/api/admin/problem', headers=headers, json=body, timeout=12).json()
    assert result['status'] == 200, result.get('msg')

listing = get('get-problem-list', heuristic=True)
assert listing['total'] == 2 and all(r['heuristicEndTime'] and r['score'] == 100 for r in listing['records'])
assert get('get-problem-list')['total'] == 2
detail = get('get-problem-detail', problemId='H01')
pid = detail['problem']['id']
contest_api = base + '/api/admin/contest/'
choices = requests.get(contest_api+'get-problem-list', params=dict(cid=902, problemType=1), headers=headers, timeout=8).json()
assert all(not r.get('isHeuristic') for r in choices['data']['problemList']['records'])
add = requests.post(contest_api+'add-problem-from-public', headers=headers,
                    json=dict(pid=pid, cid=902, displayId='B'), timeout=8).json()
assert add['status'] != 200 and sql(f"SELECT auth FROM problem WHERE id={pid}") == '1', add
print('Contest isolation and integer group maxima verified')
info = work / 'cases' / ('problem_' + str(detail['problem']['id'])) / 'info'
assert json.loads(info.read_text())['mode'] == 'spj'
assert detail['problem']['isHeuristic'] and not detail['problem'].get('spjCode')
assert set(detail['languages']) == {lang['name'] for lang in languages}
if not sql("SELECT submit_id FROM judge LIMIT 1"):
    assert not get('heuristic/scores', problemId='H01')['records']
    sql("INSERT INTO `group`(id,owner,uid,auth) VALUES(1,'root','1',0)")
    for pid, uid, score, status, cid, gid in [
        ('H01', 'fixture', 0, -1, 0, 'NULL'), ('H01', 'fixture', 75, 8, 0, 'NULL'),
        ('H01', 'fixture', 75, 8, 0, 'NULL'), ('H02', 'fixture', 25, 8, 0, 'NULL'),
        ('H01', '1', 100, 0, 0, 'NULL'), ('H01', '1', 100, 7, 0, 'NULL'),
        ('H01', '1', 100, 0, 902, 'NULL'), ('H01', '1', 100, 0, 0, '1'),
        ('H03', '1', 100, 0, 0, 'NULL'), ('P1001', '1', 100, 0, 0, 'NULL'),
        ('H02', '1', 'NULL', -2, 0, 'NULL')]:
        sql(f"""INSERT INTO judge(pid, display_pid, uid, username, submit_time, status, score, cid, gid, code, language)
            SELECT p.id,p.problem_id,u.uuid,u.username,NOW(),{status},{score},{cid},{gid},'fixture','C'
            FROM problem p,user_info u WHERE p.problem_id='{pid}' AND u.uuid='{uid}'""")

sql("UPDATE judge SET oi_rank_score=17 WHERE display_pid='H01' AND code='fixture'")
sql("INSERT INTO user_acproblem(uid,pid,submit_id) SELECT uid,pid,submit_id FROM judge WHERE display_pid='H01' AND uid='1' AND status=0 AND cid=0 AND gid IS NULL LIMIT 1")
ordinary = get('get-rank-list', type=1, searchUser='root')['records']
assert ordinary and ordinary[0]['score'] == 0 and ordinary[0]['ac'] == 0, ordinary
other = get('heuristic/scores', problemId='H02')['records']
missing = requests.get(base + '/api/heuristic/scores', timeout=8)
assert not missing.ok or not (missing.json().get('data') or {}).get('records')
assert not get('heuristic/scores', problemId='')['records']
scores = get('heuristic/scores', problemId='H01', allScores=True)['records']
single = get('heuristic/scores', problemId='H01')['records']
assert [(r['position'], r['score']) for r in other] == [(1, 25)], other
assert [r['score'] for r in single] == [100, 75]
assert [r['score'] for r in scores] == [100, 75, 75, 0]
assert get('heuristic/scores', problemId='H01', username='tud')['records'] == single[1:]
assert get('heuristic/scores', problemId='H01', allScores=True, author='student', status=8)['records'] == scores[1:3]
assert get('heuristic/scores', problemId='H01', allScores=True, status=0)['records'] == scores[:1]
assert all('code' not in r and 'ip' not in r for r in scores)
assert get('heuristic/scores', problemId='H01', allScores=True, limit=2, currentPage=2)['records'] == scores[2:4]
assert get('heuristic/scores', problemId='H03')['total'] == 0
(out / 'scores.json').write_text(json.dumps(dict(H01=single, scores=scores, H02=other), indent=2))
sql("UPDATE judge SET heuristic_score=75.1234 WHERE display_pid='H01' AND score=75")
sql("UPDATE judge SET heuristic_score=75.1235 WHERE display_pid='H01' AND score=100")
precise = get('heuristic/scores', problemId='H01')['records']
assert [(r['position'],r['score']) for r in precise] == [(1,75.1235),(2,75.1234)], precise
assert get('get-submission-detail',submitId=scores[0]['submitId'])['submission']['score']==75.1235
sql("UPDATE judge SET heuristic_score=75.1234 WHERE display_pid='H01' AND score=100")
assert [r['position'] for r in get('heuristic/scores', problemId='H01')['records']]==[1,1]
sql("UPDATE judge SET heuristic_score=NULL WHERE display_pid='H01'")
print('Precision and ties verified')
print('API verified', len(languages), 'languages')
student = requests.post(base + '/api/login', headers={'Url-Type': 'general'},
                        json={'username': 'student', 'password': 'LocalFixture21'}, timeout=8)
submission = requests.post(base + '/api/submit-problem-judge',
    headers={'Url-Type': 'general', 'Authorization': student.headers['Authorization']},
    json=dict(pid='H01', cid=0, language='C', isRemote=False,
              code='#include <stdio.h>\nint main(void){puts("83");return 0;}'), timeout=8).json()
assert submission['status'] == 200, submission.get('msg')
sid = int(submission['data']['submitId'])
assert submission['data']['submitTime'] == get('get-submission-detail', submitId=sid)['submission']['submitTime']
task = sql(f"SELECT state FROM judge_task WHERE submit_id={sid}")
assert task
cancel = requests.get(base + '/api/admin/judge/cancel-judge', headers=headers, params={'submitId':sid}, timeout=8).json()
assert cancel['status'] == 200, cancel.get('msg')
assert get('heuristic/scores', problemId='H01', allScores=True)['records'] == scores
(out / 'submission.json').write_text(json.dumps(dict(submitId=sid, task=task, cancelled=True)))
print('Queue verified', sid, task)


student_headers = {'Url-Type': 'general', 'Authorization': student.headers['Authorization']}
public = get('get-submission-list', limit=20)
assert public['total'] == 1 and [r['displayPid'] for r in public['records']] == ['P1001'], public
assert get('get-submission-list', problemID='H')['total'] == 0
assert get('get-submission-list', username='student')['total'] == 0
exact = dict(problemID='H01', completeProblemID=True, onlyMine=True)
def list_mine(**params):
    return requests.get(base+'/api/get-submission-list', headers=student_headers, params=params, timeout=8).json()
assert list_mine(**exact)['data']['total'] == 0
assert list_mine(heuristicMine=True, problemID='H01', completeProblemID=True)['status'] != 200
mine = list_mine(**exact, heuristicMine=True)['data']
assert mine['total'] == 4 and all(row['username']=='student' for row in mine['records']), mine
assert sid in [row['submitId'] for row in mine['records']]
shared_id = scores[1]['submitId']
sql(f"UPDATE judge SET share=1 WHERE submit_id={shared_id}")
saved = get('get-submission-detail', submitId=shared_id)
assert not saved['submission'].get('code') and not saved['codeShare'] and not saved['submission']['share']
assert requests.put(base+'/api/submission', headers=student_headers, json=dict(submitId=shared_id,share=True), timeout=8).json()['status'] != 200
print('Public feed, counts, filters, historical shares and private submissions verified')


def schedule(start, end):
    sql(f"UPDATE problem SET heuristic_start_time=NOW()+INTERVAL {start} DAY, "
        f"heuristic_end_time=NOW()+INTERVAL {end} DAY WHERE problem_id='H02'")


def closed_submission(reason):
    for i in range(12):
        reply = requests.post(base + '/api/submit-problem-judge',
            headers={'Url-Type':'general', 'Authorization':student.headers['Authorization']},
            json=dict(pid='H02', cid=0, language='C', isRemote=False,
                      code='#include <stdio.h>\nint main(void){puts("83");return 0;}'), timeout=8).json()
        if '频率' not in reply.get('msg', ''):
            break
        time.sleep(1)
    assert reply['status'] != 200 and reason in reply['msg'], reply
    assert not get('heuristic/scores', problemId='H02', allScores=True)['records']
    print('Blocked', reason)


def check_permissions():
    for who, token in [('admin',headers), ('student',{'Authorization':student.headers['Authorization'],'Url-Type':'general'}), ('anonymous',{})]:
        for path, params in [('get-problem-detail',dict(problemId='H02')), ('get-problem-code-template',dict(pid=second['problem']['id']))]:
            data = requests.get(base+'/api/'+path, headers=token, params=params, timeout=8).json()['data']
            if 'detail' in path:
                assert data['canViewStatement'] == (who=='admin'), who
                assert bool(data['problem'].get('description')) == (who=='admin'), who
                assert bool(data.get('codeTemplate')) == (who=='admin'), who
            else:
                assert bool(data) == (who=='admin'), who
    print('Statement and template permissions verified')


with sync_playwright() as engine:
    browser = engine.chromium.launch(executable_path=os.getenv('CHROMIUM_PATH'))
    page = browser.new_page(locale='zh-CN', viewport={'width': 1440, 'height': 960})
    errors = []
    page.on('pageerror', lambda e: errors.append(str(e)))
    page.set_default_timeout(6000)

    def serve(route):
        url = urlsplit(route.request.url)
        if not route.request.url.startswith(base + '/'):
            return route.abort()
        if url.path.startswith('/api/'):
            return route.continue_()
        path = url.path[1:] if url.path.startswith('/assets/') else 'index.html'
        route.fulfill(path=work / 'site' / path)

    page.route('**/*', serve)
    try:
        page.goto(base + '/status', wait_until='networkidle')
        page.locator('.vxe-table').get_by_text('P1001', exact=False).first.wait_for()
        assert not any(pid in page.locator('.vxe-table').first.inner_text() for pid in ['H01', 'H02', 'H03'])
        page.screenshot(path=out/'public-feed.png')
        page.goto(base + '/problem')
        page.locator('#header').get_by_text('启发式评测', exact=True).click()
        page.wait_for_url('**/heuristic')
        page.get_by_text('校园助手的记忆', exact=True).wait_for()
        assert not page.locator('.scores').count()
        page.wait_for_load_state('networkidle')
        page.screenshot(path=out / 'list.png')
        page.get_by_text('校园助手的记忆', exact=True).click()
        page.wait_for_url('**/heuristic/H01')
        page.get_by_text('记忆优化', exact=True).wait_for()
        page.get_by_text('欢迎参加校园助手的记忆挑战。', exact=True).wait_for()
        assert '输出一个不超过容量' not in page.locator('.challenge').inner_text()
        assert '进行中' in page.locator('.status').inner_text()
        assert '开始时间' in page.locator('.contest-time').inner_text()
        page.wait_for_load_state('networkidle')
        page.locator('#contest-list').wait_for(state='detached')
        page.screenshot(path=out / 'intro.png')
        page.get_by_role('tab', name='题目信息').click()
        page.get_by_text('输出一个不超过容量的非负整数，数值越大得分越高。', exact=True).wait_for()
        page.locator('.challenge .katex-display').wait_for()
        assert page.locator('.challenge .katex').count() == 2
        page.screenshot(path=out / 'statement.png')
        page.get_by_role('tab', name='排行榜').click()
        page.locator('.scores').get_by_text('student').wait_for()
        assert page.locator('#pane-rank .scores strong').all_text_contents() == ['100.0000','75.0000']
        page.wait_for_load_state('networkidle')
        page.screenshot(path=out / 'leaderboard.png')
        search = page.locator('.contest-rank-search input')
        search.fill('tud')
        search.press('Enter')
        page.locator('.scores .contest-username', has_text='root').wait_for(state='detached')
        assert page.locator('.scores .num-box').inner_text() == '2'
        page.locator('#pane-rank .scores strong').click()
        page.wait_for_url('**/H01?tab=scores&author=student')
        page.locator('.scores .status-red').wait_for()
        assert page.locator('#pane-scores .scores strong').count() == 3
        page.locator('.scores .el-dropdown-link').hover()
        page.locator('.el-dropdown-menu__item', has_text='Partial Accepted').last.click()
        page.locator('.scores .status-red').wait_for(state='detached')
        assert page.locator('#pane-scores .scores strong').count() == 2
        page.get_by_role('tab', name='排行榜').click()
        page.locator('.scores .contest-username', has_text='root').wait_for()
        page.get_by_role('tab', name='提交列表').click()
        page.locator('#pane-scores .scores strong', has_text='75').first.wait_for()
        assert page.locator('#pane-scores .scores strong').all_text_contents() == ['100.0000','75.0000','75.0000','0.0000']
        page.screenshot(path=out / 'scores.png')
        score_requests = []
        page.on('request', lambda req: score_requests.append(req.url)
                if urlsplit(req.url).path == '/api/heuristic/scores' else None)
        page.get_by_text('提交评测', exact=True).click()
        page.wait_for_url('**/heuristic/H01/submit')
        page.locator('.CodeMirror').first.wait_for()
        page.locator('#tab-mySubmission').wait_for()
        page.wait_for_load_state('networkidle')
        assert not page.locator('#problem-main .scores, #tab-heuristicRank').count()
        assert '排行榜' not in page.locator('#problem-main').inner_text()
        assert '提交列表' not in page.locator('#problem-main').inner_text()
        page.screenshot(path=out / 'editor.png')
        page.locator('#tab-mySubmission').click()
        page.locator('#pane-mySubmission').wait_for()
        page.locator('#tab-problemDetail').click()
        assert not score_requests, score_requests
        print('Editor verified without leaderboard or score requests')
        page.goto(base + '/heuristic/H02?tab=rank')
        page.locator('.scores').get_by_text('student').wait_for()
        assert page.locator('#pane-rank .scores strong').all_text_contents() == ['25.0000']
        page.get_by_text('暂无标签', exact=True).wait_for()
        page.set_viewport_size({'width': 390, 'height': 844})
        page.reload()
        page.locator('.scores').get_by_text('student').wait_for()
        page.wait_for_load_state('networkidle')
        page.screenshot(path=out / 'mobile.png')
        page.get_by_role('tab', name='提交列表').click()
        page.locator('.scores .status-blue').wait_for()
        page.wait_for_load_state('networkidle')
        assert page.evaluate('document.documentElement.scrollWidth <= window.innerWidth')
        page.screenshot(path=out / 'mobile-submissions.png')
        page.set_viewport_size({'width': 1440, 'height': 960})
        second = get('get-problem-detail', problemId='H02')
        assert get('get-problem-code-template', pid=second['problem']['id'])
        schedule(1, 2)
        check_permissions()
        closed_submission('尚未开始')
        future = get('get-problem-detail', problemId='H02')
        assert not future['problem'].get('description') and not future['problem'].get('examples')
        assert future['problem']['heuristicIntro'] and not future['codeTemplate']
        assert not get('get-problem-code-template', pid=second['problem']['id'])
        page.goto(base + '/heuristic/H02/submit')
        page.wait_for_url('**/heuristic/H02')
        page.get_by_text('欢迎参加自习室预约挑战。', exact=True).wait_for()
        assert page.locator('#tab-info.is-disabled').count() and page.locator('#tab-submit.is-disabled').count()
        page.screenshot(path=out / 'upcoming.png')
        preview = browser.new_page(locale='zh-CN',extra_http_headers={'Authorization':headers['Authorization']})
        preview.route('**/*', serve)
        preview.set_default_timeout(6000)
        preview.goto(base + '/heuristic/H02?tab=info')
        preview.locator('#pane-info .sample').first.wait_for()
        assert preview.locator('#tab-submit.is-disabled').count()
        for name in ['fixture.in', 'fixture.out']:
            assert name in preview.locator('#pane-info').inner_text()
        preview.screenshot(path=out / 'admin-preview.png')
        schedule(-2, -1)
        check_permissions()
        closed_submission('已结束')
        page.reload()
        page.locator('.status', has_text='已结束').wait_for()
        assert page.locator('#tab-submit.is-disabled').count() and page.locator('#tab-info.is-disabled').count()
        page.screenshot(path=out / 'ended.png')
        preview.reload()
        preview.locator('#pane-info .sample').first.wait_for()
        assert preview.locator('#tab-submit.is-disabled').count()
        preview.close()
        # A closed problem's delayed response must not hijack subsequent navigation.
        pending = []
        page.route('**/api/get-problem-detail?*', lambda route: pending.append(route))
        page.goto(base + '/heuristic/H02/submit', wait_until='domcontentloaded')
        for _ in range(60):
            if pending: break
            page.wait_for_timeout(100)
        assert pending
        page.locator('#header').get_by_text('启发式评测', exact=True).click()
        page.wait_for_url(base+'/heuristic')
        page.unroute('**/api/get-problem-detail?*')
        for route in pending:
            route.continue_()
        page.wait_for_load_state('networkidle')
        assert page.url == base+'/heuristic', page.url
        page.screenshot(path=out/'left-editor.png')
        print('Admin preview verified before and after the event')
        schedule(-1, 1)
        page.goto(base + '/admin/login')
        page.locator('form input').first.fill('root')
        page.locator('form input[type=password]').fill('LocalFixture21')
        page.locator('form button').click()
        page.locator('.vertical_menu').get_by_text('启发式评测', exact=True).click()
        page.get_by_text('隐藏题', exact=True).first.wait_for()
        page.wait_for_load_state('networkidle')
        assert 'm.heuristic' not in page.locator('body').inner_text()
        page.locator('.vxe-table').first.wait_for()
        page.wait_for_timeout(500)
        page.screenshot(path=out / 'admin.png')
        admin_table = page.locator('.vxe-table').first.inner_text()
        for delta in [-day, day]:
            assert time.strftime('%Y-%m-%d', time.localtime((now+delta)/1000)) in admin_table, admin_table
        page.locator('.el-icon-edit-outline').first.click()
        page.wait_for_url('**/admin/heuristic/edit/*')
        page.locator('.heuristic-intro textarea').first.wait_for(state='attached')
        page.wait_for_load_state('networkidle')
        assert '欢迎参加隐藏题挑战' in page.locator('.heuristic-intro').inner_text()
        assert all(el.input_value() for el in page.locator('.heuristic-schedule input').all())
        page.wait_for_timeout(550)
        page.screenshot(path=out / 'edit.png')
        points = page.locator('.heuristic-schedule .el-input-number input')
        points.fill('127')
        points.press('Enter')
        page.get_by_text('平均分配分数', exact=True).click()
        page.get_by_text('权重合计 1', exact=False).first.wait_for()
        with page.expect_response(lambda r: r.request.method == 'PUT' and r.url.endswith('/admin/problem')) as save:
            page.locator('.problem form > button', has_text='保存').click()
        assert save.value.json()['status'] == 200, save.value.json().get('msg')
        assert sql("SELECT io_score FROM problem WHERE problem_id='H03'") == '127'
        assert sql("SELECT heuristic_intro FROM problem WHERE problem_id='H03'") == '欢迎参加隐藏题挑战。'
        assert sql("SELECT UNIX_TIMESTAMP(heuristic_start_time), UNIX_TIMESTAMP(heuristic_end_time) FROM problem WHERE problem_id='H03'").split() == [str((now-day)//1000), str((now+day)//1000)]
        print('Admin score and dates saved', 127)
        page.get_by_text('隐藏题', exact=True).first.wait_for()
        page.locator('.filter-row .el-button--primary').first.click()
        page.wait_for_url('**/admin/heuristic/create*')
        page.locator('.heuristic-schedule').wait_for()
        assert page.locator('.heuristic-schedule .el-input-number input').input_value() == '100'
        assert page.locator('.heuristic-schedule .el-date-editor').count() == 2
        assert page.locator('.problem .el-radio', has_text='ACM').count() == 0
        assert page.locator('.problem .el-radio.is-checked input[value=spj]').count() == 1
        page.wait_for_load_state('networkidle')
        page.wait_for_timeout(550)
        page.screenshot(path=out / 'create.png')
        for width in [1440, 800]:
            page.set_viewport_size({'width': width, 'height': 960})
            header = page.locator('.accordion header').filter(has=page.locator('.el-icon-folder-checked'))
            header.scroll_into_view_if_needed()
            button = header.locator('button').bounding_box()
            box = header.bounding_box()
            gap = box['x'] + box['width'] - button['x'] - button['width']
            assert gap >= 10 and button['y'] + button['height'] < box['y'] + box['height'], (box, button)
            print('Compile button inset', width, gap)
            header.screenshot(path=out / f'compile-{width}.png')
        page.set_viewport_size({'width': 1440, 'height': 960})
        page.on('console', lambda msg: errors.append(msg.text) if msg.type == 'error' and 'TypeError' in msg.text else None)
        draft = ('**最大得分** 为 $n$，请计算 $$ x$$ 的值。\n\n'
                 '$$ x$$ 后面的文字与 $$y$$ 都应保留。\n\n'
                 '$$ x$$\n\n$$\n\\frac{a}{b}\n$$\n\n'
                 '~~~cpp\n// $$ code$$\n~~~\n\n$$ 未完成\n\n**后续正文**')
        for kind in ['problem', 'heuristic']:
            page.goto(base + '/admin/' + kind + '/create')
            editors = page.locator('.problem .mavonEditor')
            desc = int(kind == 'heuristic')
            editor = editors.nth(desc)
            source = editor.locator('textarea').first
            source.wait_for()
            page.wait_for_load_state('networkidle')
            if desc:
                editors.first.locator('textarea').first.fill('校园挑战介绍')
            source.fill(draft)
            pane = editor.locator('.v-show-content')
            pane.locator('.katex-display').nth(4).wait_for()
            toggle = editor.locator('button[title*="F9"]:visible')
            toggle.click()
            pane.wait_for(state='hidden')
            toggle.click()
            pane.wait_for()
            editors.nth(desc + 1).locator('textarea').first.fill('输入一个正整数。')
            page.locator('.problem .add-examples').click()
            page.locator('.problem .accordion textarea').first.fill('42')
            page.locator('.problem .accordion textarea').nth(1).fill('84')
            page.locator('.problem .el-card__header').get_by_text('预览题面').first.click()
            dialog = page.locator('.problem-preview')
            dialog.get_by_text('输入一个正整数。', exact=True).wait_for()
            assert dialog.locator('pre').last.inner_text() == '84'
            assert ('校园挑战介绍' in dialog.inner_text()) == bool(desc)
            for view in (pane, dialog):
                assert view.locator('.katex-display').count() == 5
                assert view.locator('.katex').count() == 6
                assert view.locator('.katex-error').count() == 0
                assert '后面的文字' in view.inner_text()
                assert '$$ 未完成' in view.inner_text()
                assert '后续正文' in view.locator('strong').all_text_contents()
                assert '$$ code$$' in view.locator('pre code').inner_text()
            page.wait_for_timeout(350)
            page.screenshot(path=out / (kind + '-preview.png'))
            page.locator('.el-dialog:visible .el-dialog__headerbtn').click()
            dialog.wait_for(state='hidden')
            assert source.input_value() == draft and page.url.endswith('/create')
            print(kind, 'draft preview, math and sample verified')
        menu = page.locator('.vertical_menu')
        create = menu.get_by_text('创建题目', exact=True).first
        if not create.is_visible():
            menu.get_by_text('题目管理', exact=True).click()
        create.click()
        page.wait_for_url('**/admin/problem/create')
        page.wait_for_load_state('networkidle')
        assert not any(el.input_value() in ('42', '84') for el in page.locator('.problem .accordion textarea').all())
        print('Independent samples across creation pages verified')
        page.goto(base + '/contest/902/')
        page.locator('.contest-title', has_text='OI fixture').wait_for()
        page.locator('.sub-menu .el-tabs__item').nth(1).click()
        page.wait_for_url('**/contest/902/problems')
        page.get_by_text('A + B OI', exact=True).first.wait_for()
        page.screenshot(path=out / 'ordinary-contest.png')
        assert not errors, errors
        english = browser.new_page(locale='en-US', viewport={'width': 1440, 'height': 900})
        english.route('**/*', serve)
        english.goto(base + '/heuristic')
        english.locator('#header').get_by_text('heuristic', exact=True).wait_for()
        assert english.locator('#header').bounding_box()['height'] < 80
        print('Browser verified')
    finally:
        print(page.url, errors)
        page.screenshot(path=out / 'last.png')
        browser.close()


# Delete only the seeded hidden problem in this disposable database.
hidden = sql("SELECT id FROM problem WHERE problem_id='H03' AND is_heuristic=1")
assert hidden.isdigit() and sql(f"SELECT COUNT(*) FROM judge WHERE pid={hidden} AND code='fixture'") == '1'
deleted = requests.delete(base+'/api/admin/problem', headers=headers, params={'pid':hidden}, timeout=8).json()
assert deleted['status'] == 200, deleted
assert sql(f"SELECT COUNT(*) FROM judge WHERE pid={hidden}") == '0'
assert get('get-submission-list')['total'] == 1
assert get('heuristic/scores',problemId='H01',allScores=True)['total'] == 4
print('Disposable H03 deletion removed its submission and code, other feeds intact')

if os.getenv('HEURISTIC_SANDBOX') == '1':
    subprocess.Popen(['bash', 'tools/upgrade/start.sh', 'JudgeServer'], stdout=subprocess.DEVNULL)
    for _ in range(90):
        try:
            if requests.get('http://127.0.0.1:29088/version', timeout=2).ok:
                break
        except requests.ConnectionError:
            pass
        time.sleep(1)
    else:
        raise RuntimeError('JudgeServer did not start')
    evidence = []
    def challenge(name, weights, mode='default'):
        checker = """#include <stdio.h>
int main(int argc,char **argv){
    int i,x;
    if(fscanf(fopen(argv[1],"r"),"%d",&i)!=1) return 103;
    if(fscanf(fopen(argv[2],"r"),"%d",&x)!=1) return 102;
    if(x==1){printf("75.00025");return 99;}
    if(x==2 && i==2) return 103;
    if(x==3){printf(i==1?"0.00004":"0.00005");return 99;}
    return 0;
}"""
        body = dict(template, problem=dict(template['problem'], problemId=name, judgeCaseMode=mode,
                    spjCode=checker, openCaseResult=True), tags=[],
                    samples=[dict(input=str(i), output=str(i), score=w, groupNum=1)
                             for i,w in enumerate(weights,1)])
        res = requests.post(base+'/api/admin/problem', headers=headers, json=body, timeout=12).json()
        assert res['status']==200, res

    def check(name, value, status, score):
        for _ in range(12):
            response = requests.post(base+'/api/submit-problem-judge', headers=student_headers,
                json=dict(pid=name, cid=0, language='C', isRemote=False,
                          code=f'#include <stdio.h>\nint main(void){{puts("{value}");return 0;}}'), timeout=10).json()
            if '频率' not in response.get('msg', ''):
                break
            time.sleep(1)
        assert response['status']==200, response
        sid = response['data']['submitId']
        for _ in range(120):
            result = get('get-submission-detail', submitId=sid)['submission']
            if result['status'] not in (5,6,7,9): break
            time.sleep(.5)
        row = dict(problem=name, submitId=sid, status=result['status'], score=result.get('score'))
        print('Sandbox', row, flush=True)
        assert (row['status'],row['score']) == (status, score), result
        ranked = get('heuristic/scores', problemId=name, allScores=True)['records']
        assert any(r['submitId']==sid and r['score']==score for r in ranked) == (score is not None)
        if name=='HAVG' and score is not None:
            group = get('get-all-case-result', submitId=sid)['subTaskJudgeCaseVoList'][0]
            assert group['score']==score, group
            row['groupScore'] = group['score']
        evidence.append(row)
        (out/'sandbox.json').write_text(json.dumps(evidence, indent=2))
    challenge('HDEC', [100])
    challenge('HAVG', [100,100], 'subtask_average')
    check('HDEC', 1, 8, 75.0003)
    check('HAVG', 2, 4, None)
    check('HAVG', 3, 8, 0.0001)
    check('HAVG', 4, 0, 100)
    check('H01', 101, -1, 0)
