# Wider reminder regression results

An extra alarm can have the correct time and still fail the action-text match. The separate column counts extra alarms sharing a time with a missed expected reminder. Read the actual label to assess whether it would help the person who dictated it.

## Older notes

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Extra alarms matching a missed time | Correct to-dos | Missed to-dos | Extra to-dos |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 119 | 61 | 2 | 2 | 0 | 9 | 3 | 0 | 1 | 55 | 17 | 26 |
| `ids-clean` | 119 | 65 | 3 | 3 | 0 | 2 | 5 | 0 | 2 | 56 | 16 | 28 |
| `phrase-pieces` | 119 | 63 | 4 | 5 | 0 | 2 | 6 | 1 | 2 | 55 | 17 | 31 |
| `phrase-join-pieces` | 119 | 64 | 5 | 4 | 0 | 2 | 4 | 0 | 1 | 58 | 14 | 31 |
| `phrase-label-pieces` | 119 | 64 | 5 | 1 | 0 | 5 | 1 | 1 | 0 | 61 | 11 | 28 |
| `phrase-open` | 119 | 65 | 4 | 5 | 0 | 0 | 6 | 1 | 2 | 55 | 17 | 31 |
| `phrase-join-open` | 119 | 65 | 6 | 4 | 0 | 0 | 4 | 0 | 1 | 58 | 14 | 31 |
| `phrase-label-open` | 119 | 67 | 7 | 1 | 0 | 0 | 1 | 1 | 0 | 61 | 11 | 28 |

## Older notes without ambiguous times

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Extra alarms matching a missed time | Correct to-dos | Missed to-dos | Extra to-dos |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 99 | 37 | 1 | 0 | 0 | 2 | 0 | 0 | 0 | 53 | 17 | 26 |
| `ids-clean` | 99 | 38 | 0 | 1 | 0 | 0 | 2 | 0 | 0 | 54 | 16 | 28 |
| `phrase-pieces` | 99 | 37 | 0 | 2 | 0 | 1 | 2 | 1 | 1 | 53 | 17 | 31 |
| `phrase-join-pieces` | 99 | 37 | 1 | 2 | 0 | 1 | 1 | 0 | 0 | 56 | 14 | 31 |
| `phrase-label-pieces` | 99 | 37 | 1 | 1 | 0 | 2 | 0 | 1 | 0 | 59 | 11 | 28 |
| `phrase-open` | 99 | 38 | 0 | 2 | 0 | 0 | 2 | 1 | 1 | 53 | 17 | 31 |
| `phrase-join-open` | 99 | 37 | 2 | 2 | 0 | 0 | 1 | 0 | 0 | 56 | 14 | 31 |
| `phrase-label-open` | 99 | 38 | 2 | 1 | 0 | 0 | 0 | 1 | 0 | 59 | 11 | 28 |

## Older notes with two or more expected reminders

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Extra alarms matching a missed time |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `json` | 16 | 24 | 1 | 2 | 0 | 9 | 2 | 0 | 1 |
| `ids-clean` | 16 | 28 | 3 | 2 | 0 | 2 | 3 | 0 | 2 |
| `phrase-pieces` | 16 | 26 | 4 | 4 | 0 | 2 | 4 | 0 | 2 |
| `phrase-join-pieces` | 16 | 28 | 5 | 2 | 0 | 1 | 2 | 0 | 1 |
| `phrase-label-pieces` | 16 | 28 | 4 | 0 | 0 | 4 | 0 | 0 | 0 |
| `phrase-open` | 16 | 28 | 4 | 4 | 0 | 0 | 4 | 0 | 2 |
| `phrase-join-open` | 16 | 29 | 5 | 2 | 0 | 0 | 2 | 0 | 1 |
| `phrase-label-open` | 16 | 31 | 5 | 0 | 0 | 0 | 0 | 0 | 0 |

## Older notes that should produce no actions

| Route | Notes | Notes with no actions added |
| --- | --- | --- |
| `json` | 33 | 24 |
| `ids-clean` | 33 | 25 |
| `phrase-pieces` | 33 | 25 |
| `phrase-join-pieces` | 33 | 24 |
| `phrase-label-pieces` | 33 | 25 |
| `phrase-open` | 33 | 25 |
| `phrase-join-open` | 33 | 24 |
| `phrase-label-open` | 33 | 25 |

## The original 46 notes, including the new wording

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Extra alarms matching a missed time | Correct to-dos | Missed to-dos | Extra to-dos |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `phrase-join-pieces` | 46 | 62 | 2 | 0 | 4 | 5 | 1 | 0 | 0 | 12 | 0 | 0 |
| `phrase-join-open` | 46 | 67 | 2 | 0 | 4 | 0 | 1 | 0 | 0 | 12 | 0 | 0 |
| `phrase-label-pieces` | 46 | 60 | 4 | 0 | 4 | 5 | 1 | 0 | 0 | 12 | 0 | 0 |
| `phrase-label-open` | 46 | 64 | 5 | 0 | 4 | 0 | 1 | 0 | 0 | 12 | 0 | 0 |
| `json` | 46 | 60 | 7 | 2 | 2 | 1 | 4 | 0 | 0 | 11 | 1 | 0 |
| `old-phrase-pieces` | 46 | 63 | 2 | 0 | 3 | 4 | 2 | 1 | 0 | 12 | 0 | 0 |
| `old-phrase-open` | 46 | 67 | 2 | 1 | 3 | 0 | 2 | 0 | 1 | 12 | 0 | 0 |
| `ids-clean` | 46 | 61 | 4 | 1 | 3 | 4 | 2 | 0 | 1 | 12 | 0 | 0 |

## Three-field replies without the transcript check

| Route | Notes | Correct alarms | Wrong alarms | Extra alarms | Expected reviews | Unnecessary reviews | Missed | Extra reviews | Extra alarms matching a missed time |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `spoken-json-open-review-disagreement` | 46 | 45 | 1 | 3 | 0 | 18 | 10 | 0 | 2 |
| `json-spoken-open-review-disagreement` | 46 | 51 | 2 | 0 | 1 | 10 | 10 | 1 | 0 |
| `spoken-json-open-prefer-intime` | 46 | 52 | 12 | 3 | 0 | 0 | 10 | 0 | 2 |
| `json-spoken-open-prefer-intime` | 46 | 55 | 5 | 1 | 1 | 3 | 10 | 0 | 0 |
| `spoken-json-open-auto-backup` | 46 | 52 | 12 | 3 | 0 | 0 | 10 | 0 | 2 |
| `json-spoken-open-auto-backup` | 46 | 56 | 8 | 1 | 0 | 0 | 10 | 0 | 0 |
