"""Inventory the original text snapshot with line-level dispositions."""
import argparse
import csv
from pathlib import Path
import re

ARCHITECTURE = "docs/docs/introducition/architecture.md"
DEVELOP = "docs/docs/develop/"
PUBLIC_SPECIFICATIONS = {
    "docs/docs/use/contest.md", "docs/docs/use/scroll-board.md",
    "docs/docs/use/judge-case-mode.md", "docs/docs/use/judge-mode.md",
    "docs/docs/use/testcase.md", "docs/docs/use/import-problem.md",
    "docs/docs/use/import-user.md", "docs/docs/use/cancel-judge.md",
}


def classify(path, line, source):
    if path == DEVELOP + "backend.md":
        return "删除·空占位", "无可执行要求"
    if path == DEVELOP + "db.md":
        if 312 <= line <= 374:
            return "机制", "hoj.sql 的触发器、存储过程和事件；mysql-e2e.sh"
        if 228 <= line <= 258:
            return "重复", "两服务的 Constants.Judge；check_contracts.py 检查共享状态码"
        if source.startswith("|"):
            return "重复", "DDL/迁移和 Java 实体为准；历史备注可能漂移"
        return "判断", "保留数据库和应用语义入口；不保留逐表目录"
    if path == DEVELOP + "sandbox.md":
        if line in (3, 5):
            return "判断", "公开文档保留上游协议和本仓库调用方入口"
        if 7 <= line <= 11:
            return "机制", "保留 /version 运维探测，删除不存在的沙盒路径"
        return "重复", "SandboxRun.java 构造请求，go-judge 定义字段；移除复制的样例"
    if path == DEVELOP + "judge_dispatcher.md":
        if line >= 20 or re.match(r"^\d+\.", source):
            return "重复", "调用路径由 Dispatcher、JudgeStrategy 和前端入口定义"
        return "判断", "流程图和文档入口"
    if path == ARCHITECTURE:
        if line <= 51 or line >= 64:
            return "重复", "package.json、Maven、前端路由和公开功能入口"
        return "判断", "系统边界与架构图"
    if path == "docs/docs/use/judge-case-mode.md":
        if line in (21, 29, 43, 51, 61):
            return "机制", "JudgeStrategy / JudgeRun 实施评分；公开说明保留题目配置语义"
        return "判断", "公开题目配置入口和操作图"
    if path == "docs/docs/use/import-problem.md" and 41 <= line < 186:
        return "机制", "可执行导入示例；需验证与导入 DTO/兼容格式一致，暂保留公开示例"
    if path == "docs/docs/use/scroll-board.md" and line in (5, 6, 7, 19, 27):
        return "机制", "滚榜入口、参赛条件及键盘操作；探针覆盖正常入口与回车"
    if re.match(r"^\s*(docker|npm|yarn|mvn|curl|sudo|mysql|git|systemctl|apt|yum)\b", source):
        return "机制", "公开手册中的可执行操作入口"
    return "判断", "公开产品、部署或操作资料；未作为根指令"


def write_inventory(snapshot, output):
    output.mkdir(parents=True, exist_ok=True)
    with (output / "files.tsv").open("w", newline="") as files, (
            output / "statements.tsv").open("w", newline="") as statements:
        file_rows = csv.writer(files, delimiter="\t")
        statement_rows = csv.writer(statements, delimiter="\t")
        file_rows.writerow(["文件", "字节", "用途"])
        statement_rows.writerow(["文件", "原始行", "分类", "依据或处置", "原文"])
        for path in sorted(snapshot.rglob("*")):
            if not path.is_file():
                continue
            name = path.relative_to(snapshot).as_posix()
            content = path.read_bytes()
            domain = name == ARCHITECTURE or name.startswith(DEVELOP)
            audience = "架构/开发规格" if domain else (
                "公开手册/行为规格" if name in PUBLIC_SPECIFICATIONS else "公开手册")
            file_rows.writerow([name, len(content), audience])
            for line, source in enumerate(content.decode().splitlines(), 1):
                if source.strip():
                    category, reason = classify(name, line, source)
                    statement_rows.writerow([name, line, category, reason, source])


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("snapshot", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    write_inventory(args.snapshot, args.output)
