# Field-merge comparison on saved Gemma replies

## Original 46 notes

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 46 | 60 | 7 | 2 | 2 | 1 | 4 | 0 | 0 |
| `spoken-json` | 46 | 35 | 1 | 0 | 0 | 28 | 10 | 3 | 16 |
| `json-spoken` | 46 | 44 | 2 | 0 | 1 | 17 | 10 | 1 | 12 |
| `json-json-field-only` | 46 | 54 | 7 | 2 | 2 | 7 | 4 | 0 | 5 |
| `spoken-json-json-field-only` | 46 | 46 | 18 | 3 | 0 | 0 | 10 | 0 | 0 |
| `json-spoken-json-field-only` | 46 | 53 | 11 | 1 | 0 | 0 | 10 | 0 | 0 |
| `json-merged` | 46 | 60 | 7 | 2 | 2 | 1 | 4 | 0 | 0 |
| `spoken-json-merged` | 46 | 61 | 3 | 3 | 0 | 0 | 10 | 0 | 0 |
| `json-spoken-merged` | 46 | 57 | 3 | 1 | 1 | 3 | 10 | 0 | 1 |

## 119 older notes

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Correct review prefill |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 119 | 61 | 2 | 2 | 0 | 9 | 3 | 0 | 0 |
| `json-json-field-only` | 119 | 24 | 1 | 2 | 0 | 47 | 3 | 0 | 32 |
| `json-merged` | 119 | 56 | 3 | 2 | 0 | 13 | 3 | 0 | 0 |
