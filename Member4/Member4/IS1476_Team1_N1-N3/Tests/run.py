"""Execute inside a fresh Linux network namespace. See README.md."""
import csv
import fcntl
import urllib.request
import urllib.parse
from html.parser import HTMLParser
import json
import os
from pathlib import Path
import shutil
import socket
import struct
import subprocess
import sys
import tempfile
import time
from contextlib import contextmanager



ROOT = Path(__file__).resolve().parents[1]
OUT = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else ROOT / "Rerun"
OUT.mkdir(parents=True, exist_ok=False)
BASE = "http://127.0.0.1:18076"
A = "IS1476-01"
student = "440101"
# Abort before changing interface flags unless only loopback is present.
interfaces = [line.split(":")[0].strip() for line in Path("/proc/net/dev").read_text().splitlines()[2:]]
assert interfaces == ["lo"], "Start with unshare -Urn"
with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as control:
    fcntl.ioctl(control, 0x8914, struct.pack("16sH22x", b"lo", 1))
routes = Path("/proc/net/route").read_text()
assert len(routes.splitlines()) == 1
try:
    socket.create_connection(("192.0.2.1", 443), timeout=1).close()
except OSError as error:
    offline = str(error)
else:
    raise AssertionError("External route unexpectedly available")

def write_csv(name, rows):
    with (OUT / name).open("w", newline="") as stream:
        writer = csv.DictWriter(stream, fieldnames=rows[0])
        writer.writeheader()
        writer.writerows(rows)

@contextmanager
def server(temp, edits=()):
    data = temp / "data"
    shutil.copytree(ROOT / "System/data", data, dirs_exist_ok=True)
    for filename, old, new in edits:
        p = data / filename
        content = p.read_text()
        assert content.count(old) == 1
        p.write_text(content.replace(old, new))
    process = subprocess.Popen(["java", "-cp", str(temp / "classes"), "registration.Main", str(data), "18076"],
                               stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    try:
        for _ in range(100):
            assert process.poll() is None, process.stdout.read()
            try:
                socket.create_connection(("127.0.0.1", 18076), .1).close()
                break
            except OSError:
                time.sleep(.05)
        else:
            raise RuntimeError("Server did not start")
        yield
    finally:
        process.terminate()
        process.wait()

class Page(HTMLParser):
    """Read the same form fields, notices and links supplied to the student."""
    def __init__(self, html):
        super().__init__()
        self.html = html
        self.forms = []
        self.links = []
        self.form = None
        self.notice = ""
        self.style = ""
        self.in_notice = False
        self.feed(html)

    def handle_starttag(self, tag, attrs):
        a = dict(attrs)
        if tag == "form":
            self.form = (a["action"], {})
            self.forms.append(self.form)
        elif tag == "input" and self.form:
            self.form[1][a["name"]] = a["value"]
        elif tag == "a":
            self.links.append(a["href"])
        elif tag == "div" and "notice" in a.get("class","").split():
            self.in_notice = True
            self.style = a["class"]

    def handle_endtag(self, tag):
        if tag == "form":
            self.form = None
        elif tag == "div":
            self.in_notice = False

    def handle_data(self, data):
        if self.in_notice:
            self.notice += data

trace = []
class RedirectLog(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        trace.append(dict(method=req.get_method(),url=req.full_url,status=code,location=newurl))
        return super().redirect_request(req, fp, code, msg, headers, newurl)

client = urllib.request.build_opener(urllib.request.ProxyHandler({}), RedirectLog())
def visit(url, fields=None):
    body = urllib.parse.urlencode(fields).encode() if fields else None
    start = time.perf_counter_ns()
    with client.open(BASE+url, data=body, timeout=15) as response:
        html = response.read()
        elapsed = (time.perf_counter_ns()-start)/1e6
        trace.append(dict(method="GET",url=response.geturl(),status=response.status))
    return Page(html.decode()), elapsed

def action(page, section, verb):
    route = "/"+verb.lower()
    fields, = [fields for path, fields in page.forms if path==route and fields["section"]==section]
    return visit(route,fields)

def schedule(page):
    return [fields["section"] for path,fields in page.forms if path=="/drop"]

cases = [
    ("R1", "440103", [], A, [("courses.txt","Software Quality and Experience|3","Software Quality and Experience|13")], "13 credits against warning limit 12", ["credit","limit"]),
    ("R2", "440105", [], "IS1474-01", [], "missing IS1220 prerequisite", ["prerequisite","is1220"]),
    ("R3", student, [], A, [("sections.txt","TUE 08:00-09:20|11","TUE 08:00-09:20|30")], "section full at 30/30", ["full","seat","capacity"]),
    ("R4", student, ["IS1480-01"], "IS1478-02", [], "overlaps IS1480-01 on Monday and Wednesday", ["clash","overlap","conflict"]),
    ("R5", student, [], A, [("term.txt","2026-08-30","2026-09-04")], "add deadline passed on 2026-09-03", ["deadline","closed","period"]),
    ("R6", student, [], "IS1321-01", [], "IS1321 already passed with B", ["passed","grade","repeat"]),
    ("R7a", student, [A], A, [], "already registered in this section", ["already","duplicate"]),
    ("R7b", student, [A], "IS1476-02", [], "already registered in another section of IS1476", ["already","duplicate"])
]

with tempfile.TemporaryDirectory() as tmp:
    temp = Path(tmp)
    sources = sorted((ROOT / "System/src").rglob("*.java"))
    compiler = ["java","-m","jdk.compiler/com.sun.tools.javac.Main"]
    subprocess.run(compiler + ["-d",str(temp / "classes"),*map(str,sources)], check=True)
    results = []
    for rule, sid, setup, target, edits, reason, clues in cases:
        with server(temp, edits):
            page,_ = visit("/student?id="+sid)
            for item in setup:
                page,_ = action(page,item,"Add")
                assert page.style == "notice ok"
            before = schedule(page)
            page,_ = action(page,target,"Add")
            message, style = page.notice, page.style
            assert style == "notice error" and schedule(page) == before
            # Flag possible rule-specific text for manual review on a changed build.
            verdict = "REVIEW" if any(s in message.lower() for s in clues) else "FAIL"
            results.append(dict(rule=rule, student=sid, initial_schedule=",".join(before) or "empty",
                                target=target, fixture=json.dumps(edits), expected_reason=reason, actual=message, verdict=verdict))
            (OUT / (rule+".html")).write_text(page.html)
    write_csv("N1.csv", results)
    timing = []
    with server(temp):
        page,_ = visit("/student?id="+student)
        for cycle in range(1,11):
            for verb,target,outcome in [("Add",A,"ok"),("Add",A,"error"),("Drop",A,"ok")]:
                page,elapsed = action(page,target,verb)
                assert page.style == "notice "+outcome
                assert elapsed > 0
                timing.append(dict(cycle=cycle,action=verb,outcome=outcome,section=target,ms=round(elapsed,3),
                                   verdict="PASS" if elapsed <= 2000 else "FAIL"))
    write_csv("N2.csv",timing)
    (OUT/"HTTP-trace.json").write_text(json.dumps(trace,indent=2))
    trace.clear()
    with server(temp):
        home,_ = visit("/")
        link = "/student?id="+student
        assert link in home.links
        page,_ = visit(link)
        assert schedule(page) == []
        for verb,style,expected in [("Add","ok",[A]),("Add","error",[A]),("Drop","ok",[])]:
            page,_ = action(page,A,verb)
            assert page.style == "notice "+style and schedule(page) == expected
        page,_ = visit(link)
        assert schedule(page) == [] and "Registered credit hours: 0" in page.html
        (OUT/"N3-final.html").write_text(page.html)
    assert all(entry["url"].startswith(BASE+"/") for entry in trace)
    env = dict(interfaces=interfaces,ipv4_routes=routes,external_probe=offline,java=subprocess.getoutput("java -version"),
               compiler=subprocess.check_output(compiler+["-version"],text=True).strip(), 
               source_count=len(sources),client="Python urllib",requests=trace,
               offline_steps=["compile","start","list students","open schedule","add","reject duplicate","drop","reload empty schedule"],
               result="PASS")
    (OUT/"N3.json").write_text(json.dumps(env,indent=2))

