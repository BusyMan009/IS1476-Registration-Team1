# IS 1476 · Team 1 · Ibrahim's N1–N3 tests

Read N1-N3_Test_Report.pdf for the criteria, cases, outcomes and interpretation. Evidence/Recorded contains the captured pages, observations, timings and network records. System contains the team's Java source and seed files. All fixture changes shown in N1.csv affect temporary copies only.

## Repeat the isolated run

Use Linux with Python 3, a local JDK 17+ including its compiler, and util-linux with unprivileged user/network namespaces enabled. From the extracted folder run:

    unshare -Urn python3 Tests/run.py Rerun01

Use a fresh output directory for each run. This command compiles the application locally, starts a fresh server for each case, sends the forms provided by the application and checks the returned pages. N1.csv flags clearly missing reasons as FAIL. Review any changed, rule-specific text for accuracy and actionability. The script records observed failures in its CSV so the other tests can finish.

## Repeat the browser measurements

Compile System/src/registration/*.java into an empty classes directory with javac. Start a fresh instance from this folder:

    java -cp classes registration.Main System/data 8080

Open http://127.0.0.1:8080/student?id=440101 in a browser and run the contents of Tests/browser-check.js in the developer console. It exercises the real Add and Drop buttons inside a same-origin student page. Allow all ten cycles to finish. The console table and window.nfrResults contain click-to-load times, notices and navigation timing fields. Use a fresh server for each batch. Compare each duration with the inclusive 2,000 ms threshold.
