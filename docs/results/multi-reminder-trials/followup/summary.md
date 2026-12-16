# Second timing comparison

## Main battery

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill | Wrong review prefill | Blank review |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 46 | 60 | 7 | 2 | 2 | 1 | 4 | 0 | 0 | 1 | 2 |
| `ids` | 46 | 60 | 6 | 1 | 3 | 3 | 2 | 0 | 0 | 0 | 6 |
| `ids-context` | 46 | 62 | 7 | 1 | 2 | 0 | 3 | 0 | 0 | 0 | 2 |
| `old-phrase-strict` | 46 | 53 | 2 | 0 | 3 | 14 | 2 | 1 | 0 | 0 | 17 |
| `old-phrase-pieces` | 46 | 63 | 2 | 0 | 3 | 4 | 2 | 1 | 0 | 0 | 7 |
| `old-phrase-open` | 46 | 67 | 2 | 1 | 3 | 0 | 2 | 0 | 0 | 0 | 3 |
| `phrase-complete` | 46 | 60 | 4 | 0 | 4 | 5 | 1 | 0 | 0 | 0 | 9 |
| `phrase-details` | 46 | 61 | 3 | 0 | 3 | 5 | 2 | 1 | 0 | 0 | 8 |
| `phrase-standalone` | 46 | 62 | 3 | 0 | 3 | 4 | 2 | 1 | 0 | 0 | 7 |
| `phrase-label` | 46 | 60 | 4 | 0 | 4 | 5 | 1 | 0 | 0 | 0 | 9 |
| `ids-clean` | 46 | 61 | 4 | 1 | 3 | 4 | 2 | 0 | 0 | 0 | 7 |
| `ids-json` | 46 | 59 | 5 | 2 | 2 | 3 | 5 | 0 | 0 | 0 | 5 |
| `spoken-json` | 46 | 35 | 1 | 0 | 0 | 28 | 10 | 3 | 16 | 12 | 0 |
| `json-spoken` | 46 | 44 | 2 | 0 | 1 | 17 | 10 | 1 | 12 | 6 | 0 |

## Without ambiguous time wording

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill | Wrong review prefill | Blank review |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 40 | 52 | 5 | 2 | 2 | 0 | 3 | 0 | 0 | 0 | 2 |
| `ids` | 40 | 49 | 6 | 1 | 3 | 3 | 1 | 0 | 0 | 0 | 6 |
| `ids-context` | 40 | 51 | 7 | 1 | 2 | 0 | 2 | 0 | 0 | 0 | 2 |
| `old-phrase-strict` | 40 | 45 | 2 | 0 | 3 | 11 | 1 | 1 | 0 | 0 | 14 |
| `old-phrase-pieces` | 40 | 53 | 2 | 0 | 3 | 3 | 1 | 1 | 0 | 0 | 6 |
| `old-phrase-open` | 40 | 56 | 2 | 1 | 3 | 0 | 1 | 0 | 0 | 0 | 3 |
| `phrase-complete` | 40 | 50 | 4 | 0 | 4 | 4 | 0 | 0 | 0 | 0 | 8 |
| `phrase-details` | 40 | 51 | 3 | 0 | 3 | 4 | 1 | 1 | 0 | 0 | 7 |
| `phrase-standalone` | 40 | 52 | 3 | 0 | 3 | 3 | 1 | 1 | 0 | 0 | 6 |
| `phrase-label` | 40 | 50 | 4 | 0 | 4 | 4 | 0 | 0 | 0 | 0 | 8 |
| `ids-clean` | 40 | 50 | 4 | 1 | 3 | 4 | 1 | 0 | 0 | 0 | 7 |
| `ids-json` | 40 | 48 | 5 | 2 | 2 | 3 | 4 | 0 | 0 | 0 | 5 |
| `spoken-json` | 40 | 31 | 1 | 0 | 0 | 21 | 9 | 3 | 11 | 10 | 0 |
| `json-spoken` | 40 | 37 | 1 | 0 | 1 | 14 | 9 | 1 | 9 | 6 | 0 |

## Independent fields and backups

Only reminders evaluated through the new timing path contribute independent field counts.

| Route | Phrase read | Phrase correct | JSON read | JSON correct | Disagreements | JSON backups | Correct backups |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `ids-json` | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| `spoken-json` | 35 | 31 | 60 | 42 | 6 | 25 | 13 |
| `json-spoken` | 48 | 43 | 60 | 49 | 7 | 12 | 8 |

## Three-field timing policy replay

The original routes send disagreements to review. The intime-first variants only remove that review trigger. The auto-json-backup variants also let a future JSON fallback arm when the phrase is unusable, subject to the remaining review rules.

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill | Wrong review prefill | Blank review |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `spoken-json` | 46 | 35 | 1 | 0 | 0 | 28 | 10 | 3 | 16 | 12 | 0 |
| `json-spoken` | 46 | 44 | 2 | 0 | 1 | 17 | 10 | 1 | 12 | 6 | 0 |
| `spoken-json-intime-first` | 46 | 38 | 4 | 0 | 0 | 22 | 10 | 3 | 13 | 9 | 0 |
| `json-spoken-intime-first` | 46 | 48 | 5 | 0 | 1 | 10 | 10 | 1 | 8 | 3 | 0 |
| `spoken-json-auto-json-backup` | 46 | 51 | 13 | 3 | 0 | 0 | 10 | 0 | 0 | 0 | 0 |
| `json-spoken-auto-json-backup` | 46 | 56 | 8 | 1 | 0 | 0 | 10 | 0 | 0 | 0 | 0 |

## Standalone label probes

| Route | Notes | Labels with expected action and referent |
| --- | --- | --- |
| `json` | 8 | 9 |
| `phrase-standalone` | 8 | 9 |
| `phrase-label` | 8 | 9 |
| `spoken-json` | 8 | 6 |
| `json-spoken` | 8 | 8 |
