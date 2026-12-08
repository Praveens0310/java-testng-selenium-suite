# Jenkins run — 8 Dec 2026

Local Jenkins (bare `jenkins.war`, no plugins) ran the suite end to end
and passed it twice.

## Setup

- Jenkins **2.528.1**, `jenkins.war` from https://get.jenkins.io/war-stable/2.528.1/
- Run locally in this sandbox (NOT cloud-hosted):
  `JENKINS_HOME=~/workspace/.jenkins-optratec/home java -Djava.io.tmpdir=~/workspace/.jenkins-optratec/tmp -Djenkins.install.runSetupWizard=false -jar jenkins.war --httpListenAddress=::1 --httpPort=8080`
  (binds IPv6 loopback; the sandbox intercepts JVM loopback on 127.0.0.0/8.
  `-Djava.io.tmpdir` points at the workspace disk because the built-in
  node goes offline when `/tmp` — a 512M tmpfs — drops under Jenkins'
  1GB free-space threshold.)
- Admin account `admin` / `admin` (local sandbox only) and the freestyle
  job `java-testng-selenium-suite` were created by
  `init.groovy.d/setup.groovy` (idempotent; re-runs on restart).
- Job: freestyle, custom workspace = the repo checkout, one shell step:
  `./run-tests.sh` (starts the sandbox CONNECT forwarder, then `mvn test`).
  No checkout step is needed beyond the custom workspace: the repo is
  already checked out there; `git pull` is intentionally NOT run by the
  job so a Jenkins run never moves the checkout under test.
- The repo's `Jenkinsfile` is a declarative pipeline for a
  plugin-equipped Jenkins. Bare `jenkins.war` ships NO Pipeline or JUnit
  plugins, so the local run uses the freestyle job instead; the
  Jenkinsfile is not executed locally. That is the honest gap: pipeline
  syntax is supplied but only freestyle-executed here.

## Results

| Build | Result | Duration | Tests |
|---|---|---|---|
| #1 | SUCCESS | 86.60s test time | 31 run, 0 failures |
| #2 | SUCCESS | 94.06s total | 31 run, 0 failures |

Build #2 console excerpt (full log: 203 lines, kept in the Jenkins
build record, not in the repo):

```
Started by user admin
Running as SYSTEM
Building in workspace /home/hatch/workspace/java-testng-selenium-suite
[java-testng-selenium-suite] $ /bin/sh -xe /home/hatch/workspace/.jenkins-optratec/tmp/jenkins17069236414258827989.sh
+ ./run-tests.sh
Starting local CONNECT forwarder on 127.0.0.1:18080 ...
...
[INFO] Tests run: 31, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 84.23 s -- in TestSuite
[INFO] Tests run: 31, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
Finished: SUCCESS
```

Build #1 console confirms the same: `Tests run: 31, Failures: 0,
Errors: 0, Skipped: 0`, `BUILD SUCCESS`.

## How to re-run / stop

- Re-run: Jenkins UI at http://[::1]:8080 (admin/admin) → job
  `java-testng-selenium-suite` → Build Now; or trigger via API with a
  crumb + session cookie (see the run history in this repo's parent task).
- Stop: `pkill -f 'java.*jenkins.war'` (match the java process, not your
  own shell — a bare `pkill -f jenkins.war` also matches the shell that
  runs it).
- Jenkins home (jobs, logs, war) lives OUTSIDE the repo at
  `~/workspace/.jenkins-optratec/` so the repo stays clean.

## Honest limits

- Local Jenkins only; no cloud-hosted Jenkins for this repo.
- Freestyle execution, not the declarative `Jenkinsfile` (no Pipeline
  plugin in bare war — see above).
- No JUnit publisher: bare war has no JUnit plugin, so results are read
  from the console log and `target/surefire-reports/` in the workspace,
  not from a Jenkins test-report page.
