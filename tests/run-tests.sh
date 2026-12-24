#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
D=$(mktemp -d); trap 'rm -rf "$D"' EXIT
java -m jdk.compiler/com.sun.tools.javac.Main -d "$D" app/src/main/java/tr/astrafarm/app/{Point,RouteStep,FarmLogic,Vision,Session}.java tests/FarmLogicTest.java tests/SessionTest.java tests/ParseJava.java
java -cp "$D" tr.astrafarm.app.FarmLogicTest
java -cp "$D" tr.astrafarm.app.SessionTest
java -cp "$D" ParseJava app/src/main/java
python3 - <<'PY'
import pathlib,xml.etree.ElementTree as ET
p=list(pathlib.Path('app/src/main').rglob('*.xml'))
for f in p: ET.parse(f)
print(f'PASS: {len(p)} XML files parse')
PY
