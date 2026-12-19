# Note categorization and tag trials

These are the source transcripts, full model replies, prompt settings, and retrieval results
behind the [topic-first category proposal](https://github.com/LjLies/InnerMonologue/pull/41).
The transcripts come from the repository's [lists](../lists/new68/cases.py),
[timing](../time/battery/battery.py), and [G8](../g8/README.md) batteries, plus short invented
notes for the project probe and one four-subject challenge. The data below contains **314
recorded Gemma writer responses**, including controls and reruns of the same transcripts.

## Writer responses

Each JSONL line is one run. The `note` field contains the transcript, and `answer` contains
the complete reply, including the rewritten note. Expected topics are fixed scoring labels.
A comma separates distinct subjects and a slash separates acceptable alternatives.
“Technology” in the scoring labels corresponds to “Technical Discussion” in the category list.

| Data | Runs | Prompt and case settings |
|---|---:|---|
| [Main comparison](raw.jsonl) | 132 | [Main setup](setup.json) |
| [Two-subject extension](mixed.jsonl) | 16 | `topic` and `multi` in the main setup, using the seeded category list |
| [Single-topic sparse control](sparse-topic.jsonl) | 8 | `topic` in the main setup, using the sparse category list |
| [Reusable tags](tag-inventory.jsonl) | 14 | [Tag inventory setup](tag-inventory-setup.json) |
| [Automatic category count](followup/size.jsonl) | 70 | [Count setup](followup/size-setup.json) |
| [Three- and four-subject challenge](followup/size-extra.jsonl) | 8 | Same count prompts and seeded category list |
| [Localized starter topics, projects, and production prompt](followup/organization.jsonl) | 66 | [Probe prompts](followup/organization-setup.json) and [production prompt](followup/production-setup.json) |

For the comparison and category-count runs, the request was `Existing categories: <inventory>`
followed by a blank line, then `Voice note, in <language>:` and the transcript on the next line.
The organization records retain the exact request in `sent`. The latter file includes 38 runs
of the proposed production prompt. Those requests were also checked against the compiled app.

These runs used Gemma 4 E2B on CPU with LiteRT-LM 0.20.1, a 4,096-token context, greedy
sampling, and a 1,024-token output limit. The writer model SHA-256 is
`181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c`.
Per-run times are Cloud observations from mixed workloads.

## Retrieval and scores

- [Exact SQLite FTS4 replay](search.json) compares 30 queries with and without the stock
  generated tags and includes replays with the alternative category prompts.
- [Hybrid retrieval replay](hybrid.json) compares the baseline notes with and without
  tags on the same queries and ten longer questions. It uses the app's initial retrieval
  order. Query expansion and answer generation are outside this replay.
- [Follow-up scores](followup/scores.json) summarize category counts, starter topics,
  exact project matching, and production-prompt results.

From this directory, `python3 metrics.py` and `python3 followup/score.py` score the recorded
answers, and `python3 search_replay.py` rebuilds the exact keyword results. These commands
need no model. The latter two rewrite their JSON results. To replay hybrid retrieval, place
`embeddinggemma-2-text-270m.litertlm` in this directory and run `python3 hybrid.py` with
LiteRT-LM 0.20.1. The embedding model SHA-256 is
`2d079ee2f6f066b1f368e8d7c819f55214eaef1d0513b312321901f30ab286fb`.
