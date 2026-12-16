# Interim full-battery checkpoint

This snapshot covers only notes with a saved reply from every prompt. The cloud workers are continuing from their checkpoints. The partial sample includes previously saved replies, including the original 46 notes. This snapshot precedes normalization of equivalent day and clock strings in the field-pairing replay.

Frozen inputs: 2063. Complete across all prompts: 734.

| Route | Gemma replies |
| --- | --- |
| `json` | 900 |
| `phrase` | 846 |
| `phrase-join` | 790 |
| `phrase-label` | 790 |
| `ids-clean` | 790 |
| `json-spoken` | 734 |

## App notes with expected actions and times

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill | Wrong review prefill | Blank review | Correct to-dos | Missed to-dos | Extra to-dos |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 114 | 91 | 7 | 6 | 2 | 2 | 9 | 0 | 0 | 2 | 2 | 47 | 13 | 10 |
| `json-field-merge` | 114 | 89 | 8 | 6 | 2 | 3 | 9 | 0 | 0 | 3 | 2 | 47 | 13 | 10 |
| `phrase-pieces` | 114 | 93 | 3 | 3 | 3 | 5 | 7 | 3 | 0 | 0 | 8 | 49 | 11 | 11 |
| `phrase-open` | 114 | 98 | 3 | 5 | 3 | 0 | 7 | 1 | 0 | 0 | 3 | 49 | 11 | 11 |
| `phrase-join-pieces` | 114 | 92 | 4 | 3 | 4 | 5 | 6 | 1 | 0 | 0 | 9 | 51 | 9 | 11 |
| `phrase-join-open` | 114 | 97 | 4 | 4 | 4 | 0 | 6 | 0 | 0 | 0 | 4 | 51 | 9 | 11 |
| `phrase-label-pieces` | 114 | 90 | 5 | 3 | 4 | 7 | 5 | 1 | 0 | 0 | 11 | 52 | 8 | 11 |
| `phrase-label-open` | 114 | 95 | 6 | 3 | 4 | 1 | 5 | 1 | 0 | 0 | 5 | 52 | 8 | 11 |
| `ids-clean` | 114 | 92 | 5 | 4 | 3 | 4 | 7 | 0 | 0 | 0 | 7 | 47 | 13 | 11 |
| `json-spoken-open` | 114 | 77 | 8 | 6 | 1 | 3 | 22 | 0 | 1 | 3 | 0 | 44 | 16 | 6 |
| `json-spoken-field-merge` | 114 | 79 | 5 | 6 | 1 | 4 | 22 | 0 | 1 | 4 | 0 | 44 | 16 | 6 |

## App notes outside the original 46

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill | Wrong review prefill | Blank review | Correct to-dos | Missed to-dos | Extra to-dos |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 68 | 31 | 0 | 4 | 0 | 1 | 5 | 0 | 0 | 1 | 0 | 36 | 12 | 10 |
| `json-field-merge` | 68 | 29 | 1 | 4 | 0 | 2 | 5 | 0 | 0 | 2 | 0 | 36 | 12 | 10 |
| `phrase-pieces` | 68 | 30 | 1 | 3 | 0 | 1 | 5 | 2 | 0 | 0 | 1 | 37 | 11 | 11 |
| `phrase-open` | 68 | 31 | 1 | 4 | 0 | 0 | 5 | 1 | 0 | 0 | 0 | 37 | 11 | 11 |
| `phrase-join-pieces` | 68 | 30 | 2 | 3 | 0 | 0 | 5 | 1 | 0 | 0 | 0 | 39 | 9 | 11 |
| `phrase-join-open` | 68 | 30 | 2 | 4 | 0 | 0 | 5 | 0 | 0 | 0 | 0 | 39 | 9 | 11 |
| `phrase-label-pieces` | 68 | 30 | 1 | 3 | 0 | 2 | 4 | 1 | 0 | 0 | 2 | 40 | 8 | 11 |
| `phrase-label-open` | 68 | 31 | 1 | 3 | 0 | 1 | 4 | 1 | 0 | 0 | 1 | 40 | 8 | 11 |
| `ids-clean` | 68 | 31 | 1 | 3 | 0 | 0 | 5 | 0 | 0 | 0 | 0 | 35 | 13 | 11 |
| `json-spoken-open` | 68 | 22 | 3 | 5 | 0 | 0 | 12 | 0 | 0 | 0 | 0 | 33 | 15 | 6 |
| `json-spoken-field-merge` | 68 | 22 | 2 | 5 | 0 | 1 | 12 | 0 | 0 | 1 | 0 | 33 | 15 | 6 |

## App notes with expected actions, excluding ambiguous time wording

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill | Wrong review prefill | Blank review | Correct to-dos | Missed to-dos | Extra to-dos |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 101 | 76 | 5 | 6 | 2 | 0 | 7 | 0 | 0 | 0 | 2 | 46 | 13 | 10 |
| `json-field-merge` | 101 | 75 | 6 | 6 | 2 | 0 | 7 | 0 | 0 | 0 | 2 | 46 | 13 | 10 |
| `phrase-pieces` | 101 | 76 | 2 | 3 | 3 | 4 | 5 | 3 | 0 | 0 | 7 | 48 | 11 | 11 |
| `phrase-open` | 101 | 80 | 2 | 5 | 3 | 0 | 5 | 1 | 0 | 0 | 3 | 48 | 11 | 11 |
| `phrase-join-pieces` | 101 | 75 | 3 | 3 | 4 | 4 | 4 | 1 | 0 | 0 | 8 | 50 | 9 | 11 |
| `phrase-join-open` | 101 | 79 | 3 | 4 | 4 | 0 | 4 | 0 | 0 | 0 | 4 | 50 | 9 | 11 |
| `phrase-label-pieces` | 101 | 73 | 4 | 3 | 4 | 6 | 3 | 1 | 0 | 0 | 10 | 51 | 8 | 11 |
| `phrase-label-open` | 101 | 77 | 5 | 3 | 4 | 1 | 3 | 1 | 0 | 0 | 5 | 51 | 8 | 11 |
| `ids-clean` | 101 | 74 | 4 | 4 | 3 | 4 | 5 | 0 | 0 | 0 | 7 | 46 | 13 | 11 |
| `json-spoken-open` | 101 | 63 | 6 | 6 | 1 | 3 | 17 | 0 | 1 | 3 | 0 | 43 | 16 | 5 |
| `json-spoken-field-merge` | 101 | 65 | 4 | 6 | 1 | 3 | 17 | 0 | 1 | 3 | 0 | 43 | 16 | 5 |

## App notes with multiple expected reminders

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill | Wrong review prefill | Blank review |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 42 | 68 | 7 | 6 | 0 | 2 | 8 | 0 | 0 | 2 | 0 |
| `json-field-merge` | 42 | 68 | 7 | 6 | 0 | 2 | 8 | 0 | 0 | 2 | 0 |
| `phrase-pieces` | 42 | 70 | 3 | 3 | 1 | 5 | 6 | 2 | 0 | 0 | 6 |
| `phrase-open` | 42 | 75 | 3 | 5 | 1 | 0 | 6 | 0 | 0 | 0 | 1 |
| `phrase-join-pieces` | 42 | 69 | 4 | 3 | 2 | 5 | 5 | 1 | 0 | 0 | 7 |
| `phrase-join-open` | 42 | 74 | 4 | 4 | 2 | 0 | 5 | 0 | 0 | 0 | 2 |
| `phrase-label-pieces` | 42 | 67 | 5 | 3 | 2 | 7 | 4 | 0 | 0 | 0 | 9 |
| `phrase-label-open` | 42 | 72 | 6 | 3 | 2 | 1 | 4 | 0 | 0 | 0 | 3 |
| `ids-clean` | 42 | 69 | 5 | 4 | 1 | 4 | 6 | 0 | 0 | 0 | 5 |
| `json-spoken-open` | 42 | 61 | 8 | 4 | 1 | 3 | 12 | 0 | 1 | 3 | 0 |
| `json-spoken-field-merge` | 42 | 64 | 4 | 4 | 1 | 4 | 12 | 0 | 1 | 4 | 0 |

## Paired uncertainty on labelled app notes

Resampling keeps every reminder from one note together. These intervals describe this benchmark. Related fixtures and a selected corpus limit generalization to real users.

| Route | Paired notes | Additional wrong or extra alarms | 95% resampling interval |
| --- | --- | --- | --- |
| `json-field-merge` | 114 | 1 | 0 to 3 |
| `phrase-pieces` | 114 | -7 | -13 to -2 |
| `phrase-open` | 114 | -5 | -10 to 0 |
| `phrase-join-pieces` | 114 | -6 | -13 to 0 |
| `phrase-join-open` | 114 | -5 | -12 to 1 |
| `phrase-label-pieces` | 114 | -5 | -12 to 3 |
| `phrase-label-open` | 114 | -4 | -11 to 4 |
| `ids-clean` | 114 | -4 | -10 to 2 |
| `json-spoken-open` | 114 | 1 | -5 to 8 |
| `json-spoken-field-merge` | 114 | -2 | -8 to 3 |

## Paired uncertainty outside the original 46

| Route | Paired notes | Additional wrong or extra alarms | 95% resampling interval |
| --- | --- | --- | --- |
| `json-field-merge` | 68 | 1 | 0 to 3 |
| `phrase-pieces` | 68 | 0 | -3 to 3 |
| `phrase-open` | 68 | 1 | 0 to 3 |
| `phrase-join-pieces` | 68 | 1 | -2 to 5 |
| `phrase-join-open` | 68 | 2 | 0 to 5 |
| `phrase-label-pieces` | 68 | 0 | -3 to 3 |
| `phrase-label-open` | 68 | 0 | -3 to 3 |
| `ids-clean` | 68 | 0 | -3 to 3 |
| `json-spoken-open` | 68 | 4 | 1 to 8 |
| `json-spoken-field-merge` | 68 | 3 | 0 to 7 |

## Effect of field merging on the same Gemma replies

| Route | Reminder times or review decisions changed | Correct alarms lost | Correct alarms gained | Armed alarms moved into review |
| --- | --- | --- | --- | --- |
| `json-field-merge` | 2 | 2 | 0 | 1 |
| `json-spoken-field-merge` | 6 | 2 | 4 | 1 |

## InTime note fixtures with one explicit reminder request and reference readings

Counts show whether the expected time appeared. These fixtures have no expected action labels.

| Route | Notes | Reference time present | Other armed times | No alarm |
| --- | --- | --- | --- | --- |
| `json` | 33 | 25 | 0 | 8 |
| `json-field-merge` | 33 | 21 | 2 | 10 |
| `phrase-pieces` | 33 | 25 | 0 | 8 |
| `phrase-open` | 33 | 25 | 0 | 8 |
| `phrase-join-pieces` | 33 | 25 | 0 | 8 |
| `phrase-join-open` | 33 | 25 | 0 | 8 |
| `phrase-label-pieces` | 33 | 25 | 0 | 8 |
| `phrase-label-open` | 33 | 25 | 0 | 8 |
| `ids-clean` | 33 | 25 | 1 | 8 |
| `json-spoken-open` | 33 | 20 | 0 | 13 |
| `json-spoken-field-merge` | 33 | 18 | 0 | 15 |

## Additional app timing notes at their historical recording clock

These notes have reference times only. The replay uses the original clock and excludes any note whose model input would change for any prompt, including its list of candidate IDs.

| Route | Notes | Reference time present | Other armed times | No alarm |
| --- | --- | --- | --- | --- |
| `json` | 119 | 114 | 0 | 5 |
| `json-field-merge` | 119 | 112 | 0 | 7 |
| `phrase-pieces` | 119 | 114 | 0 | 5 |
| `phrase-open` | 119 | 114 | 0 | 5 |
| `phrase-join-pieces` | 119 | 114 | 0 | 5 |
| `phrase-join-open` | 119 | 114 | 0 | 5 |
| `phrase-label-pieces` | 119 | 114 | 0 | 5 |
| `phrase-label-open` | 119 | 114 | 0 | 5 |
| `ids-clean` | 119 | 114 | 0 | 5 |
| `json-spoken-open` | 119 | 79 | 0 | 40 |
| `json-spoken-field-merge` | 119 | 78 | 0 | 41 |

## All completed notes

Raw counts describe output volume and field changes. Unlabelled notes do not contribute to accuracy.

| Route | Notes | To-dos | Armed reminders | Review reminders | Merged | Fields added | Times changed from InTime |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 734 | 245 | 346 | 56 | 0 | 0 | 0 |
| `json-field-merge` | 734 | 245 | 339 | 63 | 329 | 103 | 23 |
| `phrase-pieces` | 734 | 238 | 342 | 60 | 0 | 0 | 0 |
| `phrase-open` | 734 | 238 | 349 | 53 | 0 | 0 | 0 |
| `phrase-join-pieces` | 734 | 232 | 344 | 57 | 0 | 0 | 0 |
| `phrase-join-open` | 734 | 232 | 351 | 50 | 0 | 0 | 0 |
| `phrase-label-pieces` | 734 | 239 | 345 | 61 | 0 | 0 | 0 |
| `phrase-label-open` | 734 | 239 | 353 | 53 | 0 | 0 | 0 |
| `ids-clean` | 734 | 242 | 347 | 58 | 0 | 0 | 0 |
| `json-spoken-open` | 734 | 223 | 252 | 18 | 0 | 0 | 0 |
| `json-spoken-field-merge` | 734 | 223 | 246 | 24 | 263 | 91 | 19 |

## Fields filled from Gemma

A reminder can count under more than one field when several missing fields are filled together.

| Route | Day added | Day changed time | Day changed time and needs review | Clock added | Clock changed time | Clock changed time and needs review | Part of day added | Part of day changed time | Part of day changed time and needs review |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json-field-merge` | 0 | 0 | 0 | 19 | 4 | 2 | 85 | 20 | 8 |
| `json-spoken-field-merge` | 2 | 1 | 0 | 17 | 4 | 2 | 73 | 15 | 4 |
