English | [한국어](README.ko.md)

# LGTM

```
 _         _____    _______    __   __
| |       |  ___|  |__   __|  |  |_|  |
| |       | |  _      | |     |       |
| |___    | |_| |     | |     |  | |  |
|_____|   |_____|     |_|     |__| |__|
```

> Every applicant is hardworking and passionate. They all grew revenue at their last job, too. According to them.

LGTM is an interview game you play in a terminal. You are the interviewer. There are three applicants and one opening. There are no answer choices: you type whatever you want to ask. Hire one, and 90 days later the company sends you a report. No returns.

A local LLM writes each applicant's resume and answers on the spot. Without a local LLM, 234 pre-written applicants come in instead. Either way, who is right for the job is decided before you start. Nobody tells you.

![Interview screen](docs/interview-en.png)

## Download

Get one from [Releases](https://github.com/kwanu01/LGTM/releases/latest).

| File | Runs on | Also needs |
| --- | --- | --- |
| `LGTM-1.1.0-windows.zip` | Windows (64-bit) | Nothing. Java is included |
| `LGTM-1.1.0-jar.zip` | Windows, Mac, Linux | Java 22 or later |

Play it right away and the pre-written applicants come in. Their lines were written in advance by the same model, so they sound convincing. They don't understand your question, though, only what kind of question it is. Ask something unexpected and you get a vague answer. People do that too.

To have applicants hear your actual question and answer it, connect a local LLM.

1. Install [Ollama](https://ollama.com).
2. Get the model with `ollama pull gemma4:12b`. It is about 8 GB, and a turn takes about a second on a 12 GB graphics card.

Programs that serve an OpenAI-compatible API, such as LM Studio, the llama.cpp server or Jan, also work. Load a model, start the server, and the game finds it. The better the model writes, the better the applicants talk. Applicants written by a weak model fail the checks and are replaced by applicants from the built-in tables.

## Run

**Windows**: unzip and double-click `LGTM.bat`. If Ollama is installed but not running, it starts Ollama and opens the game window. The program isn't signed, so a "Windows protected your PC" window may appear. Click "More info" and choose "Run anyway". That is as far as trusting something unverified goes here.

**Mac, Linux**: run it from the unzipped folder.

```sh
java -jar LGTM.jar
```

| Option | Meaning |
| --- | --- |
| `--offline` | Use the pre-written applicants even with a local LLM. For PCs where the model is slow |
| `--plain` | Print line by line instead of full screen |
| `--seed N` | Fix the applicant mix from the tables, without model generation |
| `--config path` | Settings file (default `lgtm.properties`) |

Press Ctrl+C to quit. Choose which LLM to use in `lgtm.properties`.

| Setting | Meaning |
| --- | --- |
| `llm.api` | `auto` (default, finds whatever is running), `ollama`, `openai`, `offline` |
| `ollama.model` | The Ollama model. Default `gemma4:12b` |
| `openai.url`, `openai.model` | Address and model of an OpenAI-compatible server. Leave them empty and the game tries the default addresses of LM Studio (1234), llama.cpp (8080) and Jan (1337) and uses the first model the server lists |
| `llm.timeout.ms` | How long to wait for a turn. Default 8 seconds. Past that, the applicant mumbles something short |

`auto` looks for Ollama (with the configured model) first, then an OpenAI-compatible server. If neither is there, the pre-written applicants come in. Environment variables of the same names (`LGTM_LLM_API`, `LGTM_MODEL`, `LGTM_OPENAI_URL`, `LGTM_OPENAI_MODEL` and so on) override the settings file.

## How to play

1. On the title screen, type `2` for English or `1` for Korean. The game remembers your choice in `lgtm.lang`. The first time, it follows your computer's language.
2. Press Enter to see the opening and the job posting. There are thirteen workplaces, from a 24-hour convenience store to a startup backend team.
3. Applicants A, B and C come in one at a time. Type your questions as sentences and press Return. You can ask each person up to six questions. Say "Thank you for your time" and they leave right away.
4. When you have seen all three, hire one.
5. The 90-day report arrives: the new hire's work record, what the other two are doing now, and a grade. The next page, the interview review, lists what you missed. In some detail.

The grade is based on whether you hired the right person for the job (65%) and whether they get through 90 days without trouble (35%).

![90-day report](docs/report-en.png)

## Loading screen tips

- Ask for numbers. An inflated resume goes vague in front of a number.
- When an answer starts with "our team", ask "and what did you do?"
- A quiet applicant may not have put everything on the resume.
- Don't ask about marriage, kids, age, where they're from, religion or health. In many countries those questions can be grounds for a discrimination claim. The applicants know. So does HR.
- Saying "we're like a family here" is fine. Asking whether they plan to start one isn't.
- Asking "Are you 18 or older?" is fine. It's a job requirement, not small talk.
- If you push someone until they break and then hire them, they remember it at work.

## What happens inside

Java holds the truth. The LLM only acts. Without an LLM, the game plays back a recorded performance.

| Who | Does what |
| --- | --- |
| Java | Each applicant's role (inflated resume, hidden fit, ordinary applicant), whether each claim is true, name, age and personality. Question classification, tension, the grade |
| LLM | Writes the resume and the hidden story to fit that frame, writes one line per question (`{"state","line"}`), writes the 90-day story |

The game calls Ollama at `/api/chat` and other servers at the OpenAI-compatible `/v1/chat/completions`. It writes the applicant files while the title screen is up (about 5 seconds each), then calls once per question and once after you hire. If an answer looks wrong, Java sends it back. Two wrong answers and an applicant from the built-in tables takes the seat. That is stricter than most HR departments.

The 234 pre-written applicants per language (13 workplaces, 6 per role) were made with the same game code. `tools/PackBuilder` writes the applicants and, using the game's own dialogue prompt, records an answer for each claim, each attitude and each common question. It also plays out the interview to write the 90-day story two ways (claims checked in the interview, or not). During a game Java judges as usual and picks the line that matches its directive. If the local LLM drops out mid-game, the next interview switches over to these.

Interview techniques and hiring law aren't trained into the model. A Java knowledge table (`InterviewKnowledge`) classifies each question and adds a line or two to the prompt. The Korean edition follows Korea's Fair Hiring Procedure Act. The English edition sets no country and flags five kinds of questions that can lead to discrimination in many places: marriage, children or pregnancy; age; origin or nationality; religion; and health, disability or looks.

## Build it yourself

```sh
sh build.sh            # Mac, Linux, Git Bash
java -jar LGTM.jar
```

On Windows, `LGTM.bat` builds `LGTM.jar` first if it isn't there. The pre-written applicants (`src/pack/applicants.json` for Korean, `src/pack/applicants.en.json` for English) go into the jar at build time. The Windows release that includes Java is made with `jpackage`.

```sh
jpackage --type app-image --name LGTM --input <folder with LGTM.jar> \
  --main-jar LGTM.jar --main-class Main --win-console \
  --add-modules java.base,java.net.http \
  --java-options --enable-native-access=ALL-UNNAMED
```

To make new pre-written applicants, keep Ollama running and run the tool below. With `gemma4:12b` on an RTX 5070 12 GB it takes about three hours per language. If it stops, run it again and it picks up where it left off.

```sh
javac --release 21 -encoding UTF-8 -sourcepath src -d /tmp/lgtm-tools tools/PackBuilder.java
java -cp /tmp/lgtm-tools PackBuilder --out pack-work-en --per 6 --lang en
cp pack-work-en/applicants.en.json src/pack/applicants.en.json
```

Leave out `--lang en` for Korean; the result is `applicants.json`.

Checks:

```sh
javac --release 21 -encoding UTF-8 -sourcepath src -d /tmp/lgtm-check tests/InterviewChecks.java
java -cp /tmp/lgtm-check InterviewChecks
```

The 76 checks run without an LLM. Where a model is needed, they stand up a fake Ollama and a fake OpenAI-compatible server on a temporary HTTP server.

## Structure

| Package | Handles |
| --- | --- |
| `model` | Immutable records such as applicant, resume, hidden truth and workplace, the applicant mix, and the game language `Lang` |
| `data` | The 13 workplaces, resume, personality and truth tables, interview knowledge (questions to avoid), 90-day events. English tables sit next to the Korean ones (`…En`) |
| `ai` | The `LlmClient` interface and implementations (`LocalLlmClient`, `PackLlmClient`, `StubLlmClient`), the Ollama and OpenAI-compatible APIs, local LLM discovery `LlmFinder`, pre-written applicants `Pack`, question classification, the tension model, prompts and reply checks |
| `core` | Game flow `GameEngine`, interview judging `InterviewSession`, grading `Selection`, settings `GameConfig` |
| `ui` | The `Screen` interface and implementations, the waiting screen, portraits |
| `io` | Input `ScannerInputSource`, Windows console setup, reports (`ReportRenderer` and two subclasses), interview review |

## Known issues

- Not yet tried in Mac or Linux terminals, or in Windows Terminal.
- OpenAI-compatible servers have only been tried through Ollama's `/v1` address and a fake server. LM Studio, llama.cpp and Jan haven't been checked yet.
- Pre-written applicants pick an answer by the kind of question (a resume claim, pay, hours, why they left, a question to avoid, and so on). A question outside the set can get an odd answer.
- Questions to avoid are caught by word lists. Ask around the edges and the game misses it. A lawyer wouldn't.
- If you resize the window while typing, the text you were typing may vanish from the screen. Press Return and the input still goes through.
- The 90-day story varies in quality from game to game, even from the same model.

## License

[MIT](LICENSE)

---

<sub>All applicants, companies and resumes in this game are made up. Especially the resumes. Any resemblance to real people or companies is a coincidence, or that company's problem.</sub>
