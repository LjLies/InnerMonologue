# G8: one request per note (2026-12-13)

Gemma 4 E2B, LiteRT-LM 0.20.1, CPU, greedy, on the desktop. `g8.py` sends each note to each
variant and appends the answers to `out.jsonl`; `analyse*.py` score them; `subset.json` is the
focused set of 83 notes (LjL's real notes from the phone logs in `real.json`, the instruction,
to-do and tidy cases, and 33 notes with several reminders or to-dos), with the expected number of
reminders; `items.json` the expected number of reminders and to-dos together, as 0, 1 or 2+.

The prompts (`prompts/`), each the tidy prompt (`tidy.txt`) plus:

| file | what's added | where |
|---|---|---|
| `actF.txt` | today's second request: TODO and REMIND lines, with the time as JSON | (its own request) |
| `m1.txt`, `m2.txt` | TODO and `REMIND: text` lines under ACTIONS (m2 with three examples) | after the note |
| `m0.txt`, `mN.txt` | `REMINDER: yes/no`, `REMINDERS: <how many>` | after the note |
| `b0.txt`, `bN.txt` | the same two | before the note |
| `bT.txt` | `REMINDERS:` counted by different times | before the note |
| `bA.txt`, `bI.txt` | `THINGS:`, `ITEMS:` (reminders and to-dos together) | before the note |
| `b2.txt` | `REMINDERS:` (by time) and `TODOS:`: **adopted** | before the note |
| `b3.txt` | the same and `ITEM:` (the one item's text) | before the note |

Findings are in docs/research.md §6.
