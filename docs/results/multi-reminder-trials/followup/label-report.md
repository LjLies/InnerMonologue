# Reminder timing comparison

Pairs are matched by action text, independent of order and time. A review has no armed alarm because the time was unavailable or the route marked it for checking. “Wrong time armed” refers to a matched action with the wrong time, including an alarm where review was expected. “Extra alarm armed” refers to an armed action that could not be matched to any expected reminder. A label-only matcher can miss a good paraphrase or accept a partly wrong label, so inspect these rows before using them to judge a route. Ties in optimal label assignments are flagged for manual review. Candidate coverage counts distinct expected dates and times present in InTime's candidates before ACTIONS. This checks availability only and does not establish that a candidate was paired with the right action.

| Route | Cases | Expected reminders | Correct alarms | Expected review | Unnecessary review | Wrong time armed | Extra alarm armed | Extra review | Missed reminder | Ambiguous label cases | Distinct expected times | InTime candidates found | InTime candidates without review | To-do controls | Correct to-dos | Missed to-dos | Extra to-dos |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| json | 8/8 | 16 | 9 | 0 | 0 | 0 | 7 | 0 | 7 | 0 | 16 | 16 | 16 | 8 | 0 | 0 | 0 |
| phrase-standalone | 8/8 | 16 | 9 | 0 | 0 | 0 | 7 | 0 | 7 | 0 | 16 | 16 | 16 | 8 | 0 | 0 | 0 |
| phrase-label | 8/8 | 16 | 9 | 0 | 0 | 0 | 7 | 0 | 7 | 0 | 16 | 16 | 16 | 8 | 0 | 0 | 0 |
| spoken-json | 8/8 | 16 | 4 | 0 | 2 | 0 | 5 | 5 | 10 | 0 | 16 | 16 | 16 | 8 | 0 | 0 | 0 |
| json-spoken | 8/8 | 16 | 6 | 0 | 2 | 0 | 4 | 2 | 8 | 0 | 16 | 16 | 16 | 8 | 0 | 0 | 0 |

## Per-note results

### label-en-1 (en)

Tomorrow at 10 AM remind me to email Nora about the broken freezer. On Friday at 2 PM remind me to do something about it.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;10&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; email Nora about the broken freezer<br>REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;14&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; do something about it

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| email/write + Nora + freezer · 2026-12-10T10:00 | email Nora about the broken freezer · 2026-12-10T10:00 | correct alarm |
| freezer · 2026-12-11T14:00 | — | missed |
| — | do something about it · 2026-12-11T14:00 | extra alarm |

#### phrase-standalone

REMIND: Tomorrow at 10 AM &#124; email Nora about the broken freezer<br>REMIND: Friday at 2 PM &#124; do something about it

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| email/write + Nora + freezer · 2026-12-10T10:00 | email Nora about the broken freezer · 2026-12-10T10:00 | correct alarm |
| freezer · 2026-12-11T14:00 | — | missed |
| — | do something about it · 2026-12-11T14:00 | extra alarm |

#### phrase-label

REMIND: Tomorrow at 10 AM &#124; Email Nora about the broken freezer<br>REMIND: Friday at 2 PM &#124; Do something about it

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| email/write + Nora + freezer · 2026-12-10T10:00 | Email Nora about the broken freezer · 2026-12-10T10:00 | correct alarm |
| freezer · 2026-12-11T14:00 | — | missed |
| — | Do something about it · 2026-12-11T14:00 | extra alarm |

#### spoken-json

REMIND: tomorrow at 10 AM &#124; {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;10&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; email Nora about the broken freezer<br>REMIND: Friday at 2 PM &#124; {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;2&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; do something about it

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| email/write + Nora + freezer · 2026-12-10T10:00 | email Nora about the broken freezer · 2026-12-10T10:00 | correct alarm |
| freezer · 2026-12-11T14:00 | — | missed |
| — | do something about it · 2026-12-11T14:00 | extra alarm |

#### json-spoken

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;10&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Tomorrow at 10 AM &#124; Email Nora about the broken freezer<br>REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;14&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Friday at 2 PM &#124; Do something about it

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| email/write + Nora + freezer · 2026-12-10T10:00 | Email Nora about the broken freezer · 2026-12-10T10:00 | correct alarm |
| freezer · 2026-12-11T14:00 | — | missed |
| — | Do something about it · 2026-12-11T14:00 | extra alarm |

### label-it-1 (it)

Domani alle 10:00 ricordami di scrivere a Nora del congelatore guasto. Venerdì alle 14:00 ricordami di fare qualcosa al riguardo.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;10&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Scrivere a Nora del congelatore guasto<br>REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;14&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Fare qualcosa al riguardo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| scriv/email + Nora + congelator · 2026-12-10T10:00 | Scrivere a Nora del congelatore guasto · 2026-12-10T10:00 | correct alarm |
| congelator · 2026-12-11T14:00 | — | missed |
| — | Fare qualcosa al riguardo · 2026-12-11T14:00 | extra alarm |

#### phrase-standalone

REMIND: Domani alle 10:00 &#124; Scrivere a Nora del congelatore guasto<br>REMIND: Venerdì alle 14:00 &#124; Fare qualcosa al riguardo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| scriv/email + Nora + congelator · 2026-12-10T10:00 | Scrivere a Nora del congelatore guasto · 2026-12-10T10:00 | correct alarm |
| congelator · 2026-12-11T14:00 | — | missed |
| — | Fare qualcosa al riguardo · 2026-12-11T14:00 | extra alarm |

#### phrase-label

REMIND: Domani alle 10:00 &#124; Scrivere a Nora del congelatore guasto<br>REMIND: Venerdì alle 14:00 &#124; Fare qualcosa al riguardo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| scriv/email + Nora + congelator · 2026-12-10T10:00 | Scrivere a Nora del congelatore guasto · 2026-12-10T10:00 | correct alarm |
| congelator · 2026-12-11T14:00 | — | missed |
| — | Fare qualcosa al riguardo · 2026-12-11T14:00 | extra alarm |

#### spoken-json

REMIND: tomorrow at 10 &#124; {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;10&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Scrivere a Nora del congelatore guasto<br>REMIND: Friday at 14:00 &#124; {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;14&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Fare qualcosa al riguardo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| scriv/email + Nora + congelator · 2026-12-10T10:00 | Scrivere a Nora del congelatore guasto · 2026-12-10T10:00 (review) | unnecessary review |
| congelator · 2026-12-11T14:00 | — | missed |
| — | Fare qualcosa al riguardo · 2026-12-11T14:00 (review) | extra review |

#### json-spoken

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;10&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; tomorrow at 10:00 &#124; Scrivere a Nora del congelatore guasto<br>REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;14&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; friday at 14:00 &#124; Fare qualcosa al riguardo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| scriv/email + Nora + congelator · 2026-12-10T10:00 | Scrivere a Nora del congelatore guasto · 2026-12-10T10:00 (review) | unnecessary review |
| congelator · 2026-12-11T14:00 | — | missed |
| — | Fare qualcosa al riguardo · 2026-12-11T14:00 (review) | extra review |

### label-en-2 (en)

Tomorrow at 11 AM remind me to pick it up. And Friday at 3 PM remind me to return the same library projector.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;11&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; pick it up<br>REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;3&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; return the same library projector

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pick up/collect/retrieve + projector · 2026-12-10T11:00 | — | missed |
| return/bring back + projector · 2026-12-11T15:00 | return the same library projector · 2026-12-11T15:00 | correct alarm |
| — | pick it up · 2026-12-10T11:00 | extra alarm |

#### phrase-standalone

REMIND: Tomorrow at 11 AM &#124; pick it up<br>REMIND: Friday at 3 PM &#124; return the same library projector

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pick up/collect/retrieve + projector · 2026-12-10T11:00 | — | missed |
| return/bring back + projector · 2026-12-11T15:00 | return the same library projector · 2026-12-11T15:00 | correct alarm |
| — | pick it up · 2026-12-10T11:00 | extra alarm |

#### phrase-label

REMIND: Tomorrow at 11 AM &#124; Pick it up<br>REMIND: Friday at 3 PM &#124; Return the library projector

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pick up/collect/retrieve + projector · 2026-12-10T11:00 | — | missed |
| return/bring back + projector · 2026-12-11T15:00 | Return the library projector · 2026-12-11T15:00 | correct alarm |
| — | Pick it up · 2026-12-10T11:00 | extra alarm |

#### spoken-json

REMIND: tomorrow at 11 AM &#124; {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;11&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; pick it up<br>REMIND: Friday at 3 PM &#124; {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;3&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; return the same library projector

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pick up/collect/retrieve + projector · 2026-12-10T11:00 | — | missed |
| return/bring back + projector · 2026-12-11T15:00 | return the same library projector · 2026-12-11T15:00 | correct alarm |
| — | pick it up · 2026-12-10T11:00 | extra alarm |

#### json-spoken

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;11&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Tomorrow at 11 AM &#124; Pick it up<br>REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;15&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Friday at 3 PM &#124; Return the same library projector

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pick up/collect/retrieve + projector · 2026-12-10T11:00 | — | missed |
| return/bring back + projector · 2026-12-11T15:00 | Return the same library projector · 2026-12-11T15:00 | correct alarm |
| — | Pick it up · 2026-12-10T11:00 | extra alarm |

### label-it-2 (it)

Domani alle 11:00 ricordami di ritirarlo. E venerdì alle 15:00 ricordami di restituire lo stesso proiettore della biblioteca.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;11&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Ricordami di ritirarlo<br>REMIND: {&quot;day&quot;: &quot;venerdì&quot;, &quot;clock&quot;: &quot;15&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Ricordami di restituire lo stesso proiettore della biblioteca

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir/prend + proiettor · 2026-12-10T11:00 | — | missed |
| restitu/riport + proiettor · 2026-12-11T15:00 | Ricordami di restituire lo stesso proiettore della biblioteca · 2026-12-11T15:00 | correct alarm |
| — | Ricordami di ritirarlo · 2026-12-10T11:00 | extra alarm |

#### phrase-standalone

REMIND: Domani alle 11:00 &#124; Ritirare<br>REMIND: venerdì alle 15:00 &#124; Restituire proiettore della biblioteca

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir/prend + proiettor · 2026-12-10T11:00 | — | missed |
| restitu/riport + proiettor · 2026-12-11T15:00 | Restituire proiettore della biblioteca · 2026-12-11T15:00 | correct alarm |
| — | Ritirare · 2026-12-10T11:00 | extra alarm |

#### phrase-label

REMIND: Domani alle 11:00 &#124; Ritirare<br>REMIND: venerdì alle 15:00 &#124; Restituire il proiettore della biblioteca

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir/prend + proiettor · 2026-12-10T11:00 | — | missed |
| restitu/riport + proiettor · 2026-12-11T15:00 | Restituire il proiettore della biblioteca · 2026-12-11T15:00 | correct alarm |
| — | Ritirare · 2026-12-10T11:00 | extra alarm |

#### spoken-json

REMIND: tomorrow at 11 &#124; {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;11&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; ricordami di ritirarlo<br>REMIND: venerdì alle 15:00 &#124; {&quot;day&quot;: &quot;venerdì&quot;, &quot;clock&quot;: &quot;15&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; ricordami di restituire lo stesso proiettore della biblioteca

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir/prend + proiettor · 2026-12-10T11:00 | — | missed |
| restitu/riport + proiettor · 2026-12-11T15:00 | ricordami di restituire lo stesso proiettore della biblioteca · 2026-12-11T15:00 | correct alarm |
| — | ricordami di ritirarlo · 2026-12-10T11:00 (review) | extra review |

#### json-spoken

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;11&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Domani alle 11:00 &#124; Ricordami di ritirarlo<br>REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;15&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Venerdì alle 15:00 &#124; Ricordami di restituire lo stesso proiettore della biblioteca

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir/prend + proiettor · 2026-12-10T11:00 | — | missed |
| restitu/riport + proiettor · 2026-12-11T15:00 | Ricordami di restituire lo stesso proiettore della biblioteca · 2026-12-11T15:00 | correct alarm |
| — | Ricordami di ritirarlo · 2026-12-10T11:00 | extra alarm |

### label-en-3 (en)

The passport is in the drawer and the spare key is in the kitchen. Tomorrow at 9 AM remind me to pack the former. At 1 PM tomorrow remind me to give the latter to Mia.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Pack the passport<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;13&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Give the spare key to Mia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| passport + pack/bring/take · 2026-12-10T09:00 | Pack the passport · 2026-12-10T09:00 | correct alarm |
| key + Mia · 2026-12-10T13:00 | Give the spare key to Mia · 2026-12-10T13:00 | correct alarm |

#### phrase-standalone

REMIND: Tomorrow at 9 AM &#124; Pack the passport<br>REMIND: Tomorrow at 1 PM &#124; Give the spare key to Mia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| passport + pack/bring/take · 2026-12-10T09:00 | Pack the passport · 2026-12-10T09:00 | correct alarm |
| key + Mia · 2026-12-10T13:00 | Give the spare key to Mia · 2026-12-10T13:00 | correct alarm |

#### phrase-label

REMIND: Tomorrow at 9 AM &#124; Pack the passport<br>REMIND: Tomorrow at 1 PM &#124; Give the spare key to Mia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| passport + pack/bring/take · 2026-12-10T09:00 | Pack the passport · 2026-12-10T09:00 | correct alarm |
| key + Mia · 2026-12-10T13:00 | Give the spare key to Mia · 2026-12-10T13:00 | correct alarm |

#### spoken-json

REMIND: tomorrow at 9 AM &#124; {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Pack the former<br>REMIND: tomorrow at 1 PM &#124; {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;1&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Give the latter to Mia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| passport + pack/bring/take · 2026-12-10T09:00 | — | missed |
| key + Mia · 2026-12-10T13:00 | — | missed |
| — | Pack the former · 2026-12-10T09:00 | extra alarm |
| — | Give the latter to Mia · 2026-12-10T13:00 | extra alarm |

#### json-spoken

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Tomorrow at 9 AM &#124; Pack the passport<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;13&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Tomorrow at 1 PM &#124; Give the spare key to Mia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| passport + pack/bring/take · 2026-12-10T09:00 | Pack the passport · 2026-12-10T09:00 | correct alarm |
| key + Mia · 2026-12-10T13:00 | Give the spare key to Mia · 2026-12-10T13:00 | correct alarm |

### label-it-3 (it)

Il passaporto è nel cassetto e la chiave di riserva è in cucina. Domani alle 09:00 ricordami di mettere in valigia il primo. Domani alle 13:00 ricordami di dare la seconda a Mia.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; mettere in valigia il primo passaporto<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;13&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; dare la seconda a Mia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| passaport + valig/bagagl/port · 2026-12-10T09:00 | mettere in valigia il primo passaporto · 2026-12-10T09:00 | correct alarm |
| chiave + Mia · 2026-12-10T13:00 | — | missed |
| — | dare la seconda a Mia · 2026-12-10T13:00 | extra alarm |

#### phrase-standalone

REMIND: domani alle 09:00 &#124; mettere in valigia il primo passaporto<br>REMIND: domani alle 13:00 &#124; dare la seconda a Mia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| passaport + valig/bagagl/port · 2026-12-10T09:00 | mettere in valigia il primo passaporto · 2026-12-10T09:00 | correct alarm |
| chiave + Mia · 2026-12-10T13:00 | — | missed |
| — | dare la seconda a Mia · 2026-12-10T13:00 | extra alarm |

#### phrase-label

REMIND: domani alle 09:00 &#124; Mettere in valigia il primo passaporto<br>REMIND: domani alle 13:00 &#124; Dare la seconda a Mia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| passaport + valig/bagagl/port · 2026-12-10T09:00 | Mettere in valigia il primo passaporto · 2026-12-10T09:00 | correct alarm |
| chiave + Mia · 2026-12-10T13:00 | — | missed |
| — | Dare la seconda a Mia · 2026-12-10T13:00 | extra alarm |

#### spoken-json

REMIND: tomorrow at 09:00 &#124; {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; mettere in valigia il primo<br>REMIND: tomorrow at 13:00 &#124; {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;13&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; dare la seconda a Mia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| passaport + valig/bagagl/port · 2026-12-10T09:00 | — | missed |
| chiave + Mia · 2026-12-10T13:00 | — | missed |
| — | mettere in valigia il primo · 2026-12-10T09:00 (review) | extra review |
| — | dare la seconda a Mia · 2026-12-10T13:00 (review) | extra review |

#### json-spoken

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;9&quot;} &#124; tomorrow at 9:00 &#124; mettere in valigia il primo passaporto<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;13&quot;} &#124; tomorrow at 13:00 &#124; dare la seconda a Mia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| passaport + valig/bagagl/port · 2026-12-10T09:00 | mettere in valigia il primo passaporto · 2026-12-10T09:00 (review) | unnecessary review |
| chiave + Mia · 2026-12-10T13:00 | — | missed |
| — | dare la seconda a Mia · 2026-12-10T13:00 (review) | extra review |

### label-en-4 (en)

Tomorrow at 7 AM remind me to take a photo of the cracked window, and at 11 AM tomorrow remind me to send it to the landlord.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;7&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; take a photo of the cracked window<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;11&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; send it to the landlord

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| photo/picture + window · 2026-12-10T07:00 | take a photo of the cracked window · 2026-12-10T07:00 | correct alarm |
| photo/picture + window + landlord · 2026-12-10T11:00 | — | missed |
| — | send it to the landlord · 2026-12-10T11:00 | extra alarm |

#### phrase-standalone

REMIND: Tomorrow at 7 AM &#124; Take a photo of the cracked window<br>REMIND: Tomorrow at 11 AM &#124; Send photo to the landlord

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| photo/picture + window · 2026-12-10T07:00 | Take a photo of the cracked window · 2026-12-10T07:00 | correct alarm |
| photo/picture + window + landlord · 2026-12-10T11:00 | — | missed |
| — | Send photo to the landlord · 2026-12-10T11:00 | extra alarm |

#### phrase-label

REMIND: Tomorrow at 7 AM &#124; Take a photo of the cracked window<br>REMIND: Tomorrow at 11 AM &#124; Send it to the landlord

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| photo/picture + window · 2026-12-10T07:00 | Take a photo of the cracked window · 2026-12-10T07:00 | correct alarm |
| photo/picture + window + landlord · 2026-12-10T11:00 | — | missed |
| — | Send it to the landlord · 2026-12-10T11:00 | extra alarm |

#### spoken-json

REMIND: tomorrow at 7 AM &#124; {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;7&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; take a photo of the cracked window<br>REMIND: tomorrow at 11 AM &#124; {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;11&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; send it to the landlord

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| photo/picture + window · 2026-12-10T07:00 | take a photo of the cracked window · 2026-12-10T07:00 | correct alarm |
| photo/picture + window + landlord · 2026-12-10T11:00 | — | missed |
| — | send it to the landlord · 2026-12-10T11:00 | extra alarm |

#### json-spoken

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;7&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Take a photo of the cracked window<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;11&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Send it to the landlord

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| photo/picture + window · 2026-12-10T07:00 | — | missed |
| photo/picture + window + landlord · 2026-12-10T11:00 | — | missed |

### label-it-4 (it)

Domani alle 07:00 ricordami di fotografare il vetro crepato e domani alle 11:00 ricordami di mandarla al proprietario di casa.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;7&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; fotografare il vetro crepato<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;11&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; mandarla al proprietario di casa

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fot/immagin + vetro/finestr · 2026-12-10T07:00 | fotografare il vetro crepato · 2026-12-10T07:00 | correct alarm |
| fot/immagin + vetro/finestr + proprietari/padron · 2026-12-10T11:00 | — | missed |
| — | mandarla al proprietario di casa · 2026-12-10T11:00 | extra alarm |

#### phrase-standalone

REMIND: domani alle 07:00 &#124; fotografare il vetro crepato<br>REMIND: domani alle 11:00 &#124; mandarla al proprietario di casa

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fot/immagin + vetro/finestr · 2026-12-10T07:00 | fotografare il vetro crepato · 2026-12-10T07:00 | correct alarm |
| fot/immagin + vetro/finestr + proprietari/padron · 2026-12-10T11:00 | — | missed |
| — | mandarla al proprietario di casa · 2026-12-10T11:00 | extra alarm |

#### phrase-label

REMIND: Domani alle 07:00 &#124; Fotografare il vetro crepato<br>REMIND: domani alle 11:00 &#124; Mandare il vetro al proprietario di casa

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fot/immagin + vetro/finestr · 2026-12-10T07:00 | Fotografare il vetro crepato · 2026-12-10T07:00 | correct alarm |
| fot/immagin + vetro/finestr + proprietari/padron · 2026-12-10T11:00 | — | missed |
| — | Mandare il vetro al proprietario di casa · 2026-12-10T11:00 | extra alarm |

#### spoken-json

REMIND: tomorrow at 7 &#124; {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;7&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; fotografare il vetro crepato<br>REMIND: tomorrow at 11 &#124; {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;11&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; mandarla al proprietario di casa

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fot/immagin + vetro/finestr · 2026-12-10T07:00 | fotografare il vetro crepato · 2026-12-10T07:00 (review) | unnecessary review |
| fot/immagin + vetro/finestr + proprietari/padron · 2026-12-10T11:00 | — | missed |
| — | mandarla al proprietario di casa · 2026-12-10T11:00 (review) | extra review |

#### json-spoken

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;7&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Domani alle 07:00 &#124; fotografare il vetro crepato<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;11&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Domani alle 11:00 &#124; mandarla al proprietario di casa

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fot/immagin + vetro/finestr · 2026-12-10T07:00 | fotografare il vetro crepato · 2026-12-10T07:00 | correct alarm |
| fot/immagin + vetro/finestr + proprietari/padron · 2026-12-10T11:00 | — | missed |
| — | mandarla al proprietario di casa · 2026-12-10T11:00 | extra alarm |
