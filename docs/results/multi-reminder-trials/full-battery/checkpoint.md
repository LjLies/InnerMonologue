# Interim full-battery checkpoint

This snapshot covers only notes with a saved reply from every prompt. The cloud workers are continuing from their checkpoints. The partial sample includes previously saved replies, including the original 46 notes.

Frozen inputs: 2063. Complete across all prompts: 978.

| Route | Gemma replies |
| --- | --- |
| `json` | 1104 |
| `phrase` | 1059 |
| `phrase-join` | 1034 |
| `phrase-label` | 1012 |
| `ids-clean` | 1012 |
| `json-spoken` | 978 |

## App notes with expected actions and times

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill | Wrong review prefill | Blank review | Correct to-dos | Missed to-dos | Extra to-dos |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 139 | 113 | 8 | 9 | 2 | 4 | 12 | 0 | 0 | 4 | 2 | 51 | 16 | 17 |
| `json-field-merge` | 139 | 110 | 9 | 9 | 2 | 6 | 12 | 0 | 0 | 6 | 2 | 51 | 16 | 17 |
| `phrase-pieces` | 139 | 112 | 5 | 9 | 3 | 6 | 13 | 3 | 0 | 0 | 9 | 53 | 14 | 18 |
| `phrase-open` | 139 | 118 | 5 | 11 | 3 | 0 | 13 | 1 | 0 | 0 | 3 | 53 | 14 | 18 |
| `phrase-join-pieces` | 139 | 113 | 6 | 7 | 4 | 6 | 10 | 1 | 0 | 0 | 10 | 56 | 11 | 18 |
| `phrase-join-open` | 139 | 119 | 6 | 8 | 4 | 0 | 10 | 0 | 0 | 0 | 4 | 56 | 11 | 18 |
| `phrase-label-pieces` | 139 | 111 | 8 | 6 | 4 | 8 | 8 | 1 | 0 | 0 | 12 | 57 | 10 | 17 |
| `phrase-label-open` | 139 | 117 | 9 | 6 | 4 | 1 | 8 | 1 | 0 | 0 | 5 | 57 | 10 | 17 |
| `ids-clean` | 139 | 112 | 6 | 9 | 3 | 6 | 12 | 0 | 0 | 2 | 7 | 52 | 15 | 17 |
| `json-spoken-open` | 139 | 94 | 11 | 8 | 1 | 3 | 30 | 0 | 1 | 3 | 0 | 48 | 19 | 13 |
| `json-spoken-field-merge` | 139 | 97 | 7 | 8 | 1 | 4 | 30 | 0 | 1 | 4 | 0 | 48 | 19 | 13 |

## App notes outside the original 46

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill | Wrong review prefill | Blank review | Correct to-dos | Missed to-dos | Extra to-dos |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 93 | 53 | 1 | 7 | 0 | 3 | 8 | 0 | 0 | 3 | 0 | 40 | 15 | 17 |
| `json-field-merge` | 93 | 50 | 2 | 7 | 0 | 5 | 8 | 0 | 0 | 5 | 0 | 40 | 15 | 17 |
| `phrase-pieces` | 93 | 49 | 3 | 9 | 0 | 2 | 11 | 2 | 0 | 0 | 2 | 41 | 14 | 18 |
| `phrase-open` | 93 | 51 | 3 | 10 | 0 | 0 | 11 | 1 | 0 | 0 | 0 | 41 | 14 | 18 |
| `phrase-join-pieces` | 93 | 51 | 4 | 7 | 0 | 1 | 9 | 1 | 0 | 0 | 1 | 44 | 11 | 18 |
| `phrase-join-open` | 93 | 52 | 4 | 8 | 0 | 0 | 9 | 0 | 0 | 0 | 0 | 44 | 11 | 18 |
| `phrase-label-pieces` | 93 | 51 | 4 | 6 | 0 | 3 | 7 | 1 | 0 | 0 | 3 | 45 | 10 | 17 |
| `phrase-label-open` | 93 | 53 | 4 | 6 | 0 | 1 | 7 | 1 | 0 | 0 | 1 | 45 | 10 | 17 |
| `ids-clean` | 93 | 51 | 2 | 8 | 0 | 2 | 10 | 0 | 0 | 2 | 0 | 40 | 15 | 17 |
| `json-spoken-open` | 93 | 39 | 6 | 7 | 0 | 0 | 20 | 0 | 0 | 0 | 0 | 37 | 18 | 13 |
| `json-spoken-field-merge` | 93 | 40 | 4 | 7 | 0 | 1 | 20 | 0 | 0 | 1 | 0 | 37 | 18 | 13 |

## App notes with expected actions, excluding ambiguous time wording

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill | Wrong review prefill | Blank review | Correct to-dos | Missed to-dos | Extra to-dos |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 121 | 88 | 6 | 9 | 2 | 2 | 10 | 0 | 0 | 2 | 2 | 50 | 16 | 17 |
| `json-field-merge` | 121 | 87 | 7 | 9 | 2 | 2 | 10 | 0 | 0 | 2 | 2 | 50 | 16 | 17 |
| `phrase-pieces` | 121 | 88 | 2 | 9 | 3 | 4 | 11 | 3 | 0 | 0 | 7 | 52 | 14 | 18 |
| `phrase-open` | 121 | 92 | 2 | 11 | 3 | 0 | 11 | 1 | 0 | 0 | 3 | 52 | 14 | 18 |
| `phrase-join-pieces` | 121 | 89 | 3 | 7 | 4 | 4 | 8 | 1 | 0 | 0 | 8 | 55 | 11 | 18 |
| `phrase-join-open` | 121 | 93 | 3 | 8 | 4 | 0 | 8 | 0 | 0 | 0 | 4 | 55 | 11 | 18 |
| `phrase-label-pieces` | 121 | 87 | 5 | 6 | 4 | 6 | 6 | 1 | 0 | 0 | 10 | 56 | 10 | 17 |
| `phrase-label-open` | 121 | 91 | 6 | 6 | 4 | 1 | 6 | 1 | 0 | 0 | 5 | 56 | 10 | 17 |
| `ids-clean` | 121 | 87 | 4 | 9 | 3 | 4 | 10 | 0 | 0 | 0 | 7 | 51 | 15 | 17 |
| `json-spoken-open` | 121 | 71 | 8 | 8 | 1 | 3 | 25 | 0 | 1 | 3 | 0 | 47 | 19 | 12 |
| `json-spoken-field-merge` | 121 | 73 | 6 | 8 | 1 | 3 | 25 | 0 | 1 | 3 | 0 | 47 | 19 | 12 |

## App notes with multiple expected reminders

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill | Wrong review prefill | Blank review |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 50 | 81 | 7 | 9 | 0 | 4 | 11 | 0 | 0 | 4 | 0 |
| `json-field-merge` | 50 | 80 | 7 | 9 | 0 | 5 | 11 | 0 | 0 | 5 | 0 |
| `phrase-pieces` | 50 | 80 | 5 | 8 | 1 | 6 | 11 | 2 | 0 | 0 | 7 |
| `phrase-open` | 50 | 86 | 5 | 10 | 1 | 0 | 11 | 0 | 0 | 0 | 1 |
| `phrase-join-pieces` | 50 | 81 | 6 | 6 | 2 | 6 | 8 | 1 | 0 | 0 | 8 |
| `phrase-join-open` | 50 | 87 | 6 | 7 | 2 | 0 | 8 | 0 | 0 | 0 | 2 |
| `phrase-label-pieces` | 50 | 79 | 7 | 6 | 2 | 8 | 7 | 0 | 0 | 0 | 10 |
| `phrase-label-open` | 50 | 85 | 8 | 6 | 2 | 1 | 7 | 0 | 0 | 0 | 3 |
| `ids-clean` | 50 | 80 | 6 | 8 | 1 | 6 | 10 | 0 | 0 | 2 | 5 |
| `json-spoken-open` | 50 | 70 | 10 | 6 | 1 | 3 | 19 | 0 | 1 | 3 | 0 |
| `json-spoken-field-merge` | 50 | 74 | 5 | 6 | 1 | 4 | 19 | 0 | 1 | 4 | 0 |

## Paired uncertainty on labelled app notes

Resampling keeps every reminder from one note together. These intervals describe this benchmark. Related fixtures and a selected corpus limit generalization to real users.

| Route | Paired notes | Additional wrong or extra alarms | 95% resampling interval |
| --- | --- | --- | --- |
| `json-field-merge` | 139 | 1 | 0 to 3 |
| `phrase-pieces` | 139 | -3 | -10 to 4 |
| `phrase-open` | 139 | -1 | -8 to 5 |
| `phrase-join-pieces` | 139 | -4 | -11 to 3 |
| `phrase-join-open` | 139 | -3 | -10 to 4 |
| `phrase-label-pieces` | 139 | -3 | -11 to 5 |
| `phrase-label-open` | 139 | -2 | -10 to 6 |
| `ids-clean` | 139 | -2 | -9 to 5 |
| `json-spoken-open` | 139 | 2 | -5 to 9 |
| `json-spoken-field-merge` | 139 | -2 | -8 to 4 |

## Paired uncertainty outside the original 46

| Route | Paired notes | Additional wrong or extra alarms | 95% resampling interval |
| --- | --- | --- | --- |
| `json-field-merge` | 93 | 1 | 0 to 3 |
| `phrase-pieces` | 93 | 4 | 0 to 9 |
| `phrase-open` | 93 | 5 | 1 to 10 |
| `phrase-join-pieces` | 93 | 3 | -1 to 8 |
| `phrase-join-open` | 93 | 4 | 1 to 8 |
| `phrase-label-pieces` | 93 | 2 | -2 to 6 |
| `phrase-label-open` | 93 | 2 | -2 to 6 |
| `ids-clean` | 93 | 2 | -2 to 6 |
| `json-spoken-open` | 93 | 5 | 0 to 10 |
| `json-spoken-field-merge` | 93 | 3 | -1 to 8 |

## Effect of field merging on the same Gemma replies

| Route | Reminder times or review decisions changed | Correct alarms lost | Correct alarms gained | Armed alarms moved into review |
| --- | --- | --- | --- | --- |
| `json-field-merge` | 3 | 3 | 0 | 2 |
| `json-spoken-field-merge` | 7 | 2 | 5 | 1 |

## InTime note fixtures with one explicit reminder request and reference readings

Counts show whether the expected time appeared. These fixtures have no expected action labels.

| Route | Notes | Reference time present | Other armed times | No alarm |
| --- | --- | --- | --- | --- |
| `json` | 48 | 38 | 0 | 10 |
| `json-field-merge` | 48 | 33 | 2 | 13 |
| `phrase-pieces` | 48 | 38 | 0 | 10 |
| `phrase-open` | 48 | 38 | 0 | 10 |
| `phrase-join-pieces` | 48 | 38 | 0 | 10 |
| `phrase-join-open` | 48 | 38 | 0 | 10 |
| `phrase-label-pieces` | 48 | 38 | 0 | 10 |
| `phrase-label-open` | 48 | 38 | 0 | 10 |
| `ids-clean` | 48 | 38 | 1 | 10 |
| `json-spoken-open` | 48 | 29 | 0 | 19 |
| `json-spoken-field-merge` | 48 | 27 | 0 | 21 |

## Additional app timing notes at their historical recording clock

These notes have reference times only. The replay uses the original clock and excludes any note whose model input would change for any prompt, including its list of candidate IDs.

| Route | Notes | Reference time present | Other armed times | No alarm |
| --- | --- | --- | --- | --- |
| `json` | 152 | 145 | 0 | 7 |
| `json-field-merge` | 152 | 142 | 1 | 9 |
| `phrase-pieces` | 152 | 145 | 0 | 7 |
| `phrase-open` | 152 | 145 | 0 | 7 |
| `phrase-join-pieces` | 152 | 145 | 0 | 7 |
| `phrase-join-open` | 152 | 145 | 0 | 7 |
| `phrase-label-pieces` | 152 | 145 | 0 | 7 |
| `phrase-label-open` | 152 | 145 | 0 | 7 |
| `ids-clean` | 152 | 145 | 0 | 7 |
| `json-spoken-open` | 152 | 99 | 0 | 53 |
| `json-spoken-field-merge` | 152 | 97 | 0 | 55 |

## All completed notes

Raw counts describe output volume and field changes. Unlabelled notes do not contribute to accuracy.

| Route | Notes | To-dos | Armed reminders | Review reminders | Merged | Fields added | Times changed from InTime |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 978 | 332 | 446 | 80 | 0 | 0 | 0 |
| `json-field-merge` | 978 | 332 | 436 | 90 | 444 | 153 | 29 |
| `phrase-pieces` | 978 | 322 | 444 | 81 | 0 | 0 | 0 |
| `phrase-open` | 978 | 322 | 452 | 73 | 0 | 0 | 0 |
| `phrase-join-pieces` | 978 | 321 | 448 | 77 | 0 | 0 | 0 |
| `phrase-join-open` | 978 | 321 | 456 | 69 | 0 | 0 | 0 |
| `phrase-label-pieces` | 978 | 318 | 451 | 82 | 0 | 0 | 0 |
| `phrase-label-open` | 978 | 318 | 460 | 73 | 0 | 0 | 0 |
| `ids-clean` | 978 | 330 | 447 | 82 | 0 | 0 | 0 |
| `json-spoken-open` | 978 | 309 | 323 | 23 | 0 | 0 | 0 |
| `json-spoken-field-merge` | 978 | 309 | 314 | 32 | 338 | 119 | 23 |

## Fields filled from Gemma

A reminder can count under more than one field when several missing fields are filled together.

| Route | Day added | Day changed time | Day changed time and needs review | Clock added | Clock changed time | Clock changed time and needs review | Part of day added | Part of day changed time | Part of day changed time and needs review |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json-field-merge` | 2 | 1 | 1 | 30 | 6 | 4 | 123 | 24 | 10 |
| `json-spoken-field-merge` | 4 | 2 | 1 | 24 | 5 | 3 | 93 | 18 | 6 |
