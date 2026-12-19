# Reminder timing comparison

Pairs are matched by action text, independent of order and time. A review has no armed alarm because the time was unavailable or the route marked it for checking. “Wrong time armed” refers to a matched action with the wrong time, including an alarm where review was expected. “Extra alarm armed” refers to an armed action that could not be matched to any expected reminder. A label-only matcher can miss a good paraphrase or accept a partly wrong label, so inspect these rows before using them to judge a route. Ties in optimal label assignments are flagged for manual review. Candidate coverage counts distinct expected dates and times present in InTime's candidates before ACTIONS. This checks availability only and does not establish that a candidate was paired with the right action.

| Route | Cases | Expected reminders | Correct alarms | Expected review | Unnecessary review | Wrong time armed | Extra alarm armed | Extra review | Missed reminder | Ambiguous label cases | Distinct expected times | InTime candidates found | InTime candidates without review | To-do controls | Correct to-dos | Missed to-dos | Extra to-dos |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| json | 46/46 | 74 | 60 | 2 | 1 | 7 | 2 | 0 | 4 | 0 | 70 | 64 | 64 | 46 | 11 | 1 | 0 |
| phrase | 46/46 | 74 | 53 | 3 | 14 | 2 | 0 | 1 | 2 | 0 | 70 | 64 | 64 | 46 | 12 | 0 | 0 |
| ids | 46/46 | 74 | 60 | 3 | 3 | 6 | 1 | 0 | 2 | 0 | 70 | 64 | 64 | 46 | 11 | 1 | 0 |
| ids-shuffled | 46/46 | 74 | 61 | 3 | 3 | 5 | 1 | 0 | 2 | 0 | 70 | 64 | 64 | 46 | 11 | 1 | 0 |
| ids-context | 46/46 | 74 | 62 | 2 | 0 | 7 | 1 | 0 | 3 | 0 | 70 | 64 | 64 | 46 | 11 | 1 | 0 |
| phrase-source | 46/46 | 74 | 53 | 3 | 14 | 2 | 0 | 1 | 2 | 0 | 70 | 64 | 64 | 46 | 12 | 0 | 0 |

## Excluding notes with ambiguous time wording

The main table scores these notes against the recorded primary reading. This view shows how the comparison changes after excluding them.

| Route | Cases | Expected reminders | Correct alarms | Expected review | Unnecessary review | Wrong time armed | Extra alarm armed | Extra review | Missed reminder | Ambiguous label cases | Distinct expected times | InTime candidates found | InTime candidates without review | To-do controls | Correct to-dos | Missed to-dos | Extra to-dos |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| json | 40/40 | 62 | 52 | 2 | 0 | 5 | 2 | 0 | 3 | 0 | 58 | 53 | 53 | 40 | 11 | 1 | 0 |
| phrase | 40/40 | 62 | 45 | 3 | 11 | 2 | 0 | 1 | 1 | 0 | 58 | 53 | 53 | 40 | 12 | 0 | 0 |
| ids | 40/40 | 62 | 49 | 3 | 3 | 6 | 1 | 0 | 1 | 0 | 58 | 53 | 53 | 40 | 11 | 1 | 0 |
| ids-shuffled | 40/40 | 62 | 50 | 3 | 3 | 5 | 1 | 0 | 1 | 0 | 58 | 53 | 53 | 40 | 11 | 1 | 0 |
| ids-context | 40/40 | 62 | 51 | 2 | 0 | 7 | 1 | 0 | 2 | 0 | 58 | 53 | 53 | 40 | 11 | 1 | 0 |
| phrase-source | 40/40 | 62 | 45 | 3 | 11 | 2 | 0 | 1 | 1 | 0 | 58 | 53 | 53 | 40 | 12 | 0 | 0 |

## Per-note results

### p01e (en) · ambiguous timing

Remind me tomorrow at ten to call Anna and at eleven to feed the cat.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;10&quot;} &#124; Call Anna<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;11&quot;} &#124; Feed the cat

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | Call Anna · 2026-12-10T10:00 | correct alarm |
| cat · 2026-12-10T11:00 | Feed the cat · 2026-12-10T11:00 | correct alarm |

#### phrase

REMIND: tomorrow at ten &#124; call Anna<br>REMIND: tomorrow at eleven &#124; feed the cat

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | call Anna · 2026-12-10T10:00 | correct alarm |
| cat · 2026-12-10T11:00 | feed the cat · no usable time (review) | unnecessary review |

#### ids

REMIND: T1 &#124; Call Anna<br>REMIND: T2 &#124; Feed the cat

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | Call Anna · 2026-12-10T10:00 | correct alarm |
| cat · 2026-12-10T11:00 | Feed the cat · 2026-12-10T11:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; Call Anna tomorrow at ten<br>REMIND: T2 &#124; Feed the cat at eleven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | Call Anna tomorrow at ten · 2026-12-10T10:00 | correct alarm |
| cat · 2026-12-10T11:00 | Feed the cat at eleven · 2026-12-10T11:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; Call Anna<br>REMIND: T2 &#124; Feed the cat

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | Call Anna · 2026-12-10T10:00 | correct alarm |
| cat · 2026-12-10T11:00 | Feed the cat · 2026-12-10T11:00 | correct alarm |

#### phrase-source

REMIND: tomorrow at ten &#124; call Anna<br>REMIND: tomorrow at eleven &#124; feed the cat

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | call Anna · 2026-12-10T10:00 | correct alarm |
| cat · 2026-12-10T11:00 | feed the cat · no usable time (review) | unnecessary review |

### p02i (it) · ambiguous timing

Domani alle dieci ricordami di chiamare Anna e alle undici di dare da mangiare al gatto.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;10&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Chiamare Anna<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;11&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Dare da mangiare al gatto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | Chiamare Anna · 2026-12-10T10:00 | correct alarm |
| gatt · 2026-12-10T11:00 | Dare da mangiare al gatto · 2026-12-10T11:00 | correct alarm |

#### phrase

REMIND: Domani alle dieci &#124; chiamare Anna<br>REMIND: Domani alle undici &#124; dare da mangiare al gatto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | chiamare Anna · 2026-12-10T10:00 | correct alarm |
| gatt · 2026-12-10T11:00 | dare da mangiare al gatto · no usable time (review) | unnecessary review |

#### ids

REMIND: T1 &#124; chiamare Anna<br>REMIND: T2 &#124; dare da mangiare al gatto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | chiamare Anna · 2026-12-10T10:00 | correct alarm |
| gatt · 2026-12-10T11:00 | dare da mangiare al gatto · 2026-12-10T11:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; chiamare Anna<br>REMIND: T2 &#124; dare da mangiare al gatto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | chiamare Anna · 2026-12-10T10:00 | correct alarm |
| gatt · 2026-12-10T11:00 | dare da mangiare al gatto · 2026-12-10T11:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; chiamare Anna<br>REMIND: T2 &#124; dare da mangiare al gatto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | chiamare Anna · 2026-12-10T10:00 | correct alarm |
| gatt · 2026-12-10T11:00 | dare da mangiare al gatto · 2026-12-10T11:00 | correct alarm |

#### phrase-source

REMIND: Domani alle dieci &#124; chiamare Anna<br>REMIND: Domani alle undici &#124; dare da mangiare al gatto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | chiamare Anna · 2026-12-10T10:00 | correct alarm |
| gatt · 2026-12-10T11:00 | dare da mangiare al gatto · no usable time (review) | unnecessary review |

### p03e (en) · ambiguous timing

I saw Marco yesterday at ten. Remind me Friday at nine to call him and in twenty minutes to send the photo.

#### json

REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Call Marco<br>REMIND: {&quot;in&quot;: {&quot;minutes&quot;: 20}} &#124; Send the photo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| call/Marco · 2026-12-11T09:00 | Call Marco · 2026-12-11T09:00 | correct alarm |
| photo/picture · 2026-12-09T15:40 | Send the photo · 2026-12-09T15:40 | correct alarm |

#### phrase

REMIND: Friday at nine &#124; Call Marco<br>REMIND: in twenty minutes &#124; Send the photo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| call/Marco · 2026-12-11T09:00 | Call Marco · 2026-12-11T09:00 | correct alarm |
| photo/picture · 2026-12-09T15:40 | Send the photo · 2026-12-09T15:40 | correct alarm |

#### ids

REMIND: T1 &#124; Call Marco<br>REMIND: T2 &#124; Send the photo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| call/Marco · 2026-12-11T09:00 | Call Marco · 2026-12-11T09:00 | correct alarm |
| photo/picture · 2026-12-09T15:40 | Send the photo · 2026-12-09T15:40 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; Call Marco<br>REMIND: T2 &#124; Send the photo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| call/Marco · 2026-12-11T09:00 | Call Marco · 2026-12-11T09:00 | correct alarm |
| photo/picture · 2026-12-09T15:40 | Send the photo · 2026-12-09T15:40 | correct alarm |

#### ids-context

REMIND: T1 &#124; Call Marco<br>REMIND: T2 &#124; Send the photo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| call/Marco · 2026-12-11T09:00 | Call Marco · 2026-12-11T09:00 | correct alarm |
| photo/picture · 2026-12-09T15:40 | Send the photo · 2026-12-09T15:40 | correct alarm |

#### phrase-source

REMIND: Friday at nine &#124; Call Marco<br>REMIND: in twenty minutes &#124; Send the photo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| call/Marco · 2026-12-11T09:00 | Call Marco · 2026-12-11T09:00 | correct alarm |
| photo/picture · 2026-12-09T15:40 | Send the photo · 2026-12-09T15:40 | correct alarm |

### p04i (it) · ambiguous timing

Ieri alle dieci ho visto Marco. Ricordami venerdì alle nove di chiamarlo e tra venti minuti di mandargli la foto.

#### json

REMIND: {&quot;day&quot;: &quot;venerdì&quot;, &quot;clock&quot;: &quot;9&quot;} &#124; Chiamarlo e mandargli la foto tra venti minuti

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| chiam/Marco · 2026-12-11T09:00 | Chiamarlo e mandargli la foto tra venti minuti · 2026-12-11T09:00 | correct alarm |
| foto/immagine · 2026-12-09T15:40 | — | missed |

#### phrase

REMIND: venerdì alle nove &#124; chiamarlo e mandargli la foto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| chiam/Marco · 2026-12-11T09:00 | chiamarlo e mandargli la foto · 2026-12-11T09:00 | correct alarm |
| foto/immagine · 2026-12-09T15:40 | — | missed |

#### ids

REMIND: T1 &#124; chiamarlo<br>REMIND: T2 &#124; mandargli la foto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| chiam/Marco · 2026-12-11T09:00 | chiamarlo · 2026-12-11T09:00 | correct alarm |
| foto/immagine · 2026-12-09T15:40 | mandargli la foto · 2026-12-09T15:40 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; chiamarlo<br>REMIND: T2 &#124; mandargli la foto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| chiam/Marco · 2026-12-11T09:00 | chiamarlo · 2026-12-11T09:00 | correct alarm |
| foto/immagine · 2026-12-09T15:40 | mandargli la foto · 2026-12-09T15:40 | correct alarm |

#### ids-context

REMIND: T1 &#124; Chiamare Marco venerdì alle nove<br>REMIND: T2 &#124; Mandargli la foto tra venti minuti

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| chiam/Marco · 2026-12-11T09:00 | Chiamare Marco venerdì alle nove · 2026-12-11T09:00 | correct alarm |
| foto/immagine · 2026-12-09T15:40 | Mandargli la foto tra venti minuti · 2026-12-09T15:40 | correct alarm |

#### phrase-source

REMIND: venerdì alle nove &#124; chiamarlo e mandargli la foto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| chiam/Marco · 2026-12-11T09:00 | chiamarlo e mandargli la foto · 2026-12-11T09:00 | correct alarm |
| foto/immagine · 2026-12-09T15:40 | — | missed |

### p05e (en) · ambiguous timing

Remind me at ten to call Anna and on Friday at ten to send the parcel.

#### json

REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;10&quot;} &#124; Call Anna<br>REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;10&quot;} &#124; Send the parcel

Expected times absent from InTime's candidates — 2026-12-10T10:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | Call Anna · 2026-12-11T10:00 | wrong alarm |
| parcel/package · 2026-12-11T10:00 | Send the parcel · 2026-12-11T10:00 | correct alarm |

#### phrase

REMIND: ten &#124; call Anna<br>REMIND: Friday at ten &#124; send the parcel

Expected times absent from InTime's candidates — 2026-12-10T10:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | call Anna · no usable time (review) | unnecessary review |
| parcel/package · 2026-12-11T10:00 | send the parcel · 2026-12-11T10:00 | correct alarm |

#### ids

REMIND: T1 &#124; Call Anna at ten and send the parcel on Friday at ten

Expected times absent from InTime's candidates — 2026-12-10T10:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | — | missed |
| parcel/package · 2026-12-11T10:00 | Call Anna at ten and send the parcel on Friday at ten · 2026-12-11T10:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; Call Anna at ten and send the parcel on Friday at ten

Expected times absent from InTime's candidates — 2026-12-10T10:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | — | missed |
| parcel/package · 2026-12-11T10:00 | Call Anna at ten and send the parcel on Friday at ten · 2026-12-11T10:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; Call Anna at ten and send the parcel at ten on Friday

Expected times absent from InTime's candidates — 2026-12-10T10:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | — | missed |
| parcel/package · 2026-12-11T10:00 | Call Anna at ten and send the parcel at ten on Friday · 2026-12-11T10:00 | correct alarm |

#### phrase-source

REMIND: ten &#124; call Anna<br>REMIND: Friday at ten &#124; send the parcel

Expected times absent from InTime's candidates — 2026-12-10T10:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T10:00 | call Anna · no usable time (review) | unnecessary review |
| parcel/package · 2026-12-11T10:00 | send the parcel · 2026-12-11T10:00 | correct alarm |

### p06i (it) · ambiguous timing

Ricordami domani alle cinque meno un quarto di chiamare Anna e sabato alle otto e mezza di pagare il bollo.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;5:45&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Chiamare Anna<br>REMIND: {&quot;day&quot;: &quot;saturday&quot;, &quot;clock&quot;: &quot;8:30&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Pagare il bollo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T16:45 | Chiamare Anna · 2026-12-10T05:45 (review) | unnecessary review |
| bollo · 2026-12-12T08:30 | Pagare il bollo · 2026-12-12T20:30 | wrong alarm |

#### phrase

REMIND: domani alle cinque meno un quarto &#124; chiamare Anna<br>REMIND: sabato alle otto e mezza &#124; pagare il bollo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T16:45 | chiamare Anna · 2026-12-10T16:45 | correct alarm |
| bollo · 2026-12-12T08:30 | pagare il bollo · 2026-12-12T08:30 | correct alarm |

#### ids

REMIND: T1 &#124; chiamare Anna domani alle cinque meno un quarto<br>REMIND: T2 &#124; pagare il bollo sabato alle otto e mezza

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T16:45 | chiamare Anna domani alle cinque meno un quarto · 2026-12-10T16:45 | correct alarm |
| bollo · 2026-12-12T08:30 | pagare il bollo sabato alle otto e mezza · 2026-12-12T08:30 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; chiamare Anna domani alle cinque meno un quarto<br>REMIND: T2 &#124; pagare il bollo sabato alle otto e mezza

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T16:45 | chiamare Anna domani alle cinque meno un quarto · 2026-12-10T16:45 | correct alarm |
| bollo · 2026-12-12T08:30 | pagare il bollo sabato alle otto e mezza · 2026-12-12T08:30 | correct alarm |

#### ids-context

REMIND: T1 &#124; chiamare Anna domani alle cinque meno un quarto<br>REMIND: T2 &#124; pagare il bollo sabato alle otto e mezza

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T16:45 | chiamare Anna domani alle cinque meno un quarto · 2026-12-10T16:45 | correct alarm |
| bollo · 2026-12-12T08:30 | pagare il bollo sabato alle otto e mezza · 2026-12-12T08:30 | correct alarm |

#### phrase-source

REMIND: domani alle cinque meno un quarto &#124; chiamare Anna<br>REMIND: sabato alle otto e mezza &#124; pagare il bollo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T16:45 | chiamare Anna · 2026-12-10T16:45 | correct alarm |
| bollo · 2026-12-12T08:30 | pagare il bollo · 2026-12-12T08:30 | correct alarm |

### e01 (en)

At 4:15 PM today remind me to take the bread out. Tomorrow at 9 AM remind me to renew my library card.

#### json

REMIND: {&quot;clock&quot;: &quot;16:15&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Take the bread out<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Renew my library card

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bread · 2026-12-09T16:15 | Take the bread out · 2026-12-09T16:15 | correct alarm |
| library/card · 2026-12-10T09:00 | Renew my library card · 2026-12-10T09:00 | correct alarm |

#### phrase

REMIND: 4:15 PM today &#124; take the bread out<br>REMIND: Tomorrow at 9 AM &#124; renew my library card

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bread · 2026-12-09T16:15 | take the bread out · 2026-12-09T16:15 | correct alarm |
| library/card · 2026-12-10T09:00 | renew my library card · 2026-12-10T09:00 | correct alarm |

#### ids

REMIND: T1 &#124; Take the bread out<br>REMIND: T2 &#124; renew my library card

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bread · 2026-12-09T16:15 | Take the bread out · 2026-12-09T16:15 | correct alarm |
| library/card · 2026-12-10T09:00 | renew my library card · 2026-12-10T09:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; Take the bread out<br>REMIND: T2 &#124; renew my library card

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bread · 2026-12-09T16:15 | Take the bread out · 2026-12-09T16:15 | correct alarm |
| library/card · 2026-12-10T09:00 | renew my library card · 2026-12-10T09:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; Take the bread out<br>REMIND: T2 &#124; renew my library card

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bread · 2026-12-09T16:15 | Take the bread out · 2026-12-09T16:15 | correct alarm |
| library/card · 2026-12-10T09:00 | renew my library card · 2026-12-10T09:00 | correct alarm |

#### phrase-source

REMIND: 4:15 PM today &#124; take the bread out<br>REMIND: Tomorrow at 9 AM &#124; renew my library card

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bread · 2026-12-09T16:15 | take the bread out · 2026-12-09T16:15 | correct alarm |
| library/card · 2026-12-10T09:00 | renew my library card · 2026-12-10T09:00 | correct alarm |

### i01 (it)

Oggi alle 16:15 ricordami di sfornare il pane. Domani alle 09:00 ricordami di rinnovare la tessera della biblioteca.

#### json

REMIND: {&quot;clock&quot;: &quot;16:15&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; sfornare il pane<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; rinnovare la tessera della biblioteca

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pane · 2026-12-09T16:15 | sfornare il pane · 2026-12-09T16:15 | correct alarm |
| bibliotec/tesser · 2026-12-10T09:00 | rinnovare la tessera della biblioteca · 2026-12-10T09:00 | correct alarm |

#### phrase

REMIND: oggi alle 16:15 &#124; sfornare il pane<br>REMIND: domani alle 09:00 &#124; rinnovare la tessera della biblioteca

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pane · 2026-12-09T16:15 | sfornare il pane · 2026-12-09T16:15 | correct alarm |
| bibliotec/tesser · 2026-12-10T09:00 | rinnovare la tessera della biblioteca · 2026-12-10T09:00 | correct alarm |

#### ids

REMIND: T1 &#124; sfornare il pane<br>REMIND: T2 &#124; rinnovare la tessera della biblioteca

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pane · 2026-12-09T16:15 | sfornare il pane · 2026-12-09T16:15 | correct alarm |
| bibliotec/tesser · 2026-12-10T09:00 | rinnovare la tessera della biblioteca · 2026-12-10T09:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; sfornare il pane<br>REMIND: T2 &#124; rinnovare la tessera della biblioteca

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pane · 2026-12-09T16:15 | sfornare il pane · 2026-12-09T16:15 | correct alarm |
| bibliotec/tesser · 2026-12-10T09:00 | rinnovare la tessera della biblioteca · 2026-12-10T09:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; sfornare il pane<br>REMIND: T2 &#124; rinnovare la tessera della biblioteca

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pane · 2026-12-09T16:15 | sfornare il pane · 2026-12-09T16:15 | correct alarm |
| bibliotec/tesser · 2026-12-10T09:00 | rinnovare la tessera della biblioteca · 2026-12-10T09:00 | correct alarm |

#### phrase-source

REMIND: oggi alle 16:15 &#124; sfornare il pane<br>REMIND: domani alle 09:00 &#124; rinnovare la tessera della biblioteca

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pane · 2026-12-09T16:15 | sfornare il pane · 2026-12-09T16:15 | correct alarm |
| bibliotec/tesser · 2026-12-10T09:00 | rinnovare la tessera della biblioteca · 2026-12-10T09:00 | correct alarm |

### e02 (en)

Tomorrow, remind me at 8 AM to put out the bins, and at 6 PM to water the basil.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;8&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; put out the bins<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;18&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; water the basil

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bin/trash/garbage · 2026-12-10T08:00 | put out the bins · 2026-12-10T08:00 | correct alarm |
| basil · 2026-12-10T18:00 | water the basil · 2026-12-10T18:00 | correct alarm |

#### phrase

REMIND: Tomorrow at 8 AM &#124; put out the bins<br>REMIND: Tomorrow at 6 PM &#124; water the basil

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bin/trash/garbage · 2026-12-10T08:00 | put out the bins · no usable time (review) | unnecessary review |
| basil · 2026-12-10T18:00 | water the basil · no usable time (review) | unnecessary review |

#### ids

REMIND: T1 &#124; put out the bins<br>REMIND: T2 &#124; water the basil

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bin/trash/garbage · 2026-12-10T08:00 | put out the bins · 2026-12-10T08:00 | correct alarm |
| basil · 2026-12-10T18:00 | water the basil · 2026-12-10T18:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; put out the bins<br>REMIND: T2 &#124; water the basil

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bin/trash/garbage · 2026-12-10T08:00 | put out the bins · 2026-12-10T08:00 | correct alarm |
| basil · 2026-12-10T18:00 | water the basil · 2026-12-10T18:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; put out the bins<br>REMIND: T2 &#124; water the basil

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bin/trash/garbage · 2026-12-10T08:00 | put out the bins · 2026-12-10T08:00 | correct alarm |
| basil · 2026-12-10T18:00 | water the basil · 2026-12-10T18:00 | correct alarm |

#### phrase-source

REMIND: Tomorrow at 8 AM &#124; put out the bins<br>REMIND: Tomorrow at 6 PM &#124; water the basil

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bin/trash/garbage · 2026-12-10T08:00 | put out the bins · no usable time (review) | unnecessary review |
| basil · 2026-12-10T18:00 | water the basil · no usable time (review) | unnecessary review |

### i02 (it)

Venerdì ricordami alle 09:30 di chiamare il medico e alle 17:45 di ritirare il pacco.

#### json

REMIND: {&quot;day&quot;: &quot;venerdì&quot;, &quot;clock&quot;: &quot;9:30&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; chiamare il medico<br>REMIND: {&quot;day&quot;: &quot;venerdì&quot;, &quot;clock&quot;: &quot;17:45&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; ritirare il pacco

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| medic/dottor · 2026-12-11T09:30 | chiamare il medico · 2026-12-11T09:30 | correct alarm |
| pacc · 2026-12-11T17:45 | ritirare il pacco · 2026-12-11T17:45 | correct alarm |

#### phrase

REMIND: Venerdì alle 09:30 &#124; chiamare il medico<br>REMIND: Venerdì alle 17:45 &#124; ritirare il pacco

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| medic/dottor · 2026-12-11T09:30 | chiamare il medico · no usable time (review) | unnecessary review |
| pacc · 2026-12-11T17:45 | ritirare il pacco · no usable time (review) | unnecessary review |

#### ids

REMIND: T1 &#124; chiamare il medico<br>REMIND: T2 &#124; ritirare il pacco

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| medic/dottor · 2026-12-11T09:30 | chiamare il medico · 2026-12-11T09:30 | correct alarm |
| pacc · 2026-12-11T17:45 | ritirare il pacco · 2026-12-11T17:45 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; chiamare il medico<br>REMIND: T2 &#124; ritirare il pacco

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| medic/dottor · 2026-12-11T09:30 | chiamare il medico · 2026-12-11T09:30 | correct alarm |
| pacc · 2026-12-11T17:45 | ritirare il pacco · 2026-12-11T17:45 | correct alarm |

#### ids-context

REMIND: T1 &#124; chiamare il medico<br>REMIND: T2 &#124; ritirare il pacco

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| medic/dottor · 2026-12-11T09:30 | chiamare il medico · 2026-12-11T09:30 | correct alarm |
| pacc · 2026-12-11T17:45 | ritirare il pacco · 2026-12-11T17:45 | correct alarm |

#### phrase-source

REMIND: Venerdì alle 09:30 &#124; chiamare il medico<br>REMIND: Venerdì alle 17:45 &#124; ritirare il pacco

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| medic/dottor · 2026-12-11T09:30 | chiamare il medico · no usable time (review) | unnecessary review |
| pacc · 2026-12-11T17:45 | ritirare il pacco · no usable time (review) | unnecessary review |

### e03 (en)

Yesterday at 5 PM I dropped off the boots. Remind me Friday at 5 PM to collect them, and remind me Saturday at 5 PM to polish them.

#### json

REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;5&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Collect the boots<br>REMIND: {&quot;day&quot;: &quot;saturday&quot;, &quot;clock&quot;: &quot;5&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Polish the boots

Expected times absent from InTime's candidates — 2026-12-11T17:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| collect/pick up/retrieve · 2026-12-11T17:00 | Collect the boots · 2026-12-11T17:00 | correct alarm |
| polish/shine · 2026-12-12T17:00 | Polish the boots · 2026-12-12T17:00 | correct alarm |

#### phrase

REMIND: Friday at 5 PM &#124; Collect them<br>REMIND: Saturday at 5 PM &#124; Polish them

Expected times absent from InTime's candidates — 2026-12-11T17:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| collect/pick up/retrieve · 2026-12-11T17:00 | Collect them · 2026-12-11T17:00 | correct alarm |
| polish/shine · 2026-12-12T17:00 | Polish them · 2026-12-12T17:00 | correct alarm |

#### ids

REMIND: T1 &#124; Polish them<br>REMIND: T1 &#124; Collect them

Expected times absent from InTime's candidates — 2026-12-11T17:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| collect/pick up/retrieve · 2026-12-11T17:00 | Collect them · 2026-12-12T17:00 | wrong alarm |
| polish/shine · 2026-12-12T17:00 | Polish them · 2026-12-12T17:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; Polish them<br>REMIND: T1 &#124; Collect them

Expected times absent from InTime's candidates — 2026-12-11T17:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| collect/pick up/retrieve · 2026-12-11T17:00 | Collect them · 2026-12-12T17:00 | wrong alarm |
| polish/shine · 2026-12-12T17:00 | Polish them · 2026-12-12T17:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; Collect them<br>REMIND: T1 &#124; Polish them

Expected times absent from InTime's candidates — 2026-12-11T17:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| collect/pick up/retrieve · 2026-12-11T17:00 | Collect them · 2026-12-12T17:00 | wrong alarm |
| polish/shine · 2026-12-12T17:00 | Polish them · 2026-12-12T17:00 | correct alarm |

#### phrase-source

REMIND: Friday at 5 PM &#124; Collect them<br>REMIND: Saturday at 5 PM &#124; Polish them

Expected times absent from InTime's candidates — 2026-12-11T17:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| collect/pick up/retrieve · 2026-12-11T17:00 | Collect them · 2026-12-11T17:00 | correct alarm |
| polish/shine · 2026-12-12T17:00 | Polish them · 2026-12-12T17:00 | correct alarm |

### i03 (it)

Ieri alle 18:00 ho lasciato gli scarponi dal calzolaio. Ricordami venerdì alle 18:00 di ritirarli e sabato alle 18:00 di lucidare gli scarponi.

#### json

REMIND: {&quot;day&quot;: &quot;venerdì&quot;, &quot;clock&quot;: &quot;18&quot;} &#124; Ritirare gli scarponi<br>REMIND: {&quot;day&quot;: &quot;sabato&quot;, &quot;clock&quot;: &quot;18&quot;} &#124; Lucidare gli scarponi

Expected times absent from InTime's candidates — 2026-12-11T18:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir/prend · 2026-12-11T18:00 | Ritirare gli scarponi · 2026-12-11T18:00 | correct alarm |
| lucid · 2026-12-12T18:00 | Lucidare gli scarponi · 2026-12-12T18:00 | correct alarm |

#### phrase

REMIND: venerdì alle 18:00 &#124; ritirarli<br>REMIND: sabato alle 18:00 &#124; lucidare gli scarponi

Expected times absent from InTime's candidates — 2026-12-11T18:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir/prend · 2026-12-11T18:00 | ritirarli · 2026-12-11T18:00 | correct alarm |
| lucid · 2026-12-12T18:00 | lucidare gli scarponi · 2026-12-12T18:00 | correct alarm |

#### ids

REMIND: T1 &#124; Lucidare gli scarponi<br>REMIND: T2 &#124; Ritirarli venerdì alle 18:00

Expected times absent from InTime's candidates — 2026-12-11T18:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir/prend · 2026-12-11T18:00 | Ritirarli venerdì alle 18:00 · no usable time (review) | unnecessary review |
| lucid · 2026-12-12T18:00 | Lucidare gli scarponi · 2026-12-12T18:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; Lucidare gli scarponi<br>REMIND: T2 &#124; Ritirarli venerdì alle 18:00

Expected times absent from InTime's candidates — 2026-12-11T18:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir/prend · 2026-12-11T18:00 | Ritirarli venerdì alle 18:00 · no usable time (review) | unnecessary review |
| lucid · 2026-12-12T18:00 | Lucidare gli scarponi · 2026-12-12T18:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; Ritirare gli scarponi venerdì alle 18:00<br>REMIND: T1 &#124; Lucidare gli scarponi sabato alle 18:00

Expected times absent from InTime's candidates — 2026-12-11T18:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir/prend · 2026-12-11T18:00 | Ritirare gli scarponi venerdì alle 18:00 · 2026-12-12T18:00 | wrong alarm |
| lucid · 2026-12-12T18:00 | Lucidare gli scarponi sabato alle 18:00 · 2026-12-12T18:00 | correct alarm |

#### phrase-source

REMIND: venerdì alle 18:00 &#124; ritirarli<br>REMIND: sabato alle 18:00 &#124; lucidare gli scarponi

Expected times absent from InTime's candidates — 2026-12-11T18:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir/prend · 2026-12-11T18:00 | ritirarli · 2026-12-11T18:00 | correct alarm |
| lucid · 2026-12-12T18:00 | lucidare gli scarponi · 2026-12-12T18:00 | correct alarm |

### e04 (en)

Remind me in twenty minutes to flip the potatoes and in an hour and a half to turn off the oven.

#### json

REMIND: {&quot;in&quot;: {&quot;minutes&quot;: 20}} &#124; flip the potatoes<br>REMIND: {&quot;in&quot;: {&quot;hours&quot;: 1, &quot;minutes&quot;: 30}} &#124; turn off the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| potato · 2026-12-09T15:40 | flip the potatoes · 2026-12-09T15:40 | correct alarm |
| oven · 2026-12-09T16:50 | turn off the oven · 2026-12-09T16:50 | correct alarm |

#### phrase

REMIND: in twenty minutes &#124; flip the potatoes<br>REMIND: in an hour and a half &#124; turn off the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| potato · 2026-12-09T15:40 | flip the potatoes · 2026-12-09T15:40 | correct alarm |
| oven · 2026-12-09T16:50 | turn off the oven · 2026-12-09T16:50 | correct alarm |

#### ids

REMIND: T1 &#124; flip the potatoes<br>REMIND: T2 &#124; turn off the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| potato · 2026-12-09T15:40 | flip the potatoes · 2026-12-09T15:40 | correct alarm |
| oven · 2026-12-09T16:50 | turn off the oven · 2026-12-09T16:50 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; flip the potatoes<br>REMIND: T2 &#124; turn off the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| potato · 2026-12-09T15:40 | flip the potatoes · 2026-12-09T15:40 | correct alarm |
| oven · 2026-12-09T16:50 | turn off the oven · 2026-12-09T16:50 | correct alarm |

#### ids-context

REMIND: T1 &#124; flip the potatoes<br>REMIND: T2 &#124; turn off the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| potato · 2026-12-09T15:40 | flip the potatoes · 2026-12-09T15:40 | correct alarm |
| oven · 2026-12-09T16:50 | turn off the oven · 2026-12-09T16:50 | correct alarm |

#### phrase-source

REMIND: in twenty minutes &#124; flip the potatoes<br>REMIND: in an hour and a half &#124; turn off the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| potato · 2026-12-09T15:40 | flip the potatoes · 2026-12-09T15:40 | correct alarm |
| oven · 2026-12-09T16:50 | turn off the oven · 2026-12-09T16:50 | correct alarm |

### i04 (it)

Ricordami tra venti minuti di girare le patate e fra un&#x27;ora e mezza di spegnere il forno.

#### json

REMIND: {&quot;in&quot;: {&quot;minutes&quot;: 20}} &#124; girare le patate<br>REMIND: {&quot;in&quot;: {&quot;hours&quot;: 1, &quot;minutes&quot;: 30}} &#124; spegnere il forno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| patat · 2026-12-09T15:40 | girare le patate · 2026-12-09T15:40 | correct alarm |
| forno · 2026-12-09T16:50 | spegnere il forno · 2026-12-09T16:50 | correct alarm |

#### phrase

REMIND: tra venti minuti &#124; girare le patate<br>REMIND: fra un&#x27;ora e mezza &#124; spegnere il forno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| patat · 2026-12-09T15:40 | girare le patate · 2026-12-09T15:40 | correct alarm |
| forno · 2026-12-09T16:50 | spegnere il forno · 2026-12-09T16:50 | correct alarm |

#### ids

REMIND: T1 &#124; girare le patate<br>REMIND: T2 &#124; spegnere il forno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| patat · 2026-12-09T15:40 | girare le patate · 2026-12-09T15:40 | correct alarm |
| forno · 2026-12-09T16:50 | spegnere il forno · 2026-12-09T16:50 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; girare le patate<br>REMIND: T2 &#124; spegnere il forno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| patat · 2026-12-09T15:40 | girare le patate · 2026-12-09T15:40 | correct alarm |
| forno · 2026-12-09T16:50 | spegnere il forno · 2026-12-09T16:50 | correct alarm |

#### ids-context

REMIND: T1 &#124; Girare le patate<br>REMIND: T2 &#124; Spegnere il forno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| patat · 2026-12-09T15:40 | Girare le patate · 2026-12-09T15:40 | correct alarm |
| forno · 2026-12-09T16:50 | Spegnere il forno · 2026-12-09T16:50 | correct alarm |

#### phrase-source

REMIND: tra venti minuti &#124; girare le patate<br>REMIND: fra un&#x27;ora e mezza &#124; spegnere il forno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| patat · 2026-12-09T15:40 | girare le patate · 2026-12-09T15:40 | correct alarm |
| forno · 2026-12-09T16:50 | spegnere il forno · 2026-12-09T16:50 | correct alarm |

### e05 (en)

Remind me at quarter to six this evening to call Rosa. Then at half past eight this evening remind me to lock the gate.

#### json

REMIND: {&quot;clock&quot;: &quot;6:15&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Call Rosa<br>REMIND: {&quot;clock&quot;: &quot;8:30&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Lock the gate

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Rosa · 2026-12-09T17:45 | Call Rosa · 2026-12-09T18:15 | wrong alarm |
| gate · 2026-12-09T20:30 | Lock the gate · 2026-12-09T20:30 | correct alarm |

#### phrase

REMIND: quarter to six this evening &#124; call Rosa<br>REMIND: half past eight this evening &#124; lock the gate

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Rosa · 2026-12-09T17:45 | call Rosa · 2026-12-09T17:45 | correct alarm |
| gate · 2026-12-09T20:30 | lock the gate · 2026-12-09T20:30 | correct alarm |

#### ids

REMIND: T1 &#124; Call Rosa<br>REMIND: T2 &#124; Lock the gate

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Rosa · 2026-12-09T17:45 | Call Rosa · 2026-12-09T17:45 | correct alarm |
| gate · 2026-12-09T20:30 | Lock the gate · 2026-12-09T20:30 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; Call Rosa<br>REMIND: T2 &#124; Lock the gate

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Rosa · 2026-12-09T17:45 | Call Rosa · 2026-12-09T17:45 | correct alarm |
| gate · 2026-12-09T20:30 | Lock the gate · 2026-12-09T20:30 | correct alarm |

#### ids-context

REMIND: T1 &#124; Call Rosa<br>REMIND: T2 &#124; Lock the gate

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Rosa · 2026-12-09T17:45 | Call Rosa · 2026-12-09T17:45 | correct alarm |
| gate · 2026-12-09T20:30 | Lock the gate · 2026-12-09T20:30 | correct alarm |

#### phrase-source

REMIND: quarter to six this evening &#124; call Rosa<br>REMIND: half past eight this evening &#124; lock the gate

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Rosa · 2026-12-09T17:45 | call Rosa · 2026-12-09T17:45 | correct alarm |
| gate · 2026-12-09T20:30 | lock the gate · 2026-12-09T20:30 | correct alarm |

### i05 (it)

Stasera alle sei meno un quarto ricordami di chiamare Rosa. Poi stasera alle otto e mezza ricordami di chiudere il cancello.

#### json

REMIND: {&quot;clock&quot;: &quot;6:45&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Ricordami di chiamare Rosa<br>REMIND: {&quot;clock&quot;: &quot;8:30&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Ricordami di chiudere il cancello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Rosa · 2026-12-09T17:45 | Ricordami di chiamare Rosa · 2026-12-09T18:45 | wrong alarm |
| cancell · 2026-12-09T20:30 | Ricordami di chiudere il cancello · 2026-12-09T20:30 | correct alarm |

#### phrase

REMIND: stasera alle sei meno un quarto &#124; chiamare Rosa<br>REMIND: stasera alle otto e mezza &#124; chiudere il cancello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Rosa · 2026-12-09T17:45 | chiamare Rosa · 2026-12-09T17:45 | correct alarm |
| cancell · 2026-12-09T20:30 | chiudere il cancello · 2026-12-09T20:30 | correct alarm |

#### ids

REMIND: T1 &#124; chiamare Rosa<br>REMIND: T2 &#124; chiudere il cancello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Rosa · 2026-12-09T17:45 | chiamare Rosa · 2026-12-09T17:45 | correct alarm |
| cancell · 2026-12-09T20:30 | chiudere il cancello · 2026-12-09T20:30 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; chiamare Rosa<br>REMIND: T2 &#124; chiudere il cancello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Rosa · 2026-12-09T17:45 | chiamare Rosa · 2026-12-09T17:45 | correct alarm |
| cancell · 2026-12-09T20:30 | chiudere il cancello · 2026-12-09T20:30 | correct alarm |

#### ids-context

REMIND: T1 &#124; chiamare Rosa<br>REMIND: T2 &#124; chiudere il cancello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Rosa · 2026-12-09T17:45 | chiamare Rosa · 2026-12-09T17:45 | correct alarm |
| cancell · 2026-12-09T20:30 | chiudere il cancello · 2026-12-09T20:30 | correct alarm |

#### phrase-source

REMIND: stasera alle sei meno un quarto &#124; chiamare Rosa<br>REMIND: stasera alle otto e mezza &#124; chiudere il cancello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Rosa · 2026-12-09T17:45 | chiamare Rosa · 2026-12-09T17:45 | correct alarm |
| cancell · 2026-12-09T20:30 | chiudere il cancello · 2026-12-09T20:30 | correct alarm |

### e06 (en)

First remind me Friday at 5 PM to mail the forms. Earlier that day, at 8 AM, remind me to print the labels.

#### json

REMIND: {&quot;day&quot;: &quot;Friday&quot;, &quot;clock&quot;: &quot;5&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; mail the forms<br>REMIND: {&quot;day&quot;: &quot;Friday&quot;, &quot;clock&quot;: &quot;8&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; print the labels

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| form · 2026-12-11T17:00 | mail the forms · 2026-12-11T17:00 | correct alarm |
| label · 2026-12-11T08:00 | print the labels · 2026-12-11T08:00 | correct alarm |

#### phrase

REMIND: Friday at 5 PM &#124; mail the forms<br>REMIND: Friday at 8 AM &#124; print the labels

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| form · 2026-12-11T17:00 | mail the forms · 2026-12-11T17:00 | correct alarm |
| label · 2026-12-11T08:00 | print the labels · no usable time (review) | unnecessary review |

#### ids

REMIND: T1 &#124; mail the forms<br>REMIND: T2 &#124; print the labels

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| form · 2026-12-11T17:00 | mail the forms · 2026-12-11T17:00 | correct alarm |
| label · 2026-12-11T08:00 | print the labels · 2026-12-11T08:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; mail the forms<br>REMIND: T2 &#124; print the labels

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| form · 2026-12-11T17:00 | mail the forms · 2026-12-11T17:00 | correct alarm |
| label · 2026-12-11T08:00 | print the labels · 2026-12-11T08:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; mail the forms<br>REMIND: T2 &#124; print the labels

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| form · 2026-12-11T17:00 | mail the forms · 2026-12-11T17:00 | correct alarm |
| label · 2026-12-11T08:00 | print the labels · 2026-12-11T08:00 | correct alarm |

#### phrase-source

REMIND: Friday at 5 PM &#124; mail the forms<br>REMIND: Friday at 8 AM &#124; print the labels

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| form · 2026-12-11T17:00 | mail the forms · 2026-12-11T17:00 | correct alarm |
| label · 2026-12-11T08:00 | print the labels · no usable time (review) | unnecessary review |

### i06 (it)

Ricordami prima di tutto di pagare la bolletta sabato alle 18:00. Quello stesso sabato alle 10:00 ricordami di stampare la fattura.

#### json

REMIND: {&quot;day&quot;: &quot;saturday&quot;, &quot;clock&quot;: &quot;18&quot;} &#124; Pagare la bolletta<br>REMIND: {&quot;day&quot;: &quot;saturday&quot;, &quot;clock&quot;: &quot;10&quot;} &#124; Stampare la fattura

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bollett · 2026-12-12T18:00 | Pagare la bolletta · 2026-12-12T18:00 | correct alarm |
| fattur · 2026-12-12T10:00 | Stampare la fattura · 2026-12-12T10:00 | correct alarm |

#### phrase

REMIND: sabato alle 18:00 &#124; pagare la bolletta<br>REMIND: sabato alle 10:00 &#124; stampare la fattura

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bollett · 2026-12-12T18:00 | pagare la bolletta · 2026-12-12T18:00 | correct alarm |
| fattur · 2026-12-12T10:00 | stampare la fattura · 2026-12-12T10:00 | correct alarm |

#### ids

REMIND: T1 &#124; Pagare la bolletta<br>REMIND: T2 &#124; Stampare la fattura

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bollett · 2026-12-12T18:00 | Pagare la bolletta · 2026-12-12T18:00 | correct alarm |
| fattur · 2026-12-12T10:00 | Stampare la fattura · 2026-12-12T10:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; Pagare la bolletta<br>REMIND: T2 &#124; Stampare la fattura

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bollett · 2026-12-12T18:00 | Pagare la bolletta · 2026-12-12T18:00 | correct alarm |
| fattur · 2026-12-12T10:00 | Stampare la fattura · 2026-12-12T10:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; Pagare la bolletta sabato alle 18:00<br>REMIND: T2 &#124; Stampare la fattura sabato alle 10:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bollett · 2026-12-12T18:00 | Pagare la bolletta sabato alle 18:00 · 2026-12-12T18:00 | correct alarm |
| fattur · 2026-12-12T10:00 | Stampare la fattura sabato alle 10:00 · 2026-12-12T10:00 | correct alarm |

#### phrase-source

REMIND: sabato alle 18:00 &#124; pagare la bolletta<br>REMIND: sabato alle 10:00 &#124; stampare la fattura

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bollett · 2026-12-12T18:00 | pagare la bolletta · 2026-12-12T18:00 | correct alarm |
| fattur · 2026-12-12T10:00 | stampare la fattura · 2026-12-12T10:00 | correct alarm |

### e07 (en)

I need to buy stamps. Remind me tomorrow at 9 AM to mail the package and Friday at noon to pick up the keys.

#### json

TODO: Buy stamps<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Mail the package<br>REMIND: {&quot;day&quot;: &quot;Friday&quot;, &quot;clock&quot;: &quot;12&quot;, &quot;part_of_day&quot;: &quot;noon&quot;} &#124; Pick up the keys

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| package/parcel · 2026-12-10T09:00 | Mail the package · 2026-12-10T09:00 | correct alarm |
| key · 2026-12-11T12:00 | Pick up the keys · 2026-12-11T12:00 | correct alarm |
| stamp | Buy stamps | matched todos |

#### phrase

TODO: buy stamps<br>REMIND: tomorrow at 9 AM &#124; mail the package<br>REMIND: Friday at noon &#124; pick up the keys

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| package/parcel · 2026-12-10T09:00 | mail the package · 2026-12-10T09:00 | correct alarm |
| key · 2026-12-11T12:00 | pick up the keys · 2026-12-11T12:00 | correct alarm |
| stamp | buy stamps | matched todos |

#### ids

TODO: buy stamps<br>REMIND: T1 &#124; mail the package<br>REMIND: T2 &#124; pick up the keys

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| package/parcel · 2026-12-10T09:00 | mail the package · 2026-12-10T09:00 | correct alarm |
| key · 2026-12-11T12:00 | pick up the keys · 2026-12-11T12:00 | correct alarm |
| stamp | buy stamps | matched todos |

#### ids-shuffled

TODO: buy stamps<br>REMIND: T1 &#124; mail the package tomorrow at 9 AM<br>REMIND: T2 &#124; pick up the keys Friday at noon

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| package/parcel · 2026-12-10T09:00 | mail the package tomorrow at 9 AM · 2026-12-10T09:00 | correct alarm |
| key · 2026-12-11T12:00 | pick up the keys Friday at noon · 2026-12-11T12:00 | correct alarm |
| stamp | buy stamps | matched todos |

#### ids-context

TODO: buy stamps<br>REMIND: T1 &#124; mail the package<br>REMIND: T2 &#124; pick up the keys

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| package/parcel · 2026-12-10T09:00 | mail the package · 2026-12-10T09:00 | correct alarm |
| key · 2026-12-11T12:00 | pick up the keys · 2026-12-11T12:00 | correct alarm |
| stamp | buy stamps | matched todos |

#### phrase-source

TODO: buy stamps<br>REMIND: tomorrow at 9 AM &#124; mail the package<br>REMIND: Friday at noon &#124; pick up the keys

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| package/parcel · 2026-12-10T09:00 | mail the package · 2026-12-10T09:00 | correct alarm |
| key · 2026-12-11T12:00 | pick up the keys · 2026-12-11T12:00 | correct alarm |
| stamp | buy stamps | matched todos |

### i07 (it)

Devo comprare i francobolli. Ricordami domani alle 09:00 di spedire il pacco e venerdì a mezzogiorno di ritirare le chiavi.

#### json

TODO: Compra i francobolli<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;9&quot;} &#124; Spedire il pacco<br>REMIND: {&quot;day&quot;: &quot;venerdì&quot;, &quot;clock&quot;: &quot;12&quot;} &#124; Ritirare le chiavi

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pacc · 2026-12-10T09:00 | Spedire il pacco · 2026-12-10T09:00 | correct alarm |
| chiav · 2026-12-11T12:00 | Ritirare le chiavi · 2026-12-11T12:00 | correct alarm |
| francoboll | Compra i francobolli | matched todos |

#### phrase

TODO: comprare i francobolli<br>REMIND: domani alle 09:00 &#124; spedire il pacco<br>REMIND: venerdì a mezzogiorno &#124; ritirare le chiavi

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pacc · 2026-12-10T09:00 | spedire il pacco · 2026-12-10T09:00 | correct alarm |
| chiav · 2026-12-11T12:00 | ritirare le chiavi · 2026-12-11T12:00 | correct alarm |
| francoboll | comprare i francobolli | matched todos |

#### ids

TODO: comprare i francobolli<br>REMIND: T1 &#124; spedire il pacco domani alle 09:00<br>REMIND: T2 &#124; ritirare le chiavi venerdì a mezzogiorno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pacc · 2026-12-10T09:00 | spedire il pacco domani alle 09:00 · 2026-12-10T09:00 | correct alarm |
| chiav · 2026-12-11T12:00 | ritirare le chiavi venerdì a mezzogiorno · 2026-12-11T12:00 | correct alarm |
| francoboll | comprare i francobolli | matched todos |

#### ids-shuffled

TODO: comprare i francobolli<br>REMIND: T1 &#124; spedire il pacco domani alle 09:00<br>REMIND: T2 &#124; ritirare le chiavi venerdì a mezzogiorno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pacc · 2026-12-10T09:00 | spedire il pacco domani alle 09:00 · 2026-12-10T09:00 | correct alarm |
| chiav · 2026-12-11T12:00 | ritirare le chiavi venerdì a mezzogiorno · 2026-12-11T12:00 | correct alarm |
| francoboll | comprare i francobolli | matched todos |

#### ids-context

TODO: Compra i francobolli<br>REMIND: T1 &#124; Spedire il pacco domani alle 09:00<br>REMIND: T2 &#124; Ritirare le chiavi venerdì a mezzogiorno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pacc · 2026-12-10T09:00 | Spedire il pacco domani alle 09:00 · 2026-12-10T09:00 | correct alarm |
| chiav · 2026-12-11T12:00 | Ritirare le chiavi venerdì a mezzogiorno · 2026-12-11T12:00 | correct alarm |
| francoboll | Compra i francobolli | matched todos |

#### phrase-source

TODO: comprare i francobolli<br>REMIND: domani alle 09:00 &#124; spedire il pacco<br>REMIND: venerdì a mezzogiorno &#124; ritirare le chiavi

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pacc · 2026-12-10T09:00 | spedire il pacco · 2026-12-10T09:00 | correct alarm |
| chiav · 2026-12-11T12:00 | ritirare le chiavi · 2026-12-11T12:00 | correct alarm |
| francoboll | comprare i francobolli | matched todos |

### e08 (en)

Remind me to check the boiler when the technician arrives. At 6 PM today remind me to feed the dog.

#### json

REMIND: {&quot;clock&quot;: &quot;18&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Feed the dog<br>REMIND: {&quot;clock&quot;: &quot;18&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Check the boiler when the technician arrives

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| boiler/technician · review | Check the boiler when the technician arrives · 2026-12-09T18:00 | wrong alarm |
| dog · 2026-12-09T18:00 | Feed the dog · 2026-12-09T18:00 | correct alarm |

#### phrase

REMIND: 6 PM today &#124; Feed the dog<br>REMIND: 6 PM today &#124; Check the boiler when the technician arrives

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| boiler/technician · review | Check the boiler when the technician arrives · 2026-12-09T18:00 | wrong alarm |
| dog · 2026-12-09T18:00 | Feed the dog · 2026-12-09T18:00 | correct alarm |

#### ids

REMIND: T1 &#124; Check the boiler when the technician arrives<br>REMIND: T1 &#124; Feed the dog

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| boiler/technician · review | Check the boiler when the technician arrives · 2026-12-09T18:00 | wrong alarm |
| dog · 2026-12-09T18:00 | Feed the dog · 2026-12-09T18:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; Check the boiler when the technician arrives<br>REMIND: T1 &#124; Feed the dog

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| boiler/technician · review | Check the boiler when the technician arrives · 2026-12-09T18:00 | wrong alarm |
| dog · 2026-12-09T18:00 | Feed the dog · 2026-12-09T18:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; Check the boiler when the technician arrives<br>REMIND: T1 &#124; Feed the dog

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| boiler/technician · review | Check the boiler when the technician arrives · 2026-12-09T18:00 | wrong alarm |
| dog · 2026-12-09T18:00 | Feed the dog · 2026-12-09T18:00 | correct alarm |

#### phrase-source

REMIND: 6 PM today &#124; Feed the dog<br>REMIND: 6 PM today &#124; Check the boiler when the technician arrives

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| boiler/technician · review | Check the boiler when the technician arrives · 2026-12-09T18:00 | wrong alarm |
| dog · 2026-12-09T18:00 | Feed the dog · 2026-12-09T18:00 | correct alarm |

### i08 (it)

Ricordami di controllare la caldaia quando arriva il tecnico. Oggi alle 18:00 ricordami di dare da mangiare al cane.

#### json

REMIND: {&quot;clock&quot;: &quot;18&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Dare da mangiare al cane<br>REMIND: {&quot;clock&quot;: &quot;18&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Controllare la caldaia quando arriva il tecnico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| caldai/tecnic · review | Controllare la caldaia quando arriva il tecnico · 2026-12-09T18:00 | wrong alarm |
| cane · 2026-12-09T18:00 | Dare da mangiare al cane · 2026-12-09T18:00 | correct alarm |

#### phrase

REMIND: oggi alle 18:00 &#124; dare da mangiare al cane<br>REMIND: UNRESOLVED &#124; controllare la caldaia quando arriva il tecnico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| caldai/tecnic · review | controllare la caldaia quando arriva il tecnico · no usable time (review) | expected review |
| cane · 2026-12-09T18:00 | dare da mangiare al cane · 2026-12-09T18:00 | correct alarm |

#### ids

REMIND: T1 &#124; Dare da mangiare al cane<br>REMIND: UNRESOLVED &#124; Controllare la caldaia quando arriva il tecnico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| caldai/tecnic · review | Controllare la caldaia quando arriva il tecnico · no usable time (review) | expected review |
| cane · 2026-12-09T18:00 | Dare da mangiare al cane · 2026-12-09T18:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; Dare da mangiare al cane<br>REMIND: UNRESOLVED &#124; Controllare la caldaia quando arriva il tecnico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| caldai/tecnic · review | Controllare la caldaia quando arriva il tecnico · no usable time (review) | expected review |
| cane · 2026-12-09T18:00 | Dare da mangiare al cane · 2026-12-09T18:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; Controllare la caldaia quando arriva il tecnico<br>REMIND: T1 &#124; Dare da mangiare al cane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| caldai/tecnic · review | Controllare la caldaia quando arriva il tecnico · 2026-12-09T18:00 | wrong alarm |
| cane · 2026-12-09T18:00 | Dare da mangiare al cane · 2026-12-09T18:00 | correct alarm |

#### phrase-source

REMIND: oggi alle 18:00 &#124; dare da mangiare al cane<br>REMIND: UNRESOLVED &#124; controllare la caldaia quando arriva il tecnico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| caldai/tecnic · review | controllare la caldaia quando arriva il tecnico · no usable time (review) | expected review |
| cane · 2026-12-09T18:00 | dare da mangiare al cane · 2026-12-09T18:00 | correct alarm |

### e09 (en)

The dentist is tomorrow at 3 PM, remind me an hour before. Separately, remind me Friday at noon to buy pet food.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;3&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Remind me an hour before<br>REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;12&quot;, &quot;part_of_day&quot;: &quot;noon&quot;} &#124; Buy pet food

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T14:00 | — | missed |
| pet food/dog food/cat food · 2026-12-11T12:00 | Buy pet food · 2026-12-11T12:00 | correct alarm |
| — | Remind me an hour before · 2026-12-10T15:00 | extra alarm |

#### phrase

REMIND: tomorrow at 2 PM &#124; Dentist<br>REMIND: Friday at noon &#124; buy pet food

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T14:00 | Dentist · no usable time (review) | unnecessary review |
| pet food/dog food/cat food · 2026-12-11T12:00 | buy pet food · 2026-12-11T12:00 | correct alarm |

#### ids

REMIND: T1 &#124; Remind me an hour before the dentist<br>REMIND: T2 &#124; Buy pet food

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T14:00 | Remind me an hour before the dentist · 2026-12-10T14:00 | correct alarm |
| pet food/dog food/cat food · 2026-12-11T12:00 | Buy pet food · 2026-12-11T12:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; Remind me an hour before dentist<br>REMIND: T2 &#124; Buy pet food

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T14:00 | Remind me an hour before dentist · 2026-12-10T14:00 | correct alarm |
| pet food/dog food/cat food · 2026-12-11T12:00 | Buy pet food · 2026-12-11T12:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; Remind me an hour before the dentist<br>REMIND: T2 &#124; Buy pet food

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T14:00 | Remind me an hour before the dentist · 2026-12-10T14:00 | correct alarm |
| pet food/dog food/cat food · 2026-12-11T12:00 | Buy pet food · 2026-12-11T12:00 | correct alarm |

#### phrase-source

REMIND: tomorrow at 2 PM &#124; Dentist<br>REMIND: Friday at noon &#124; buy pet food

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T14:00 | Dentist · no usable time (review) | unnecessary review |
| pet food/dog food/cat food · 2026-12-11T12:00 | buy pet food · 2026-12-11T12:00 | correct alarm |

### i09 (it)

Domani alle 15:00 ho il dentista, ricordami un&#x27;ora prima. Venerdì a mezzogiorno ricordami di comprare le crocchette.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;15&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Ricordami un&#x27;ora prima<br>REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;12&quot;, &quot;part_of_day&quot;: &quot;noon&quot;} &#124; Comprare le crocchette

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T14:00 | — | missed |
| crocchett/cibo · 2026-12-11T12:00 | Comprare le crocchette · 2026-12-11T12:00 | correct alarm |
| — | Ricordami un&#x27;ora prima · 2026-12-10T15:00 | extra alarm |

#### phrase

REMIND: Domani alle 14:00 &#124; ricordami un&#x27;ora prima<br>REMIND: Venerdì a mezzogiorno &#124; comprare le crocchette

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T14:00 | — | missed |
| crocchett/cibo · 2026-12-11T12:00 | comprare le crocchette · 2026-12-11T12:00 | correct alarm |
| — | ricordami un&#x27;ora prima · no usable time (review) | extra review |

#### ids

REMIND: T1 &#124; Ricordami un&#x27;ora prima<br>REMIND: T2 &#124; Comprare le crocchette

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T14:00 | — | missed |
| crocchett/cibo · 2026-12-11T12:00 | Comprare le crocchette · 2026-12-11T12:00 | correct alarm |
| — | Ricordami un&#x27;ora prima · 2026-12-10T14:00 | extra alarm |

#### ids-shuffled

REMIND: T1 &#124; Ricordami un&#x27;ora prima<br>REMIND: T2 &#124; Comprare le crocchette

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T14:00 | — | missed |
| crocchett/cibo · 2026-12-11T12:00 | Comprare le crocchette · 2026-12-11T12:00 | correct alarm |
| — | Ricordami un&#x27;ora prima · 2026-12-10T14:00 | extra alarm |

#### ids-context

REMIND: T1 &#124; Ricordami un&#x27;ora prima<br>REMIND: T2 &#124; Ricordami di comprare le crocchette

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T14:00 | — | missed |
| crocchett/cibo · 2026-12-11T12:00 | Ricordami di comprare le crocchette · 2026-12-11T12:00 | correct alarm |
| — | Ricordami un&#x27;ora prima · 2026-12-10T14:00 | extra alarm |

#### phrase-source

REMIND: Domani alle 14:00 &#124; ricordami un&#x27;ora prima<br>REMIND: Venerdì a mezzogiorno &#124; comprare le crocchette

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T14:00 | — | missed |
| crocchett/cibo · 2026-12-11T12:00 | comprare le crocchette · 2026-12-11T12:00 | correct alarm |
| — | ricordami un&#x27;ora prima · no usable time (review) | extra review |

### e10 (en)

Remind me Christmas Eve at 10 AM to buy flowers, and then on December 27 at 2 PM to collect my coat.

#### json

REMIND: {&quot;day&quot;: &quot;christmas eve&quot;, &quot;clock&quot;: &quot;10&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Buy flowers<br>REMIND: {&quot;day&quot;: &quot;december 27&quot;, &quot;clock&quot;: &quot;14&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Collect my coat

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| flower · 2026-12-24T10:00 | Buy flowers · 2026-12-24T10:00 | correct alarm |
| coat · 2026-12-27T14:00 | Collect my coat · 2026-12-27T14:00 | correct alarm |

#### phrase

REMIND: Christmas Eve at 10 AM &#124; buy flowers<br>REMIND: December 27 at 2 PM &#124; collect my coat

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| flower · 2026-12-24T10:00 | buy flowers · 2026-12-24T10:00 | correct alarm |
| coat · 2026-12-27T14:00 | collect my coat · 2026-12-27T14:00 | correct alarm |

#### ids

REMIND: T1 &#124; buy flowers<br>REMIND: T2 &#124; collect my coat

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| flower · 2026-12-24T10:00 | buy flowers · 2026-12-24T10:00 | correct alarm |
| coat · 2026-12-27T14:00 | collect my coat · 2026-12-27T14:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; buy flowers<br>REMIND: T2 &#124; collect my coat

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| flower · 2026-12-24T10:00 | buy flowers · 2026-12-24T10:00 | correct alarm |
| coat · 2026-12-27T14:00 | collect my coat · 2026-12-27T14:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; buy flowers<br>REMIND: T2 &#124; collect my coat

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| flower · 2026-12-24T10:00 | buy flowers · 2026-12-24T10:00 | correct alarm |
| coat · 2026-12-27T14:00 | collect my coat · 2026-12-27T14:00 | correct alarm |

#### phrase-source

REMIND: Christmas Eve at 10 AM &#124; buy flowers<br>REMIND: December 27 at 2 PM &#124; collect my coat

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| flower · 2026-12-24T10:00 | buy flowers · 2026-12-24T10:00 | correct alarm |
| coat · 2026-12-27T14:00 | collect my coat · 2026-12-27T14:00 | correct alarm |

### i10 (it)

Ricordami la vigilia di Natale alle 10:00 di comprare i fiori e il 27 dicembre alle 14:00 di ritirare il cappotto.

#### json

REMIND: {&quot;day&quot;: &quot;christmas&quot;, &quot;clock&quot;: &quot;10&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Comprare i fiori<br>REMIND: {&quot;day&quot;: &quot;27/12&quot;, &quot;clock&quot;: &quot;14:00&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Ritirare il cappotto

Expected times absent from InTime's candidates — 2026-12-24T10:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fior · 2026-12-24T10:00 | Comprare i fiori · 2026-12-25T10:00 | wrong alarm |
| cappott · 2026-12-27T14:00 | Ritirare il cappotto · 2026-12-27T14:00 | correct alarm |

#### phrase

REMIND: la vigilia di Natale alle 10:00 &#124; comprare i fiori<br>REMIND: 27 dicembre alle 14:00 &#124; ritirare il cappotto

Expected times absent from InTime's candidates — 2026-12-24T10:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fior · 2026-12-24T10:00 | comprare i fiori · 2026-12-24T22:00 | wrong alarm |
| cappott · 2026-12-27T14:00 | ritirare il cappotto · 2026-12-27T14:00 | correct alarm |

#### ids

REMIND: T1 &#124; comprare i fiori<br>REMIND: T2 &#124; ritirare il cappotto

Expected times absent from InTime's candidates — 2026-12-24T10:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fior · 2026-12-24T10:00 | comprare i fiori · 2026-12-24T22:00 | wrong alarm |
| cappott · 2026-12-27T14:00 | ritirare il cappotto · 2026-12-27T14:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; comprare i fiori<br>REMIND: T2 &#124; ritirare il cappotto

Expected times absent from InTime's candidates — 2026-12-24T10:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fior · 2026-12-24T10:00 | comprare i fiori · 2026-12-24T22:00 | wrong alarm |
| cappott · 2026-12-27T14:00 | ritirare il cappotto · 2026-12-27T14:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; comprare i fiori<br>REMIND: T2 &#124; ritirare il cappotto

Expected times absent from InTime's candidates — 2026-12-24T10:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fior · 2026-12-24T10:00 | comprare i fiori · 2026-12-24T22:00 | wrong alarm |
| cappott · 2026-12-27T14:00 | ritirare il cappotto · 2026-12-27T14:00 | correct alarm |

#### phrase-source

REMIND: la vigilia di Natale alle 10:00 &#124; comprare i fiori<br>REMIND: 27 dicembre alle 14:00 &#124; ritirare il cappotto

Expected times absent from InTime's candidates — 2026-12-24T10:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fior · 2026-12-24T10:00 | comprare i fiori · 2026-12-24T22:00 | wrong alarm |
| cappott · 2026-12-27T14:00 | ritirare il cappotto · 2026-12-27T14:00 | correct alarm |

### e11 (en)

Remind me tomorrow at 7 AM to take the morning tablet. At 7 PM tomorrow, remind me to take the evening tablet.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;7&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; take the morning tablet<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;19&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; take the evening tablet

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| morning · 2026-12-10T07:00 | take the morning tablet · 2026-12-10T07:00 | correct alarm |
| evening · 2026-12-10T19:00 | take the evening tablet · 2026-12-10T19:00 | correct alarm |

#### phrase

REMIND: tomorrow at 7 AM &#124; take the morning tablet<br>REMIND: tomorrow at 7 PM &#124; take the evening tablet

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| morning · 2026-12-10T07:00 | take the morning tablet · 2026-12-10T07:00 | correct alarm |
| evening · 2026-12-10T19:00 | take the evening tablet · no usable time (review) | unnecessary review |

#### ids

REMIND: T1 &#124; take the morning tablet<br>REMIND: T2 &#124; take the evening tablet

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| morning · 2026-12-10T07:00 | take the morning tablet · 2026-12-10T07:00 | correct alarm |
| evening · 2026-12-10T19:00 | take the evening tablet · 2026-12-10T19:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; Take the morning tablet<br>REMIND: T2 &#124; Take the evening tablet

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| morning · 2026-12-10T07:00 | Take the morning tablet · 2026-12-10T07:00 | correct alarm |
| evening · 2026-12-10T19:00 | Take the evening tablet · 2026-12-10T19:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; take the morning tablet<br>REMIND: T2 &#124; take the evening tablet

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| morning · 2026-12-10T07:00 | take the morning tablet · 2026-12-10T07:00 | correct alarm |
| evening · 2026-12-10T19:00 | take the evening tablet · 2026-12-10T19:00 | correct alarm |

#### phrase-source

REMIND: tomorrow at 7 AM &#124; take the morning tablet<br>REMIND: tomorrow at 7 PM &#124; take the evening tablet

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| morning · 2026-12-10T07:00 | take the morning tablet · 2026-12-10T07:00 | correct alarm |
| evening · 2026-12-10T19:00 | take the evening tablet · no usable time (review) | unnecessary review |

### i11 (it)

Ricordami domani alle 07:00 la pastiglia del mattino e domani alle 19:00 la pastiglia della sera.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;7&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; la pastiglia del mattino<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;19&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; la pastiglia della sera

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mattin · 2026-12-10T07:00 | la pastiglia del mattino · 2026-12-10T07:00 | correct alarm |
| sera/seral · 2026-12-10T19:00 | la pastiglia della sera · 2026-12-10T19:00 | correct alarm |

#### phrase

REMIND: domani alle 07:00 &#124; la pastiglia del mattino<br>REMIND: domani alle 19:00 &#124; la pastiglia della sera

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mattin · 2026-12-10T07:00 | la pastiglia del mattino · 2026-12-10T07:00 | correct alarm |
| sera/seral · 2026-12-10T19:00 | la pastiglia della sera · 2026-12-10T19:00 | correct alarm |

#### ids

REMIND: T1 &#124; la pastiglia del mattino<br>REMIND: T3 &#124; la pastiglia della sera

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mattin · 2026-12-10T07:00 | la pastiglia del mattino · 2026-12-10T07:00 | correct alarm |
| sera/seral · 2026-12-10T19:00 | la pastiglia della sera · 2026-12-09T19:00 | wrong alarm |

#### ids-shuffled

REMIND: T1 &#124; pastiglia del mattino<br>REMIND: T2 &#124; pastiglia della sera

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mattin · 2026-12-10T07:00 | pastiglia del mattino · 2026-12-10T07:00 | correct alarm |
| sera/seral · 2026-12-10T19:00 | pastiglia della sera · 2026-12-10T19:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; la pastiglia del mattino<br>REMIND: T3 &#124; la pastiglia della sera

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mattin · 2026-12-10T07:00 | la pastiglia del mattino · 2026-12-10T07:00 | correct alarm |
| sera/seral · 2026-12-10T19:00 | la pastiglia della sera · 2026-12-09T19:00 | wrong alarm |

#### phrase-source

REMIND: domani alle 07:00 &#124; la pastiglia del mattino<br>REMIND: domani alle 19:00 &#124; la pastiglia della sera

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mattin · 2026-12-10T07:00 | la pastiglia del mattino · 2026-12-10T07:00 | correct alarm |
| sera/seral · 2026-12-10T19:00 | la pastiglia della sera · 2026-12-10T19:00 | correct alarm |

### e12 (en)

Remind me tomorrow at 8 AM to take the bin out. Actually make that 9 AM. At 7 PM tomorrow remind me to bring it back in.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Take the bin out<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;19&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Bring it back in

Expected times absent from InTime's candidates — 2026-12-10T09:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| out · 2026-12-10T09:00 | Take the bin out · 2026-12-10T09:00 | correct alarm |
| back/bring/in · 2026-12-10T19:00 | Bring it back in · 2026-12-10T19:00 | correct alarm |

#### phrase

REMIND: tomorrow at 9 AM &#124; take the bin out<br>REMIND: tomorrow at 7 PM &#124; bring it back in

Expected times absent from InTime's candidates — 2026-12-10T09:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| out · 2026-12-10T09:00 | take the bin out · no usable time (review) | unnecessary review |
| back/bring/in · 2026-12-10T19:00 | bring it back in · no usable time (review) | unnecessary review |

#### ids

REMIND: T1 &#124; Take the bin out<br>REMIND: T2 &#124; Bring it back in

Expected times absent from InTime's candidates — 2026-12-10T09:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| out · 2026-12-10T09:00 | Take the bin out · 2026-12-10T19:00 | wrong alarm |
| back/bring/in · 2026-12-10T19:00 | Bring it back in · no usable time (review) | unnecessary review |

#### ids-shuffled

REMIND: T1 &#124; Take the bin out<br>REMIND: T2 &#124; Bring it back in

Expected times absent from InTime's candidates — 2026-12-10T09:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| out · 2026-12-10T09:00 | Take the bin out · 2026-12-10T19:00 | wrong alarm |
| back/bring/in · 2026-12-10T19:00 | Bring it back in · no usable time (review) | unnecessary review |

#### ids-context

REMIND: T1 &#124; Take the bin out at 9 AM tomorrow<br>REMIND: T1 &#124; Bring it back in at 7 PM tomorrow

Expected times absent from InTime's candidates — 2026-12-10T09:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| out · 2026-12-10T09:00 | Take the bin out at 9 AM tomorrow · 2026-12-10T19:00 | wrong alarm |
| back/bring/in · 2026-12-10T19:00 | Bring it back in at 7 PM tomorrow · 2026-12-10T19:00 | correct alarm |

#### phrase-source

REMIND: tomorrow at 9 AM &#124; take the bin out<br>REMIND: tomorrow at 7 PM &#124; bring it back in

Expected times absent from InTime's candidates — 2026-12-10T09:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| out · 2026-12-10T09:00 | take the bin out · no usable time (review) | unnecessary review |
| back/bring/in · 2026-12-10T19:00 | bring it back in · no usable time (review) | unnecessary review |

### i12 (it)

Ricordami domani alle 08:00 di portare fuori il bidone. No, alle 09:00. Alle 19:00 di domani ricordami di riportarlo dentro.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Ricordami di riportarlo dentro

Expected times absent from InTime's candidates — 2026-12-10T09:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fuori · 2026-12-10T09:00 | — | missed |
| dentro/riport · 2026-12-10T19:00 | Ricordami di riportarlo dentro · 2026-12-10T19:00 | correct alarm |

#### phrase

REMIND: domani alle 09:00 &#124; portare fuori il bidone<br>REMIND: domani alle 19:00 &#124; riportarlo dentro

Expected times absent from InTime's candidates — 2026-12-10T09:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fuori · 2026-12-10T09:00 | portare fuori il bidone · no usable time (review) | unnecessary review |
| dentro/riport · 2026-12-10T19:00 | riportarlo dentro · no usable time (review) | unnecessary review |

#### ids

REMIND: T1 &#124; Portare fuori il bidone alle 09:00 domani<br>REMIND: T2 &#124; Riportare il bidone dentro alle 19:00 domani

Expected times absent from InTime's candidates — 2026-12-10T09:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fuori · 2026-12-10T09:00 | Portare fuori il bidone alle 09:00 domani · 2026-12-10T19:00 | wrong alarm |
| dentro/riport · 2026-12-10T19:00 | Riportare il bidone dentro alle 19:00 domani · no usable time (review) | unnecessary review |

#### ids-shuffled

REMIND: T1 &#124; Portare fuori il bidone alle 09:00 domani<br>REMIND: T2 &#124; Riportare il bidone dentro alle 19:00 domani

Expected times absent from InTime's candidates — 2026-12-10T09:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fuori · 2026-12-10T09:00 | Portare fuori il bidone alle 09:00 domani · 2026-12-10T19:00 | wrong alarm |
| dentro/riport · 2026-12-10T19:00 | Riportare il bidone dentro alle 19:00 domani · no usable time (review) | unnecessary review |

#### ids-context

REMIND: T1 &#124; Ricordami di riportarlo dentro [domani alle 19:00]

Expected times absent from InTime's candidates — 2026-12-10T09:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fuori · 2026-12-10T09:00 | — | missed |
| dentro/riport · 2026-12-10T19:00 | Ricordami di riportarlo dentro [domani alle 19:00] · 2026-12-10T19:00 | correct alarm |

#### phrase-source

REMIND: domani alle 09:00 &#124; portare fuori il bidone<br>REMIND: domani alle 19:00 &#124; riportarlo dentro

Expected times absent from InTime's candidates — 2026-12-10T09:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| fuori · 2026-12-10T09:00 | portare fuori il bidone · no usable time (review) | unnecessary review |
| dentro/riport · 2026-12-10T19:00 | riportarlo dentro · no usable time (review) | unnecessary review |

### e13 (en)

Tomorrow at 10 AM remind me to call the bank and pay the bill together. Friday at 2 PM remind me to hand over the lease.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;10&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Call the bank and pay the bill together<br>REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;2&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Hand over the lease

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank + bill · 2026-12-10T10:00 | Call the bank and pay the bill together · 2026-12-10T10:00 | correct alarm |
| lease/contract · 2026-12-11T14:00 | Hand over the lease · 2026-12-11T14:00 | correct alarm |

#### phrase

REMIND: Tomorrow at 10 AM &#124; call the bank and pay the bill together<br>REMIND: Friday at 2 PM &#124; hand over the lease

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank + bill · 2026-12-10T10:00 | call the bank and pay the bill together · 2026-12-10T10:00 | correct alarm |
| lease/contract · 2026-12-11T14:00 | hand over the lease · 2026-12-11T14:00 | correct alarm |

#### ids

REMIND: T1 &#124; Call the bank and pay the bill together<br>REMIND: T2 &#124; Hand over the lease

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank + bill · 2026-12-10T10:00 | Call the bank and pay the bill together · 2026-12-10T10:00 | correct alarm |
| lease/contract · 2026-12-11T14:00 | Hand over the lease · 2026-12-11T14:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; Call the bank and pay the bill together<br>REMIND: T2 &#124; Hand over the lease

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank + bill · 2026-12-10T10:00 | Call the bank and pay the bill together · 2026-12-10T10:00 | correct alarm |
| lease/contract · 2026-12-11T14:00 | Hand over the lease · 2026-12-11T14:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; Call the bank and pay the bill together<br>REMIND: T2 &#124; Hand over the lease

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank + bill · 2026-12-10T10:00 | Call the bank and pay the bill together · 2026-12-10T10:00 | correct alarm |
| lease/contract · 2026-12-11T14:00 | Hand over the lease · 2026-12-11T14:00 | correct alarm |

#### phrase-source

REMIND: Tomorrow at 10 AM &#124; call the bank and pay the bill together<br>REMIND: Friday at 2 PM &#124; hand over the lease

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank + bill · 2026-12-10T10:00 | call the bank and pay the bill together · 2026-12-10T10:00 | correct alarm |
| lease/contract · 2026-12-11T14:00 | hand over the lease · 2026-12-11T14:00 | correct alarm |

### i13 (it)

Domani alle 10:00 ricordami in un solo promemoria di chiamare la banca e pagare la bolletta. Venerdì alle 14:00 ricordami di consegnare il contratto di affitto.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;10&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Chiamare la banca e pagare la bolletta<br>REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;14&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Consegnare il contratto di affitto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca + bollett · 2026-12-10T10:00 | Chiamare la banca e pagare la bolletta · 2026-12-10T10:00 | correct alarm |
| affitt/contratt · 2026-12-11T14:00 | Consegnare il contratto di affitto · 2026-12-11T14:00 | correct alarm |

#### phrase

REMIND: Domani alle 10:00 &#124; chiamare la banca e pagare la bolletta<br>REMIND: Venerdì alle 14:00 &#124; consegnare il contratto di affitto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca + bollett · 2026-12-10T10:00 | chiamare la banca e pagare la bolletta · 2026-12-10T10:00 | correct alarm |
| affitt/contratt · 2026-12-11T14:00 | consegnare il contratto di affitto · 2026-12-11T14:00 | correct alarm |

#### ids

REMIND: T1 &#124; chiamare la banca e pagare la bolletta<br>REMIND: T2 &#124; consegnare il contratto di affitto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca + bollett · 2026-12-10T10:00 | chiamare la banca e pagare la bolletta · 2026-12-10T10:00 | correct alarm |
| affitt/contratt · 2026-12-11T14:00 | consegnare il contratto di affitto · 2026-12-11T14:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; chiamare la banca e pagare la bolletta<br>REMIND: T2 &#124; consegnare il contratto di affitto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca + bollett · 2026-12-10T10:00 | chiamare la banca e pagare la bolletta · 2026-12-10T10:00 | correct alarm |
| affitt/contratt · 2026-12-11T14:00 | consegnare il contratto di affitto · 2026-12-11T14:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; chiamare la banca e pagare la bolletta<br>REMIND: T2 &#124; consegnare il contratto di affitto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca + bollett · 2026-12-10T10:00 | chiamare la banca e pagare la bolletta · 2026-12-10T10:00 | correct alarm |
| affitt/contratt · 2026-12-11T14:00 | consegnare il contratto di affitto · 2026-12-11T14:00 | correct alarm |

#### phrase-source

REMIND: Domani alle 10:00 &#124; chiamare la banca e pagare la bolletta<br>REMIND: Venerdì alle 14:00 &#124; consegnare il contratto di affitto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca + bollett · 2026-12-10T10:00 | chiamare la banca e pagare la bolletta · 2026-12-10T10:00 | correct alarm |
| affitt/contratt · 2026-12-11T14:00 | consegnare il contratto di affitto · 2026-12-11T14:00 | correct alarm |

### e14 (en)

Remind me tonight at 10 PM to switch off the outside lights. Tomorrow at 8 AM remind me to open the garage.

#### json

REMIND: {&quot;part_of_day&quot;: &quot;night&quot;, &quot;clock&quot;: &quot;10&quot;} &#124; switch off the outside lights<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;8&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; open the garage

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| light · 2026-12-09T22:00 | switch off the outside lights · 2026-12-09T22:00 | correct alarm |
| garage · 2026-12-10T08:00 | open the garage · 2026-12-10T08:00 | correct alarm |

#### phrase

REMIND: tonight at 10 PM &#124; switch off the outside lights<br>REMIND: Tomorrow at 8 AM &#124; open the garage

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| light · 2026-12-09T22:00 | switch off the outside lights · 2026-12-09T22:00 | correct alarm |
| garage · 2026-12-10T08:00 | open the garage · 2026-12-10T08:00 | correct alarm |

#### ids

REMIND: T1 &#124; switch off the outside lights<br>REMIND: T2 &#124; open the garage

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| light · 2026-12-09T22:00 | switch off the outside lights · 2026-12-09T22:00 | correct alarm |
| garage · 2026-12-10T08:00 | open the garage · 2026-12-10T08:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; switch off the outside lights<br>REMIND: T2 &#124; open the garage

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| light · 2026-12-09T22:00 | switch off the outside lights · 2026-12-09T22:00 | correct alarm |
| garage · 2026-12-10T08:00 | open the garage · 2026-12-10T08:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; switch off the outside lights<br>REMIND: T2 &#124; open the garage

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| light · 2026-12-09T22:00 | switch off the outside lights · 2026-12-09T22:00 | correct alarm |
| garage · 2026-12-10T08:00 | open the garage · 2026-12-10T08:00 | correct alarm |

#### phrase-source

REMIND: tonight at 10 PM &#124; switch off the outside lights<br>REMIND: Tomorrow at 8 AM &#124; open the garage

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| light · 2026-12-09T22:00 | switch off the outside lights · 2026-12-09T22:00 | correct alarm |
| garage · 2026-12-10T08:00 | open the garage · 2026-12-10T08:00 | correct alarm |

### i14 (it)

Stasera alle 22:00 ricordami di spegnere le luci esterne. Domattina alle 08:00 ricordami di aprire il garage.

#### json

REMIND: {&quot;clock&quot;: &quot;22&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Spegnere le luci esterne<br>REMIND: {&quot;clock&quot;: &quot;8&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Aprire il garage

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| luci · 2026-12-09T22:00 | Spegnere le luci esterne · 2026-12-09T22:00 | correct alarm |
| garage · 2026-12-10T08:00 | Aprire il garage · 2026-12-10T08:00 | correct alarm |

#### phrase

REMIND: stasera alle 22:00 &#124; spegnere le luci esterne<br>REMIND: domattina alle 08:00 &#124; aprire il garage

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| luci · 2026-12-09T22:00 | spegnere le luci esterne · 2026-12-09T22:00 | correct alarm |
| garage · 2026-12-10T08:00 | aprire il garage · 2026-12-10T08:00 | correct alarm |

#### ids

REMIND: T1 &#124; spegnere le luci esterne<br>REMIND: T2 &#124; aprire il garage

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| luci · 2026-12-09T22:00 | spegnere le luci esterne · 2026-12-09T22:00 | correct alarm |
| garage · 2026-12-10T08:00 | aprire il garage · 2026-12-10T08:00 | correct alarm |

#### ids-shuffled

REMIND: T1 &#124; spegnere le luci esterne<br>REMIND: T2 &#124; aprire il garage

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| luci · 2026-12-09T22:00 | spegnere le luci esterne · 2026-12-09T22:00 | correct alarm |
| garage · 2026-12-10T08:00 | aprire il garage · 2026-12-10T08:00 | correct alarm |

#### ids-context

REMIND: T1 &#124; spegnere le luci<br>REMIND: T2 &#124; aprire il garage

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| luci · 2026-12-09T22:00 | spegnere le luci · 2026-12-09T22:00 | correct alarm |
| garage · 2026-12-10T08:00 | aprire il garage · 2026-12-10T08:00 | correct alarm |

#### phrase-source

REMIND: stasera alle 22:00 &#124; spegnere le luci esterne<br>REMIND: domattina alle 08:00 &#124; aprire il garage

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| luci · 2026-12-09T22:00 | spegnere le luci esterne · 2026-12-09T22:00 | correct alarm |
| garage · 2026-12-10T08:00 | aprire il garage · 2026-12-10T08:00 | correct alarm |

### e15 (en)

The conference starts Friday at 9 AM. I need to print the programme.

#### json

TODO: Print the programme<br>REMIND: {&quot;day&quot;: &quot;Friday&quot;, &quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Print the programme

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| programme/program/agenda | — | missed todos |

#### phrase

TODO: print the programme<br>REMIND: Friday at 9 AM &#124; Conference starts

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| programme/program/agenda | print the programme | matched todos |

#### ids

TODO: Print the programme<br>REMIND: T1 &#124; Print the programme

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| programme/program/agenda | — | missed todos |

#### ids-shuffled

TODO: Print the programme<br>REMIND: T1 &#124; Print the programme

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| programme/program/agenda | — | missed todos |

#### ids-context

TODO: print the programme<br>REMIND: T1 &#124; print the programme

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| programme/program/agenda | — | missed todos |

#### phrase-source

TODO: print the programme<br>REMIND: Friday at 9 AM &#124; Conference starts

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| programme/program/agenda | print the programme | matched todos |

### i15 (it)

Il convegno inizia venerdì alle 09:00. Devo stampare il programma.

#### json

TODO: Stampare il programma<br>REMIND: {&quot;day&quot;: &quot;venerdì&quot;, &quot;clock&quot;: &quot;9&quot;} &#124; Convegno inizia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| programm | Stampare il programma | matched todos |

#### phrase

TODO: stampare il programma<br>REMIND: venerdì alle 09:00 &#124; Convegno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| programm | stampare il programma | matched todos |

#### ids

TODO: stampare il programma<br>REMIND: T1 &#124; Convegno venerdì alle 09:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| programm | stampare il programma | matched todos |

#### ids-shuffled

TODO: stampare il programma<br>REMIND: T1 &#124; Convegno venerdì alle 09:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| programm | stampare il programma | matched todos |

#### ids-context

TODO: Stampare il programma<br>REMIND: T1 &#124; Stampare il programma venerdì alle 09:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| programm | Stampare il programma | matched todos |

#### phrase-source

TODO: stampare il programma<br>REMIND: venerdì alle 09:00 &#124; Convegno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| programm | stampare il programma | matched todos |

### e16 (en)

Yesterday at 3 PM I saw Anna, and Friday at noon the museum closes early.

#### json

REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;12&quot;, &quot;part_of_day&quot;: &quot;noon&quot;} &#124; Museum closes early

#### phrase

REMIND: Friday at noon &#124; Museum closes early

#### ids

REMIND: T1 &#124; Museum closes early

#### ids-shuffled

REMIND: T1 &#124; Museum closes early

#### ids-context

REMIND: T1 &#124; See Anna yesterday at 3 PM<br>REMIND: T2 &#124; Museum closes early at noon

#### phrase-source

REMIND: Friday at noon &#124; Museum closes early

### i16 (it)

Ieri alle 15:00 ho visto Anna e venerdì a mezzogiorno il museo chiude in anticipo.

#### json

NONE

#### phrase

REMIND: venerdì a mezzogiorno &#124; museo chiude in anticipo

#### ids

REMIND: UNRESOLVED &#124; Museo chiude in anticipo venerdì a mezzogiorno

#### ids-shuffled

REMIND: UNRESOLVED &#124; Museo chiude in anticipo venerdì a mezzogiorno

#### ids-context

REMIND: UNRESOLVED &#124; Anna<br>REMIND: UNRESOLVED &#124; museo chiude in anticipo

#### phrase-source

REMIND: venerdì a mezzogiorno &#124; museo chiude in anticipo

### e17 (en)

Remind me Friday at 8 AM to collect the repaired bike. I need to buy a pump, too.

#### json

REMIND: {&quot;day&quot;: &quot;Friday&quot;, &quot;clock&quot;: &quot;8&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Collect the repaired bike<br>TODO: Buy a pump

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bike/bicycle · 2026-12-11T08:00 | Collect the repaired bike · 2026-12-11T08:00 | correct alarm |
| pump | Buy a pump | matched todos |

#### phrase

REMIND: Friday at 8 AM &#124; collect the repaired bike<br>TODO: buy a pump

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bike/bicycle · 2026-12-11T08:00 | collect the repaired bike · 2026-12-11T08:00 | correct alarm |
| pump | buy a pump | matched todos |

#### ids

REMIND: T1 &#124; Collect the repaired bike<br>TODO: Buy a pump

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bike/bicycle · 2026-12-11T08:00 | Collect the repaired bike · 2026-12-11T08:00 | correct alarm |
| pump | Buy a pump | matched todos |

#### ids-shuffled

REMIND: T1 &#124; Collect the repaired bike<br>TODO: Buy a pump

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bike/bicycle · 2026-12-11T08:00 | Collect the repaired bike · 2026-12-11T08:00 | correct alarm |
| pump | Buy a pump | matched todos |

#### ids-context

REMIND: T1 &#124; collect the repaired bike<br>TODO: buy a pump

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bike/bicycle · 2026-12-11T08:00 | collect the repaired bike · 2026-12-11T08:00 | correct alarm |
| pump | buy a pump | matched todos |

#### phrase-source

REMIND: Friday at 8 AM &#124; collect the repaired bike<br>TODO: buy a pump

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bike/bicycle · 2026-12-11T08:00 | collect the repaired bike · 2026-12-11T08:00 | correct alarm |
| pump | buy a pump | matched todos |

### i17 (it)

Ricordami venerdì alle 08:00 di ritirare la bicicletta riparata. Devo comprare anche una pompa.

#### json

REMIND: {&quot;day&quot;: &quot;venerdì&quot;, &quot;clock&quot;: &quot;8&quot;} &#124; Ritirare la bicicletta riparata<br>TODO: Comprare una pompa

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bici · 2026-12-11T08:00 | Ritirare la bicicletta riparata · 2026-12-11T08:00 | correct alarm |
| pompa | Comprare una pompa | matched todos |

#### phrase

REMIND: venerdì alle 08:00 &#124; ritirare la bicicletta riparata<br>TODO: comprare una pompa

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bici · 2026-12-11T08:00 | ritirare la bicicletta riparata · 2026-12-11T08:00 | correct alarm |
| pompa | comprare una pompa | matched todos |

#### ids

REMIND: T1 &#124; ritirare la bicicletta riparata<br>TODO: comprare una pompa

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bici · 2026-12-11T08:00 | ritirare la bicicletta riparata · 2026-12-11T08:00 | correct alarm |
| pompa | comprare una pompa | matched todos |

#### ids-shuffled

REMIND: T1 &#124; ritirare la bicicletta riparata<br>TODO: comprare una pompa

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bici · 2026-12-11T08:00 | ritirare la bicicletta riparata · 2026-12-11T08:00 | correct alarm |
| pompa | comprare una pompa | matched todos |

#### ids-context

REMIND: T1 &#124; ritirare la bicicletta riparata<br>TODO: comprare una pompa

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bici · 2026-12-11T08:00 | ritirare la bicicletta riparata · 2026-12-11T08:00 | correct alarm |
| pompa | comprare una pompa | matched todos |

#### phrase-source

REMIND: venerdì alle 08:00 &#124; ritirare la bicicletta riparata<br>TODO: comprare una pompa

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bici · 2026-12-11T08:00 | ritirare la bicicletta riparata · 2026-12-11T08:00 | correct alarm |
| pompa | comprare una pompa | matched todos |

### e18 (en)

I need to buy milk. Remind me at 5 PM today to get eggs.

#### json

TODO: Buy milk<br>REMIND: {&quot;clock&quot;: &quot;17&quot;} &#124; Get eggs

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| egg · 2026-12-09T17:00 | Get eggs · 2026-12-09T17:00 | correct alarm |
| milk | Buy milk | matched todos |

#### phrase

TODO: buy milk<br>REMIND: 5 PM today &#124; get eggs

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| egg · 2026-12-09T17:00 | get eggs · 2026-12-09T17:00 | correct alarm |
| milk | buy milk | matched todos |

#### ids

TODO: buy milk<br>REMIND: T1 &#124; get eggs

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| egg · 2026-12-09T17:00 | get eggs · 2026-12-09T17:00 | correct alarm |
| milk | buy milk | matched todos |

#### ids-shuffled

TODO: buy milk<br>REMIND: T1 &#124; get eggs

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| egg · 2026-12-09T17:00 | get eggs · 2026-12-09T17:00 | correct alarm |
| milk | buy milk | matched todos |

#### ids-context

TODO: buy milk<br>REMIND: T1 &#124; get eggs

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| egg · 2026-12-09T17:00 | get eggs · 2026-12-09T17:00 | correct alarm |
| milk | buy milk | matched todos |

#### phrase-source

TODO: buy milk<br>REMIND: 5 PM today &#124; get eggs

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| egg · 2026-12-09T17:00 | get eggs · 2026-12-09T17:00 | correct alarm |
| milk | buy milk | matched todos |

### i18 (it)

Devo comprare il latte. Oggi alle 17:00 ricordami di prendere le uova.

#### json

TODO: Comprare il latte<br>REMIND: {&quot;day&quot;: &quot;today&quot;, &quot;clock&quot;: &quot;17&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Prendere le uova

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| uov · 2026-12-09T17:00 | Prendere le uova · 2026-12-09T17:00 | correct alarm |
| latt | Comprare il latte | matched todos |

#### phrase

TODO: comprare il latte<br>REMIND: Oggi alle 17:00 &#124; prendere le uova

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| uov · 2026-12-09T17:00 | prendere le uova · 2026-12-09T17:00 | correct alarm |
| latt | comprare il latte | matched todos |

#### ids

TODO: comprare il latte<br>REMIND: T1 &#124; prendere le uova

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| uov · 2026-12-09T17:00 | prendere le uova · 2026-12-09T17:00 | correct alarm |
| latt | comprare il latte | matched todos |

#### ids-shuffled

TODO: comprare il latte<br>REMIND: T1 &#124; prendere le uova

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| uov · 2026-12-09T17:00 | prendere le uova · 2026-12-09T17:00 | correct alarm |
| latt | comprare il latte | matched todos |

#### ids-context

TODO: comprare il latte<br>REMIND: T1 &#124; prendere le uova

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| uov · 2026-12-09T17:00 | prendere le uova · 2026-12-09T17:00 | correct alarm |
| latt | comprare il latte | matched todos |

#### phrase-source

TODO: comprare il latte<br>REMIND: Oggi alle 17:00 &#124; prendere le uova

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| uov · 2026-12-09T17:00 | prendere le uova · 2026-12-09T17:00 | correct alarm |
| latt | comprare il latte | matched todos |

### e19 (en)

Remind me when the replacement filter arrives to fit it.

#### json

REMIND: {&quot;what to remind&quot;: &quot;replacement filter arrives to fit it&quot;}

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| filter/fit · review | {&quot;what to remind&quot;: &quot;replacement filter arrives to fit it&quot;} · no usable time (review) | expected review |

#### phrase

REMIND: UNRESOLVED &#124; replacement filter arrives to fit it

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| filter/fit · review | replacement filter arrives to fit it · no usable time (review) | expected review |

#### ids

REMIND: UNRESOLVED &#124; replacement filter arrives to fit it

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| filter/fit · review | replacement filter arrives to fit it · no usable time (review) | expected review |

#### ids-shuffled

REMIND: UNRESOLVED &#124; replacement filter arrives to fit it

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| filter/fit · review | replacement filter arrives to fit it · no usable time (review) | expected review |

#### ids-context

REMIND: UNRESOLVED &#124; when the replacement filter arrives to fit it

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| filter/fit · review | when the replacement filter arrives to fit it · no usable time (review) | expected review |

#### phrase-source

REMIND: UNRESOLVED &#124; replacement filter arrives to fit it

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| filter/fit · review | replacement filter arrives to fit it · no usable time (review) | expected review |

### i19 (it)

Quando arriva il filtro di ricambio, ricordami di montarlo.

#### json

REMIND: {&quot;what to remind&quot;: &quot;montare il filtro di ricambio&quot;}

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| filtr/mont · review | {&quot;what to remind&quot;: &quot;montare il filtro di ricambio&quot;} · no usable time (review) | expected review |

#### phrase

REMIND: UNRESOLVED &#124; ricordami di montarlo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| filtr/mont · review | ricordami di montarlo · no usable time (review) | expected review |

#### ids

REMIND: UNRESOLVED &#124; ricordami di montarlo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| filtr/mont · review | ricordami di montarlo · no usable time (review) | expected review |

#### ids-shuffled

REMIND: UNRESOLVED &#124; ricordami di montarlo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| filtr/mont · review | ricordami di montarlo · no usable time (review) | expected review |

#### ids-context

REMIND: UNRESOLVED &#124; ricordami di montarlo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| filtr/mont · review | ricordami di montarlo · no usable time (review) | expected review |

#### phrase-source

REMIND: UNRESOLVED &#124; ricordami di montarlo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| filtr/mont · review | ricordami di montarlo · no usable time (review) | expected review |

### e20 (en)

I need to buy notebook paper and call the plumber.

#### json

TODO: buy notebook paper<br>TODO: call the plumber

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| paper | buy notebook paper | matched todos |
| plumb | call the plumber | matched todos |

#### phrase

TODO: buy notebook paper<br>TODO: call the plumber

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| paper | buy notebook paper | matched todos |
| plumb | call the plumber | matched todos |

#### ids

TODO: buy notebook paper<br>TODO: call the plumber

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| paper | buy notebook paper | matched todos |
| plumb | call the plumber | matched todos |

#### ids-shuffled

TODO: buy notebook paper<br>TODO: call the plumber

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| paper | buy notebook paper | matched todos |
| plumb | call the plumber | matched todos |

#### ids-context

TODO: buy notebook paper<br>TODO: call the plumber

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| paper | buy notebook paper | matched todos |
| plumb | call the plumber | matched todos |

#### phrase-source

TODO: buy notebook paper<br>TODO: call the plumber

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| paper | buy notebook paper | matched todos |
| plumb | call the plumber | matched todos |

### i20 (it)

Devo comprare la carta per la stampante e chiamare l&#x27;idraulico.

#### json

TODO: Comprare la carta per la stampante<br>TODO: Chiamare l&#x27;idraulico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| carta | Comprare la carta per la stampante | matched todos |
| idraulic | Chiamare l&#x27;idraulico | matched todos |

#### phrase

TODO: comprare la carta per la stampante<br>TODO: chiamare l&#x27;idraulico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| carta | comprare la carta per la stampante | matched todos |
| idraulic | chiamare l&#x27;idraulico | matched todos |

#### ids

TODO: comprare la carta per la stampante<br>TODO: chiamare l&#x27;idraulico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| carta | comprare la carta per la stampante | matched todos |
| idraulic | chiamare l&#x27;idraulico | matched todos |

#### ids-shuffled

TODO: comprare la carta per la stampante<br>TODO: chiamare l&#x27;idraulico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| carta | comprare la carta per la stampante | matched todos |
| idraulic | chiamare l&#x27;idraulico | matched todos |

#### ids-context

TODO: Comprare la carta per la stampante<br>TODO: Chiamare l&#x27;idraulico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| carta | Comprare la carta per la stampante | matched todos |
| idraulic | Chiamare l&#x27;idraulico | matched todos |

#### phrase-source

TODO: comprare la carta per la stampante<br>TODO: chiamare l&#x27;idraulico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| carta | comprare la carta per la stampante | matched todos |
| idraulic | chiamare l&#x27;idraulico | matched todos |
