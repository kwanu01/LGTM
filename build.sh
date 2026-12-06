#!/bin/sh
# LGTM.jar 를 만든다(Mac·Linux·Git Bash). Windows 에서는 LGTM.bat 이 jar 가 없을 때 같은 일을 한다.
set -eu
cd "$(dirname "$0")"
build_dir=$(mktemp -d "${TMPDIR:-/tmp}/lgtm-build.XXXXXXXX")
trap 'rm -rf "$build_dir"' EXIT
mkdir -p "$build_dir/classes"
javac --release 21 -encoding UTF-8 -sourcepath src -d "$build_dir/classes" src/Main.java
# 미리 써 둔 지원자 묶음(로컬 LLM 이 없을 때 쓴다).
if [ -d src/pack ]; then cp -R src/pack "$build_dir/classes/"; fi
# Windows 콘솔 모듈은 외부 함수 API(JDK 22 이상)를 쓴다. 없으면 Windows 에서는 Windows Terminal 에서만 전체 화면이 된다.
if ! javac --release 22 -encoding UTF-8 -cp "$build_dir/classes" -d "$build_dir/classes" src/io/WinConsole.java; then
    echo "알림: JDK 22 이상이 아니어서 Windows 콘솔 모듈을 넣지 않았습니다." >&2
fi
printf 'Main-Class: Main\nEnable-Native-Access: ALL-UNNAMED\n' > "$build_dir/manifest.txt"
jar --create --file "$build_dir/LGTM.jar" --manifest "$build_dir/manifest.txt" -C "$build_dir/classes" .
mv "$build_dir/LGTM.jar" LGTM.jar
echo "LGTM.jar"
