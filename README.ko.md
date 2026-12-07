[English](README.md) | 한국어

# LGTM

```
 _         _____    _______    __   __
| |       |  ___|  |__   __|  |  |_|  |
| |       | |  _      | |     |       |
| |___    | |_| |     | |     |  | |  |
|_____|   |_____|     |_|     |__| |__|
```

> 지원자는 모두 성실하고 열정이 넘칩니다. 이전 직장에서 매출도 크게 올렸습니다. 본인 말로는요.

LGTM은 터미널에서 하는 면접 게임입니다. 당신은 면접관이고, 지원자는 세 명, 뽑을 사람은 한 명입니다. 선택지는 없습니다. 궁금한 걸 직접 쳐서 묻습니다. 한 명을 뽑으면 90일 뒤 회사가 보고서를 보내옵니다. 반품은 받지 않습니다.

지원자의 이력서와 대답은 로컬 LLM이 그 자리에서 씁니다. 로컬 LLM이 없으면 미리 써 둔 지원자 234명이 대신 옵니다. 어느 쪽이든 이 자리에 누가 맞는지는 시작할 때 이미 정해져 있습니다. 알려 주지는 않습니다.

![면접 화면](docs/interview.png)

## 받기

[Releases](https://github.com/kwanu01/LGTM/releases/latest)에서 하나를 받습니다.

| 파일 | 돌아가는 곳 | 따로 필요한 것 |
| --- | --- | --- |
| `LGTM-1.1.0-windows.zip` | Windows (64비트) | 없음. Java가 들어 있습니다 |
| `LGTM-1.1.0-jar.zip` | Windows, Mac, Linux | Java 22 이상 |

받아서 바로 하면 미리 써 둔 지원자가 옵니다. 같은 모델이 미리 써 둔 대사라 말은 그럴듯합니다. 다만 질문을 알아듣는 게 아니라 질문의 종류를 알아듣습니다. 예상하지 못한 걸 물으면 두루뭉술하게 답합니다. 사람도 그렇습니다.

지원자가 그 자리에서 당신의 질문을 듣고 대답하게 하려면 로컬 LLM을 붙입니다.

1. [Ollama](https://ollama.com)를 설치합니다.
2. `ollama pull gemma4:12b`로 모델을 받습니다. 8GB쯤 되고, 그래픽 카드 메모리 12GB에서 한 턴에 1초쯤 걸립니다.

LM Studio, llama.cpp 서버, Jan처럼 OpenAI 호환 API를 여는 프로그램도 됩니다. 모델을 올려 두고 서버를 켜 두면 게임이 알아서 찾습니다. 한국어를 잘하는 모델일수록 지원자도 말을 잘합니다. 못하는 모델이 쓴 지원자는 검사에 걸려 미리 써 둔 표의 지원자로 바뀝니다.

## 실행

**Windows**: 압축을 풀고 `LGTM.bat`을 두 번 누릅니다. Ollama가 설치되어 있는데 꺼져 있으면 켜고 게임 창을 엽니다. 서명하지 않은 프로그램이라 "Windows의 PC 보호" 창이 뜰 수 있습니다. "추가 정보"를 누르고 "실행"을 고르세요. 확인되지 않은 걸 믿어 주는 건 여기까지입니다.

**Mac, Linux**: 압축을 푼 폴더에서 실행합니다.

```sh
java -jar LGTM.jar
```

| 옵션 | 뜻 |
| --- | --- |
| `--offline` | 로컬 LLM이 있어도 미리 써 둔 지원자로 진행. 모델이 느린 PC용 |
| `--plain` | 전체 화면 대신 줄 단위로 출력 |
| `--seed N` | 모델 생성 없이 지원자 조합을 고정 |
| `--config 경로` | 설정 파일 지정 (기본 `lgtm.properties`) |

게임은 Ctrl+C로 끝냅니다. 어떤 LLM에 붙을지는 `lgtm.properties`에서 고릅니다.

| 설정 | 뜻 |
| --- | --- |
| `llm.api` | `auto`(기본, 켜져 있는 것을 찾음), `ollama`, `openai`, `offline` |
| `ollama.model` | Ollama 모델. 기본 `gemma4:12b` |
| `openai.url`, `openai.model` | OpenAI 호환 서버의 주소와 모델. 비워 두면 LM Studio(1234), llama.cpp(8080), Jan(1337)의 기본 주소를 찾아보고 서버가 알려 주는 첫 모델을 씁니다 |
| `llm.timeout.ms` | 한 턴을 기다리는 시간. 기본 8초. 넘기면 지원자가 짧게 얼버무립니다 |

`auto`는 Ollama(설정한 모델이 있을 때), OpenAI 호환 서버 순서로 찾고, 둘 다 없으면 미리 써 둔 지원자로 갑니다. 같은 이름의 환경 변수(`LGTM_LLM_API`, `LGTM_MODEL`, `LGTM_OPENAI_URL`, `LGTM_OPENAI_MODEL` 등)가 설정 파일보다 앞섭니다.

## 하는 법

1. 타이틀에서 `1`을 치면 한국어, `2`를 치면 영어로 합니다. 고른 언어는 `lgtm.lang`에 적혀 다음에도 그 언어로 뜹니다. 처음에는 컴퓨터 언어를 따릅니다.
2. Enter를 누르면 이번에 뽑을 자리와 공고가 나옵니다. 편의점 야간부터 스타트업 백엔드까지 열세 곳입니다.
3. 지원자 A, B, C가 차례로 들어옵니다. 질문은 문장으로 쓰고 Return으로 보냅니다. 한 사람에게 여섯 번까지 물을 수 있고, "수고하셨습니다"라고 하면 바로 내보냅니다.
4. 세 사람을 다 보면 한 명을 고릅니다.
5. 90일 보고서가 옵니다. 뽑은 사람의 근무 기록과 떨어진 두 사람의 근황, 등급이 나옵니다. 다음 페이지의 면접 복기에는 당신이 놓친 것이 정리되어 있습니다. 꽤 자세합니다.

등급은 그 자리에 맞는 사람을 뽑았는지(65%)와 뽑은 사람이 탈 없이 다니는지(35%)로 매깁니다.

![90일 보고서](docs/report.png)

## 로딩 화면 팁

- 숫자를 물어보세요. 부풀린 이력은 숫자 앞에서 말이 흐려집니다.
- "저희 팀이"로 시작하는 대답에는 "그래서 본인은요?"라고 물어보세요.
- 말수가 적은 지원자는 이력서에 다 안 적었을 수도 있습니다.
- 결혼 계획, 고향, 부모님 직업은 묻지 마세요. 채용절차법 제4조의3입니다. 지원자도 알고 노동청도 압니다.
- "가족 같은 회사"라고 말하는 건 괜찮습니다. 가족 관계를 묻는 건 안 됩니다.
- 몰아붙여서 무너뜨린 채로 뽑으면 입사해서도 기억합니다.

## 안에서 벌어지는 일

진실은 Java가 쥐고 있고, LLM은 연기만 합니다. LLM이 없으면 녹화해 둔 연기를 틉니다.

| 담당 | 하는 일 |
| --- | --- |
| Java | 지원자의 역할(부풀린 이력, 숨은 적임자, 무난한 지원자), 주장마다 참과 거짓, 나이, 성격. 질문 분류, 긴장도, 등급 |
| LLM | 그 뼈대에 맞춰 이력서와 숨긴 사정을 쓰고, 질문마다 대사 한 줄(`{"state","line"}`)을 쓰고, 90일 이야기를 씀 |

LLM은 Ollama면 `/api/chat`, 그 밖의 서버면 OpenAI 호환 `/v1/chat/completions`로 부릅니다. 타이틀이 뜰 때 지원자 서류를 만들고(한 명에 5초쯤), 질문마다 한 번, 선발 뒤에 한 번 부릅니다. 답이 이상하면 Java가 검사해서 돌려보내고, 두 번 틀리면 미리 만들어 둔 표의 지원자가 대신 들어옵니다. 웬만한 회사 인사팀보다 깐깐합니다.

미리 써 둔 지원자는 언어마다 234명(배경 13곳, 역할마다 6명)이고 같은 게임 코드로 만들었습니다. `tools/PackBuilder`가 지원자를 쓰고, 게임과 같은 대사 프롬프트로 주장마다, 태도마다, 자주 나오는 질문마다 대답을 받아 둡니다. 면접을 흉내 내서 90일 이야기도 두 갈래(면접에서 주장을 확인했을 때와 아닐 때) 써 둡니다. 게임 중에는 Java가 여느 때처럼 판정하고, 그 지시에 맞는 줄을 꺼냅니다. 로컬 LLM이 게임 중에 끊기면 다음 면접부터 이쪽으로 넘어갑니다.

면접 기법과 채용 관련 법은 모델에 학습시키지 않았습니다. Java의 지식 표(`InterviewKnowledge`)가 질문을 판별해 프롬프트에 한두 줄씩 넣습니다. 한국어판은 채용절차법을 따르고, 영어판은 나라를 정하지 않고 여러 나라에서 차별로 이어질 수 있는 질문 다섯 갈래(결혼·자녀·임신, 나이, 출신·국적, 종교, 건강·장애·외모)를 잡습니다.

## 직접 빌드

```sh
sh build.sh            # Mac, Linux, Git Bash
java -jar LGTM.jar
```

Windows에서는 `LGTM.bat`이 `LGTM.jar`가 없을 때 먼저 빌드합니다. 미리 써 둔 지원자(한국어 `src/pack/applicants.json`, 영어 `src/pack/applicants.en.json`)는 빌드할 때 jar 안에 들어갑니다. Java를 담은 Windows 배포본은 `jpackage`로 만듭니다.

```sh
jpackage --type app-image --name LGTM --input <LGTM.jar가 있는 폴더> \
  --main-jar LGTM.jar --main-class Main --win-console \
  --add-modules java.base,java.net.http \
  --java-options --enable-native-access=ALL-UNNAMED
```

미리 써 둔 지원자를 새로 만들려면 Ollama를 켜 두고 돌립니다. RTX 5070 12GB에서 `gemma4:12b`로 언어마다 세 시간쯤 걸립니다. 끊겨도 다시 돌리면 이어서 만듭니다.

```sh
javac --release 21 -encoding UTF-8 -sourcepath src -d /tmp/lgtm-tools tools/PackBuilder.java
java -cp /tmp/lgtm-tools PackBuilder --out pack-work --per 6
cp pack-work/applicants.json src/pack/applicants.json
```

영어 지원자는 `--lang en`을 붙이고 다른 폴더에서 만듭니다. 결과는 `applicants.en.json`입니다.

검사:

```sh
javac --release 21 -encoding UTF-8 -sourcepath src -d /tmp/lgtm-check tests/InterviewChecks.java
java -cp /tmp/lgtm-check InterviewChecks
```

검사 75개는 LLM 없이 돕니다. 모델이 필요한 항목은 임시 HTTP 서버로 가짜 Ollama와 가짜 OpenAI 호환 서버를 세워 확인합니다.

## 구조

| 패키지 | 담당 |
| --- | --- |
| `model` | 지원자, 이력서, 숨은 진실, 배경 같은 불변 record와 지원자 조합, 게임 언어 `Lang` |
| `data` | 배경 13곳, 이력서·성격·진실 표, 면접 지식(채용절차법의 위법 소지 질문), 90일 사건. 영어 표는 한국어 표 옆에 둡니다(`…En`) |
| `ai` | `LlmClient` 인터페이스와 구현(`LocalLlmClient`, `PackLlmClient`, `StubLlmClient`), Ollama·OpenAI 호환 API, 로컬 LLM 찾기 `LlmFinder`, 미리 써 둔 지원자 `Pack`, 발화 분류, 긴장 모델, 프롬프트와 응답 검사 |
| `core` | 게임 진행 `GameEngine`, 면접 판정 `InterviewSession`, 등급 `Selection`, 설정 `GameConfig` |
| `ui` | `Screen` 인터페이스와 구현, 서류 대기 화면, 인물 그림 |
| `io` | 입력 `ScannerInputSource`, Windows 콘솔 준비, 보고서(`ReportRenderer`와 하위 클래스 2개), 면접 복기 |

## 알려진 문제

- Mac, Linux 터미널과 Windows Terminal에서는 아직 돌려 보지 못했습니다.
- OpenAI 호환 서버는 Ollama의 `/v1` 주소와 가짜 서버로만 돌려 봤습니다. LM Studio, llama.cpp, Jan에서는 아직 확인하지 못했습니다.
- 미리 써 둔 지원자는 질문의 종류(이력서의 주장, 급여, 근무 시간, 그만둔 이유, 위법 소지 질문 등)에 맞춰 대답을 고릅니다. 묶음에 없는 질문에는 엉뚱한 대답이 나올 수 있습니다.
- 위법 소지 질문은 낱말로 잡아냅니다. 돌려 물으면 게임은 놓칩니다. 노동청은 안 놓칩니다.
- 글자를 치다가 창 크기를 바꾸면 치던 글자가 화면에서 사라질 수 있습니다. Return을 누르면 입력은 그대로 들어갑니다.
- 90일 이야기는 판마다 질이 다릅니다. 같은 모델이 쓰는데도 그렇습니다.

## 라이선스

[MIT](LICENSE)

---

<sub>이 게임에 나오는 지원자, 회사, 이력서는 모두 지어낸 것입니다. 이력서는 특히 그렇습니다. 실제 인물이나 회사와 비슷하다면 우연이거나, 그 회사의 문제입니다.</sub>
