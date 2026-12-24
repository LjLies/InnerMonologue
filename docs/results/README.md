# Raw test results (2026-12-11)

The prompts, scripts and model outputs behind docs/research.md §2, §6 and §7, kept because the
cloud machine they ran on doesn't last. All runs: LiteRT-LM 0.20.1 Python package, x86 CPU,
greedy decoding (top-k 1, temperature 0), so they repeat. The maintained versions of the tests
are in `tools/` (`action_test.py`, `note_test.py`, `time_test.py`, `ask_test.py`); the scripts
here are the scratch versions the experiments used.

## time/ — working out reminder times (research.md §6)

40 phrases in English, Italian, German, French, Spanish; "now" is Thursday 2026-12-10 15:20.
Cases and the calculator's code: `tools/time_test.py`.

- `plain-and-calendar.log`: each model asked for YYYY-MM-DD HH:MM itself, without and with
  a calendar of the coming days (Qwen3 1.7B, Qwen2.5 1.5B, SmolLM3 3B, Ministral 3 3B, Qwen3 4B
  Instruct 2507 [its own chat template fails], Phi-4-mini).
- `tool.log`: the calculator tool (`--tool`) for every model; 0 means the model's chat template
  has no tools. `gemma-4-E2B-tool-v3.log`: Gemma 4 E2B with the final field descriptions (28/40).
- `gemma-4-E4B.log`: Gemma 4 E4B, alone / calendar / tool (33, 36, 38 of 40).
- `qwen3-4b-chatml.log`: Qwen3 4B Instruct with `tools/chatml.jinja`.
- `json.log`: the same fields asked for as a JSON answer (`--json`), for models without tools.
- `json-context.log`, `json_context.py`: what to give the app's second request (the note with or without the phrase; the script as last run, note only).
- `chain.log`, `chain-ljl.log` (`chain.py`, `chain_ljl.py`, `actions-said.txt`): both requests in a row, with the "when" in English (today) or copied as said.
- `run.py`, `forced.py`, `sanity.py`: earlier tool experiments (`when_is`, `remind_at` with
  minutes only); `sess.py`, `sess2.py`, `two.py`: prefix caching (Session prefill + clone: same
  answers 18/18, 0.86 s instead of 2.10 s).

## actions/ — the to-do and reminder prompt (research.md §6)

`p1.txt`…`p16.txt`: the prompt's versions in order (p6 was the first adopted; p12 is the one in
0.1.0-alpha1 plus the "?" line of p16). `out-*.txt`: what Gemma 4 E2B answered with each.
`cases.py`: 18 notes with 6 open to-dos; `cases2.py` / `c2/`: LjL's real notes ("same time
tomorrow"); `c3/`: other ways of saying a time. Notable: p7 (tidy wording) and p13-p15 (copy the
time as said) broke the book list; p9-p11 gave the model the date or time; p16 adds "?" for
unsure (never used by the model).

## notes/ — the tidy prompt: bullets and language (research.md §2)

`s0.txt` (the old prompt) … `s7.txt`: bullet-rule wordings; `s6.txt` was adopted (8 of 10).
`out*.txt`: the answers. `lang-base.txt`, `lang-named.txt`, `lang-it.txt`: Italian notes with
English categories, told "same language" / told the language / with the prompt in Italian
(`s6it.txt`).

## ask/ — asking notes questions (research.md §7)

The answer prompt's drafts and the script. `topic-2026-12-19.txt`: `tools/ask_topic_test.py`'s
output (topic questions, the search before and after, both prompts; research.md §7 "Questions about
which notes are about something"). `topic-5-notes-…`, `topic-10-notes-…`, `topic-rounds-…`
(2026-12-20): 5 notes, 10 notes, rounds of 5/10/20. `prompts/`: seven wordings of the topic
instruction (`c0`…`c6`) and their output. `range-before-2026-12-24.txt`, `range-2026-12-24.txt`:
`tools/ask_range_test.py` without and with the time range worked out by the app;
`range-two-readings-2026-12-24.txt`: how the last and the next Friday are told apart.
`empty-before-2026-12-24.txt`, `empty-2026-12-24.txt`: times with nothing due or written then, without and with a line saying
so (tried, then held out). `crowded-2026-12-24.txt`: a week with too many reminders to give (`tools/ask_crowded_test.py`).

## phone/ — shared Timings from the phones

- `timings-pixel7a-alpha3.txt`, `timings-oneplus8t.txt`, `timings-pixel7a-e4b.txt`: 2026-12-11.
- `timings-2026-12-12.txt`: LjL's log of 11–12 December (alpha5, method E), research.md §6
  "Phone log, 12 December".
- `replay-2026-12-12.txt`: that log's to-do requests replayed on the desktop, as sent, with an
  extra NONE example, and with the note before the open list.

## 2026-12-12, after the phone log (research.md §6, "After the log")

- `actions/no-list-*.log`: `tools/action_test.py` with the note alone (b, e: B's and E's
  instructions without DONE; b2, e2: plus "something already done is not a TODO", adopted) and,
  for comparison, the old instructions with the open list (old-b, old-e).
- `time/in-or-day.log` (`in_or_day.py`, `in-or-day-F.txt`): E's fields against F's ("in" or a
  day), 72 notes.
- `tidy/requests-1.log`, `requests-2.log` (`requests.py`, the two wordings): requests about the
  note inside the note. `tidy/addition.log` (`addition.py`, `addition.txt`): an addition to a
  finished note, as a separate request.

## codex-review/ — Codex's PRs on the wide battery (research.md §6, 2026-12-19)

Gemma 4 E2B, same setup. `out.jsonl`: ACTIONS prompts P0 (main), P1 (#51 reword), P2 (#35),
P3 on the 183 notes of `probes`, `trials46` and `older119` (`run.py`, `score.py`,
`report.py`). `tidy.jsonl`, `tidy_en_out.jsonl`: TIDY prompts T0 (main) and T1 (#49) on
`tidy_it.jsonl` (96 Italian notes) and `tidy_en.jsonl` (91 English) with English categories
(`tidy.py`). `mix.jsonl`: T1 and T2 (#60) with mixed English and Italian categories, prompt
names ending `-mix` (language named) or `-mixnl` (no language); `mixreport.py` counts titles
and notes in the wrong language with a rough word list, so a few Italian flags are wrong.

## suggest/ — suggestions when TIDY counted nothing, and looking again (research.md §6, 2026-12-20)

Gemma 4 E2B, same setup. `out1.jsonl`: TIDY with counts (`tidy|`) and the ordinary ACTIONS
request (`plain|`) on the 165 labelled notes of `multi-reminder-trials/cases.jsonl` and
`regression/cases.jsonl` plus `extra.jsonl` (`mk_extra.py`: appointments only mentioned, with the
suggested reminder in `sr`, and notes that should give nothing). `out2.jsonl`: the hints of
`hints.py` (S1–S4 on the notes counted 0 and 0, E0–E2 on those with fewer found than
counted). `runjobs.py` runs a job list, `stage.py 2` builds the second one from the first answers,
`report.py` scores them (`report.py s` or `e` prints each note); they import `score.py` from
`codex-review/` and expect everything in `/tmp/exp`. `timed.jsonl` and `out5.jsonl`: one
to-do with a time, with and without hint T1.
`multi.json` (several to-dos with times), `asr.json` (misheard words) with `out6.jsonl` (T1, T2 =
`hints_t2.txt`, and N1 = `actions_asr.txt` on all notes); `ci499/`: LjL's phone requests
(`jobs.jsonl`, phone answers in `phone.json`) replayed on the CPU (`cpu.jsonl`).

## glossary/ — names the recogniser mishears (research.md §1, "Names the recogniser mishears", 2026-12-22)

Scratch scripts with paths as they ran. `tts.py` speaks 17 sentences (Piper voices: 2 American, 4
accented, 1 Italian; 82 clips), `asr.py` transcribes them with Parakeet v3 with and without hint words, `long.py` the same
joined into 30–46 s clips. `parakeet.jsonl`, `parakeet-long.txt`: what came out, per strength.
`cases.json`: 10 notes with misheard names (7 from LjL's log) and 10 with ordinary words that sound like
one. `mkjobs.py`, `mk2.py`, `mk3.py` make Gemma's requests (run with `suggest/runjobs.py`);
`gemma-cases.jsonl` keys: A no glossary, B glossary in the tidy request, C the same with a rule, D the
request of its own (`pairs.txt`), E with examples (`pairsex.txt`), F also with what each name is.
`gemma-verify.jsonl`: the second look at F's corrections (`verify.txt`). `gemma-synthetic.jsonl`:
E on Parakeet's own output. `score.py`, `score_s.py`: the counts.
