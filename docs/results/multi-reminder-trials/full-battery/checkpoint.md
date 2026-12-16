# Interim full-battery checkpoint

This snapshot covers only notes with a saved reply from every prompt. The cloud workers are continuing from their checkpoints. The partial sample includes previously saved replies, including the original 46 notes.

Frozen inputs: 2063. Complete across all prompts: 608.

| Route | Gemma replies |
| --- | --- |
| `json` | 790 |
| `phrase` | 790 |
| `phrase-join` | 774 |
| `phrase-label` | 725 |
| `ids-clean` | 678 |
| `json-spoken` | 608 |

## App notes with expected actions and times

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill | Wrong review prefill | Blank review | Correct to-dos | Missed to-dos | Extra to-dos |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 98 | 83 | 7 | 5 | 2 | 2 | 8 | 0 | 0 | 2 | 2 | 42 | 9 | 2 |
| `json-field-merge` | 98 | 81 | 8 | 5 | 2 | 3 | 8 | 0 | 0 | 3 | 2 | 42 | 9 | 2 |
| `phrase-pieces` | 98 | 85 | 3 | 2 | 3 | 5 | 6 | 2 | 0 | 0 | 8 | 44 | 7 | 3 |
| `phrase-open` | 98 | 90 | 3 | 4 | 3 | 0 | 6 | 0 | 0 | 0 | 3 | 44 | 7 | 3 |
| `phrase-join-pieces` | 98 | 84 | 4 | 2 | 4 | 5 | 5 | 1 | 0 | 0 | 9 | 45 | 6 | 3 |
| `phrase-join-open` | 98 | 89 | 4 | 3 | 4 | 0 | 5 | 0 | 0 | 0 | 4 | 45 | 6 | 3 |
| `phrase-label-pieces` | 98 | 82 | 5 | 2 | 4 | 7 | 4 | 0 | 0 | 0 | 11 | 47 | 4 | 3 |
| `phrase-label-open` | 98 | 87 | 6 | 2 | 4 | 1 | 4 | 0 | 0 | 0 | 5 | 47 | 4 | 3 |
| `ids-clean` | 98 | 84 | 5 | 3 | 3 | 4 | 6 | 0 | 0 | 0 | 7 | 41 | 10 | 3 |
| `json-spoken-open` | 98 | 71 | 8 | 5 | 1 | 3 | 19 | 0 | 1 | 3 | 0 | 39 | 12 | 2 |
| `json-spoken-field-merge` | 98 | 73 | 5 | 5 | 1 | 4 | 19 | 0 | 1 | 4 | 0 | 39 | 12 | 2 |

## App notes outside the original 46

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill | Wrong review prefill | Blank review | Correct to-dos | Missed to-dos | Extra to-dos |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 52 | 23 | 0 | 3 | 0 | 1 | 4 | 0 | 0 | 1 | 0 | 31 | 8 | 2 |
| `json-field-merge` | 52 | 21 | 1 | 3 | 0 | 2 | 4 | 0 | 0 | 2 | 0 | 31 | 8 | 2 |
| `phrase-pieces` | 52 | 22 | 1 | 2 | 0 | 1 | 4 | 1 | 0 | 0 | 1 | 32 | 7 | 3 |
| `phrase-open` | 52 | 23 | 1 | 3 | 0 | 0 | 4 | 0 | 0 | 0 | 0 | 32 | 7 | 3 |
| `phrase-join-pieces` | 52 | 22 | 2 | 2 | 0 | 0 | 4 | 1 | 0 | 0 | 0 | 33 | 6 | 3 |
| `phrase-join-open` | 52 | 22 | 2 | 3 | 0 | 0 | 4 | 0 | 0 | 0 | 0 | 33 | 6 | 3 |
| `phrase-label-pieces` | 52 | 22 | 1 | 2 | 0 | 2 | 3 | 0 | 0 | 0 | 2 | 35 | 4 | 3 |
| `phrase-label-open` | 52 | 23 | 1 | 2 | 0 | 1 | 3 | 0 | 0 | 0 | 1 | 35 | 4 | 3 |
| `ids-clean` | 52 | 23 | 1 | 2 | 0 | 0 | 4 | 0 | 0 | 0 | 0 | 29 | 10 | 3 |
| `json-spoken-open` | 52 | 16 | 3 | 4 | 0 | 0 | 9 | 0 | 0 | 0 | 0 | 28 | 11 | 2 |
| `json-spoken-field-merge` | 52 | 16 | 2 | 4 | 0 | 1 | 9 | 0 | 0 | 1 | 0 | 28 | 11 | 2 |

## App notes with expected actions, excluding ambiguous time wording

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill | Wrong review prefill | Blank review | Correct to-dos | Missed to-dos | Extra to-dos |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 86 | 70 | 5 | 5 | 2 | 0 | 6 | 0 | 0 | 0 | 2 | 41 | 9 | 2 |
| `json-field-merge` | 86 | 69 | 6 | 5 | 2 | 0 | 6 | 0 | 0 | 0 | 2 | 41 | 9 | 2 |
| `phrase-pieces` | 86 | 70 | 2 | 2 | 3 | 4 | 4 | 2 | 0 | 0 | 7 | 43 | 7 | 3 |
| `phrase-open` | 86 | 74 | 2 | 4 | 3 | 0 | 4 | 0 | 0 | 0 | 3 | 43 | 7 | 3 |
| `phrase-join-pieces` | 86 | 69 | 3 | 2 | 4 | 4 | 3 | 1 | 0 | 0 | 8 | 44 | 6 | 3 |
| `phrase-join-open` | 86 | 73 | 3 | 3 | 4 | 0 | 3 | 0 | 0 | 0 | 4 | 44 | 6 | 3 |
| `phrase-label-pieces` | 86 | 67 | 4 | 2 | 4 | 6 | 2 | 0 | 0 | 0 | 10 | 46 | 4 | 3 |
| `phrase-label-open` | 86 | 71 | 5 | 2 | 4 | 1 | 2 | 0 | 0 | 0 | 5 | 46 | 4 | 3 |
| `ids-clean` | 86 | 68 | 4 | 3 | 3 | 4 | 4 | 0 | 0 | 0 | 7 | 40 | 10 | 3 |
| `json-spoken-open` | 86 | 57 | 6 | 5 | 1 | 3 | 16 | 0 | 1 | 3 | 0 | 38 | 12 | 1 |
| `json-spoken-field-merge` | 86 | 59 | 4 | 5 | 1 | 3 | 16 | 0 | 1 | 3 | 0 | 38 | 12 | 1 |

## App notes with multiple expected reminders

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill | Wrong review prefill | Blank review |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 39 | 63 | 7 | 5 | 0 | 2 | 7 | 0 | 0 | 2 | 0 |
| `json-field-merge` | 39 | 63 | 7 | 5 | 0 | 2 | 7 | 0 | 0 | 2 | 0 |
| `phrase-pieces` | 39 | 65 | 3 | 2 | 1 | 5 | 5 | 2 | 0 | 0 | 6 |
| `phrase-open` | 39 | 70 | 3 | 4 | 1 | 0 | 5 | 0 | 0 | 0 | 1 |
| `phrase-join-pieces` | 39 | 64 | 4 | 2 | 2 | 5 | 4 | 1 | 0 | 0 | 7 |
| `phrase-join-open` | 39 | 69 | 4 | 3 | 2 | 0 | 4 | 0 | 0 | 0 | 2 |
| `phrase-label-pieces` | 39 | 62 | 5 | 2 | 2 | 7 | 3 | 0 | 0 | 0 | 9 |
| `phrase-label-open` | 39 | 67 | 6 | 2 | 2 | 1 | 3 | 0 | 0 | 0 | 3 |
| `ids-clean` | 39 | 64 | 5 | 3 | 1 | 4 | 5 | 0 | 0 | 0 | 5 |
| `json-spoken-open` | 39 | 58 | 8 | 3 | 1 | 3 | 9 | 0 | 1 | 3 | 0 |
| `json-spoken-field-merge` | 39 | 61 | 4 | 3 | 1 | 4 | 9 | 0 | 1 | 4 | 0 |

## Paired uncertainty on labelled app notes

Resampling keeps every reminder from one note together. These intervals describe this benchmark. Related fixtures and a selected corpus limit generalization to real users.

| Route | Paired notes | Additional wrong or extra alarms | 95% resampling interval |
| --- | --- | --- | --- |
| `json-field-merge` | 98 | 1 | 0 to 3 |
| `phrase-pieces` | 98 | -7 | -13 to -2 |
| `phrase-open` | 98 | -5 | -10 to 0 |
| `phrase-join-pieces` | 98 | -6 | -13 to 1 |
| `phrase-join-open` | 98 | -5 | -11 to 1 |
| `phrase-label-pieces` | 98 | -5 | -12 to 3 |
| `phrase-label-open` | 98 | -4 | -11 to 3 |
| `ids-clean` | 98 | -4 | -10 to 2 |
| `json-spoken-open` | 98 | 1 | -6 to 8 |
| `json-spoken-field-merge` | 98 | -2 | -8 to 4 |

## Paired uncertainty outside the original 46

| Route | Paired notes | Additional wrong or extra alarms | 95% resampling interval |
| --- | --- | --- | --- |
| `json-field-merge` | 52 | 1 | 0 to 3 |
| `phrase-pieces` | 52 | 0 | -3 to 3 |
| `phrase-open` | 52 | 1 | 0 to 3 |
| `phrase-join-pieces` | 52 | 1 | -2 to 4 |
| `phrase-join-open` | 52 | 2 | 0 to 5 |
| `phrase-label-pieces` | 52 | 0 | -3 to 3 |
| `phrase-label-open` | 52 | 0 | -3 to 3 |
| `ids-clean` | 52 | 0 | -3 to 3 |
| `json-spoken-open` | 52 | 4 | 1 to 8 |
| `json-spoken-field-merge` | 52 | 3 | 0 to 7 |

## Effect of field merging on the same Gemma replies

| Route | Reminder times or review decisions changed | Correct alarms lost | Correct alarms gained | Armed alarms moved into review |
| --- | --- | --- | --- | --- |
| `json-field-merge` | 2 | 2 | 0 | 1 |
| `json-spoken-field-merge` | 6 | 2 | 4 | 1 |

## InTime note fixtures with one explicit reminder request and reference readings

Counts show whether the expected time appeared. These fixtures have no expected action labels.

| Route | Notes | Reference time present | Other armed times | No alarm |
| --- | --- | --- | --- | --- |
| `json` | 27 | 19 | 0 | 8 |
| `json-field-merge` | 27 | 15 | 2 | 10 |
| `phrase-pieces` | 27 | 19 | 0 | 8 |
| `phrase-open` | 27 | 19 | 0 | 8 |
| `phrase-join-pieces` | 27 | 19 | 0 | 8 |
| `phrase-join-open` | 27 | 19 | 0 | 8 |
| `phrase-label-pieces` | 27 | 19 | 0 | 8 |
| `phrase-label-open` | 27 | 19 | 0 | 8 |
| `ids-clean` | 27 | 19 | 1 | 8 |
| `json-spoken-open` | 27 | 15 | 0 | 12 |
| `json-spoken-field-merge` | 27 | 13 | 0 | 14 |

## Additional app timing notes at their historical recording clock

These notes have reference times only. The replay uses the original clock and excludes any note whose model input would change for any prompt, including its list of candidate IDs.

| Route | Notes | Reference time present | Other armed times | No alarm |
| --- | --- | --- | --- | --- |
| `json` | 101 | 96 | 0 | 5 |
| `json-field-merge` | 101 | 95 | 0 | 6 |
| `phrase-pieces` | 101 | 96 | 0 | 5 |
| `phrase-open` | 101 | 96 | 0 | 5 |
| `phrase-join-pieces` | 101 | 96 | 0 | 5 |
| `phrase-join-open` | 101 | 96 | 0 | 5 |
| `phrase-label-pieces` | 101 | 96 | 0 | 5 |
| `phrase-label-open` | 101 | 96 | 0 | 5 |
| `ids-clean` | 101 | 96 | 0 | 5 |
| `json-spoken-open` | 101 | 67 | 0 | 34 |
| `json-spoken-field-merge` | 101 | 67 | 0 | 34 |

## All completed notes

Raw counts describe output volume and field changes. Unlabelled notes do not contribute to accuracy.

| Route | Notes | To-dos | Armed reminders | Review reminders | Merged | Fields added | Times changed from InTime |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 608 | 209 | 296 | 46 | 0 | 0 | 0 |
| `json-field-merge` | 608 | 209 | 291 | 51 | 279 | 87 | 21 |
| `phrase-pieces` | 608 | 203 | 292 | 49 | 0 | 0 | 0 |
| `phrase-open` | 608 | 203 | 299 | 42 | 0 | 0 | 0 |
| `phrase-join-pieces` | 608 | 197 | 294 | 47 | 0 | 0 | 0 |
| `phrase-join-open` | 608 | 197 | 300 | 41 | 0 | 0 | 0 |
| `phrase-label-pieces` | 608 | 202 | 294 | 50 | 0 | 0 | 0 |
| `phrase-label-open` | 608 | 202 | 301 | 43 | 0 | 0 | 0 |
| `ids-clean` | 608 | 204 | 297 | 48 | 0 | 0 | 0 |
| `json-spoken-open` | 608 | 193 | 218 | 17 | 0 | 0 | 0 |
| `json-spoken-field-merge` | 608 | 193 | 213 | 22 | 228 | 82 | 18 |

## Fields filled from Gemma

A reminder can count under more than one field when several missing fields are filled together.

| Route | Day added | Day changed time | Day changed time and needs review | Clock added | Clock changed time | Clock changed time and needs review | Part of day added | Part of day changed time | Part of day changed time and needs review |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json-field-merge` | 0 | 0 | 0 | 15 | 3 | 1 | 73 | 19 | 7 |
| `json-spoken-field-merge` | 2 | 1 | 0 | 15 | 4 | 2 | 66 | 14 | 3 |
