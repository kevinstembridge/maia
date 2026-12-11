#!/usr/bin/env python3
"""Writes the fixture sites served by FakeJiraServer into src/main/resources/jira-fixtures.

la.json         shaped like the real `LA` Jira site: one Kanban board with LA board's real column and status ids,
                77 issues of which 13 are epics the board filter drops. The issues themselves are synthetic
                (generic summaries, invented dates); no real issue, person or title is recorded here.
edge-cases.json hand-built edge cases, see the issue summaries.
lead-time.json  a small board that reads Triage, two parallel Backlog columns, Started columns, a column with no
                statuses, then Done; its issues take every route through it (see the issue summaries).

Deterministic: rerunning produces identical files.
"""
import json
import random
from datetime import datetime, timedelta, timezone
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/jira-fixtures"


def iso(d):
    return d.strftime("%Y-%m-%dT%H:%M:%SZ")


def write(name, site):
    (OUT / name).write_text(json.dumps(site, indent=2) + "\n")


def la():
    rnd = random.Random(20261202)
    statuses = [
        {"id": "10000", "name": "Backlog"}, {"id": "10013", "name": "Triage"},
        {"id": "10011", "name": "Feature Backlog"}, {"id": "10012", "name": "Tech Backlog"},
        {"id": "3", "name": "In Progress"}, {"id": "10003", "name": "Ready for Release"},
        {"id": "10004", "name": "Cleanup"}, {"id": "10002", "name": "Done"},
    ]
    columns = [
        {"name": "Backlog", "statusIds": []},
        {"name": "Triage", "statusIds": ["10013", "10000"]},
        {"name": "Feature Backlog", "statusIds": ["10011"]},
        {"name": "Tech Backlog", "statusIds": ["10012"]},
        {"name": "In Progress", "statusIds": ["3"]},
        {"name": "Ready for Release", "statusIds": ["10003"]},
        {"name": "Cleanup", "statusIds": ["10004"]},
        {"name": "Done", "statusIds": ["10002"]},
    ]
    paths = {  # a plausible route through the workflow per kind of work
        "Task": ["10013", "10012", "3", "10003", "10004", "10002"],
        "Bug": ["10013", "3", "10003", "10004", "10002"],
        "Story": ["10013", "10011", "3", "10003", "10004", "10002"],
        "Tech Debt": ["10000", "10012", "3", "10003", "10002"],
    }
    issues = []
    base = datetime(2026, 3, 2, 9, 0, tzinfo=timezone.utc)
    kinds = ["Task", "Bug", "Story", "Tech Debt"]
    for n in range(1, 78):
        epic = (n % 6 == 0 or n == 77) and sum(1 for i in issues if i["issueType"] == "Epic") < 13
        kind = "Epic" if epic else kinds[n % 4]
        route = paths["Task"] if epic else paths[kind]
        stop = rnd.randint(0, len(route) - 1)
        created = base + timedelta(days=n * 3 + rnd.randint(0, 2), hours=rnd.randint(0, 8))
        at = created
        transitions = [{"at": iso(created), "fromStatusId": None, "toStatusId": route[0]}]
        for i in range(1, stop + 1):
            at = at + timedelta(days=rnd.randint(1, 14), hours=rnd.randint(0, 20))
            transitions.append({"at": iso(at), "fromStatusId": route[i - 1], "toStatusId": route[i]})
        done = route[stop] == "10002"
        issues.append({
            "id": str(10000 + n), "key": f"LA-{n}", "summary": f"Sample {kind.lower()} {n}", "issueType": kind,
            "statusId": route[stop], "created": iso(created), "resolved": iso(at) if done else None,
            "transitions": transitions, "otherChangelogEntries": 0,
        })
    write("la.json", {
        "projects": ["LA"], "statuses": statuses,
        "boards": [{"id": 1, "name": "LA board", "type": "kanban", "projectKeys": ["LA"],
                    "columns": columns, "excludedIssueTypes": ["Epic"]}],
        "issues": issues,
    })


def edge_cases():
    t0 = datetime(2026, 6, 1, 9, 0, tzinfo=timezone.utc)

    def d(days):
        return iso(t0 + timedelta(days=days))

    statuses = [
        {"id": "20001", "name": "To Do"}, {"id": "20002", "name": "In Progress"},
        {"id": "20003", "name": "In Review"}, {"id": "20004", "name": "QA"},
        {"id": "20005", "name": "Done"}, {"id": "20006", "name": "Parked"},
    ]
    columns = [
        {"name": "To Do", "statusIds": ["20001"]},
        {"name": "Doing", "statusIds": ["20002"]},
        {"name": "Review", "statusIds": ["20003", "20004"]},  # one column, several statuses
        {"name": "Done", "statusIds": ["20005"]},
    ]

    def issue(n, summary, kind, status, steps, resolved=None, other=0):
        transitions, prev = [], None
        for day, to in steps:
            transitions.append({"at": d(day), "fromStatusId": prev, "toStatusId": to})
            prev = to
        return {"id": str(20000 + n), "key": f"EDG-{n}", "summary": summary, "issueType": kind, "statusId": status,
                "created": d(steps[0][0]), "resolved": d(resolved) if resolved is not None else None,
                "transitions": transitions, "otherChangelogEntries": other}

    issues = [
        issue(1, "Reopened: In Progress, Done, then In Progress again", "Task", "20002",
              [(0, "20001"), (1, "20002"), (5, "20005"), (9, "20002")]),
        issue(2, "Skips in progress: To Do straight to Done", "Task", "20005",
              [(0, "20001"), (3, "20005")], resolved=3),
        issue(3, "Column with several statuses: In Review then QA", "Bug", "20004",
              [(0, "20001"), (2, "20002"), (4, "20003"), (6, "20004")]),
        issue(4, "Status mapped to no column: Parked", "Task", "20006",
              [(0, "20001"), (2, "20002"), (4, "20006")]),
        issue(5, "Capped changelog: 60 later label edits push the early transitions out of expand=changelog", "Story",
              "20003", [(0, "20001"), (1, "20002"), (3, "20003")], other=60),
        issue(6, "Epic: dropped by the board filter", "Epic", "20002", [(0, "20001"), (1, "20002")]),
        issue(7, "Plain finished work", "Task", "20005",
              [(0, "20001"), (1, "20002"), (4, "20003"), (6, "20005")], resolved=6),
    ]
    write("edge-cases.json", {
        "projects": ["EDG"], "statuses": statuses,
        "boards": [{"id": 2, "name": "Edge board", "type": "kanban", "projectKeys": ["EDG"],
                    "columns": columns, "excludedIssueTypes": ["Epic"]}],
        "issues": issues,
    })


def lead_time():
    t0 = datetime(2026, 6, 1, 9, 0, tzinfo=timezone.utc)

    def d(days):
        return iso(t0 + timedelta(days=days))

    statuses = [
        {"id": "40001", "name": "Triage"}, {"id": "40002", "name": "Feature Backlog"},
        {"id": "40003", "name": "Tech Backlog"}, {"id": "40004", "name": "In Progress"},
        {"id": "40005", "name": "In Review"}, {"id": "40006", "name": "Done"},
    ]
    columns = [
        {"name": "Triage", "statusIds": ["40001"]},
        {"name": "Feature Backlog", "statusIds": ["40002"]},
        {"name": "Tech Backlog", "statusIds": ["40003"]},
        {"name": "In Progress", "statusIds": ["40004"]},
        {"name": "In Review", "statusIds": ["40005"]},
        {"name": "Parking", "statusIds": []},  # a column with no statuses
        {"name": "Done", "statusIds": ["40006"]},
    ]

    def issue(n, summary, kind, steps, resolved=None):
        transitions, prev = [], None
        for day, to in steps:
            transitions.append({"at": d(day), "fromStatusId": prev, "toStatusId": to})
            prev = to
        return {"id": str(40000 + n), "key": f"LT-{n}", "summary": summary, "issueType": kind, "statusId": prev,
                "created": d(steps[0][0]), "resolved": d(resolved) if resolved is not None else None,
                "transitions": transitions, "otherChangelogEntries": 0}

    issues = [
        issue(1, "Entered a backlog: Triage, Feature Backlog, In Progress, In Review, Done", "Story",
              [(0, "40001"), (2, "40002"), (6, "40004"), (9, "40005"), (11, "40006")], resolved=11),
        issue(2, "Parallel tech backlog: Triage, Tech Backlog, In Progress, Done", "Bug",
              [(1, "40001"), (2, "40003"), (5, "40004"), (8, "40006")], resolved=8),
        issue(3, "Never in a backlog: Triage straight to In Progress, then Done", "Task",
              [(2, "40001"), (4, "40004"), (7, "40006")], resolved=7),
        issue(4, "Skipped every started column: Triage, Tech Backlog, straight to Done", "Task",
              [(3, "40001"), (4, "40003"), (10, "40006")], resolved=10),
        issue(5, "Reopened after done: Done, then back to In Progress and Done again", "Story",
              [(0, "40001"), (1, "40002"), (3, "40004"), (6, "40006"), (8, "40004"), (12, "40006")], resolved=12),
        issue(6, "Still waiting: in Feature Backlog", "Story", [(5, "40001"), (7, "40002")]),
        issue(7, "Still in triage: never left Triage", "Bug", [(6, "40001")]),
    ]
    write("lead-time.json", {
        "projects": ["LT"], "statuses": statuses,
        "boards": [{"id": 3, "name": "Lead time board", "type": "kanban", "projectKeys": ["LT"],
                    "columns": columns, "excludedIssueTypes": ["Epic"]}],
        "issues": issues,
    })


OUT.mkdir(parents=True, exist_ok=True)
la()
edge_cases()
lead_time()
