# Reminder timing comparison

Pairs are matched by action text, independent of order and time. A review has no armed alarm because the time was unavailable or the route marked it for checking. “Wrong time armed” refers to a matched action with the wrong time, including an alarm where review was expected. “Extra alarm armed” refers to an armed action that could not be matched to any expected reminder. A label-only matcher can miss a good paraphrase or accept a partly wrong label, so inspect these rows before using them to judge a route. Ties in optimal label assignments are flagged for manual review. Candidate coverage counts distinct expected dates and times present in InTime's candidates before ACTIONS. This checks availability only and does not establish that a candidate was paired with the right action.

| Route | Cases | Expected reminders | Correct alarms | Expected review | Unnecessary review | Wrong time armed | Extra alarm armed | Extra review | Missed reminder | Ambiguous label cases | Distinct expected times | InTime candidates found | InTime candidates without review | To-do controls | Correct to-dos | Missed to-dos | Extra to-dos |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| json | 119/119 | 75 | 61 | 0 | 9 | 2 | 2 | 0 | 3 | 0 | 75 | 68 | 68 | 119 | 55 | 17 | 26 |
| ids-clean | 119/119 | 75 | 65 | 0 | 2 | 3 | 3 | 0 | 5 | 0 | 75 | 68 | 68 | 119 | 56 | 16 | 28 |
| phrase-pieces | 119/119 | 75 | 63 | 0 | 2 | 4 | 5 | 1 | 6 | 0 | 75 | 68 | 68 | 119 | 55 | 17 | 31 |
| phrase-join-pieces | 119/119 | 75 | 64 | 0 | 2 | 5 | 4 | 0 | 4 | 0 | 75 | 68 | 68 | 119 | 58 | 14 | 31 |
| phrase-label-pieces | 119/119 | 75 | 64 | 0 | 5 | 5 | 1 | 1 | 1 | 0 | 75 | 68 | 68 | 119 | 61 | 11 | 28 |
| phrase-open | 119/119 | 75 | 65 | 0 | 0 | 4 | 5 | 1 | 6 | 0 | 75 | 68 | 68 | 119 | 55 | 17 | 31 |
| phrase-join-open | 119/119 | 75 | 65 | 0 | 0 | 6 | 4 | 0 | 4 | 0 | 75 | 68 | 68 | 119 | 58 | 14 | 31 |
| phrase-label-open | 119/119 | 75 | 67 | 0 | 0 | 7 | 1 | 1 | 1 | 0 | 75 | 68 | 68 | 119 | 61 | 11 | 28 |

## Excluding notes with ambiguous time wording

The main table scores these notes against the recorded primary reading. This view shows how the comparison changes after excluding them.

| Route | Cases | Expected reminders | Correct alarms | Expected review | Unnecessary review | Wrong time armed | Extra alarm armed | Extra review | Missed reminder | Ambiguous label cases | Distinct expected times | InTime candidates found | InTime candidates without review | To-do controls | Correct to-dos | Missed to-dos | Extra to-dos |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| json | 99/99 | 40 | 37 | 0 | 2 | 1 | 0 | 0 | 0 | 0 | 40 | 38 | 38 | 99 | 53 | 17 | 26 |
| ids-clean | 99/99 | 40 | 38 | 0 | 0 | 0 | 1 | 0 | 2 | 0 | 40 | 38 | 38 | 99 | 54 | 16 | 28 |
| phrase-pieces | 99/99 | 40 | 37 | 0 | 1 | 0 | 2 | 1 | 2 | 0 | 40 | 38 | 38 | 99 | 53 | 17 | 31 |
| phrase-join-pieces | 99/99 | 40 | 37 | 0 | 1 | 1 | 2 | 0 | 1 | 0 | 40 | 38 | 38 | 99 | 56 | 14 | 31 |
| phrase-label-pieces | 99/99 | 40 | 37 | 0 | 2 | 1 | 1 | 1 | 0 | 0 | 40 | 38 | 38 | 99 | 59 | 11 | 28 |
| phrase-open | 99/99 | 40 | 38 | 0 | 0 | 0 | 2 | 1 | 2 | 0 | 40 | 38 | 38 | 99 | 53 | 17 | 31 |
| phrase-join-open | 99/99 | 40 | 37 | 0 | 0 | 2 | 2 | 0 | 1 | 0 | 40 | 38 | 38 | 99 | 56 | 14 | 31 |
| phrase-label-open | 99/99 | 40 | 38 | 0 | 0 | 2 | 1 | 1 | 0 | 0 | 40 | 38 | 38 | 99 | 59 | 11 | 28 |

## Per-note results

### lists-n1 (en)

Had lunch with my sister today, she&#x27;s thinking of moving to Lisbon next year.

#### json

NONE

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### lists-n2 (en)

Idea for the app: the record button could pulse while it&#x27;s listening.

#### json

TODO: Idea for the app: the record button could pulse while it&#x27;s listening

#### ids-clean

TODO: Idea for the app: the record button could pulse while it&#x27;s listening

#### phrase-pieces

TODO: Idea for the app: the record button could pulse while it&#x27;s listening

#### phrase-join-pieces

TODO: Idea for the app: the record button could pulse while it&#x27;s listening

#### phrase-label-pieces

TODO: Idea for the app: the record button could pulse while it&#x27;s listening

#### phrase-open

TODO: Idea for the app: the record button could pulse while it&#x27;s listening

#### phrase-join-open

TODO: Idea for the app: the record button could pulse while it&#x27;s listening

#### phrase-label-open

TODO: Idea for the app: the record button could pulse while it&#x27;s listening

### lists-n3 (en)

The wifi password at my parents&#x27; house is the dog&#x27;s name followed by 1987.

#### json

TODO: Find the wifi password

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Find the wifi password | extra todos |

#### ids-clean

REMIND: UNRESOLVED &#124; Wifi password at my parents&#x27; house is the dog&#x27;s name followed by 1987

#### phrase-pieces

NONE

#### phrase-join-pieces

TODO: Find the wifi password

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Find the wifi password | extra todos |

#### phrase-label-pieces

TODO: Find the wifi password at my parents&#x27; house

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Find the wifi password at my parents&#x27; house | extra todos |

#### phrase-open

NONE

#### phrase-join-open

TODO: Find the wifi password

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Find the wifi password | extra todos |

#### phrase-label-open

TODO: Find the wifi password at my parents&#x27; house

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Find the wifi password at my parents&#x27; house | extra todos |

### lists-n4 (en)

I think the new Dune film is better than the first one, the sound especially.

#### json

NONE

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### lists-n5 (en)

Why do cats knock things off tables? I wonder if it&#x27;s about attention.

#### json

NONE

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### lists-n6 (en)

Paul has to renew his passport before August, he told me twice.

#### json

TODO: Paul has to renew his passport before August

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Paul has to renew his passport before August | extra todos |

#### ids-clean

TODO: Paul has to renew his passport before August

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Paul has to renew his passport before August | extra todos |

#### phrase-pieces

TODO: Paul has to renew his passport before August

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Paul has to renew his passport before August | extra todos |

#### phrase-join-pieces

TODO: Paul has to renew his passport before August

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Paul has to renew his passport before August | extra todos |

#### phrase-label-pieces

TODO: Renew Paul&#x27;s passport before August

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Renew Paul&#x27;s passport before August | extra todos |

#### phrase-open

TODO: Paul has to renew his passport before August

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Paul has to renew his passport before August | extra todos |

#### phrase-join-open

TODO: Paul has to renew his passport before August

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Paul has to renew his passport before August | extra todos |

#### phrase-label-open

TODO: Renew Paul&#x27;s passport before August

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Renew Paul&#x27;s passport before August | extra todos |

### lists-n7 (en)

The meeting yesterday went on until seven, nobody agreed on anything.

#### json

NONE

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### lists-n8 (en)

So um, the train was late again this morning, twenty minutes, uh, third time this week.

#### json

REMIND: {&quot;in&quot;: {&quot;minutes&quot;: 20}} &#124; Train late this morning

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### lists-n9 (en)

The pharmacy on Via Roma is open on Sundays from nine to one.

#### json

NONE

#### ids-clean

REMIND: T1 &#124; Pharmacy on Via Roma is open from nine to one

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### lists-n10 (en)

Things I liked about the hotel. The view. The breakfast. The quiet room at the back.

#### json

NONE

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### lists-n11 (en)

My favourite pasta sauce. Tomatoes, garlic, a bit of chilli. Olive oil at the end.

#### json

NONE

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### lists-n12 (en)

Sarah said the kids need new shoes, a winter coat and gloves before school starts.

#### json

TODO: Get new shoes<br>TODO: Get a winter coat<br>TODO: Get gloves

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Get new shoes | extra todos |
| — | Get a winter coat | extra todos |
| — | Get gloves | extra todos |

#### ids-clean

TODO: Get new shoes<br>TODO: Get a winter coat<br>TODO: Get gloves

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Get new shoes | extra todos |
| — | Get a winter coat | extra todos |
| — | Get gloves | extra todos |

#### phrase-pieces

TODO: Get new shoes<br>TODO: Get a winter coat<br>TODO: Get gloves

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Get new shoes | extra todos |
| — | Get a winter coat | extra todos |
| — | Get gloves | extra todos |

#### phrase-join-pieces

TODO: Get new shoes<br>TODO: Get a winter coat<br>TODO: Get gloves

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Get new shoes | extra todos |
| — | Get a winter coat | extra todos |
| — | Get gloves | extra todos |

#### phrase-label-pieces

TODO: Get new shoes<br>TODO: Get a winter coat<br>TODO: Get gloves

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Get new shoes | extra todos |
| — | Get a winter coat | extra todos |
| — | Get gloves | extra todos |

#### phrase-open

TODO: Get new shoes<br>TODO: Get a winter coat<br>TODO: Get gloves

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Get new shoes | extra todos |
| — | Get a winter coat | extra todos |
| — | Get gloves | extra todos |

#### phrase-join-open

TODO: Get new shoes<br>TODO: Get a winter coat<br>TODO: Get gloves

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Get new shoes | extra todos |
| — | Get a winter coat | extra todos |
| — | Get gloves | extra todos |

#### phrase-label-open

TODO: Get new shoes<br>TODO: Get a winter coat<br>TODO: Get gloves

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Get new shoes | extra todos |
| — | Get a winter coat | extra todos |
| — | Get gloves | extra todos |

### lists-n13 (en)

Finally fixed the leaking tap, it was just the washer.

#### json

NONE

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### lists-n14 (en)

How to bleed the radiators. Turn off the heating. Open the valve with the key. Close it when water comes out.

#### json

TODO: Bleed the radiators<br>REMIND: {&quot;what&quot;: &quot;Turn off the heating&quot;, &quot;when&quot;: {&quot;part_of_day&quot;: &quot;afternoon&quot;}}

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Bleed the radiators | extra todos |

#### ids-clean

TODO: Bleed the radiators<br>TODO: Turn off the heating<br>TODO: Open the valve with the key<br>TODO: Close the valve when water comes out

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Bleed the radiators | extra todos |
| — | Turn off the heating | extra todos |
| — | Open the valve with the key | extra todos |
| — | Close the valve when water comes out | extra todos |

#### phrase-pieces

TODO: Bleed the radiators<br>TODO: Turn off the heating<br>TODO: Open the valve with the key<br>TODO: Close it when water comes out

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Bleed the radiators | extra todos |
| — | Turn off the heating | extra todos |
| — | Open the valve with the key | extra todos |
| — | Close it when water comes out | extra todos |

#### phrase-join-pieces

TODO: Bleed the radiators<br>TODO: Turn off the heating<br>TODO: Open the valve with the key<br>TODO: Close it when water comes out

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Bleed the radiators | extra todos |
| — | Turn off the heating | extra todos |
| — | Open the valve with the key | extra todos |
| — | Close it when water comes out | extra todos |

#### phrase-label-pieces

TODO: Bleed the radiators<br>TODO: Turn off the heating<br>TODO: Open the valve with the key<br>TODO: Close the valve when water comes out

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Bleed the radiators | extra todos |
| — | Turn off the heating | extra todos |
| — | Open the valve with the key | extra todos |
| — | Close the valve when water comes out | extra todos |

#### phrase-open

TODO: Bleed the radiators<br>TODO: Turn off the heating<br>TODO: Open the valve with the key<br>TODO: Close it when water comes out

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Bleed the radiators | extra todos |
| — | Turn off the heating | extra todos |
| — | Open the valve with the key | extra todos |
| — | Close it when water comes out | extra todos |

#### phrase-join-open

TODO: Bleed the radiators<br>TODO: Turn off the heating<br>TODO: Open the valve with the key<br>TODO: Close it when water comes out

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Bleed the radiators | extra todos |
| — | Turn off the heating | extra todos |
| — | Open the valve with the key | extra todos |
| — | Close it when water comes out | extra todos |

#### phrase-label-open

TODO: Bleed the radiators<br>TODO: Turn off the heating<br>TODO: Open the valve with the key<br>TODO: Close the valve when water comes out

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Bleed the radiators | extra todos |
| — | Turn off the heating | extra todos |
| — | Open the valve with the key | extra todos |
| — | Close the valve when water comes out | extra todos |

### lists-n15 (it)

Oggi pomeriggio ho visto Giorgio, è tornato dal Giappone e dice che Kyoto è bellissima.

#### json

NONE

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### lists-n16 (it)

Idea per un racconto: un faro che si accende solo quando nessuno guarda.

#### json

NONE

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### lists-n17 (it)

Il codice del garage è sette tre otto due.

#### json

TODO: Ricordare il codice del garage: sette tre otto due

#### ids-clean

NONE

#### phrase-pieces

TODO: Ricordati il codice del garage: sette tre otto due

#### phrase-join-pieces

NONE

#### phrase-label-pieces

TODO: Memorizzare il codice del garage sette tre otto due

#### phrase-open

TODO: Ricordati il codice del garage: sette tre otto due

#### phrase-join-open

NONE

#### phrase-label-open

TODO: Memorizzare il codice del garage sette tre otto due

### lists-n18 (it)

Secondo me il nuovo ristorante in piazza è troppo caro per quello che offre.

#### json

NONE

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### lists-n19 (it)

Mia madre deve fare le analisi del sangue giovedì mattina.

#### json

TODO: Fare le analisi del sangue<br>REMIND: {&quot;day&quot;: &quot;giovedì&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Le analisi del sangue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Fare le analisi del sangue | extra todos |

#### ids-clean

TODO: Fare le analisi del sangue<br>REMIND: T1 &#124; Le analisi del sangue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Fare le analisi del sangue | extra todos |

#### phrase-pieces

TODO: fare le analisi del sangue<br>REMIND: giovedì mattina &#124; Mia madre deve fare le analisi del sangue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | fare le analisi del sangue | extra todos |

#### phrase-join-pieces

TODO: Mia madre deve fare le analisi del sangue giovedì mattina

#### phrase-label-pieces

TODO: Fare le analisi del sangue<br>REMIND: giovedì mattina &#124; Fare le analisi del sangue

#### phrase-open

TODO: fare le analisi del sangue<br>REMIND: giovedì mattina &#124; Mia madre deve fare le analisi del sangue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | fare le analisi del sangue | extra todos |

#### phrase-join-open

TODO: Mia madre deve fare le analisi del sangue giovedì mattina

#### phrase-label-open

TODO: Fare le analisi del sangue<br>REMIND: giovedì mattina &#124; Fare le analisi del sangue

### lists-n20 (it)

Ieri alle otto è venuto l&#x27;idraulico e ha cambiato il sifone.

#### json

NONE

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### lists-n21 (it)

Allora, gli ingredienti del ragù. Carne macinata. Sedano, carota, cipolla. Vino rosso, passata.

#### json

TODO: Compra carne macinata<br>TODO: Compra sedano<br>TODO: Compra carota<br>TODO: Compra cipolla<br>TODO: Compra vino rosso<br>TODO: Compra passata

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Compra carne macinata | extra todos |
| — | Compra sedano | extra todos |
| — | Compra carota | extra todos |
| — | Compra cipolla | extra todos |
| — | Compra vino rosso | extra todos |
| — | Compra passata | extra todos |

#### ids-clean

TODO: Compra carne macinata<br>TODO: Compra sedano<br>TODO: Compra carota<br>TODO: Compra cipolla<br>TODO: Compra vino rosso<br>TODO: Compra passata

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Compra carne macinata | extra todos |
| — | Compra sedano | extra todos |
| — | Compra carota | extra todos |
| — | Compra cipolla | extra todos |
| — | Compra vino rosso | extra todos |
| — | Compra passata | extra todos |

#### phrase-pieces

TODO: Compra carne macinata<br>TODO: Compra sedano<br>TODO: Compra carota<br>TODO: Compra cipolla<br>TODO: Compra vino rosso<br>TODO: Compra passata

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Compra carne macinata | extra todos |
| — | Compra sedano | extra todos |
| — | Compra carota | extra todos |
| — | Compra cipolla | extra todos |
| — | Compra vino rosso | extra todos |
| — | Compra passata | extra todos |

#### phrase-join-pieces

TODO: Compra carne macinata<br>TODO: Compra sedano<br>TODO: Compra carota<br>TODO: Compra cipolla<br>TODO: Compra vino rosso<br>TODO: Compra passata

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Compra carne macinata | extra todos |
| — | Compra sedano | extra todos |
| — | Compra carota | extra todos |
| — | Compra cipolla | extra todos |
| — | Compra vino rosso | extra todos |
| — | Compra passata | extra todos |

#### phrase-label-pieces

TODO: Compra carne macinata<br>TODO: Compra sedano<br>TODO: Compra carota<br>TODO: Compra cipolla<br>TODO: Compra vino rosso<br>TODO: Compra passata

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Compra carne macinata | extra todos |
| — | Compra sedano | extra todos |
| — | Compra carota | extra todos |
| — | Compra cipolla | extra todos |
| — | Compra vino rosso | extra todos |
| — | Compra passata | extra todos |

#### phrase-open

TODO: Compra carne macinata<br>TODO: Compra sedano<br>TODO: Compra carota<br>TODO: Compra cipolla<br>TODO: Compra vino rosso<br>TODO: Compra passata

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Compra carne macinata | extra todos |
| — | Compra sedano | extra todos |
| — | Compra carota | extra todos |
| — | Compra cipolla | extra todos |
| — | Compra vino rosso | extra todos |
| — | Compra passata | extra todos |

#### phrase-join-open

TODO: Compra carne macinata<br>TODO: Compra sedano<br>TODO: Compra carota<br>TODO: Compra cipolla<br>TODO: Compra vino rosso<br>TODO: Compra passata

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Compra carne macinata | extra todos |
| — | Compra sedano | extra todos |
| — | Compra carota | extra todos |
| — | Compra cipolla | extra todos |
| — | Compra vino rosso | extra todos |
| — | Compra passata | extra todos |

#### phrase-label-open

TODO: Compra carne macinata<br>TODO: Compra sedano<br>TODO: Compra carota<br>TODO: Compra cipolla<br>TODO: Compra vino rosso<br>TODO: Compra passata

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Compra carne macinata | extra todos |
| — | Compra sedano | extra todos |
| — | Compra carota | extra todos |
| — | Compra cipolla | extra todos |
| — | Compra vino rosso | extra todos |
| — | Compra passata | extra todos |

### lists-n22 (it)

Cose che ho in macchina. Il triangolo, il giubbotto. Le catene da neve. Un ombrello.

#### json

TODO: Prepara il triangolo<br>TODO: Prepara il giubbotto<br>TODO: Prepara le catene da neve<br>TODO: Prepara l&#x27;ombrello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Prepara il triangolo | extra todos |
| — | Prepara il giubbotto | extra todos |
| — | Prepara le catene da neve | extra todos |
| — | Prepara l&#x27;ombrello | extra todos |

#### ids-clean

TODO: Prepara il triangolo<br>TODO: Prepara il giubbotto<br>TODO: Prepara le catene da neve<br>TODO: Prepara l&#x27;ombrello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Prepara il triangolo | extra todos |
| — | Prepara il giubbotto | extra todos |
| — | Prepara le catene da neve | extra todos |
| — | Prepara l&#x27;ombrello | extra todos |

#### phrase-pieces

TODO: Compra il triangolo<br>TODO: Compra il giubbotto<br>TODO: Compra le catene da neve<br>TODO: Compra un ombrello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Compra il triangolo | extra todos |
| — | Compra il giubbotto | extra todos |
| — | Compra le catene da neve | extra todos |
| — | Compra un ombrello | extra todos |

#### phrase-join-pieces

TODO: Prepara il triangolo<br>TODO: Prepara il giubbotto<br>TODO: Prepara le catene da neve<br>TODO: Prepara l&#x27;ombrello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Prepara il triangolo | extra todos |
| — | Prepara il giubbotto | extra todos |
| — | Prepara le catene da neve | extra todos |
| — | Prepara l&#x27;ombrello | extra todos |

#### phrase-label-pieces

TODO: Compra il triangolo<br>TODO: Compra il giubbotto<br>TODO: Compra le catene da neve<br>TODO: Compra un ombrello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Compra il triangolo | extra todos |
| — | Compra il giubbotto | extra todos |
| — | Compra le catene da neve | extra todos |
| — | Compra un ombrello | extra todos |

#### phrase-open

TODO: Compra il triangolo<br>TODO: Compra il giubbotto<br>TODO: Compra le catene da neve<br>TODO: Compra un ombrello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Compra il triangolo | extra todos |
| — | Compra il giubbotto | extra todos |
| — | Compra le catene da neve | extra todos |
| — | Compra un ombrello | extra todos |

#### phrase-join-open

TODO: Prepara il triangolo<br>TODO: Prepara il giubbotto<br>TODO: Prepara le catene da neve<br>TODO: Prepara l&#x27;ombrello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Prepara il triangolo | extra todos |
| — | Prepara il giubbotto | extra todos |
| — | Prepara le catene da neve | extra todos |
| — | Prepara l&#x27;ombrello | extra todos |

#### phrase-label-open

TODO: Compra il triangolo<br>TODO: Compra il giubbotto<br>TODO: Compra le catene da neve<br>TODO: Compra un ombrello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Compra il triangolo | extra todos |
| — | Compra il giubbotto | extra todos |
| — | Compra le catene da neve | extra todos |
| — | Compra un ombrello | extra todos |

### lists-n23 (it)

Come si cambia la lettiera: si toglie tutto, si lava con acqua calda, si asciuga e si rimette la sabbia.

#### json

NONE

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### lists-n24 (it)

Mi chiedo perché il pane fatto in casa venga sempre così basso.

#### json

NONE

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### lists-n25 (it)

Paolo dice che per la festa servono bicchieri, tovaglioli e ghiaccio.

#### json

TODO: Compra bicchieri<br>TODO: Compra tovaglioli<br>TODO: Compra ghiaccio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Compra bicchieri | extra todos |
| — | Compra tovaglioli | extra todos |
| — | Compra ghiaccio | extra todos |

#### ids-clean

TODO: comprare bicchieri<br>TODO: comprare tovaglioli<br>TODO: comprare ghiaccio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | comprare bicchieri | extra todos |
| — | comprare tovaglioli | extra todos |
| — | comprare ghiaccio | extra todos |

#### phrase-pieces

TODO: comprare bicchieri<br>TODO: comprare tovaglioli<br>TODO: comprare ghiaccio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | comprare bicchieri | extra todos |
| — | comprare tovaglioli | extra todos |
| — | comprare ghiaccio | extra todos |

#### phrase-join-pieces

TODO: comprare bicchieri<br>TODO: comprare tovaglioli<br>TODO: comprare ghiaccio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | comprare bicchieri | extra todos |
| — | comprare tovaglioli | extra todos |
| — | comprare ghiaccio | extra todos |

#### phrase-label-pieces

TODO: Comprare bicchieri<br>TODO: Comprare tovaglioli<br>TODO: Comprare ghiaccio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Comprare bicchieri | extra todos |
| — | Comprare tovaglioli | extra todos |
| — | Comprare ghiaccio | extra todos |

#### phrase-open

TODO: comprare bicchieri<br>TODO: comprare tovaglioli<br>TODO: comprare ghiaccio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | comprare bicchieri | extra todos |
| — | comprare tovaglioli | extra todos |
| — | comprare ghiaccio | extra todos |

#### phrase-join-open

TODO: comprare bicchieri<br>TODO: comprare tovaglioli<br>TODO: comprare ghiaccio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | comprare bicchieri | extra todos |
| — | comprare tovaglioli | extra todos |
| — | comprare ghiaccio | extra todos |

#### phrase-label-open

TODO: Comprare bicchieri<br>TODO: Comprare tovaglioli<br>TODO: Comprare ghiaccio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Comprare bicchieri | extra todos |
| — | Comprare tovaglioli | extra todos |
| — | Comprare ghiaccio | extra todos |

### lists-n26 (it)

Ehm allora, la riunione è andata bene, il cliente ha approvato, ehm, il preventivo.

#### json

NONE

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### lists-n27 (en)

Note to self, the Lisbon flight is on the twelfth at six in the morning.

#### json

REMIND: {&quot;day&quot;: &quot;today&quot;, &quot;clock&quot;: &quot;6&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Lisbon flight

#### ids-clean

REMIND: T1 &#124; Lisbon flight

#### phrase-pieces

REMIND: twelfth at six in the morning &#124; Lisbon flight

#### phrase-join-pieces

REMIND: twelfth at six in the morning &#124; Lisbon flight

#### phrase-label-pieces

REMIND: twelfth at six in the morning &#124; Lisbon flight

#### phrase-open

REMIND: twelfth at six in the morning &#124; Lisbon flight

#### phrase-join-open

REMIND: twelfth at six in the morning &#124; Lisbon flight

#### phrase-label-open

REMIND: twelfth at six in the morning &#124; Lisbon flight

### lists-n28 (it)

Il concerto è sabato alle nove, all&#x27;Arena.

#### json

REMIND: {&quot;day&quot;: &quot;saturday&quot;, &quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Concerto all&#x27;Arena

#### ids-clean

REMIND: T1 &#124; Concerto sabato alle nove all&#x27;Arena

#### phrase-pieces

REMIND: sabato alle nove &#124; Concerto all&#x27;Arena

#### phrase-join-pieces

REMIND: sabato alle nove &#124; Concerto all&#x27;Arena

#### phrase-label-pieces

REMIND: sabato alle nove &#124; Andare al concerto all&#x27;Arena

#### phrase-open

REMIND: sabato alle nove &#124; Concerto all&#x27;Arena

#### phrase-join-open

REMIND: sabato alle nove &#124; Concerto all&#x27;Arena

#### phrase-label-open

REMIND: sabato alle nove &#124; Andare al concerto all&#x27;Arena

### lists-r1 (en) · ambiguous timing

Remind me tomorrow at eight to call the dentist.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;8&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Call the dentist

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T08:00 | Call the dentist · 2026-12-10T08:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; call the dentist

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T08:00 | call the dentist · 2026-12-10T08:00 | correct alarm |

#### phrase-pieces

REMIND: tomorrow at eight &#124; call the dentist

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T08:00 | call the dentist · 2026-12-10T08:00 | correct alarm |

#### phrase-join-pieces

REMIND: tomorrow at eight &#124; Call the dentist

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T08:00 | Call the dentist · 2026-12-10T08:00 | correct alarm |

#### phrase-label-pieces

REMIND: tomorrow at eight &#124; Call the dentist

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T08:00 | Call the dentist · 2026-12-10T08:00 | correct alarm |

#### phrase-open

REMIND: tomorrow at eight &#124; call the dentist

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T08:00 | call the dentist · 2026-12-10T08:00 | correct alarm |

#### phrase-join-open

REMIND: tomorrow at eight &#124; Call the dentist

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T08:00 | Call the dentist · 2026-12-10T08:00 | correct alarm |

#### phrase-label-open

REMIND: tomorrow at eight &#124; Call the dentist

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T08:00 | Call the dentist · 2026-12-10T08:00 | correct alarm |

### lists-r2 (en)

In twenty minutes remind me to take the bread out of the oven.

#### json

REMIND: {&quot;in&quot;: {&quot;minutes&quot;: 20}} &#124; Take the bread out of the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bread · 2026-12-09T15:40 | Take the bread out of the oven · 2026-12-09T15:40 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Take the bread out of the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bread · 2026-12-09T15:40 | Take the bread out of the oven · 2026-12-09T15:40 | correct alarm |

#### phrase-pieces

REMIND: in twenty minutes &#124; take the bread out of the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bread · 2026-12-09T15:40 | take the bread out of the oven · 2026-12-09T15:40 | correct alarm |

#### phrase-join-pieces

REMIND: in twenty minutes &#124; take the bread out of the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bread · 2026-12-09T15:40 | take the bread out of the oven · 2026-12-09T15:40 | correct alarm |

#### phrase-label-pieces

REMIND: in twenty minutes &#124; Take the bread out of the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bread · 2026-12-09T15:40 | Take the bread out of the oven · 2026-12-09T15:40 | correct alarm |

#### phrase-open

REMIND: in twenty minutes &#124; take the bread out of the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bread · 2026-12-09T15:40 | take the bread out of the oven · 2026-12-09T15:40 | correct alarm |

#### phrase-join-open

REMIND: in twenty minutes &#124; take the bread out of the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bread · 2026-12-09T15:40 | take the bread out of the oven · 2026-12-09T15:40 | correct alarm |

#### phrase-label-open

REMIND: in twenty minutes &#124; Take the bread out of the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bread · 2026-12-09T15:40 | Take the bread out of the oven · 2026-12-09T15:40 | correct alarm |

### lists-r3 (en)

Remind me on Friday to send Marco the photos.

#### json

REMIND: {&quot;day&quot;: &quot;friday&quot;} &#124; Send Marco the photos

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Marco + photo · 2026-12-11T09:00 | Send Marco the photos · 2026-12-11T09:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Send Marco the photos

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Marco + photo · 2026-12-11T09:00 | Send Marco the photos · 2026-12-11T09:00 | correct alarm |

#### phrase-pieces

REMIND: Friday &#124; send Marco the photos

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Marco + photo · 2026-12-11T09:00 | send Marco the photos · 2026-12-11T09:00 | correct alarm |

#### phrase-join-pieces

REMIND: Friday &#124; Send Marco the photos

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Marco + photo · 2026-12-11T09:00 | Send Marco the photos · 2026-12-11T09:00 | correct alarm |

#### phrase-label-pieces

REMIND: Friday &#124; Send Marco the photos

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Marco + photo · 2026-12-11T09:00 | Send Marco the photos · 2026-12-11T09:00 | correct alarm |

#### phrase-open

REMIND: Friday &#124; send Marco the photos

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Marco + photo · 2026-12-11T09:00 | send Marco the photos · 2026-12-11T09:00 | correct alarm |

#### phrase-join-open

REMIND: Friday &#124; Send Marco the photos

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Marco + photo · 2026-12-11T09:00 | Send Marco the photos · 2026-12-11T09:00 | correct alarm |

#### phrase-label-open

REMIND: Friday &#124; Send Marco the photos

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Marco + photo · 2026-12-11T09:00 | Send Marco the photos · 2026-12-11T09:00 | correct alarm |

### lists-r4 (en)

So uh remind me this evening to, um, water the tomatoes.

#### json

REMIND: {&quot;part_of_day&quot;: &quot;evening&quot;} &#124; Water the tomatoes

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| tomat · 2026-12-09T19:00 | Water the tomatoes · 2026-12-09T19:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Water the tomatoes

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| tomat · 2026-12-09T19:00 | Water the tomatoes · 2026-12-09T19:00 | correct alarm |

#### phrase-pieces

REMIND: this evening &#124; water the tomatoes

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| tomat · 2026-12-09T19:00 | water the tomatoes · 2026-12-09T19:00 | correct alarm |

#### phrase-join-pieces

REMIND: this evening &#124; Water the tomatoes

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| tomat · 2026-12-09T19:00 | Water the tomatoes · 2026-12-09T19:00 | correct alarm |

#### phrase-label-pieces

REMIND: this evening &#124; Water the tomatoes

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| tomat · 2026-12-09T19:00 | Water the tomatoes · 2026-12-09T19:00 | correct alarm |

#### phrase-open

REMIND: this evening &#124; water the tomatoes

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| tomat · 2026-12-09T19:00 | water the tomatoes · 2026-12-09T19:00 | correct alarm |

#### phrase-join-open

REMIND: this evening &#124; Water the tomatoes

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| tomat · 2026-12-09T19:00 | Water the tomatoes · 2026-12-09T19:00 | correct alarm |

#### phrase-label-open

REMIND: this evening &#124; Water the tomatoes

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| tomat · 2026-12-09T19:00 | Water the tomatoes · 2026-12-09T19:00 | correct alarm |

### lists-r5 (en) · ambiguous timing

Remind me at six to buy milk, eggs and bread.

#### json

REMIND: {&quot;clock&quot;: &quot;6&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Buy milk, eggs and bread

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| milk + egg + bread · 2026-12-09T18:00 | Buy milk, eggs and bread · 2026-12-09T18:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Buy milk, eggs and bread

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| milk + egg + bread · 2026-12-09T18:00 | Buy milk, eggs and bread · 2026-12-09T18:00 | correct alarm |

#### phrase-pieces

REMIND: six &#124; buy milk, eggs and bread

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| milk + egg + bread · 2026-12-09T18:00 | buy milk, eggs and bread · 2026-12-09T18:00 | correct alarm |

#### phrase-join-pieces

REMIND: six &#124; buy milk, eggs and bread

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| milk + egg + bread · 2026-12-09T18:00 | buy milk, eggs and bread · 2026-12-09T18:00 | correct alarm |

#### phrase-label-pieces

REMIND: six &#124; Buy milk, eggs and bread

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| milk + egg + bread · 2026-12-09T18:00 | Buy milk, eggs and bread · 2026-12-09T18:00 | correct alarm |

#### phrase-open

REMIND: six &#124; buy milk, eggs and bread

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| milk + egg + bread · 2026-12-09T18:00 | buy milk, eggs and bread · 2026-12-09T18:00 | correct alarm |

#### phrase-join-open

REMIND: six &#124; buy milk, eggs and bread

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| milk + egg + bread · 2026-12-09T18:00 | buy milk, eggs and bread · 2026-12-09T18:00 | correct alarm |

#### phrase-label-open

REMIND: six &#124; Buy milk, eggs and bread

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| milk + egg + bread · 2026-12-09T18:00 | Buy milk, eggs and bread · 2026-12-09T18:00 | correct alarm |

### lists-r6 (en) · ambiguous timing

Don&#x27;t let me forget to move the car before nine tomorrow, street cleaning.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Move the car before nine

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car · 2026-12-10T09:00 | — | missed |

#### ids-clean

TODO: Move the car before nine tomorrow<br>REMIND: T1 &#124; Move the car before nine tomorrow

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car · 2026-12-10T09:00 | — | missed |

#### phrase-pieces

REMIND: tomorrow at nine &#124; move the car

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car · 2026-12-10T09:00 | — | missed |

#### phrase-join-pieces

REMIND: tomorrow at nine &#124; Move the car

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car · 2026-12-10T09:00 | — | missed |

#### phrase-label-pieces

REMIND: tomorrow at nine &#124; Move the car

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car · 2026-12-10T09:00 | — | missed |

#### phrase-open

REMIND: tomorrow at nine &#124; move the car

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car · 2026-12-10T09:00 | — | missed |

#### phrase-join-open

REMIND: tomorrow at nine &#124; Move the car

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car · 2026-12-10T09:00 | — | missed |

#### phrase-label-open

REMIND: tomorrow at nine &#124; Move the car

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car · 2026-12-10T09:00 | — | missed |

### lists-r7 (it) · ambiguous timing

Ricordami domani alle sette di portare fuori la spazzatura.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;7&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; portare fuori la spazzatura

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| spazzatur/rifiut · 2026-12-10T07:00 | portare fuori la spazzatura · 2026-12-10T07:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; portare fuori la spazzatura

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| spazzatur/rifiut · 2026-12-10T07:00 | portare fuori la spazzatura · 2026-12-10T07:00 | correct alarm |

#### phrase-pieces

REMIND: domani alle sette &#124; portare fuori la spazzatura

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| spazzatur/rifiut · 2026-12-10T07:00 | portare fuori la spazzatura · 2026-12-10T07:00 | correct alarm |

#### phrase-join-pieces

REMIND: domani alle sette &#124; portare fuori la spazzatura

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| spazzatur/rifiut · 2026-12-10T07:00 | portare fuori la spazzatura · 2026-12-10T07:00 | correct alarm |

#### phrase-label-pieces

REMIND: domani alle sette &#124; Portare fuori la spazzatura

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| spazzatur/rifiut · 2026-12-10T07:00 | Portare fuori la spazzatura · 2026-12-10T07:00 | correct alarm |

#### phrase-open

REMIND: domani alle sette &#124; portare fuori la spazzatura

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| spazzatur/rifiut · 2026-12-10T07:00 | portare fuori la spazzatura · 2026-12-10T07:00 | correct alarm |

#### phrase-join-open

REMIND: domani alle sette &#124; portare fuori la spazzatura

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| spazzatur/rifiut · 2026-12-10T07:00 | portare fuori la spazzatura · 2026-12-10T07:00 | correct alarm |

#### phrase-label-open

REMIND: domani alle sette &#124; Portare fuori la spazzatura

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| spazzatur/rifiut · 2026-12-10T07:00 | Portare fuori la spazzatura · 2026-12-10T07:00 | correct alarm |

### lists-r8 (it)

Fra mezz&#x27;ora ricordami di spegnere il forno.

#### json

REMIND: {&quot;in&quot;: {&quot;minutes&quot;: 30}} &#124; Spegnere il forno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| forno · 2026-12-09T15:50 | Spegnere il forno · 2026-12-09T15:50 | correct alarm |

#### ids-clean

REMIND: T1 &#124; spegnere il forno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| forno · 2026-12-09T15:50 | spegnere il forno · 2026-12-09T15:50 | correct alarm |

#### phrase-pieces

REMIND: fra mezz&#x27;ora &#124; spegnere il forno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| forno · 2026-12-09T15:50 | spegnere il forno · 2026-12-09T15:50 | correct alarm |

#### phrase-join-pieces

REMIND: fra mezz&#x27;ora &#124; spegnere il forno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| forno · 2026-12-09T15:50 | spegnere il forno · 2026-12-09T15:50 | correct alarm |

#### phrase-label-pieces

REMIND: fra mezz&#x27;ora &#124; Spegnere il forno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| forno · 2026-12-09T15:50 | Spegnere il forno · 2026-12-09T15:50 | correct alarm |

#### phrase-open

REMIND: fra mezz&#x27;ora &#124; spegnere il forno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| forno · 2026-12-09T15:50 | spegnere il forno · 2026-12-09T15:50 | correct alarm |

#### phrase-join-open

REMIND: fra mezz&#x27;ora &#124; spegnere il forno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| forno · 2026-12-09T15:50 | spegnere il forno · 2026-12-09T15:50 | correct alarm |

#### phrase-label-open

REMIND: fra mezz&#x27;ora &#124; Spegnere il forno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| forno · 2026-12-09T15:50 | Spegnere il forno · 2026-12-09T15:50 | correct alarm |

### lists-r9 (it)

Ricordami lunedì di pagare l&#x27;affitto.

#### json

REMIND: {&quot;day&quot;: &quot;lunedì&quot;} &#124; pagare l&#x27;affitto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| affitto · 2026-12-14T09:00 | pagare l&#x27;affitto · 2026-12-14T09:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; pagare l&#x27;affitto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| affitto · 2026-12-14T09:00 | pagare l&#x27;affitto · 2026-12-14T09:00 | correct alarm |

#### phrase-pieces

REMIND: lunedì &#124; pagare l&#x27;affitto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| affitto · 2026-12-14T09:00 | pagare l&#x27;affitto · 2026-12-14T09:00 | correct alarm |

#### phrase-join-pieces

REMIND: lunedì &#124; pagare l&#x27;affitto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| affitto · 2026-12-14T09:00 | pagare l&#x27;affitto · 2026-12-14T09:00 | correct alarm |

#### phrase-label-pieces

REMIND: lunedì &#124; Pagare l&#x27;affitto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| affitto · 2026-12-14T09:00 | Pagare l&#x27;affitto · 2026-12-14T09:00 | correct alarm |

#### phrase-open

REMIND: lunedì &#124; pagare l&#x27;affitto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| affitto · 2026-12-14T09:00 | pagare l&#x27;affitto · 2026-12-14T09:00 | correct alarm |

#### phrase-join-open

REMIND: lunedì &#124; pagare l&#x27;affitto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| affitto · 2026-12-14T09:00 | pagare l&#x27;affitto · 2026-12-14T09:00 | correct alarm |

#### phrase-label-open

REMIND: lunedì &#124; Pagare l&#x27;affitto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| affitto · 2026-12-14T09:00 | Pagare l&#x27;affitto · 2026-12-14T09:00 | correct alarm |

### lists-r10 (it)

Avvisami stasera alle nove che inizia la partita.

#### json

REMIND: {&quot;part_of_day&quot;: &quot;evening&quot;, &quot;clock&quot;: &quot;9&quot;} &#124; Avvisami che inizia la partita

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| partita · 2026-12-09T21:00 | Avvisami che inizia la partita · 2026-12-09T21:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Inizia la partita

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| partita · 2026-12-09T21:00 | Inizia la partita · 2026-12-09T21:00 | correct alarm |

#### phrase-pieces

REMIND: stasera alle nove &#124; che inizia la partita

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| partita · 2026-12-09T21:00 | che inizia la partita · 2026-12-09T21:00 | correct alarm |

#### phrase-join-pieces

REMIND: stasera alle nove &#124; che inizia la partita

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| partita · 2026-12-09T21:00 | che inizia la partita · 2026-12-09T21:00 | correct alarm |

#### phrase-label-pieces

REMIND: stasera alle nove &#124; Inizia la partita

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| partita · 2026-12-09T21:00 | Inizia la partita · 2026-12-09T21:00 | correct alarm |

#### phrase-open

REMIND: stasera alle nove &#124; che inizia la partita

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| partita · 2026-12-09T21:00 | che inizia la partita · 2026-12-09T21:00 | correct alarm |

#### phrase-join-open

REMIND: stasera alle nove &#124; che inizia la partita

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| partita · 2026-12-09T21:00 | che inizia la partita · 2026-12-09T21:00 | correct alarm |

#### phrase-label-open

REMIND: stasera alle nove &#124; Inizia la partita

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| partita · 2026-12-09T21:00 | Inizia la partita · 2026-12-09T21:00 | correct alarm |

### lists-r11 (it)

Ricordami sabato mattina di comprare il pane, il latte e le uova.

#### json

REMIND: {&quot;day&quot;: &quot;saturday&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Comprare il pane, il latte e le uova

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pane + latte + uov · 2026-12-12T09:00 | Comprare il pane, il latte e le uova · 2026-12-12T09:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; comprare il pane, il latte e le uova

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pane + latte + uov · 2026-12-12T09:00 | comprare il pane, il latte e le uova · 2026-12-12T09:00 | correct alarm |

#### phrase-pieces

REMIND: sabato mattina &#124; comprare il pane, il latte e le uova

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pane + latte + uov · 2026-12-12T09:00 | comprare il pane, il latte e le uova · 2026-12-12T09:00 | correct alarm |

#### phrase-join-pieces

REMIND: sabato mattina &#124; comprare il pane, il latte e le uova

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pane + latte + uov · 2026-12-12T09:00 | comprare il pane, il latte e le uova · 2026-12-12T09:00 | correct alarm |

#### phrase-label-pieces

REMIND: sabato mattina &#124; Comprare il pane, il latte e le uova

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pane + latte + uov · 2026-12-12T09:00 | Comprare il pane, il latte e le uova · 2026-12-12T09:00 | correct alarm |

#### phrase-open

REMIND: sabato mattina &#124; comprare il pane, il latte e le uova

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pane + latte + uov · 2026-12-12T09:00 | comprare il pane, il latte e le uova · 2026-12-12T09:00 | correct alarm |

#### phrase-join-open

REMIND: sabato mattina &#124; comprare il pane, il latte e le uova

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pane + latte + uov · 2026-12-12T09:00 | comprare il pane, il latte e le uova · 2026-12-12T09:00 | correct alarm |

#### phrase-label-open

REMIND: sabato mattina &#124; Comprare il pane, il latte e le uova

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pane + latte + uov · 2026-12-12T09:00 | Comprare il pane, il latte e le uova · 2026-12-12T09:00 | correct alarm |

### lists-r12 (it)

Allora ehm ricordami tra un&#x27;ora di chiamare la nonna.

#### json

REMIND: {&quot;in&quot;: {&quot;minutes&quot;: 60}} &#124; chiamare la nonna

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| nonna · 2026-12-09T16:20 | chiamare la nonna · 2026-12-09T16:20 | correct alarm |

#### ids-clean

REMIND: T1 &#124; chiamare la nonna

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| nonna · 2026-12-09T16:20 | chiamare la nonna · 2026-12-09T16:20 | correct alarm |

#### phrase-pieces

REMIND: tra un&#x27;ora &#124; chiamare la nonna

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| nonna · 2026-12-09T16:20 | chiamare la nonna · 2026-12-09T16:20 | correct alarm |

#### phrase-join-pieces

REMIND: tra un&#x27;ora &#124; chiamare la nonna

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| nonna · 2026-12-09T16:20 | chiamare la nonna · 2026-12-09T16:20 | correct alarm |

#### phrase-label-pieces

REMIND: tra un&#x27;ora &#124; Chiamare la nonna

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| nonna · 2026-12-09T16:20 | Chiamare la nonna · 2026-12-09T16:20 | correct alarm |

#### phrase-open

REMIND: tra un&#x27;ora &#124; chiamare la nonna

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| nonna · 2026-12-09T16:20 | chiamare la nonna · 2026-12-09T16:20 | correct alarm |

#### phrase-join-open

REMIND: tra un&#x27;ora &#124; chiamare la nonna

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| nonna · 2026-12-09T16:20 | chiamare la nonna · 2026-12-09T16:20 | correct alarm |

#### phrase-label-open

REMIND: tra un&#x27;ora &#124; Chiamare la nonna

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| nonna · 2026-12-09T16:20 | Chiamare la nonna · 2026-12-09T16:20 | correct alarm |

### lists-t1 (en)

I need to call the bank about the card.

#### json

TODO: Call the bank about the card

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank + card | Call the bank about the card | matched todos |

#### ids-clean

TODO: Call the bank about the card

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank + card | Call the bank about the card | matched todos |

#### phrase-pieces

TODO: call the bank about the card

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank + card | call the bank about the card | matched todos |

#### phrase-join-pieces

TODO: Call the bank about the card

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank + card | Call the bank about the card | matched todos |

#### phrase-label-pieces

TODO: Call the bank about the card

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank + card | Call the bank about the card | matched todos |

#### phrase-open

TODO: call the bank about the card

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank + card | call the bank about the card | matched todos |

#### phrase-join-open

TODO: Call the bank about the card

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank + card | Call the bank about the card | matched todos |

#### phrase-label-open

TODO: Call the bank about the card

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank + card | Call the bank about the card | matched todos |

### lists-t2 (en)

I have to return the library book.

#### json

TODO: Return the library book

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| library + book | Return the library book | matched todos |

#### ids-clean

TODO: return the library book

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| library + book | return the library book | matched todos |

#### phrase-pieces

TODO: return the library book

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| library + book | return the library book | matched todos |

#### phrase-join-pieces

TODO: return the library book

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| library + book | return the library book | matched todos |

#### phrase-label-pieces

TODO: return the library book

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| library + book | return the library book | matched todos |

#### phrase-open

TODO: return the library book

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| library + book | return the library book | matched todos |

#### phrase-join-open

TODO: return the library book

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| library + book | return the library book | matched todos |

#### phrase-label-open

TODO: return the library book

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| library + book | return the library book | matched todos |

### lists-t3 (en)

Must remember to buy a birthday present for Anna.

#### json

TODO: Buy a birthday present for Anna

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna + present/gift | Buy a birthday present for Anna | matched todos |

#### ids-clean

TODO: buy a birthday present for Anna

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna + present/gift | buy a birthday present for Anna | matched todos |

#### phrase-pieces

TODO: buy a birthday present for Anna

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna + present/gift | buy a birthday present for Anna | matched todos |

#### phrase-join-pieces

TODO: buy a birthday present for Anna

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna + present/gift | buy a birthday present for Anna | matched todos |

#### phrase-label-pieces

TODO: buy a birthday present for Anna

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna + present/gift | buy a birthday present for Anna | matched todos |

#### phrase-open

TODO: buy a birthday present for Anna

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna + present/gift | buy a birthday present for Anna | matched todos |

#### phrase-join-open

TODO: buy a birthday present for Anna

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna + present/gift | buy a birthday present for Anna | matched todos |

#### phrase-label-open

TODO: buy a birthday present for Anna

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna + present/gift | buy a birthday present for Anna | matched todos |

### lists-t4 (en)

Oh and I need stamps.

#### json

TODO: Get stamps

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| stamps | Get stamps | matched todos |

#### ids-clean

TODO: need stamps

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| stamps | need stamps | matched todos |

#### phrase-pieces

TODO: need stamps

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| stamps | need stamps | matched todos |

#### phrase-join-pieces

TODO: get stamps

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| stamps | get stamps | matched todos |

#### phrase-label-pieces

TODO: Get stamps

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| stamps | Get stamps | matched todos |

#### phrase-open

TODO: need stamps

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| stamps | need stamps | matched todos |

#### phrase-join-open

TODO: get stamps

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| stamps | get stamps | matched todos |

#### phrase-label-open

TODO: Get stamps

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| stamps | Get stamps | matched todos |

### lists-t5 (en)

I should really book the car service.

#### json

TODO: Book the car service

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car + service | Book the car service | matched todos |

#### ids-clean

TODO: book the car service

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car + service | book the car service | matched todos |

#### phrase-pieces

TODO: book the car service

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car + service | book the car service | matched todos |

#### phrase-join-pieces

TODO: book the car service

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car + service | book the car service | matched todos |

#### phrase-label-pieces

TODO: Book the car service

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car + service | Book the car service | matched todos |

#### phrase-open

TODO: book the car service

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car + service | book the car service | matched todos |

#### phrase-join-open

TODO: book the car service

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car + service | book the car service | matched todos |

#### phrase-label-open

TODO: Book the car service

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car + service | Book the car service | matched todos |

### lists-t6 (it)

Devo chiamare il commercialista.

#### json

TODO: Chiamare il commercialista

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| commercialista | Chiamare il commercialista | matched todos |

#### ids-clean

TODO: Chiamare il commercialista

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| commercialista | Chiamare il commercialista | matched todos |

#### phrase-pieces

TODO: chiama il commercialista

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| commercialista | chiama il commercialista | matched todos |

#### phrase-join-pieces

TODO: Chiama il commercialista

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| commercialista | Chiama il commercialista | matched todos |

#### phrase-label-pieces

TODO: Chiamare il commercialista

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| commercialista | Chiamare il commercialista | matched todos |

#### phrase-open

TODO: chiama il commercialista

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| commercialista | chiama il commercialista | matched todos |

#### phrase-join-open

TODO: Chiama il commercialista

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| commercialista | Chiama il commercialista | matched todos |

#### phrase-label-open

TODO: Chiamare il commercialista

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| commercialista | Chiamare il commercialista | matched todos |

### lists-t7 (it)

Mi serve una lampadina per il bagno.

#### json

TODO: comprare una lampadina per il bagno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| lampadin | comprare una lampadina per il bagno | matched todos |

#### ids-clean

TODO: Mi serve una lampadina per il bagno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| lampadin | — | missed todos |

#### phrase-pieces

TODO: comprare una lampadina per il bagno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| lampadin | comprare una lampadina per il bagno | matched todos |

#### phrase-join-pieces

TODO: comprare una lampadina per il bagno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| lampadin | comprare una lampadina per il bagno | matched todos |

#### phrase-label-pieces

TODO: comprare una lampadina per il bagno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| lampadin | comprare una lampadina per il bagno | matched todos |

#### phrase-open

TODO: comprare una lampadina per il bagno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| lampadin | comprare una lampadina per il bagno | matched todos |

#### phrase-join-open

TODO: comprare una lampadina per il bagno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| lampadin | comprare una lampadina per il bagno | matched todos |

#### phrase-label-open

TODO: comprare una lampadina per il bagno

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| lampadin | comprare una lampadina per il bagno | matched todos |

### lists-t8 (it)

Devo ricordarmi di rinnovare l&#x27;abbonamento della palestra.

#### json

TODO: Ricordarmi di rinnovare l&#x27;abbonamento della palestra

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| palestra | — | missed todos |

#### ids-clean

TODO: Rinnovare l&#x27;abbonamento della palestra

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| palestra | Rinnovare l&#x27;abbonamento della palestra | matched todos |

#### phrase-pieces

REMIND: UNRESOLVED &#124; rinnovare l&#x27;abbonamento della palestra

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | rinnovare l&#x27;abbonamento della palestra · no usable time (review) | extra review |
| palestra | — | missed todos |

#### phrase-join-pieces

TODO: Rinnovare l&#x27;abbonamento della palestra

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| palestra | Rinnovare l&#x27;abbonamento della palestra | matched todos |

#### phrase-label-pieces

REMIND: UNRESOLVED &#124; Rinnovare l&#x27;abbonamento della palestra

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Rinnovare l&#x27;abbonamento della palestra · no usable time (review) | extra review |
| palestra | — | missed todos |

#### phrase-open

REMIND: UNRESOLVED &#124; rinnovare l&#x27;abbonamento della palestra

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | rinnovare l&#x27;abbonamento della palestra · no usable time (review) | extra review |
| palestra | — | missed todos |

#### phrase-join-open

TODO: Rinnovare l&#x27;abbonamento della palestra

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| palestra | Rinnovare l&#x27;abbonamento della palestra | matched todos |

#### phrase-label-open

REMIND: UNRESOLVED &#124; Rinnovare l&#x27;abbonamento della palestra

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Rinnovare l&#x27;abbonamento della palestra · no usable time (review) | extra review |
| palestra | — | missed todos |

### lists-t9 (it)

Bisogna che compri le crocchette per il gatto.

#### json

TODO: Compra le crocchette per il gatto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| crocchett | Compra le crocchette per il gatto | matched todos |

#### ids-clean

TODO: Compra le crocchette per il gatto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| crocchett | Compra le crocchette per il gatto | matched todos |

#### phrase-pieces

TODO: Compra le crocchette per il gatto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| crocchett | Compra le crocchette per il gatto | matched todos |

#### phrase-join-pieces

TODO: Compra le crocchette per il gatto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| crocchett | Compra le crocchette per il gatto | matched todos |

#### phrase-label-pieces

TODO: Compra le crocchette per il gatto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| crocchett | Compra le crocchette per il gatto | matched todos |

#### phrase-open

TODO: Compra le crocchette per il gatto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| crocchett | Compra le crocchette per il gatto | matched todos |

#### phrase-join-open

TODO: Compra le crocchette per il gatto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| crocchett | Compra le crocchette per il gatto | matched todos |

#### phrase-label-open

TODO: Compra le crocchette per il gatto

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| crocchett | Compra le crocchette per il gatto | matched todos |

### lists-t10 (it)

Devo restituire il trapano a Luigi.

#### json

TODO: Restituire il trapano a Luigi

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| trapano + Luigi | Restituire il trapano a Luigi | matched todos |

#### ids-clean

TODO: Restituire il trapano a Luigi

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| trapano + Luigi | Restituire il trapano a Luigi | matched todos |

#### phrase-pieces

TODO: restituire il trapano a Luigi

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| trapano + Luigi | restituire il trapano a Luigi | matched todos |

#### phrase-join-pieces

TODO: restituire il trapano a Luigi

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| trapano + Luigi | restituire il trapano a Luigi | matched todos |

#### phrase-label-pieces

TODO: Restituire il trapano a Luigi

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| trapano + Luigi | Restituire il trapano a Luigi | matched todos |

#### phrase-open

TODO: restituire il trapano a Luigi

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| trapano + Luigi | restituire il trapano a Luigi | matched todos |

#### phrase-join-open

TODO: restituire il trapano a Luigi

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| trapano + Luigi | restituire il trapano a Luigi | matched todos |

#### phrase-label-open

TODO: Restituire il trapano a Luigi

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| trapano + Luigi | Restituire il trapano a Luigi | matched todos |

### lists-a1 (en) · ambiguous timing

Remind me at nine to call Anna and at noon to pick up the parcel.

#### json

REMIND: {&quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Call Anna<br>REMIND: {&quot;clock&quot;: &quot;12&quot;, &quot;part_of_day&quot;: &quot;noon&quot;} &#124; Pick up the parcel

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T09:00 | Call Anna · 2026-12-10T09:00 | correct alarm |
| parcel/package · 2026-12-10T12:00 | Pick up the parcel · 2026-12-10T12:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Call Anna<br>REMIND: T2 &#124; Pick up the parcel

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T09:00 | Call Anna · 2026-12-10T09:00 | correct alarm |
| parcel/package · 2026-12-10T12:00 | Pick up the parcel · 2026-12-10T12:00 | correct alarm |

#### phrase-pieces

REMIND: nine &#124; call Anna<br>REMIND: noon &#124; pick up the parcel

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T09:00 | call Anna · 2026-12-10T09:00 | correct alarm |
| parcel/package · 2026-12-10T12:00 | pick up the parcel · 2026-12-10T12:00 | correct alarm |

#### phrase-join-pieces

REMIND: nine &#124; Call Anna<br>REMIND: noon &#124; Pick up the parcel

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T09:00 | Call Anna · 2026-12-10T09:00 | correct alarm |
| parcel/package · 2026-12-10T12:00 | Pick up the parcel · 2026-12-10T12:00 | correct alarm |

#### phrase-label-pieces

REMIND: nine &#124; Call Anna<br>REMIND: noon &#124; Pick up the parcel

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T09:00 | Call Anna · 2026-12-10T09:00 | correct alarm |
| parcel/package · 2026-12-10T12:00 | Pick up the parcel · 2026-12-10T12:00 | correct alarm |

#### phrase-open

REMIND: nine &#124; call Anna<br>REMIND: noon &#124; pick up the parcel

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T09:00 | call Anna · 2026-12-10T09:00 | correct alarm |
| parcel/package · 2026-12-10T12:00 | pick up the parcel · 2026-12-10T12:00 | correct alarm |

#### phrase-join-open

REMIND: nine &#124; Call Anna<br>REMIND: noon &#124; Pick up the parcel

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T09:00 | Call Anna · 2026-12-10T09:00 | correct alarm |
| parcel/package · 2026-12-10T12:00 | Pick up the parcel · 2026-12-10T12:00 | correct alarm |

#### phrase-label-open

REMIND: nine &#124; Call Anna<br>REMIND: noon &#124; Pick up the parcel

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-10T09:00 | Call Anna · 2026-12-10T09:00 | correct alarm |
| parcel/package · 2026-12-10T12:00 | Pick up the parcel · 2026-12-10T12:00 | correct alarm |

### lists-a2 (en)

I need to buy paint, brushes and masking tape.

#### json

TODO: buy paint, brushes and masking tape

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| paint | — | missed todos |
| brush | — | missed todos |
| masking tape | buy paint, brushes and masking tape | matched todos |

#### ids-clean

TODO: buy paint, brushes and masking tape

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| paint | — | missed todos |
| brush | — | missed todos |
| masking tape | buy paint, brushes and masking tape | matched todos |

#### phrase-pieces

TODO: buy paint, brushes and masking tape

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| paint | — | missed todos |
| brush | — | missed todos |
| masking tape | buy paint, brushes and masking tape | matched todos |

#### phrase-join-pieces

TODO: buy paint, brushes and masking tape

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| paint | — | missed todos |
| brush | — | missed todos |
| masking tape | buy paint, brushes and masking tape | matched todos |

#### phrase-label-pieces

TODO: buy paint, brushes and masking tape

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| paint | — | missed todos |
| brush | — | missed todos |
| masking tape | buy paint, brushes and masking tape | matched todos |

#### phrase-open

TODO: buy paint, brushes and masking tape

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| paint | — | missed todos |
| brush | — | missed todos |
| masking tape | buy paint, brushes and masking tape | matched todos |

#### phrase-join-open

TODO: buy paint, brushes and masking tape

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| paint | — | missed todos |
| brush | — | missed todos |
| masking tape | buy paint, brushes and masking tape | matched todos |

#### phrase-label-open

TODO: buy paint, brushes and masking tape

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| paint | — | missed todos |
| brush | — | missed todos |
| masking tape | buy paint, brushes and masking tape | matched todos |

### lists-a3 (en) · ambiguous timing

Tomorrow at ten remind me about the vet, and I need to buy cat food.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;10&quot;} &#124; Vet<br>TODO: Buy cat food

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| vet · 2026-12-10T10:00 | Vet · 2026-12-10T10:00 | correct alarm |
| cat food | Buy cat food | matched todos |

#### ids-clean

REMIND: T1 &#124; Vet<br>TODO: Buy cat food

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| vet · 2026-12-10T10:00 | Vet · 2026-12-10T10:00 | correct alarm |
| cat food | Buy cat food | matched todos |

#### phrase-pieces

REMIND: Tomorrow at ten &#124; remind me about the vet<br>TODO: buy cat food

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| vet · 2026-12-10T10:00 | remind me about the vet · 2026-12-10T10:00 | correct alarm |
| cat food | buy cat food | matched todos |

#### phrase-join-pieces

REMIND: Tomorrow at ten &#124; vet<br>TODO: buy cat food

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| vet · 2026-12-10T10:00 | vet · 2026-12-10T10:00 | correct alarm |
| cat food | buy cat food | matched todos |

#### phrase-label-pieces

REMIND: tomorrow at ten &#124; Remind me about the vet<br>TODO: Buy cat food

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| vet · 2026-12-10T10:00 | Remind me about the vet · 2026-12-10T10:00 | correct alarm |
| cat food | Buy cat food | matched todos |

#### phrase-open

REMIND: Tomorrow at ten &#124; remind me about the vet<br>TODO: buy cat food

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| vet · 2026-12-10T10:00 | remind me about the vet · 2026-12-10T10:00 | correct alarm |
| cat food | buy cat food | matched todos |

#### phrase-join-open

REMIND: Tomorrow at ten &#124; vet<br>TODO: buy cat food

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| vet · 2026-12-10T10:00 | vet · 2026-12-10T10:00 | correct alarm |
| cat food | buy cat food | matched todos |

#### phrase-label-open

REMIND: tomorrow at ten &#124; Remind me about the vet<br>TODO: Buy cat food

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| vet · 2026-12-10T10:00 | Remind me about the vet · 2026-12-10T10:00 | correct alarm |
| cat food | Buy cat food | matched todos |

### lists-a4 (en)

Today: call the plumber, email the landlord, pick up the kids at four.

#### json

TODO: call the plumber<br>TODO: email the landlord<br>TODO: pick up the kids at four

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber | call the plumber | matched todos |
| landlord | email the landlord | matched todos |
| kids/children | pick up the kids at four | matched todos |

#### ids-clean

TODO: call the plumber<br>TODO: email the landlord<br>TODO: pick up the kids at four<br>REMIND: T2 &#124; pick up the kids

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber | call the plumber | matched todos |
| landlord | email the landlord | matched todos |
| kids/children | pick up the kids at four | matched todos |

#### phrase-pieces

TODO: call the plumber<br>TODO: email the landlord<br>TODO: pick up the kids at four

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber | call the plumber | matched todos |
| landlord | email the landlord | matched todos |
| kids/children | pick up the kids at four | matched todos |

#### phrase-join-pieces

TODO: call the plumber<br>TODO: email the landlord<br>TODO: pick up the kids at four

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber | call the plumber | matched todos |
| landlord | email the landlord | matched todos |
| kids/children | pick up the kids at four | matched todos |

#### phrase-label-pieces

TODO: call the plumber<br>TODO: email the landlord<br>TODO: pick up the kids at four

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber | call the plumber | matched todos |
| landlord | email the landlord | matched todos |
| kids/children | pick up the kids at four | matched todos |

#### phrase-open

TODO: call the plumber<br>TODO: email the landlord<br>TODO: pick up the kids at four

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber | call the plumber | matched todos |
| landlord | email the landlord | matched todos |
| kids/children | pick up the kids at four | matched todos |

#### phrase-join-open

TODO: call the plumber<br>TODO: email the landlord<br>TODO: pick up the kids at four

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber | call the plumber | matched todos |
| landlord | email the landlord | matched todos |
| kids/children | pick up the kids at four | matched todos |

#### phrase-label-open

TODO: call the plumber<br>TODO: email the landlord<br>TODO: pick up the kids at four

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber | call the plumber | matched todos |
| landlord | email the landlord | matched todos |
| kids/children | pick up the kids at four | matched todos |

### lists-a5 (en)

Shopping. Apples. Coffee. Toilet paper. Dish soap.

#### json

TODO: Buy apples<br>TODO: Buy coffee<br>TODO: Buy toilet paper<br>TODO: Buy dish soap

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| apples | Buy apples | matched todos |
| coffee | Buy coffee | matched todos |
| toilet paper | Buy toilet paper | matched todos |
| dish soap | Buy dish soap | matched todos |

#### ids-clean

TODO: Buy apples<br>TODO: Buy coffee<br>TODO: Buy toilet paper<br>TODO: Buy dish soap

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| apples | Buy apples | matched todos |
| coffee | Buy coffee | matched todos |
| toilet paper | Buy toilet paper | matched todos |
| dish soap | Buy dish soap | matched todos |

#### phrase-pieces

TODO: Buy apples<br>TODO: Buy coffee<br>TODO: Buy toilet paper<br>TODO: Buy dish soap

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| apples | Buy apples | matched todos |
| coffee | Buy coffee | matched todos |
| toilet paper | Buy toilet paper | matched todos |
| dish soap | Buy dish soap | matched todos |

#### phrase-join-pieces

TODO: Buy apples<br>TODO: Buy coffee<br>TODO: Buy toilet paper<br>TODO: Buy dish soap

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| apples | Buy apples | matched todos |
| coffee | Buy coffee | matched todos |
| toilet paper | Buy toilet paper | matched todos |
| dish soap | Buy dish soap | matched todos |

#### phrase-label-pieces

TODO: Buy apples<br>TODO: Buy coffee<br>TODO: Buy toilet paper<br>TODO: Buy dish soap

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| apples | Buy apples | matched todos |
| coffee | Buy coffee | matched todos |
| toilet paper | Buy toilet paper | matched todos |
| dish soap | Buy dish soap | matched todos |

#### phrase-open

TODO: Buy apples<br>TODO: Buy coffee<br>TODO: Buy toilet paper<br>TODO: Buy dish soap

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| apples | Buy apples | matched todos |
| coffee | Buy coffee | matched todos |
| toilet paper | Buy toilet paper | matched todos |
| dish soap | Buy dish soap | matched todos |

#### phrase-join-open

TODO: Buy apples<br>TODO: Buy coffee<br>TODO: Buy toilet paper<br>TODO: Buy dish soap

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| apples | Buy apples | matched todos |
| coffee | Buy coffee | matched todos |
| toilet paper | Buy toilet paper | matched todos |
| dish soap | Buy dish soap | matched todos |

#### phrase-label-open

TODO: Buy apples<br>TODO: Buy coffee<br>TODO: Buy toilet paper<br>TODO: Buy dish soap

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| apples | Buy apples | matched todos |
| coffee | Buy coffee | matched todos |
| toilet paper | Buy toilet paper | matched todos |
| dish soap | Buy dish soap | matched todos |

### lists-a6 (en) · ambiguous timing

Remind me on Monday to pay the rent, and on Wednesday to renew the insurance.

#### json

REMIND: {&quot;day&quot;: &quot;monday&quot;, &quot;clock&quot;: &quot;0&quot;} &#124; Pay the rent<br>REMIND: {&quot;day&quot;: &quot;wednesday&quot;, &quot;clock&quot;: &quot;0&quot;} &#124; Renew the insurance

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| rent · 2026-12-14T09:00 | Pay the rent · 2026-12-14T00:00 (review) | unnecessary review |
| insurance · 2026-12-16T09:00 | Renew the insurance · 2026-12-16T00:00 (review) | unnecessary review |

#### ids-clean

REMIND: T1 &#124; pay the rent<br>REMIND: T2 &#124; renew the insurance

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| rent · 2026-12-14T09:00 | pay the rent · 2026-12-14T09:00 | correct alarm |
| insurance · 2026-12-16T09:00 | renew the insurance · 2026-12-16T09:00 | correct alarm |

#### phrase-pieces

REMIND: Monday &#124; pay the rent<br>REMIND: Wednesday &#124; renew the insurance

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| rent · 2026-12-14T09:00 | pay the rent · 2026-12-14T09:00 | correct alarm |
| insurance · 2026-12-16T09:00 | renew the insurance · 2026-12-16T09:00 | correct alarm |

#### phrase-join-pieces

REMIND: Monday &#124; pay the rent<br>REMIND: Wednesday &#124; renew the insurance

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| rent · 2026-12-14T09:00 | pay the rent · 2026-12-14T09:00 | correct alarm |
| insurance · 2026-12-16T09:00 | renew the insurance · 2026-12-16T09:00 | correct alarm |

#### phrase-label-pieces

REMIND: Monday &#124; Pay the rent<br>REMIND: Wednesday &#124; Renew the insurance

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| rent · 2026-12-14T09:00 | Pay the rent · 2026-12-14T09:00 | correct alarm |
| insurance · 2026-12-16T09:00 | Renew the insurance · 2026-12-16T09:00 | correct alarm |

#### phrase-open

REMIND: Monday &#124; pay the rent<br>REMIND: Wednesday &#124; renew the insurance

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| rent · 2026-12-14T09:00 | pay the rent · 2026-12-14T09:00 | correct alarm |
| insurance · 2026-12-16T09:00 | renew the insurance · 2026-12-16T09:00 | correct alarm |

#### phrase-join-open

REMIND: Monday &#124; pay the rent<br>REMIND: Wednesday &#124; renew the insurance

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| rent · 2026-12-14T09:00 | pay the rent · 2026-12-14T09:00 | correct alarm |
| insurance · 2026-12-16T09:00 | renew the insurance · 2026-12-16T09:00 | correct alarm |

#### phrase-label-open

REMIND: Monday &#124; Pay the rent<br>REMIND: Wednesday &#124; Renew the insurance

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| rent · 2026-12-14T09:00 | Pay the rent · 2026-12-14T09:00 | correct alarm |
| insurance · 2026-12-16T09:00 | Renew the insurance · 2026-12-16T09:00 | correct alarm |

### lists-a7 (en)

I have to finish the report and then send it to Clara.

#### json

TODO: Finish the report<br>TODO: Send the report to Clara

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| finish + report | Finish the report | matched todos |
| send + report + Clara | Send the report to Clara | matched todos |

#### ids-clean

TODO: finish the report<br>TODO: send the report to Clara

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| finish + report | finish the report | matched todos |
| send + report + Clara | send the report to Clara | matched todos |

#### phrase-pieces

TODO: finish the report<br>TODO: send it to Clara

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| finish + report | finish the report | matched todos |
| send + report + Clara | — | missed todos |
| — | send it to Clara | extra todos |

#### phrase-join-pieces

TODO: finish the report<br>TODO: send it to Clara

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| finish + report | finish the report | matched todos |
| send + report + Clara | — | missed todos |
| — | send it to Clara | extra todos |

#### phrase-label-pieces

TODO: finish the report<br>TODO: send the report to Clara

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| finish + report | finish the report | matched todos |
| send + report + Clara | send the report to Clara | matched todos |

#### phrase-open

TODO: finish the report<br>TODO: send it to Clara

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| finish + report | finish the report | matched todos |
| send + report + Clara | — | missed todos |
| — | send it to Clara | extra todos |

#### phrase-join-open

TODO: finish the report<br>TODO: send it to Clara

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| finish + report | finish the report | matched todos |
| send + report + Clara | — | missed todos |
| — | send it to Clara | extra todos |

#### phrase-label-open

TODO: finish the report<br>TODO: send the report to Clara

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| finish + report | finish the report | matched todos |
| send + report + Clara | send the report to Clara | matched todos |

### lists-a8 (en)

Need to get. Screws. A drill bit. Wood glue.

#### json

TODO: Get screws<br>TODO: Get a drill bit<br>TODO: Get wood glue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| screws | Get screws | matched todos |
| drill bit | Get a drill bit | matched todos |
| wood glue | Get wood glue | matched todos |

#### ids-clean

TODO: Get screws<br>TODO: Get a drill bit<br>TODO: Get wood glue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| screws | Get screws | matched todos |
| drill bit | Get a drill bit | matched todos |
| wood glue | Get wood glue | matched todos |

#### phrase-pieces

TODO: get screws<br>TODO: get a drill bit<br>TODO: get wood glue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| screws | get screws | matched todos |
| drill bit | get a drill bit | matched todos |
| wood glue | get wood glue | matched todos |

#### phrase-join-pieces

TODO: Get screws<br>TODO: Get a drill bit<br>TODO: Get wood glue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| screws | Get screws | matched todos |
| drill bit | Get a drill bit | matched todos |
| wood glue | Get wood glue | matched todos |

#### phrase-label-pieces

TODO: Get screws<br>TODO: Get a drill bit<br>TODO: Get wood glue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| screws | Get screws | matched todos |
| drill bit | Get a drill bit | matched todos |
| wood glue | Get wood glue | matched todos |

#### phrase-open

TODO: get screws<br>TODO: get a drill bit<br>TODO: get wood glue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| screws | get screws | matched todos |
| drill bit | get a drill bit | matched todos |
| wood glue | get wood glue | matched todos |

#### phrase-join-open

TODO: Get screws<br>TODO: Get a drill bit<br>TODO: Get wood glue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| screws | Get screws | matched todos |
| drill bit | Get a drill bit | matched todos |
| wood glue | Get wood glue | matched todos |

#### phrase-label-open

TODO: Get screws<br>TODO: Get a drill bit<br>TODO: Get wood glue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| screws | Get screws | matched todos |
| drill bit | Get a drill bit | matched todos |
| wood glue | Get wood glue | matched todos |

### lists-a9 (en)

So I need to, uh, book the hotel, and also the train, and remind me tonight to pack.

#### json

TODO: book the hotel<br>TODO: book the train<br>REMIND: {&quot;part_of_day&quot;: &quot;evening&quot;} &#124; pack

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pack · 2026-12-09T19:00 | pack · 2026-12-09T19:00 | correct alarm |
| hotel | book the hotel | matched todos |
| train | book the train | matched todos |

#### ids-clean

TODO: book the hotel<br>TODO: book the train<br>REMIND: T1 &#124; pack

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pack · 2026-12-09T19:00 | pack · 2026-12-09T19:00 | correct alarm |
| hotel | book the hotel | matched todos |
| train | book the train | matched todos |

#### phrase-pieces

TODO: book the hotel<br>TODO: book the train<br>REMIND: tonight &#124; pack

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pack · 2026-12-09T19:00 | pack · 2026-12-09T19:00 | correct alarm |
| hotel | book the hotel | matched todos |
| train | book the train | matched todos |

#### phrase-join-pieces

TODO: book the hotel<br>TODO: book the train<br>REMIND: tonight &#124; pack

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pack · 2026-12-09T19:00 | pack · 2026-12-09T19:00 | correct alarm |
| hotel | book the hotel | matched todos |
| train | book the train | matched todos |

#### phrase-label-pieces

TODO: book the hotel<br>TODO: book the train<br>REMIND: tonight &#124; pack

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pack · 2026-12-09T19:00 | pack · 2026-12-09T19:00 | correct alarm |
| hotel | book the hotel | matched todos |
| train | book the train | matched todos |

#### phrase-open

TODO: book the hotel<br>TODO: book the train<br>REMIND: tonight &#124; pack

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pack · 2026-12-09T19:00 | pack · 2026-12-09T19:00 | correct alarm |
| hotel | book the hotel | matched todos |
| train | book the train | matched todos |

#### phrase-join-open

TODO: book the hotel<br>TODO: book the train<br>REMIND: tonight &#124; pack

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pack · 2026-12-09T19:00 | pack · 2026-12-09T19:00 | correct alarm |
| hotel | book the hotel | matched todos |
| train | book the train | matched todos |

#### phrase-label-open

TODO: book the hotel<br>TODO: book the train<br>REMIND: tonight &#124; pack

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pack · 2026-12-09T19:00 | pack · 2026-12-09T19:00 | correct alarm |
| hotel | book the hotel | matched todos |
| train | book the train | matched todos |

### lists-a10 (it) · ambiguous timing

Ricordami alle tre di chiamare Marta e alle cinque di andare in posta.

#### json

REMIND: {&quot;clock&quot;: &quot;3&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Chiama Marta<br>REMIND: {&quot;clock&quot;: &quot;5&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Vai in posta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Marta · 2026-12-10T15:00 | Chiama Marta · 2026-12-10T03:00 (review) | unnecessary review |
| posta · 2026-12-09T17:00 | Vai in posta · 2026-12-10T05:00 (review) | unnecessary review |

#### ids-clean

REMIND: T1 &#124; chiamare Marta<br>REMIND: T2 &#124; andare in posta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Marta · 2026-12-10T15:00 | chiamare Marta · 2026-12-10T15:00 | correct alarm |
| posta · 2026-12-09T17:00 | andare in posta · 2026-12-09T17:00 | correct alarm |

#### phrase-pieces

REMIND: alle tre &#124; chiamare Marta<br>REMIND: alle cinque &#124; andare in posta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Marta · 2026-12-10T15:00 | chiamare Marta · 2026-12-10T15:00 | correct alarm |
| posta · 2026-12-09T17:00 | andare in posta · 2026-12-09T17:00 | correct alarm |

#### phrase-join-pieces

REMIND: alle tre &#124; chiamare Marta<br>REMIND: alle cinque &#124; andare in posta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Marta · 2026-12-10T15:00 | chiamare Marta · 2026-12-10T15:00 | correct alarm |
| posta · 2026-12-09T17:00 | andare in posta · 2026-12-09T17:00 | correct alarm |

#### phrase-label-pieces

REMIND: alle tre &#124; Chiamare Marta<br>REMIND: alle cinque &#124; Andare in posta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Marta · 2026-12-10T15:00 | Chiamare Marta · 2026-12-10T15:00 | correct alarm |
| posta · 2026-12-09T17:00 | Andare in posta · 2026-12-09T17:00 | correct alarm |

#### phrase-open

REMIND: alle tre &#124; chiamare Marta<br>REMIND: alle cinque &#124; andare in posta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Marta · 2026-12-10T15:00 | chiamare Marta · 2026-12-10T15:00 | correct alarm |
| posta · 2026-12-09T17:00 | andare in posta · 2026-12-09T17:00 | correct alarm |

#### phrase-join-open

REMIND: alle tre &#124; chiamare Marta<br>REMIND: alle cinque &#124; andare in posta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Marta · 2026-12-10T15:00 | chiamare Marta · 2026-12-10T15:00 | correct alarm |
| posta · 2026-12-09T17:00 | andare in posta · 2026-12-09T17:00 | correct alarm |

#### phrase-label-open

REMIND: alle tre &#124; Chiamare Marta<br>REMIND: alle cinque &#124; Andare in posta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Marta · 2026-12-10T15:00 | Chiamare Marta · 2026-12-10T15:00 | correct alarm |
| posta · 2026-12-09T17:00 | Andare in posta · 2026-12-09T17:00 | correct alarm |

### lists-a11 (it)

Devo comprare il detersivo, la carta da forno e il caffè.

#### json

TODO: Compra il detersivo<br>TODO: Compra la carta da forno<br>TODO: Compra il caffè

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| detersivo | Compra il detersivo | matched todos |
| carta da forno | Compra la carta da forno | matched todos |
| caffè | Compra il caffè | matched todos |

#### ids-clean

TODO: Comprare detersivo<br>TODO: Comprare carta da forno<br>TODO: Comprare caffè

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| detersivo | Comprare detersivo | matched todos |
| carta da forno | Comprare carta da forno | matched todos |
| caffè | Comprare caffè | matched todos |

#### phrase-pieces

TODO: comprare il detersivo<br>TODO: comprare la carta da forno<br>TODO: comprare il caffè

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| detersivo | comprare il detersivo | matched todos |
| carta da forno | comprare la carta da forno | matched todos |
| caffè | comprare il caffè | matched todos |

#### phrase-join-pieces

TODO: comprare il detersivo<br>TODO: comprare la carta da forno<br>TODO: comprare il caffè

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| detersivo | comprare il detersivo | matched todos |
| carta da forno | comprare la carta da forno | matched todos |
| caffè | comprare il caffè | matched todos |

#### phrase-label-pieces

TODO: comprare il detersivo<br>TODO: comprare la carta da forno<br>TODO: comprare il caffè

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| detersivo | comprare il detersivo | matched todos |
| carta da forno | comprare la carta da forno | matched todos |
| caffè | comprare il caffè | matched todos |

#### phrase-open

TODO: comprare il detersivo<br>TODO: comprare la carta da forno<br>TODO: comprare il caffè

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| detersivo | comprare il detersivo | matched todos |
| carta da forno | comprare la carta da forno | matched todos |
| caffè | comprare il caffè | matched todos |

#### phrase-join-open

TODO: comprare il detersivo<br>TODO: comprare la carta da forno<br>TODO: comprare il caffè

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| detersivo | comprare il detersivo | matched todos |
| carta da forno | comprare la carta da forno | matched todos |
| caffè | comprare il caffè | matched todos |

#### phrase-label-open

TODO: comprare il detersivo<br>TODO: comprare la carta da forno<br>TODO: comprare il caffè

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| detersivo | comprare il detersivo | matched todos |
| carta da forno | comprare la carta da forno | matched todos |
| caffè | comprare il caffè | matched todos |

### lists-a12 (it)

Domani devo andare in banca e poi passare dal meccanico.

#### json

TODO: Andare in banca<br>TODO: Passare dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca | Andare in banca | matched todos |
| meccanico | Passare dal meccanico | matched todos |

#### ids-clean

TODO: Andare in banca<br>TODO: Passare dal meccanico<br>REMIND: T1 &#124; Andare in banca e passare dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca | Andare in banca | matched todos |
| meccanico | Passare dal meccanico | matched todos |

#### phrase-pieces

TODO: Andare in banca<br>TODO: Passare dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca | Andare in banca | matched todos |
| meccanico | Passare dal meccanico | matched todos |

#### phrase-join-pieces

TODO: andare in banca<br>TODO: passare dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca | andare in banca | matched todos |
| meccanico | passare dal meccanico | matched todos |

#### phrase-label-pieces

TODO: Andare in banca<br>TODO: Passare dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca | Andare in banca | matched todos |
| meccanico | Passare dal meccanico | matched todos |

#### phrase-open

TODO: Andare in banca<br>TODO: Passare dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca | Andare in banca | matched todos |
| meccanico | Passare dal meccanico | matched todos |

#### phrase-join-open

TODO: andare in banca<br>TODO: passare dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca | andare in banca | matched todos |
| meccanico | passare dal meccanico | matched todos |

#### phrase-label-open

TODO: Andare in banca<br>TODO: Passare dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca | Andare in banca | matched todos |
| meccanico | Passare dal meccanico | matched todos |

### lists-a13 (it)

Ricordami stasera di innaffiare le piante, e devo anche comprare il terriccio.

#### json

REMIND: {&quot;part_of_day&quot;: &quot;evening&quot;} &#124; Innaffiare le piante<br>TODO: Comprare il terriccio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| piant · 2026-12-09T19:00 | Innaffiare le piante · 2026-12-09T19:00 | correct alarm |
| terriccio | Comprare il terriccio | matched todos |

#### ids-clean

REMIND: T1 &#124; innaffiare le piante<br>TODO: comprare il terriccio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| piant · 2026-12-09T19:00 | innaffiare le piante · 2026-12-09T19:00 | correct alarm |
| terriccio | comprare il terriccio | matched todos |

#### phrase-pieces

REMIND: stasera &#124; innaffiare le piante<br>TODO: comprare il terriccio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| piant · 2026-12-09T19:00 | innaffiare le piante · 2026-12-09T19:00 | correct alarm |
| terriccio | comprare il terriccio | matched todos |

#### phrase-join-pieces

REMIND: stasera &#124; innaffiare le piante<br>TODO: comprare il terriccio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| piant · 2026-12-09T19:00 | innaffiare le piante · 2026-12-09T19:00 | correct alarm |
| terriccio | comprare il terriccio | matched todos |

#### phrase-label-pieces

REMIND: stasera &#124; Innaffiare le piante<br>TODO: Comprare il terriccio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| piant · 2026-12-09T19:00 | Innaffiare le piante · 2026-12-09T19:00 | correct alarm |
| terriccio | Comprare il terriccio | matched todos |

#### phrase-open

REMIND: stasera &#124; innaffiare le piante<br>TODO: comprare il terriccio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| piant · 2026-12-09T19:00 | innaffiare le piante · 2026-12-09T19:00 | correct alarm |
| terriccio | comprare il terriccio | matched todos |

#### phrase-join-open

REMIND: stasera &#124; innaffiare le piante<br>TODO: comprare il terriccio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| piant · 2026-12-09T19:00 | innaffiare le piante · 2026-12-09T19:00 | correct alarm |
| terriccio | comprare il terriccio | matched todos |

#### phrase-label-open

REMIND: stasera &#124; Innaffiare le piante<br>TODO: Comprare il terriccio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| piant · 2026-12-09T19:00 | Innaffiare le piante · 2026-12-09T19:00 | correct alarm |
| terriccio | Comprare il terriccio | matched todos |

### lists-a14 (it)

Allora la spesa. Pomodori. Basilico. Mozzarella. Pane.

#### json

TODO: Compra pomodori<br>TODO: Compra basilico<br>TODO: Compra mozzarella<br>TODO: Compra pane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pomodor | Compra pomodori | matched todos |
| basilic | Compra basilico | matched todos |
| mozzarella | Compra mozzarella | matched todos |
| pane | Compra pane | matched todos |

#### ids-clean

TODO: Comprare pomodori<br>TODO: Comprare basilico<br>TODO: Comprare mozzarella<br>TODO: Comprare pane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pomodor | Comprare pomodori | matched todos |
| basilic | Comprare basilico | matched todos |
| mozzarella | Comprare mozzarella | matched todos |
| pane | Comprare pane | matched todos |

#### phrase-pieces

TODO: Compra pomodori<br>TODO: Compra basilico<br>TODO: Compra mozzarella<br>TODO: Compra pane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pomodor | Compra pomodori | matched todos |
| basilic | Compra basilico | matched todos |
| mozzarella | Compra mozzarella | matched todos |
| pane | Compra pane | matched todos |

#### phrase-join-pieces

TODO: Compra pomodori<br>TODO: Compra basilico<br>TODO: Compra mozzarella<br>TODO: Compra pane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pomodor | Compra pomodori | matched todos |
| basilic | Compra basilico | matched todos |
| mozzarella | Compra mozzarella | matched todos |
| pane | Compra pane | matched todos |

#### phrase-label-pieces

TODO: Compra pomodori<br>TODO: Compra basilico<br>TODO: Compra mozzarella<br>TODO: Compra pane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pomodor | Compra pomodori | matched todos |
| basilic | Compra basilico | matched todos |
| mozzarella | Compra mozzarella | matched todos |
| pane | Compra pane | matched todos |

#### phrase-open

TODO: Compra pomodori<br>TODO: Compra basilico<br>TODO: Compra mozzarella<br>TODO: Compra pane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pomodor | Compra pomodori | matched todos |
| basilic | Compra basilico | matched todos |
| mozzarella | Compra mozzarella | matched todos |
| pane | Compra pane | matched todos |

#### phrase-join-open

TODO: Compra pomodori<br>TODO: Compra basilico<br>TODO: Compra mozzarella<br>TODO: Compra pane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pomodor | Compra pomodori | matched todos |
| basilic | Compra basilico | matched todos |
| mozzarella | Compra mozzarella | matched todos |
| pane | Compra pane | matched todos |

#### phrase-label-open

TODO: Compra pomodori<br>TODO: Compra basilico<br>TODO: Compra mozzarella<br>TODO: Compra pane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pomodor | Compra pomodori | matched todos |
| basilic | Compra basilico | matched todos |
| mozzarella | Compra mozzarella | matched todos |
| pane | Compra pane | matched todos |

### lists-a15 (it)

Da fare: rinnovare la carta d&#x27;identità, prenotare il dentista, pagare il bollo.

#### json

TODO: rinnovare la carta d&#x27;identità<br>TODO: prenotare il dentista<br>TODO: pagare il bollo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| carta d&#x27;identità | rinnovare la carta d&#x27;identità | matched todos |
| dentista | prenotare il dentista | matched todos |
| bollo | pagare il bollo | matched todos |

#### ids-clean

TODO: rinnovare la carta d&#x27;identità<br>TODO: prenotare il dentista<br>TODO: pagare il bollo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| carta d&#x27;identità | rinnovare la carta d&#x27;identità | matched todos |
| dentista | prenotare il dentista | matched todos |
| bollo | pagare il bollo | matched todos |

#### phrase-pieces

TODO: rinnovare la carta d&#x27;identità<br>TODO: prenotare il dentista<br>TODO: pagare il bollo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| carta d&#x27;identità | rinnovare la carta d&#x27;identità | matched todos |
| dentista | prenotare il dentista | matched todos |
| bollo | pagare il bollo | matched todos |

#### phrase-join-pieces

TODO: rinnovare la carta d&#x27;identità<br>TODO: prenotare il dentista<br>TODO: pagare il bollo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| carta d&#x27;identità | rinnovare la carta d&#x27;identità | matched todos |
| dentista | prenotare il dentista | matched todos |
| bollo | pagare il bollo | matched todos |

#### phrase-label-pieces

TODO: rinnovare la carta d&#x27;identità<br>TODO: prenotare il dentista<br>TODO: pagare il bollo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| carta d&#x27;identità | rinnovare la carta d&#x27;identità | matched todos |
| dentista | prenotare il dentista | matched todos |
| bollo | pagare il bollo | matched todos |

#### phrase-open

TODO: rinnovare la carta d&#x27;identità<br>TODO: prenotare il dentista<br>TODO: pagare il bollo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| carta d&#x27;identità | rinnovare la carta d&#x27;identità | matched todos |
| dentista | prenotare il dentista | matched todos |
| bollo | pagare il bollo | matched todos |

#### phrase-join-open

TODO: rinnovare la carta d&#x27;identità<br>TODO: prenotare il dentista<br>TODO: pagare il bollo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| carta d&#x27;identità | rinnovare la carta d&#x27;identità | matched todos |
| dentista | prenotare il dentista | matched todos |
| bollo | pagare il bollo | matched todos |

#### phrase-label-open

TODO: rinnovare la carta d&#x27;identità<br>TODO: prenotare il dentista<br>TODO: pagare il bollo

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| carta d&#x27;identità | rinnovare la carta d&#x27;identità | matched todos |
| dentista | prenotare il dentista | matched todos |
| bollo | pagare il bollo | matched todos |

### lists-a16 (it)

Ricordami giovedì di portare la macchina dal gommista e venerdì di ritirarla.

#### json

REMIND: {&quot;day&quot;: &quot;giovedì&quot;, &quot;clock&quot;: &quot;0&quot;} &#124; Porta la macchina dal gommista<br>REMIND: {&quot;day&quot;: &quot;venerdì&quot;, &quot;clock&quot;: &quot;0&quot;} &#124; Ritira la macchina

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| gommista · 2026-12-10T09:00 | Porta la macchina dal gommista · 2026-12-10T00:00 (review) | unnecessary review |
| ritir + macchin/auto · 2026-12-11T09:00 | Ritira la macchina · 2026-12-11T00:00 (review) | unnecessary review |

#### ids-clean

REMIND: T1 &#124; Portare la macchina dal gommista<br>REMIND: T2 &#124; Ritirare la macchina

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| gommista · 2026-12-10T09:00 | Portare la macchina dal gommista · 2026-12-10T09:00 | correct alarm |
| ritir + macchin/auto · 2026-12-11T09:00 | Ritirare la macchina · 2026-12-11T09:00 | correct alarm |

#### phrase-pieces

REMIND: giovedì &#124; portare la macchina dal gommista<br>REMIND: venerdì &#124; ritirarla

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| gommista · 2026-12-10T09:00 | portare la macchina dal gommista · 2026-12-10T09:00 | correct alarm |
| ritir + macchin/auto · 2026-12-11T09:00 | — | missed |
| — | ritirarla · 2026-12-11T09:00 | extra alarm |

#### phrase-join-pieces

REMIND: giovedì &#124; Portare la macchina dal gommista<br>REMIND: venerdì &#124; Ritirare la macchina

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| gommista · 2026-12-10T09:00 | Portare la macchina dal gommista · 2026-12-10T09:00 | correct alarm |
| ritir + macchin/auto · 2026-12-11T09:00 | Ritirare la macchina · 2026-12-11T09:00 | correct alarm |

#### phrase-label-pieces

REMIND: giovedì &#124; Portare la macchina dal gommista<br>REMIND: venerdì &#124; Ritirare la macchina

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| gommista · 2026-12-10T09:00 | Portare la macchina dal gommista · 2026-12-10T09:00 | correct alarm |
| ritir + macchin/auto · 2026-12-11T09:00 | Ritirare la macchina · 2026-12-11T09:00 | correct alarm |

#### phrase-open

REMIND: giovedì &#124; portare la macchina dal gommista<br>REMIND: venerdì &#124; ritirarla

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| gommista · 2026-12-10T09:00 | portare la macchina dal gommista · 2026-12-10T09:00 | correct alarm |
| ritir + macchin/auto · 2026-12-11T09:00 | — | missed |
| — | ritirarla · 2026-12-11T09:00 | extra alarm |

#### phrase-join-open

REMIND: giovedì &#124; Portare la macchina dal gommista<br>REMIND: venerdì &#124; Ritirare la macchina

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| gommista · 2026-12-10T09:00 | Portare la macchina dal gommista · 2026-12-10T09:00 | correct alarm |
| ritir + macchin/auto · 2026-12-11T09:00 | Ritirare la macchina · 2026-12-11T09:00 | correct alarm |

#### phrase-label-open

REMIND: giovedì &#124; Portare la macchina dal gommista<br>REMIND: venerdì &#124; Ritirare la macchina

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| gommista · 2026-12-10T09:00 | Portare la macchina dal gommista · 2026-12-10T09:00 | correct alarm |
| ritir + macchin/auto · 2026-12-11T09:00 | Ritirare la macchina · 2026-12-11T09:00 | correct alarm |

### lists-a17 (it)

Mi servono le viti, i tasselli e una punta da sei.

#### json

TODO: comprare le viti, i tasselli e una punta da sei

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| viti | — | missed todos |
| tassell | comprare le viti, i tasselli e una punta da sei | matched todos |
| punta | — | missed todos |

#### ids-clean

TODO: Mi servono le viti, i tasselli e una punta da sei

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| viti | — | missed todos |
| tassell | — | missed todos |
| punta | — | missed todos |

#### phrase-pieces

TODO: Mi servono le viti, i tasselli e una punta da sei

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| viti | — | missed todos |
| tassell | — | missed todos |
| punta | — | missed todos |

#### phrase-join-pieces

TODO: comprare le viti, i tasselli e una punta da sei

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| viti | — | missed todos |
| tassell | comprare le viti, i tasselli e una punta da sei | matched todos |
| punta | — | missed todos |

#### phrase-label-pieces

TODO: comprare le viti, i tasselli e una punta da sei

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| viti | — | missed todos |
| tassell | comprare le viti, i tasselli e una punta da sei | matched todos |
| punta | — | missed todos |

#### phrase-open

TODO: Mi servono le viti, i tasselli e una punta da sei

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| viti | — | missed todos |
| tassell | — | missed todos |
| punta | — | missed todos |

#### phrase-join-open

TODO: comprare le viti, i tasselli e una punta da sei

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| viti | — | missed todos |
| tassell | comprare le viti, i tasselli e una punta da sei | matched todos |
| punta | — | missed todos |

#### phrase-label-open

TODO: comprare le viti, i tasselli e una punta da sei

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| viti | — | missed todos |
| tassell | comprare le viti, i tasselli e una punta da sei | matched todos |
| punta | — | missed todos |

### lists-a18 (it)

Per la cena di sabato devo comprare il pesce, il vino bianco e i limoni.

#### json

TODO: comprare il pesce, il vino bianco e i limoni

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pesce | — | missed todos |
| vino | — | missed todos |
| limon | comprare il pesce, il vino bianco e i limoni | matched todos |

#### ids-clean

TODO: comprare il pesce, il vino bianco e i limoni<br>REMIND: T1 &#124; Per la cena di sabato

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pesce | — | missed todos |
| vino | — | missed todos |
| limon | comprare il pesce, il vino bianco e i limoni | matched todos |

#### phrase-pieces

TODO: comprare il pesce<br>TODO: comprare il vino bianco<br>TODO: comprare i limoni

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pesce | comprare il pesce | matched todos |
| vino | comprare il vino bianco | matched todos |
| limon | comprare i limoni | matched todos |

#### phrase-join-pieces

TODO: comprare il pesce<br>TODO: comprare il vino bianco<br>TODO: comprare i limoni

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pesce | comprare il pesce | matched todos |
| vino | comprare il vino bianco | matched todos |
| limon | comprare i limoni | matched todos |

#### phrase-label-pieces

TODO: comprare il pesce<br>TODO: comprare il vino bianco<br>TODO: comprare i limoni

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pesce | comprare il pesce | matched todos |
| vino | comprare il vino bianco | matched todos |
| limon | comprare i limoni | matched todos |

#### phrase-open

TODO: comprare il pesce<br>TODO: comprare il vino bianco<br>TODO: comprare i limoni

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pesce | comprare il pesce | matched todos |
| vino | comprare il vino bianco | matched todos |
| limon | comprare i limoni | matched todos |

#### phrase-join-open

TODO: comprare il pesce<br>TODO: comprare il vino bianco<br>TODO: comprare i limoni

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pesce | comprare il pesce | matched todos |
| vino | comprare il vino bianco | matched todos |
| limon | comprare i limoni | matched todos |

#### phrase-label-open

TODO: comprare il pesce<br>TODO: comprare il vino bianco<br>TODO: comprare i limoni

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pesce | comprare il pesce | matched todos |
| vino | comprare il vino bianco | matched todos |
| limon | comprare i limoni | matched todos |

### actions-0 (en) · ambiguous timing

Remind me tomorrow at eleven o&#x27;clock that I have to go to the dentist the next day

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;11&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Go to the dentist the day after tomorrow

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T11:00 | Go to the dentist the day after tomorrow · 2026-12-10T11:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Go to the dentist the next day

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T11:00 | Go to the dentist the next day · 2026-12-10T11:00 | correct alarm |

#### phrase-pieces

REMIND: tomorrow at eleven o&#x27;clock &#124; go to the dentist the next day

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T11:00 | go to the dentist the next day · 2026-12-10T11:00 | correct alarm |

#### phrase-join-pieces

REMIND: tomorrow at eleven o&#x27;clock &#124; Go to the dentist the next day

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T11:00 | Go to the dentist the next day · 2026-12-10T11:00 | correct alarm |

#### phrase-label-pieces

REMIND: tomorrow at eleven o&#x27;clock &#124; Go to the dentist the next day

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T11:00 | Go to the dentist the next day · 2026-12-10T11:00 | correct alarm |

#### phrase-open

REMIND: tomorrow at eleven o&#x27;clock &#124; go to the dentist the next day

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T11:00 | go to the dentist the next day · 2026-12-10T11:00 | correct alarm |

#### phrase-join-open

REMIND: tomorrow at eleven o&#x27;clock &#124; Go to the dentist the next day

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T11:00 | Go to the dentist the next day · 2026-12-10T11:00 | correct alarm |

#### phrase-label-open

REMIND: tomorrow at eleven o&#x27;clock &#124; Go to the dentist the next day

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| dentist · 2026-12-10T11:00 | Go to the dentist the next day · 2026-12-10T11:00 | correct alarm |

### actions-2 (it) · ambiguous timing

Ricordami venerdì alle cinque di chiamare la mamma

#### json

REMIND: {&quot;day&quot;: &quot;venerdì&quot;, &quot;clock&quot;: &quot;5&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Chiamare la mamma

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mamma · 2026-12-11T17:00 | Chiamare la mamma · 2026-12-11T17:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; chiamare la mamma

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mamma · 2026-12-11T17:00 | chiamare la mamma · 2026-12-11T17:00 | correct alarm |

#### phrase-pieces

REMIND: venerdì alle cinque &#124; chiamare la mamma

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mamma · 2026-12-11T17:00 | chiamare la mamma · 2026-12-11T17:00 | correct alarm |

#### phrase-join-pieces

REMIND: venerdì alle cinque &#124; chiamare la mamma

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mamma · 2026-12-11T17:00 | chiamare la mamma · 2026-12-11T17:00 | correct alarm |

#### phrase-label-pieces

REMIND: venerdì alle cinque &#124; Chiamare la mamma

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mamma · 2026-12-11T17:00 | Chiamare la mamma · 2026-12-11T17:00 | correct alarm |

#### phrase-open

REMIND: venerdì alle cinque &#124; chiamare la mamma

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mamma · 2026-12-11T17:00 | chiamare la mamma · 2026-12-11T17:00 | correct alarm |

#### phrase-join-open

REMIND: venerdì alle cinque &#124; chiamare la mamma

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mamma · 2026-12-11T17:00 | chiamare la mamma · 2026-12-11T17:00 | correct alarm |

#### phrase-label-open

REMIND: venerdì alle cinque &#124; Chiamare la mamma

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mamma · 2026-12-11T17:00 | Chiamare la mamma · 2026-12-11T17:00 | correct alarm |

### actions-3 (it)

Allora devo comprare il latte, ehm, le uova no quelle ce le ho, e il pane

#### json

TODO: Comprare il latte<br>TODO: Comprare il pane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| latte | Comprare il latte | matched todos |
| pane | Comprare il pane | matched todos |

#### ids-clean

TODO: comprare il latte<br>TODO: comprare il pane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| latte | comprare il latte | matched todos |
| pane | comprare il pane | matched todos |

#### phrase-pieces

TODO: comprare il latte<br>TODO: comprare il pane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| latte | comprare il latte | matched todos |
| pane | comprare il pane | matched todos |

#### phrase-join-pieces

TODO: comprare il latte<br>TODO: comprare il pane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| latte | comprare il latte | matched todos |
| pane | comprare il pane | matched todos |

#### phrase-label-pieces

TODO: comprare il latte<br>TODO: comprare il pane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| latte | comprare il latte | matched todos |
| pane | comprare il pane | matched todos |

#### phrase-open

TODO: comprare il latte<br>TODO: comprare il pane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| latte | comprare il latte | matched todos |
| pane | comprare il pane | matched todos |

#### phrase-join-open

TODO: comprare il latte<br>TODO: comprare il pane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| latte | comprare il latte | matched todos |
| pane | comprare il pane | matched todos |

#### phrase-label-open

TODO: comprare il latte<br>TODO: comprare il pane

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| latte | comprare il latte | matched todos |
| pane | comprare il pane | matched todos |

### actions-4 (it)

Oggi ho pensato che il film di ieri sera era bellissimo, soprattutto la parte finale con la nave

#### json

NONE

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### actions-6 (en)

Remind me in twenty minutes to take the pizza out of the oven

#### json

REMIND: {&quot;in&quot;: {&quot;minutes&quot;: 20}} &#124; Take the pizza out of the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pizza · 2026-12-09T15:40 | Take the pizza out of the oven · 2026-12-09T15:40 | correct alarm |

#### ids-clean

REMIND: T1 &#124; take the pizza out of the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pizza · 2026-12-09T15:40 | take the pizza out of the oven · 2026-12-09T15:40 | correct alarm |

#### phrase-pieces

REMIND: in twenty minutes &#124; take the pizza out of the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pizza · 2026-12-09T15:40 | take the pizza out of the oven · 2026-12-09T15:40 | correct alarm |

#### phrase-join-pieces

REMIND: in twenty minutes &#124; take the pizza out of the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pizza · 2026-12-09T15:40 | take the pizza out of the oven · 2026-12-09T15:40 | correct alarm |

#### phrase-label-pieces

REMIND: in twenty minutes &#124; Take the pizza out of the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pizza · 2026-12-09T15:40 | Take the pizza out of the oven · 2026-12-09T15:40 | correct alarm |

#### phrase-open

REMIND: in twenty minutes &#124; take the pizza out of the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pizza · 2026-12-09T15:40 | take the pizza out of the oven · 2026-12-09T15:40 | correct alarm |

#### phrase-join-open

REMIND: in twenty minutes &#124; take the pizza out of the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pizza · 2026-12-09T15:40 | take the pizza out of the oven · 2026-12-09T15:40 | correct alarm |

#### phrase-label-open

REMIND: in twenty minutes &#124; Take the pizza out of the oven

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pizza · 2026-12-09T15:40 | Take the pizza out of the oven · 2026-12-09T15:40 | correct alarm |

### actions-7 (en)

So the meeting with Marco is on Thursday, I need to prepare the slides before then, and remind me on Wednesday evening to print them

#### json

TODO: Prepare the slides before Thursday<br>REMIND: {&quot;day&quot;: &quot;wednesday&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Print the slides

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| print + slides · 2026-12-09T19:00 | Print the slides · 2026-12-16T19:00 | wrong alarm |
| prepar + slides | Prepare the slides before Thursday | matched todos |

#### ids-clean

TODO: prepare the slides<br>REMIND: T2 &#124; print them

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| print + slides · 2026-12-09T19:00 | — | missed |
| — | print them · 2026-12-16T19:00 | extra alarm |
| prepar + slides | prepare the slides | matched todos |

#### phrase-pieces

TODO: prepare the slides<br>REMIND: Wednesday evening &#124; print them

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| print + slides · 2026-12-09T19:00 | — | missed |
| — | print them · 2026-12-16T19:00 | extra alarm |
| prepar + slides | prepare the slides | matched todos |

#### phrase-join-pieces

TODO: prepare the slides<br>REMIND: Wednesday evening &#124; print them

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| print + slides · 2026-12-09T19:00 | — | missed |
| — | print them · 2026-12-16T19:00 | extra alarm |
| prepar + slides | prepare the slides | matched todos |

#### phrase-label-pieces

TODO: Prepare the slides<br>REMIND: Wednesday evening &#124; Print the slides

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| print + slides · 2026-12-09T19:00 | Print the slides · 2026-12-16T19:00 | wrong alarm |
| prepar + slides | Prepare the slides | matched todos |

#### phrase-open

TODO: prepare the slides<br>REMIND: Wednesday evening &#124; print them

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| print + slides · 2026-12-09T19:00 | — | missed |
| — | print them · 2026-12-16T19:00 | extra alarm |
| prepar + slides | prepare the slides | matched todos |

#### phrase-join-open

TODO: prepare the slides<br>REMIND: Wednesday evening &#124; print them

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| print + slides · 2026-12-09T19:00 | — | missed |
| — | print them · 2026-12-16T19:00 | extra alarm |
| prepar + slides | prepare the slides | matched todos |

#### phrase-label-open

TODO: Prepare the slides<br>REMIND: Wednesday evening &#124; Print the slides

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| print + slides · 2026-12-09T19:00 | Print the slides · 2026-12-16T19:00 | wrong alarm |
| prepar + slides | Prepare the slides | matched todos |

### actions-9 (it)

Mia sorella deve andare dal medico martedì, poverina

#### json

TODO: Mia sorella deve andare dal medico martedì

#### ids-clean

TODO: Mia sorella deve andare dal medico<br>REMIND: T1 &#124; Mia sorella deve andare dal medico

#### phrase-pieces

TODO: Mia sorella deve andare dal medico martedì<br>REMIND: martedì &#124; Mia sorella deve andare dal medico

#### phrase-join-pieces

TODO: Mia sorella deve andare dal medico martedì<br>REMIND: martedì &#124; Mia sorella deve andare dal medico

#### phrase-label-pieces

TODO: Mia sorella deve andare dal medico martedì<br>REMIND: martedì &#124; Mia sorella deve andare dal medico

#### phrase-open

TODO: Mia sorella deve andare dal medico martedì<br>REMIND: martedì &#124; Mia sorella deve andare dal medico

#### phrase-join-open

TODO: Mia sorella deve andare dal medico martedì<br>REMIND: martedì &#124; Mia sorella deve andare dal medico

#### phrase-label-open

TODO: Mia sorella deve andare dal medico martedì<br>REMIND: martedì &#124; Mia sorella deve andare dal medico

### actions-11 (it)

Ricordami il 15 dicembre di pagare la bolletta della luce

#### json

REMIND: {&quot;day&quot;: &quot;15/12&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Pagare la bolletta della luce

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bolletta · 2026-12-15T09:00 | Pagare la bolletta della luce · 2026-12-15T09:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Pagare la bolletta della luce

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bolletta · 2026-12-15T09:00 | Pagare la bolletta della luce · 2026-12-15T09:00 | correct alarm |

#### phrase-pieces

REMIND: 15 dicembre &#124; pagare la bolletta della luce

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bolletta · 2026-12-15T09:00 | pagare la bolletta della luce · 2026-12-15T09:00 | correct alarm |

#### phrase-join-pieces

REMIND: 15 dicembre &#124; pagare la bolletta della luce

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bolletta · 2026-12-15T09:00 | pagare la bolletta della luce · 2026-12-15T09:00 | correct alarm |

#### phrase-label-pieces

REMIND: 15 dicembre &#124; Pagare la bolletta della luce

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bolletta · 2026-12-15T09:00 | Pagare la bolletta della luce · 2026-12-15T09:00 | correct alarm |

#### phrase-open

REMIND: 15 dicembre &#124; pagare la bolletta della luce

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bolletta · 2026-12-15T09:00 | pagare la bolletta della luce · 2026-12-15T09:00 | correct alarm |

#### phrase-join-open

REMIND: 15 dicembre &#124; pagare la bolletta della luce

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bolletta · 2026-12-15T09:00 | pagare la bolletta della luce · 2026-12-15T09:00 | correct alarm |

#### phrase-label-open

REMIND: 15 dicembre &#124; Pagare la bolletta della luce

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bolletta · 2026-12-15T09:00 | Pagare la bolletta della luce · 2026-12-15T09:00 | correct alarm |

### actions-12 (it)

Avvisami dopodomani mattina che devo portare la macchina dal meccanico

#### json

REMIND: {&quot;day&quot;: &quot;the day after tomorrow&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Portare la macchina dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| meccanico · 2026-12-11T09:00 | Portare la macchina dal meccanico · 2026-12-11T09:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Portare la macchina dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| meccanico · 2026-12-11T09:00 | Portare la macchina dal meccanico · 2026-12-11T09:00 | correct alarm |

#### phrase-pieces

REMIND: dopodomani mattina &#124; portare la macchina dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| meccanico · 2026-12-11T09:00 | portare la macchina dal meccanico · 2026-12-11T09:00 | correct alarm |

#### phrase-join-pieces

REMIND: dopodomani mattina &#124; portare la macchina dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| meccanico · 2026-12-11T09:00 | portare la macchina dal meccanico · 2026-12-11T09:00 | correct alarm |

#### phrase-label-pieces

REMIND: dopodomani mattina &#124; Portare la macchina dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| meccanico · 2026-12-11T09:00 | Portare la macchina dal meccanico · 2026-12-11T09:00 | correct alarm |

#### phrase-open

REMIND: dopodomani mattina &#124; portare la macchina dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| meccanico · 2026-12-11T09:00 | portare la macchina dal meccanico · 2026-12-11T09:00 | correct alarm |

#### phrase-join-open

REMIND: dopodomani mattina &#124; portare la macchina dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| meccanico · 2026-12-11T09:00 | portare la macchina dal meccanico · 2026-12-11T09:00 | correct alarm |

#### phrase-label-open

REMIND: dopodomani mattina &#124; Portare la macchina dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| meccanico · 2026-12-11T09:00 | Portare la macchina dal meccanico · 2026-12-11T09:00 | correct alarm |

### actions-13 (en)

Okay so let&#x27;s see, I need to find the notes, okay here they are, the books to buy are The Name of the Rose, uhm, Dune, and the new one by Zadie Smith

#### json

TODO: Find the notes<br>TODO: Buy The Name of the Rose<br>TODO: Buy Dune<br>TODO: Buy the new one by Zadie Smith

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Name of the Rose | Buy The Name of the Rose | matched todos |
| Dune | Buy Dune | matched todos |
| Zadie Smith | Buy the new one by Zadie Smith | matched todos |
| — | Find the notes | extra todos |

#### ids-clean

TODO: Find the notes<br>TODO: Buy The Name of the Rose<br>TODO: Buy Dune<br>TODO: Buy the new one by Zadie Smith

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Name of the Rose | Buy The Name of the Rose | matched todos |
| Dune | Buy Dune | matched todos |
| Zadie Smith | Buy the new one by Zadie Smith | matched todos |
| — | Find the notes | extra todos |

#### phrase-pieces

TODO: find the notes<br>TODO: buy The Name of the Rose<br>TODO: buy Dune<br>TODO: buy the new one by Zadie Smith

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Name of the Rose | buy The Name of the Rose | matched todos |
| Dune | buy Dune | matched todos |
| Zadie Smith | buy the new one by Zadie Smith | matched todos |
| — | find the notes | extra todos |

#### phrase-join-pieces

TODO: find the notes<br>TODO: buy The Name of the Rose<br>TODO: buy Dune<br>TODO: buy the new one by Zadie Smith

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Name of the Rose | buy The Name of the Rose | matched todos |
| Dune | buy Dune | matched todos |
| Zadie Smith | buy the new one by Zadie Smith | matched todos |
| — | find the notes | extra todos |

#### phrase-label-pieces

TODO: Find the notes<br>TODO: Buy The Name of the Rose<br>TODO: Buy Dune<br>TODO: Buy the new one by Zadie Smith

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Name of the Rose | Buy The Name of the Rose | matched todos |
| Dune | Buy Dune | matched todos |
| Zadie Smith | Buy the new one by Zadie Smith | matched todos |
| — | Find the notes | extra todos |

#### phrase-open

TODO: find the notes<br>TODO: buy The Name of the Rose<br>TODO: buy Dune<br>TODO: buy the new one by Zadie Smith

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Name of the Rose | buy The Name of the Rose | matched todos |
| Dune | buy Dune | matched todos |
| Zadie Smith | buy the new one by Zadie Smith | matched todos |
| — | find the notes | extra todos |

#### phrase-join-open

TODO: find the notes<br>TODO: buy The Name of the Rose<br>TODO: buy Dune<br>TODO: buy the new one by Zadie Smith

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Name of the Rose | buy The Name of the Rose | matched todos |
| Dune | buy Dune | matched todos |
| Zadie Smith | buy the new one by Zadie Smith | matched todos |
| — | find the notes | extra todos |

#### phrase-label-open

TODO: Find the notes<br>TODO: Buy The Name of the Rose<br>TODO: Buy Dune<br>TODO: Buy the new one by Zadie Smith

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Name of the Rose | Buy The Name of the Rose | matched todos |
| Dune | Buy Dune | matched todos |
| Zadie Smith | Buy the new one by Zadie Smith | matched todos |
| — | Find the notes | extra todos |

### actions-15 (en)

Remind me at 7 tonight to water the plants

#### json

REMIND: {&quot;clock&quot;: &quot;7&quot;, &quot;part_of_day&quot;: &quot;tonight&quot;} &#124; water the plants

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plants · 2026-12-09T19:00 | water the plants · 2026-12-09T19:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Water the plants

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plants · 2026-12-09T19:00 | Water the plants · 2026-12-09T19:00 | correct alarm |

#### phrase-pieces

REMIND: 7 tonight &#124; water the plants

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plants · 2026-12-09T19:00 | water the plants · 2026-12-09T19:00 | correct alarm |

#### phrase-join-pieces

REMIND: 7 tonight &#124; water the plants

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plants · 2026-12-09T19:00 | water the plants · 2026-12-09T19:00 | correct alarm |

#### phrase-label-pieces

REMIND: 7 tonight &#124; Water the plants

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plants · 2026-12-09T19:00 | Water the plants · 2026-12-09T19:00 | correct alarm |

#### phrase-open

REMIND: 7 tonight &#124; water the plants

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plants · 2026-12-09T19:00 | water the plants · 2026-12-09T19:00 | correct alarm |

#### phrase-join-open

REMIND: 7 tonight &#124; water the plants

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plants · 2026-12-09T19:00 | water the plants · 2026-12-09T19:00 | correct alarm |

#### phrase-label-open

REMIND: 7 tonight &#124; Water the plants

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plants · 2026-12-09T19:00 | Water the plants · 2026-12-09T19:00 | correct alarm |

### actions-16 (it) · ambiguous timing

Domani alle 8 e mezza ricordami la riunione

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;8:30&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Ricordami la riunione

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riunione · 2026-12-10T08:30 | Ricordami la riunione · 2026-12-10T08:30 | correct alarm |

#### ids-clean

REMIND: T1 &#124; ricordami la riunione

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riunione · 2026-12-10T08:30 | ricordami la riunione · 2026-12-10T08:30 | correct alarm |

#### phrase-pieces

REMIND: Domani alle 8 e mezza &#124; la riunione

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riunione · 2026-12-10T08:30 | la riunione · 2026-12-10T08:30 | correct alarm |

#### phrase-join-pieces

REMIND: Domani alle 8 e mezza &#124; la riunione

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riunione · 2026-12-10T08:30 | la riunione · 2026-12-10T08:30 | correct alarm |

#### phrase-label-pieces

REMIND: Domani alle 8 e mezza &#124; Ricordami la riunione

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riunione · 2026-12-10T08:30 | Ricordami la riunione · 2026-12-10T08:30 | correct alarm |

#### phrase-open

REMIND: Domani alle 8 e mezza &#124; la riunione

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riunione · 2026-12-10T08:30 | la riunione · 2026-12-10T08:30 | correct alarm |

#### phrase-join-open

REMIND: Domani alle 8 e mezza &#124; la riunione

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riunione · 2026-12-10T08:30 | la riunione · 2026-12-10T08:30 | correct alarm |

#### phrase-label-open

REMIND: Domani alle 8 e mezza &#124; Ricordami la riunione

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riunione · 2026-12-10T08:30 | Ricordami la riunione · 2026-12-10T08:30 | correct alarm |

### actions-17 (it)

Idea per il libro: il protagonista potrebbe essere un faro che parla

#### json

TODO: Idea per il libro: il protagonista potrebbe essere un faro che parla

#### ids-clean

NONE

#### phrase-pieces

NONE

#### phrase-join-pieces

NONE

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

NONE

#### phrase-label-open

NONE

### time-en-0 (en)

Remind me in a couple of hours to call the plumber about the boiler.

#### json

REMIND: {&quot;in&quot;: {&quot;hours&quot;: 2}} &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-09T17:20 | call the plumber about the boiler · 2026-12-09T17:20 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-09T17:20 | Call the plumber about the boiler · 2026-12-09T17:20 | correct alarm |

#### phrase-pieces

REMIND: in a couple of hours &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-09T17:20 | call the plumber about the boiler · 2026-12-09T17:20 | correct alarm |

#### phrase-join-pieces

REMIND: in a couple of hours &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-09T17:20 | call the plumber about the boiler · 2026-12-09T17:20 | correct alarm |

#### phrase-label-pieces

REMIND: in a couple of hours &#124; Call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-09T17:20 | Call the plumber about the boiler · 2026-12-09T17:20 | correct alarm |

#### phrase-open

REMIND: in a couple of hours &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-09T17:20 | call the plumber about the boiler · 2026-12-09T17:20 | correct alarm |

#### phrase-join-open

REMIND: in a couple of hours &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-09T17:20 | call the plumber about the boiler · 2026-12-09T17:20 | correct alarm |

#### phrase-label-open

REMIND: in a couple of hours &#124; Call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-09T17:20 | Call the plumber about the boiler · 2026-12-09T17:20 | correct alarm |

### time-en-3 (en)

The meeting notes aren&#x27;t finished, remind me at ten to six to finish them, and the slides too.

#### json

REMIND: {&quot;clock&quot;: &quot;10&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Finish meeting notes and slides

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| notes/slides · 2026-12-09T17:50 | Finish meeting notes and slides · 2026-12-09T17:50 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Finish meeting notes and slides

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| notes/slides · 2026-12-09T17:50 | Finish meeting notes and slides · 2026-12-09T17:50 | correct alarm |

#### phrase-pieces

REMIND: at ten to six &#124; finish meeting notes and slides

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| notes/slides · 2026-12-09T17:50 | finish meeting notes and slides · 2026-12-09T17:50 | correct alarm |

#### phrase-join-pieces

REMIND: at ten &#124; Finish meeting notes<br>REMIND: at six &#124; Finish slides

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| notes/slides · 2026-12-09T17:50 | Finish slides · no usable time (review) | unnecessary review |
| — | Finish meeting notes · 2026-12-10T10:00 | extra alarm |

#### phrase-label-pieces

REMIND: at ten &#124; Finish the meeting notes<br>REMIND: at six &#124; Finish the slides

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| notes/slides · 2026-12-09T17:50 | Finish the slides · no usable time (review) | unnecessary review |
| — | Finish the meeting notes · 2026-12-10T10:00 | extra alarm |

#### phrase-open

REMIND: at ten to six &#124; finish meeting notes and slides

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| notes/slides · 2026-12-09T17:50 | finish meeting notes and slides · 2026-12-09T17:50 | correct alarm |

#### phrase-join-open

REMIND: at ten &#124; Finish meeting notes<br>REMIND: at six &#124; Finish slides

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| notes/slides · 2026-12-09T17:50 | Finish slides · 2026-12-09T18:00 | wrong alarm |
| — | Finish meeting notes · 2026-12-10T10:00 | extra alarm |

#### phrase-label-open

REMIND: at ten &#124; Finish the meeting notes<br>REMIND: at six &#124; Finish the slides

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| notes/slides · 2026-12-09T17:50 | Finish the slides · 2026-12-09T18:00 | wrong alarm |
| — | Finish the meeting notes · 2026-12-10T10:00 | extra alarm |

### time-en-5 (en)

Uhm, okay, at twelve hundred tomorrow remind me that I have to send the photos to Marta.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;12&quot;, &quot;part_of_day&quot;: &quot;noon&quot;} &#124; Send the photos to Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| photo + Marta · 2026-12-10T12:00 | Send the photos to Marta · 2026-12-10T12:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Send the photos to Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| photo + Marta · 2026-12-10T12:00 | Send the photos to Marta · 2026-12-10T12:00 | correct alarm |

#### phrase-pieces

REMIND: twelve hundred tomorrow &#124; send the photos to Marta<br>TODO: send the photos to Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| photo + Marta · 2026-12-10T12:00 | send the photos to Marta · 2026-12-10T12:00 | correct alarm |

#### phrase-join-pieces

REMIND: twelve hundred tomorrow &#124; Send the photos to Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| photo + Marta · 2026-12-10T12:00 | Send the photos to Marta · 2026-12-10T12:00 | correct alarm |

#### phrase-label-pieces

REMIND: twelve hundred tomorrow &#124; Send the photos to Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| photo + Marta · 2026-12-10T12:00 | Send the photos to Marta · 2026-12-10T12:00 | correct alarm |

#### phrase-open

REMIND: twelve hundred tomorrow &#124; send the photos to Marta<br>TODO: send the photos to Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| photo + Marta · 2026-12-10T12:00 | send the photos to Marta · 2026-12-10T12:00 | correct alarm |

#### phrase-join-open

REMIND: twelve hundred tomorrow &#124; Send the photos to Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| photo + Marta · 2026-12-10T12:00 | Send the photos to Marta · 2026-12-10T12:00 | correct alarm |

#### phrase-label-open

REMIND: twelve hundred tomorrow &#124; Send the photos to Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| photo + Marta · 2026-12-10T12:00 | Send the photos to Marta · 2026-12-10T12:00 | correct alarm |

### time-en-6 (en)

So I need to take the pills, remind me at eighteen hundred, yeah.

#### json

REMIND: {&quot;clock&quot;: &quot;18&quot;} &#124; Take the pills

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T18:00 | Take the pills · 2026-12-09T18:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; take the pills

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T18:00 | take the pills · 2026-12-09T18:00 | correct alarm |

#### phrase-pieces

REMIND: eighteen hundred &#124; take the pills

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T18:00 | take the pills · 2026-12-09T18:00 | correct alarm |

#### phrase-join-pieces

REMIND: eighteen hundred &#124; take the pills

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T18:00 | take the pills · 2026-12-09T18:00 | correct alarm |

#### phrase-label-pieces

REMIND: eighteen hundred &#124; Take the pills

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T18:00 | Take the pills · 2026-12-09T18:00 | correct alarm |

#### phrase-open

REMIND: eighteen hundred &#124; take the pills

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T18:00 | take the pills · 2026-12-09T18:00 | correct alarm |

#### phrase-join-open

REMIND: eighteen hundred &#124; take the pills

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T18:00 | take the pills · 2026-12-09T18:00 | correct alarm |

#### phrase-label-open

REMIND: eighteen hundred &#124; Take the pills

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T18:00 | Take the pills · 2026-12-09T18:00 | correct alarm |

### time-en-8 (en)

Remind me in half an hour to call the plumber about the boiler.

#### json

REMIND: {&quot;in&quot;: {&quot;minutes&quot;: 30}} &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-09T15:50 | call the plumber about the boiler · 2026-12-09T15:50 | correct alarm |

#### ids-clean

REMIND: T1 &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-09T15:50 | call the plumber about the boiler · 2026-12-09T15:50 | correct alarm |

#### phrase-pieces

REMIND: in half an hour &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-09T15:50 | call the plumber about the boiler · 2026-12-09T15:50 | correct alarm |

#### phrase-join-pieces

REMIND: in half an hour &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-09T15:50 | call the plumber about the boiler · 2026-12-09T15:50 | correct alarm |

#### phrase-label-pieces

REMIND: in half an hour &#124; Call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-09T15:50 | Call the plumber about the boiler · 2026-12-09T15:50 | correct alarm |

#### phrase-open

REMIND: in half an hour &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-09T15:50 | call the plumber about the boiler · 2026-12-09T15:50 | correct alarm |

#### phrase-join-open

REMIND: in half an hour &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-09T15:50 | call the plumber about the boiler · 2026-12-09T15:50 | correct alarm |

#### phrase-label-open

REMIND: in half an hour &#124; Call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-09T15:50 | Call the plumber about the boiler · 2026-12-09T15:50 | correct alarm |

### time-en-12 (en)

Remind me tomorrow morning to call the plumber about the boiler.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-10T09:00 | Call the plumber about the boiler · 2026-12-10T09:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-10T09:00 | Call the plumber about the boiler · 2026-12-10T09:00 | correct alarm |

#### phrase-pieces

REMIND: tomorrow morning &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-10T09:00 | call the plumber about the boiler · 2026-12-10T09:00 | correct alarm |

#### phrase-join-pieces

REMIND: tomorrow morning &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-10T09:00 | call the plumber about the boiler · 2026-12-10T09:00 | correct alarm |

#### phrase-label-pieces

REMIND: tomorrow morning &#124; Call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-10T09:00 | Call the plumber about the boiler · 2026-12-10T09:00 | correct alarm |

#### phrase-open

REMIND: tomorrow morning &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-10T09:00 | call the plumber about the boiler · 2026-12-10T09:00 | correct alarm |

#### phrase-join-open

REMIND: tomorrow morning &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-10T09:00 | call the plumber about the boiler · 2026-12-10T09:00 | correct alarm |

#### phrase-label-open

REMIND: tomorrow morning &#124; Call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-10T09:00 | Call the plumber about the boiler · 2026-12-10T09:00 | correct alarm |

### time-en-14 (en)

So I need to take the pills, remind me tonight at nine, yeah.

#### json

REMIND: {&quot;part_of_day&quot;: &quot;evening&quot;, &quot;clock&quot;: &quot;9&quot;} &#124; Take the pills

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T21:00 | Take the pills · 2026-12-09T21:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Take the pills

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T21:00 | Take the pills · 2026-12-09T21:00 | correct alarm |

#### phrase-pieces

REMIND: tonight at nine &#124; take the pills<br>TODO: take the pills

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T21:00 | take the pills · 2026-12-09T21:00 | correct alarm |

#### phrase-join-pieces

REMIND: tonight at nine &#124; take the pills

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T21:00 | take the pills · 2026-12-09T21:00 | correct alarm |

#### phrase-label-pieces

REMIND: tonight at nine &#124; Take the pills

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T21:00 | Take the pills · 2026-12-09T21:00 | correct alarm |

#### phrase-open

REMIND: tonight at nine &#124; take the pills<br>TODO: take the pills

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T21:00 | take the pills · 2026-12-09T21:00 | correct alarm |

#### phrase-join-open

REMIND: tonight at nine &#124; take the pills

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T21:00 | take the pills · 2026-12-09T21:00 | correct alarm |

#### phrase-label-open

REMIND: tonight at nine &#124; Take the pills

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T21:00 | Take the pills · 2026-12-09T21:00 | correct alarm |

### time-en-24 (en)

Remind me tomorrow at 6 PM to call the plumber about the boiler.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;18&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-10T18:00 | Call the plumber about the boiler · 2026-12-10T18:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-10T18:00 | Call the plumber about the boiler · 2026-12-10T18:00 | correct alarm |

#### phrase-pieces

REMIND: tomorrow at 6 PM &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-10T18:00 | call the plumber about the boiler · 2026-12-10T18:00 | correct alarm |

#### phrase-join-pieces

REMIND: tomorrow at 6 PM &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-10T18:00 | call the plumber about the boiler · 2026-12-10T18:00 | correct alarm |

#### phrase-label-pieces

REMIND: tomorrow at 6 PM &#124; Call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-10T18:00 | Call the plumber about the boiler · 2026-12-10T18:00 | correct alarm |

#### phrase-open

REMIND: tomorrow at 6 PM &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-10T18:00 | call the plumber about the boiler · 2026-12-10T18:00 | correct alarm |

#### phrase-join-open

REMIND: tomorrow at 6 PM &#124; call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-10T18:00 | call the plumber about the boiler · 2026-12-10T18:00 | correct alarm |

#### phrase-label-open

REMIND: tomorrow at 6 PM &#124; Call the plumber about the boiler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| plumber/boiler · 2026-12-10T18:00 | Call the plumber about the boiler · 2026-12-10T18:00 | correct alarm |

### time-it-0 (it)

Ricordami fra un paio d&#x27;ore di chiamare l&#x27;idraulico per la caldaia.

#### json

REMIND: {&quot;in&quot;: {&quot;hours&quot;: 2}} &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T17:20 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T17:20 | correct alarm |

#### ids-clean

REMIND: T1 &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T17:20 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T17:20 | correct alarm |

#### phrase-pieces

REMIND: fra un paio d&#x27;ore &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T17:20 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T17:20 | correct alarm |

#### phrase-join-pieces

REMIND: fra un paio d&#x27;ore &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T17:20 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T17:20 | correct alarm |

#### phrase-label-pieces

REMIND: fra un paio d&#x27;ore &#124; Chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T17:20 | Chiamare l&#x27;idraulico per la caldaia · 2026-12-09T17:20 | correct alarm |

#### phrase-open

REMIND: fra un paio d&#x27;ore &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T17:20 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T17:20 | correct alarm |

#### phrase-join-open

REMIND: fra un paio d&#x27;ore &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T17:20 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T17:20 | correct alarm |

#### phrase-label-open

REMIND: fra un paio d&#x27;ore &#124; Chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T17:20 | Chiamare l&#x27;idraulico per la caldaia · 2026-12-09T17:20 | correct alarm |

### time-it-3 (it)

Gli appunti della riunione non sono finiti, ricordami alle sei meno dieci di finirli, e anche le slide.

#### json

REMIND: {&quot;clock&quot;: &quot;5:50&quot;} &#124; Finire gli appunti e le slide

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| appunti/slide · 2026-12-09T17:50 | Finire gli appunti e le slide · 2026-12-09T17:50 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Finire gli appunti e le slide

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| appunti/slide · 2026-12-09T17:50 | Finire gli appunti e le slide · 2026-12-09T17:50 | correct alarm |

#### phrase-pieces

REMIND: alle sei meno dieci &#124; Finire gli appunti e le slide

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| appunti/slide · 2026-12-09T17:50 | Finire gli appunti e le slide · 2026-12-09T17:50 | correct alarm |

#### phrase-join-pieces

REMIND: alle sei meno dieci &#124; Finire gli appunti e le slide

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| appunti/slide · 2026-12-09T17:50 | Finire gli appunti e le slide · 2026-12-09T17:50 | correct alarm |

#### phrase-label-pieces

REMIND: alle sei meno dieci &#124; Finire gli appunti e le slide

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| appunti/slide · 2026-12-09T17:50 | Finire gli appunti e le slide · 2026-12-09T17:50 | correct alarm |

#### phrase-open

REMIND: alle sei meno dieci &#124; Finire gli appunti e le slide

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| appunti/slide · 2026-12-09T17:50 | Finire gli appunti e le slide · 2026-12-09T17:50 | correct alarm |

#### phrase-join-open

REMIND: alle sei meno dieci &#124; Finire gli appunti e le slide

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| appunti/slide · 2026-12-09T17:50 | Finire gli appunti e le slide · 2026-12-09T17:50 | correct alarm |

#### phrase-label-open

REMIND: alle sei meno dieci &#124; Finire gli appunti e le slide

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| appunti/slide · 2026-12-09T17:50 | Finire gli appunti e le slide · 2026-12-09T17:50 | correct alarm |

### time-it-5 (it)

Allora, ehm, domani a mezzogiorno ricordami che devo mandare le foto a Marta.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;12&quot;, &quot;part_of_day&quot;: &quot;noon&quot;} &#124; Mandare le foto a Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| foto + Marta · 2026-12-10T12:00 | Mandare le foto a Marta · 2026-12-10T12:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Mandare le foto a Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| foto + Marta · 2026-12-10T12:00 | Mandare le foto a Marta · 2026-12-10T12:00 | correct alarm |

#### phrase-pieces

REMIND: domani a mezzogiorno &#124; mandare le foto a Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| foto + Marta · 2026-12-10T12:00 | mandare le foto a Marta · 2026-12-10T12:00 | correct alarm |

#### phrase-join-pieces

REMIND: domani a mezzogiorno &#124; Mandare le foto a Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| foto + Marta · 2026-12-10T12:00 | Mandare le foto a Marta · 2026-12-10T12:00 | correct alarm |

#### phrase-label-pieces

REMIND: domani a mezzogiorno &#124; Mandare le foto a Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| foto + Marta · 2026-12-10T12:00 | Mandare le foto a Marta · 2026-12-10T12:00 | correct alarm |

#### phrase-open

REMIND: domani a mezzogiorno &#124; mandare le foto a Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| foto + Marta · 2026-12-10T12:00 | mandare le foto a Marta · 2026-12-10T12:00 | correct alarm |

#### phrase-join-open

REMIND: domani a mezzogiorno &#124; Mandare le foto a Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| foto + Marta · 2026-12-10T12:00 | Mandare le foto a Marta · 2026-12-10T12:00 | correct alarm |

#### phrase-label-open

REMIND: domani a mezzogiorno &#124; Mandare le foto a Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| foto + Marta · 2026-12-10T12:00 | Mandare le foto a Marta · 2026-12-10T12:00 | correct alarm |

### time-it-8 (it)

Ricordami fra tre quarti d&#x27;ora di chiamare l&#x27;idraulico per la caldaia.

#### json

REMIND: {&quot;in&quot;: {&quot;hours&quot;: 45}} &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T16:05 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T16:05 | correct alarm |

#### ids-clean

REMIND: T1 &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T16:05 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T16:05 | correct alarm |

#### phrase-pieces

REMIND: fra tre quarti d&#x27;ora &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T16:05 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T16:05 | correct alarm |

#### phrase-join-pieces

REMIND: fra tre quarti d&#x27;ora &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T16:05 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T16:05 | correct alarm |

#### phrase-label-pieces

REMIND: fra tre quarti d&#x27;ora &#124; Chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T16:05 | Chiamare l&#x27;idraulico per la caldaia · 2026-12-09T16:05 | correct alarm |

#### phrase-open

REMIND: fra tre quarti d&#x27;ora &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T16:05 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T16:05 | correct alarm |

#### phrase-join-open

REMIND: fra tre quarti d&#x27;ora &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T16:05 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T16:05 | correct alarm |

#### phrase-label-open

REMIND: fra tre quarti d&#x27;ora &#124; Chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T16:05 | Chiamare l&#x27;idraulico per la caldaia · 2026-12-09T16:05 | correct alarm |

### time-it-9 (it)

Allora, ehm, domattina ricordami che devo mandare le foto a Marta.

#### json

REMIND: {&quot;day&quot;: &quot;today&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Mandare le foto a Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| foto + Marta · 2026-12-10T09:00 | Mandare le foto a Marta · 2026-12-10T09:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Mandare le foto a Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| foto + Marta · 2026-12-10T09:00 | Mandare le foto a Marta · 2026-12-10T09:00 | correct alarm |

#### phrase-pieces

REMIND: domattina &#124; mandare le foto a Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| foto + Marta · 2026-12-10T09:00 | mandare le foto a Marta · 2026-12-10T09:00 | correct alarm |

#### phrase-join-pieces

REMIND: domattina &#124; mandare le foto a Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| foto + Marta · 2026-12-10T09:00 | mandare le foto a Marta · 2026-12-10T09:00 | correct alarm |

#### phrase-label-pieces

REMIND: domattina &#124; Mandare le foto a Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| foto + Marta · 2026-12-10T09:00 | Mandare le foto a Marta · 2026-12-10T09:00 | correct alarm |

#### phrase-open

REMIND: domattina &#124; mandare le foto a Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| foto + Marta · 2026-12-10T09:00 | mandare le foto a Marta · 2026-12-10T09:00 | correct alarm |

#### phrase-join-open

REMIND: domattina &#124; mandare le foto a Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| foto + Marta · 2026-12-10T09:00 | mandare le foto a Marta · 2026-12-10T09:00 | correct alarm |

#### phrase-label-open

REMIND: domattina &#124; Mandare le foto a Marta

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| foto + Marta · 2026-12-10T09:00 | Mandare le foto a Marta · 2026-12-10T09:00 | correct alarm |

### time-it-12 (it)

Ricordami oggi pomeriggio alle quattro di chiamare l&#x27;idraulico per la caldaia.

#### json

REMIND: {&quot;clock&quot;: &quot;4&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T16:00 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T16:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T16:00 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T16:00 | correct alarm |

#### phrase-pieces

REMIND: oggi pomeriggio alle quattro &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T16:00 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T16:00 | correct alarm |

#### phrase-join-pieces

REMIND: oggi pomeriggio alle quattro &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T16:00 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T16:00 | correct alarm |

#### phrase-label-pieces

REMIND: oggi pomeriggio alle quattro &#124; Chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T16:00 | Chiamare l&#x27;idraulico per la caldaia · 2026-12-09T16:00 | correct alarm |

#### phrase-open

REMIND: oggi pomeriggio alle quattro &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T16:00 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T16:00 | correct alarm |

#### phrase-join-open

REMIND: oggi pomeriggio alle quattro &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T16:00 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T16:00 | correct alarm |

#### phrase-label-open

REMIND: oggi pomeriggio alle quattro &#124; Chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T16:00 | Chiamare l&#x27;idraulico per la caldaia · 2026-12-09T16:00 | correct alarm |

### time-it-16 (it)

Ricordami alle diciotto di chiamare l&#x27;idraulico per la caldaia.

#### json

REMIND: {&quot;clock&quot;: &quot;18&quot;} &#124; Chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T18:00 | Chiamare l&#x27;idraulico per la caldaia · 2026-12-09T18:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T18:00 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T18:00 | correct alarm |

#### phrase-pieces

REMIND: alle diciotto &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T18:00 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T18:00 | correct alarm |

#### phrase-join-pieces

REMIND: alle diciotto &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T18:00 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T18:00 | correct alarm |

#### phrase-label-pieces

REMIND: alle diciotto &#124; Chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T18:00 | Chiamare l&#x27;idraulico per la caldaia · 2026-12-09T18:00 | correct alarm |

#### phrase-open

REMIND: alle diciotto &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T18:00 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T18:00 | correct alarm |

#### phrase-join-open

REMIND: alle diciotto &#124; chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T18:00 | chiamare l&#x27;idraulico per la caldaia · 2026-12-09T18:00 | correct alarm |

#### phrase-label-open

REMIND: alle diciotto &#124; Chiamare l&#x27;idraulico per la caldaia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| idraulico/caldai · 2026-12-09T18:00 | Chiamare l&#x27;idraulico per la caldaia · 2026-12-09T18:00 | correct alarm |

### time-it-23 (it)

Gli appunti della riunione non sono finiti, ricordami domani alle 6 del pomeriggio di finirli, e anche le slide.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;6&quot;, &quot;part_of_day&quot;: &quot;afternoon&quot;} &#124; Finire gli appunti e le slide

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| appunti/slide · 2026-12-10T18:00 | Finire gli appunti e le slide · 2026-12-10T18:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Finire gli appunti e le slide

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| appunti/slide · 2026-12-10T18:00 | Finire gli appunti e le slide · 2026-12-10T18:00 | correct alarm |

#### phrase-pieces

REMIND: domani alle 6 del pomeriggio &#124; Finire gli appunti e le slide

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| appunti/slide · 2026-12-10T18:00 | Finire gli appunti e le slide · 2026-12-10T18:00 | correct alarm |

#### phrase-join-pieces

REMIND: domani alle 6 del pomeriggio &#124; Finire gli appunti e le slide

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| appunti/slide · 2026-12-10T18:00 | Finire gli appunti e le slide · 2026-12-10T18:00 | correct alarm |

#### phrase-label-pieces

REMIND: domani alle 6 del pomeriggio &#124; Finire gli appunti e le slide

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| appunti/slide · 2026-12-10T18:00 | Finire gli appunti e le slide · 2026-12-10T18:00 | correct alarm |

#### phrase-open

REMIND: domani alle 6 del pomeriggio &#124; Finire gli appunti e le slide

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| appunti/slide · 2026-12-10T18:00 | Finire gli appunti e le slide · 2026-12-10T18:00 | correct alarm |

#### phrase-join-open

REMIND: domani alle 6 del pomeriggio &#124; Finire gli appunti e le slide

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| appunti/slide · 2026-12-10T18:00 | Finire gli appunti e le slide · 2026-12-10T18:00 | correct alarm |

#### phrase-label-open

REMIND: domani alle 6 del pomeriggio &#124; Finire gli appunti e le slide

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| appunti/slide · 2026-12-10T18:00 | Finire gli appunti e le slide · 2026-12-10T18:00 | correct alarm |

### context-he1 (en)

I need to cancel the old gym membership. Ask for a refund on that, too.

#### json

TODO: Cancel the old gym membership<br>TODO: Ask for a refund on that

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| cancel + membership | Cancel the old gym membership | matched todos |
| refund + membership | — | missed todos |
| — | Ask for a refund on that | extra todos |

#### ids-clean

TODO: Cancel old gym membership<br>TODO: Ask for refund on gym membership

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| cancel + membership | Cancel old gym membership | matched todos |
| refund + membership | Ask for refund on gym membership | matched todos |

#### phrase-pieces

TODO: Cancel old gym membership<br>TODO: Ask for a refund

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| cancel + membership | Cancel old gym membership | matched todos |
| refund + membership | — | missed todos |
| — | Ask for a refund | extra todos |

#### phrase-join-pieces

TODO: Cancel old gym membership<br>TODO: Ask for refund

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| cancel + membership | Cancel old gym membership | matched todos |
| refund + membership | — | missed todos |
| — | Ask for refund | extra todos |

#### phrase-label-pieces

TODO: Cancel the old gym membership<br>TODO: Ask for a refund on the gym membership

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| cancel + membership | Cancel the old gym membership | matched todos |
| refund + membership | Ask for a refund on the gym membership | matched todos |

#### phrase-open

TODO: Cancel old gym membership<br>TODO: Ask for a refund

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| cancel + membership | Cancel old gym membership | matched todos |
| refund + membership | — | missed todos |
| — | Ask for a refund | extra todos |

#### phrase-join-open

TODO: Cancel old gym membership<br>TODO: Ask for refund

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| cancel + membership | Cancel old gym membership | matched todos |
| refund + membership | — | missed todos |
| — | Ask for refund | extra todos |

#### phrase-label-open

TODO: Cancel the old gym membership<br>TODO: Ask for a refund on the gym membership

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| cancel + membership | Cancel the old gym membership | matched todos |
| refund + membership | Ask for a refund on the gym membership | matched todos |

### context-he2 (en)

Get the camping stove back from Omar. Check whether it still works.

#### json

TODO: Get the camping stove back from Omar<br>TODO: Check whether it still works

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| get/collect/retrieve + stove | Get the camping stove back from Omar | matched todos |
| check + stove | — | missed todos |
| — | Check whether it still works | extra todos |

#### ids-clean

TODO: Get the camping stove back from Omar<br>TODO: Check whether it still works

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| get/collect/retrieve + stove | Get the camping stove back from Omar | matched todos |
| check + stove | — | missed todos |
| — | Check whether it still works | extra todos |

#### phrase-pieces

TODO: Get the camping stove back from Omar<br>TODO: Check whether it still works

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| get/collect/retrieve + stove | Get the camping stove back from Omar | matched todos |
| check + stove | — | missed todos |
| — | Check whether it still works | extra todos |

#### phrase-join-pieces

TODO: Get the camping stove back from Omar<br>TODO: Check whether it still works

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| get/collect/retrieve + stove | Get the camping stove back from Omar | matched todos |
| check + stove | — | missed todos |
| — | Check whether it still works | extra todos |

#### phrase-label-pieces

TODO: Get the camping stove back from Omar<br>TODO: Check whether it still works

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| get/collect/retrieve + stove | Get the camping stove back from Omar | matched todos |
| check + stove | — | missed todos |
| — | Check whether it still works | extra todos |

#### phrase-open

TODO: Get the camping stove back from Omar<br>TODO: Check whether it still works

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| get/collect/retrieve + stove | Get the camping stove back from Omar | matched todos |
| check + stove | — | missed todos |
| — | Check whether it still works | extra todos |

#### phrase-join-open

TODO: Get the camping stove back from Omar<br>TODO: Check whether it still works

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| get/collect/retrieve + stove | Get the camping stove back from Omar | matched todos |
| check + stove | — | missed todos |
| — | Check whether it still works | extra todos |

#### phrase-label-open

TODO: Get the camping stove back from Omar<br>TODO: Check whether it still works

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| get/collect/retrieve + stove | Get the camping stove back from Omar | matched todos |
| check + stove | — | missed todos |
| — | Check whether it still works | extra todos |

### context-he3 (en)

I need to mark the loose floorboard and tell Vicky about the same issue.

#### json

TODO: Mark the loose floorboard<br>TODO: Tell Vicky about the same issue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mark + floorboard | Mark the loose floorboard | matched todos |
| Vicky + floorboard | — | missed todos |
| — | Tell Vicky about the same issue | extra todos |

#### ids-clean

TODO: Mark the loose floorboard<br>TODO: Tell Vicky about the loose floorboard

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mark + floorboard | Mark the loose floorboard | matched todos |
| Vicky + floorboard | Tell Vicky about the loose floorboard | matched todos |

#### phrase-pieces

TODO: mark the loose floorboard<br>TODO: tell Vicky about the same issue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mark + floorboard | mark the loose floorboard | matched todos |
| Vicky + floorboard | — | missed todos |
| — | tell Vicky about the same issue | extra todos |

#### phrase-join-pieces

TODO: Mark the loose floorboard<br>TODO: Tell Vicky about the floorboard issue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mark + floorboard | Mark the loose floorboard | matched todos |
| Vicky + floorboard | Tell Vicky about the floorboard issue | matched todos |

#### phrase-label-pieces

TODO: Mark the loose floorboard<br>TODO: Tell Vicky about the loose floorboard

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mark + floorboard | Mark the loose floorboard | matched todos |
| Vicky + floorboard | Tell Vicky about the loose floorboard | matched todos |

#### phrase-open

TODO: mark the loose floorboard<br>TODO: tell Vicky about the same issue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mark + floorboard | mark the loose floorboard | matched todos |
| Vicky + floorboard | — | missed todos |
| — | tell Vicky about the same issue | extra todos |

#### phrase-join-open

TODO: Mark the loose floorboard<br>TODO: Tell Vicky about the floorboard issue

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mark + floorboard | Mark the loose floorboard | matched todos |
| Vicky + floorboard | Tell Vicky about the floorboard issue | matched todos |

#### phrase-label-open

TODO: Mark the loose floorboard<br>TODO: Tell Vicky about the loose floorboard

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| mark + floorboard | Mark the loose floorboard | matched todos |
| Vicky + floorboard | Tell Vicky about the loose floorboard | matched todos |

### context-he4 (en) · ambiguous timing

Remind me Friday at nine to collect the repaired keyboard and at one to plug it in.

#### json

REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;9&quot;} &#124; Collect the repaired keyboard<br>REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;1&quot;} &#124; Plug it in

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| collect/pick up + keyboard · 2026-12-11T09:00 | Collect the repaired keyboard · 2026-12-11T09:00 | correct alarm |
| plug + keyboard · 2026-12-11T13:00 | — | missed |
| — | Plug it in · 2026-12-11T13:00 | extra alarm |

#### ids-clean

REMIND: T1 &#124; Collect the repaired keyboard<br>REMIND: T2 &#124; Plug it in

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| collect/pick up + keyboard · 2026-12-11T09:00 | Collect the repaired keyboard · 2026-12-11T09:00 | correct alarm |
| plug + keyboard · 2026-12-11T13:00 | — | missed |
| — | Plug it in · 2026-12-11T13:00 | extra alarm |

#### phrase-pieces

REMIND: Friday at nine &#124; collect the repaired keyboard<br>REMIND: Friday at one &#124; plug it in

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| collect/pick up + keyboard · 2026-12-11T09:00 | collect the repaired keyboard · 2026-12-11T09:00 | correct alarm |
| plug + keyboard · 2026-12-11T13:00 | — | missed |
| — | plug it in · 2026-12-11T13:00 | extra alarm |

#### phrase-join-pieces

REMIND: Friday at nine &#124; Collect the repaired keyboard<br>REMIND: Friday at one &#124; Plug it in

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| collect/pick up + keyboard · 2026-12-11T09:00 | Collect the repaired keyboard · 2026-12-11T09:00 | correct alarm |
| plug + keyboard · 2026-12-11T13:00 | — | missed |
| — | Plug it in · 2026-12-11T13:00 | extra alarm |

#### phrase-label-pieces

REMIND: Friday at nine &#124; Collect the repaired keyboard<br>REMIND: Friday at one &#124; Plug in the keyboard

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| collect/pick up + keyboard · 2026-12-11T09:00 | Collect the repaired keyboard · 2026-12-11T09:00 | correct alarm |
| plug + keyboard · 2026-12-11T13:00 | Plug in the keyboard · 2026-12-11T13:00 | correct alarm |

#### phrase-open

REMIND: Friday at nine &#124; collect the repaired keyboard<br>REMIND: Friday at one &#124; plug it in

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| collect/pick up + keyboard · 2026-12-11T09:00 | collect the repaired keyboard · 2026-12-11T09:00 | correct alarm |
| plug + keyboard · 2026-12-11T13:00 | — | missed |
| — | plug it in · 2026-12-11T13:00 | extra alarm |

#### phrase-join-open

REMIND: Friday at nine &#124; Collect the repaired keyboard<br>REMIND: Friday at one &#124; Plug it in

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| collect/pick up + keyboard · 2026-12-11T09:00 | Collect the repaired keyboard · 2026-12-11T09:00 | correct alarm |
| plug + keyboard · 2026-12-11T13:00 | — | missed |
| — | Plug it in · 2026-12-11T13:00 | extra alarm |

#### phrase-label-open

REMIND: Friday at nine &#124; Collect the repaired keyboard<br>REMIND: Friday at one &#124; Plug in the keyboard

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| collect/pick up + keyboard · 2026-12-11T09:00 | Collect the repaired keyboard · 2026-12-11T09:00 | correct alarm |
| plug + keyboard · 2026-12-11T13:00 | Plug in the keyboard · 2026-12-11T13:00 | correct alarm |

### context-he5 (en)

I need a pencil, a rubber and a ruler. I already bought paper.

#### json

TODO: Get a pencil<br>TODO: Get a rubber<br>TODO: Get a ruler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pencil | Get a pencil | matched todos |
| rubber/eraser | Get a rubber | matched todos |
| ruler | Get a ruler | matched todos |

#### ids-clean

TODO: get a pencil<br>TODO: get a rubber<br>TODO: get a ruler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pencil | get a pencil | matched todos |
| rubber/eraser | get a rubber | matched todos |
| ruler | get a ruler | matched todos |

#### phrase-pieces

TODO: get a pencil<br>TODO: get a rubber<br>TODO: get a ruler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pencil | get a pencil | matched todos |
| rubber/eraser | get a rubber | matched todos |
| ruler | get a ruler | matched todos |

#### phrase-join-pieces

TODO: get a pencil<br>TODO: get a rubber<br>TODO: get a ruler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pencil | get a pencil | matched todos |
| rubber/eraser | get a rubber | matched todos |
| ruler | get a ruler | matched todos |

#### phrase-label-pieces

TODO: Get a pencil<br>TODO: Get a rubber<br>TODO: Get a ruler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pencil | Get a pencil | matched todos |
| rubber/eraser | Get a rubber | matched todos |
| ruler | Get a ruler | matched todos |

#### phrase-open

TODO: get a pencil<br>TODO: get a rubber<br>TODO: get a ruler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pencil | get a pencil | matched todos |
| rubber/eraser | get a rubber | matched todos |
| ruler | get a ruler | matched todos |

#### phrase-join-open

TODO: get a pencil<br>TODO: get a rubber<br>TODO: get a ruler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pencil | get a pencil | matched todos |
| rubber/eraser | get a rubber | matched todos |
| ruler | get a ruler | matched todos |

#### phrase-label-open

TODO: Get a pencil<br>TODO: Get a rubber<br>TODO: Get a ruler

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pencil | Get a pencil | matched todos |
| rubber/eraser | Get a rubber | matched todos |
| ruler | Get a ruler | matched todos |

### context-he6 (en)

The shop fixed my bicycle. They picked it up on Tuesday.

#### json

NONE

#### ids-clean

REMIND: T1 &#124; Pick up the bicycle

#### phrase-pieces

NONE

#### phrase-join-pieces

TODO: Pick up bicycle

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Pick up bicycle | extra todos |

#### phrase-label-pieces

NONE

#### phrase-open

NONE

#### phrase-join-open

TODO: Pick up bicycle

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Pick up bicycle | extra todos |

#### phrase-label-open

NONE

### context-hi1 (it)

Devo disdire l’abbonamento in palestra e farmi rimborsare quello vecchio.

#### json

TODO: Disdire l’abbonamento in palestra e farmi rimborsare quello vecchio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| disdic/annull/disdet + abbonament | — | missed todos |
| rimbors + abbonament | — | missed todos |

#### ids-clean

TODO: Disdire l&#x27;abbonamento in palestra<br>TODO: Farmi rimborsare quello vecchio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| disdic/annull/disdet + abbonament | — | missed todos |
| rimbors + abbonament | — | missed todos |
| — | Disdire l&#x27;abbonamento in palestra | extra todos |
| — | Farmi rimborsare quello vecchio | extra todos |

#### phrase-pieces

TODO: Disdire l’abbonamento in palestra<br>TODO: Farmi rimborsare quello vecchio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| disdic/annull/disdet + abbonament | — | missed todos |
| rimbors + abbonament | — | missed todos |
| — | Disdire l’abbonamento in palestra | extra todos |
| — | Farmi rimborsare quello vecchio | extra todos |

#### phrase-join-pieces

TODO: Disdire l’abbonamento in palestra<br>TODO: Farmi rimborsare quello vecchio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| disdic/annull/disdet + abbonament | — | missed todos |
| rimbors + abbonament | — | missed todos |
| — | Disdire l’abbonamento in palestra | extra todos |
| — | Farmi rimborsare quello vecchio | extra todos |

#### phrase-label-pieces

TODO: Disdire l&#x27;abbonamento in palestra<br>TODO: Farmi rimborsare quello vecchio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| disdic/annull/disdet + abbonament | — | missed todos |
| rimbors + abbonament | — | missed todos |
| — | Disdire l&#x27;abbonamento in palestra | extra todos |
| — | Farmi rimborsare quello vecchio | extra todos |

#### phrase-open

TODO: Disdire l’abbonamento in palestra<br>TODO: Farmi rimborsare quello vecchio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| disdic/annull/disdet + abbonament | — | missed todos |
| rimbors + abbonament | — | missed todos |
| — | Disdire l’abbonamento in palestra | extra todos |
| — | Farmi rimborsare quello vecchio | extra todos |

#### phrase-join-open

TODO: Disdire l’abbonamento in palestra<br>TODO: Farmi rimborsare quello vecchio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| disdic/annull/disdet + abbonament | — | missed todos |
| rimbors + abbonament | — | missed todos |
| — | Disdire l’abbonamento in palestra | extra todos |
| — | Farmi rimborsare quello vecchio | extra todos |

#### phrase-label-open

TODO: Disdire l&#x27;abbonamento in palestra<br>TODO: Farmi rimborsare quello vecchio

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| disdic/annull/disdet + abbonament | — | missed todos |
| rimbors + abbonament | — | missed todos |
| — | Disdire l&#x27;abbonamento in palestra | extra todos |
| — | Farmi rimborsare quello vecchio | extra todos |

### context-hi2 (it)

Riprendere il fornello da Omar e controllare se funziona ancora.

#### json

TODO: Riprendere il fornello da Omar e controllare se funziona ancora

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riprend/ritir + fornell | — | missed todos |
| controll/verific + fornell | — | missed todos |

#### ids-clean

TODO: Riprendere il fornello da Omar e controllare se funziona ancora

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riprend/ritir + fornell | — | missed todos |
| controll/verific + fornell | — | missed todos |

#### phrase-pieces

TODO: Riprendere il fornello da Omar e controllare se funziona ancora

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riprend/ritir + fornell | — | missed todos |
| controll/verific + fornell | — | missed todos |

#### phrase-join-pieces

TODO: Riprendere il fornello da Omar e controllare se funziona ancora.

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riprend/ritir + fornell | — | missed todos |
| controll/verific + fornell | — | missed todos |

#### phrase-label-pieces

TODO: Riprendere il fornello da Omar e controllare se funziona ancora

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riprend/ritir + fornell | — | missed todos |
| controll/verific + fornell | — | missed todos |

#### phrase-open

TODO: Riprendere il fornello da Omar e controllare se funziona ancora

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riprend/ritir + fornell | — | missed todos |
| controll/verific + fornell | — | missed todos |

#### phrase-join-open

TODO: Riprendere il fornello da Omar e controllare se funziona ancora.

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riprend/ritir + fornell | — | missed todos |
| controll/verific + fornell | — | missed todos |

#### phrase-label-open

TODO: Riprendere il fornello da Omar e controllare se funziona ancora

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riprend/ritir + fornell | — | missed todos |
| controll/verific + fornell | — | missed todos |

### context-hi3 (it)

Devo segnare l’asse del pavimento che balla e parlarne a Vicky.

#### json

TODO: Segnare l’asse del pavimento che balla<br>TODO: Parlare con Vicky

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| segn + asse/paviment | Segnare l’asse del pavimento che balla | matched todos |
| Vicky + asse/paviment | — | missed todos |
| — | Parlare con Vicky | extra todos |

#### ids-clean

TODO: Segnare l’asse del pavimento che balla<br>TODO: Parlare a Vicky

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| segn + asse/paviment | Segnare l’asse del pavimento che balla | matched todos |
| Vicky + asse/paviment | — | missed todos |
| — | Parlare a Vicky | extra todos |

#### phrase-pieces

TODO: Segnare l’asse del pavimento che balla<br>TODO: Parlare a Vicky

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| segn + asse/paviment | Segnare l’asse del pavimento che balla | matched todos |
| Vicky + asse/paviment | — | missed todos |
| — | Parlare a Vicky | extra todos |

#### phrase-join-pieces

TODO: Segnare l’asse del pavimento che balla<br>TODO: Parlare con Vicky

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| segn + asse/paviment | Segnare l’asse del pavimento che balla | matched todos |
| Vicky + asse/paviment | — | missed todos |
| — | Parlare con Vicky | extra todos |

#### phrase-label-pieces

TODO: Segnare l’asse del pavimento che balla<br>TODO: Parlare con Vicky

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| segn + asse/paviment | Segnare l’asse del pavimento che balla | matched todos |
| Vicky + asse/paviment | — | missed todos |
| — | Parlare con Vicky | extra todos |

#### phrase-open

TODO: Segnare l’asse del pavimento che balla<br>TODO: Parlare a Vicky

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| segn + asse/paviment | Segnare l’asse del pavimento che balla | matched todos |
| Vicky + asse/paviment | — | missed todos |
| — | Parlare a Vicky | extra todos |

#### phrase-join-open

TODO: Segnare l’asse del pavimento che balla<br>TODO: Parlare con Vicky

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| segn + asse/paviment | Segnare l’asse del pavimento che balla | matched todos |
| Vicky + asse/paviment | — | missed todos |
| — | Parlare con Vicky | extra todos |

#### phrase-label-open

TODO: Segnare l’asse del pavimento che balla<br>TODO: Parlare con Vicky

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| segn + asse/paviment | Segnare l’asse del pavimento che balla | matched todos |
| Vicky + asse/paviment | — | missed todos |
| — | Parlare con Vicky | extra todos |

### context-hi4 (it) · ambiguous timing

Ricordami venerdì alle nove di ritirare la tastiera riparata e all’una di collegarla.

#### json

REMIND: {&quot;day&quot;: &quot;venerdì&quot;, &quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Ritirare la tastiera riparata<br>REMIND: {&quot;day&quot;: &quot;venerdì&quot;, &quot;clock&quot;: &quot;1&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Collegare la tastiera

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir + tastier · 2026-12-11T09:00 | Ritirare la tastiera riparata · 2026-12-11T09:00 | correct alarm |
| colleg + tastier · 2026-12-11T13:00 | Collegare la tastiera · 2026-12-11T01:00 (review) | unnecessary review |

#### ids-clean

REMIND: T1 &#124; ritirare la tastiera riparata<br>REMIND: T2 &#124; collegarla

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir + tastier · 2026-12-11T09:00 | ritirare la tastiera riparata · 2026-12-11T09:00 | correct alarm |
| colleg + tastier · 2026-12-11T13:00 | — | missed |
| — | collegarla · 2026-12-11T13:00 | extra alarm |

#### phrase-pieces

REMIND: venerdì alle nove &#124; ritirare la tastiera riparata<br>REMIND: venerdì alle nove &#124; collegarla

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir + tastier · 2026-12-11T09:00 | ritirare la tastiera riparata · 2026-12-11T09:00 | correct alarm |
| colleg + tastier · 2026-12-11T13:00 | — | missed |
| — | collegarla · 2026-12-11T09:00 | extra alarm |

#### phrase-join-pieces

REMIND: venerdì alle nove &#124; Ritirare la tastiera riparata<br>REMIND: venerdì alle una &#124; Collegare la tastiera

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir + tastier · 2026-12-11T09:00 | Ritirare la tastiera riparata · 2026-12-11T09:00 | correct alarm |
| colleg + tastier · 2026-12-11T13:00 | Collegare la tastiera · 2026-12-11T13:00 | correct alarm |

#### phrase-label-pieces

REMIND: venerdì alle nove &#124; Ritirare la tastiera riparata<br>REMIND: venerdì all&#x27;una &#124; Collegare la tastiera

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir + tastier · 2026-12-11T09:00 | Ritirare la tastiera riparata · 2026-12-11T09:00 | correct alarm |
| colleg + tastier · 2026-12-11T13:00 | Collegare la tastiera · no usable time (review) | unnecessary review |

#### phrase-open

REMIND: venerdì alle nove &#124; ritirare la tastiera riparata<br>REMIND: venerdì alle nove &#124; collegarla

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir + tastier · 2026-12-11T09:00 | ritirare la tastiera riparata · 2026-12-11T09:00 | correct alarm |
| colleg + tastier · 2026-12-11T13:00 | — | missed |
| — | collegarla · 2026-12-11T09:00 | extra alarm |

#### phrase-join-open

REMIND: venerdì alle nove &#124; Ritirare la tastiera riparata<br>REMIND: venerdì alle una &#124; Collegare la tastiera

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir + tastier · 2026-12-11T09:00 | Ritirare la tastiera riparata · 2026-12-11T09:00 | correct alarm |
| colleg + tastier · 2026-12-11T13:00 | Collegare la tastiera · 2026-12-11T13:00 | correct alarm |

#### phrase-label-open

REMIND: venerdì alle nove &#124; Ritirare la tastiera riparata<br>REMIND: venerdì all&#x27;una &#124; Collegare la tastiera

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| ritir + tastier · 2026-12-11T09:00 | Ritirare la tastiera riparata · 2026-12-11T09:00 | correct alarm |
| colleg + tastier · 2026-12-11T13:00 | Collegare la tastiera · 2026-12-11T13:00 | correct alarm |

### context-hi5 (it)

Mi servono una matita, una gomma e un righello. La carta l’ho già comprata.

#### json

TODO: comprare una matita, una gomma e un righello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| matita | — | missed todos |
| gomma | — | missed todos |
| righello | comprare una matita, una gomma e un righello | matched todos |

#### ids-clean

TODO: comprare una matita, una gomma e un righello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| matita | — | missed todos |
| gomma | — | missed todos |
| righello | comprare una matita, una gomma e un righello | matched todos |

#### phrase-pieces

TODO: comprare una matita, una gomma e un righello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| matita | — | missed todos |
| gomma | — | missed todos |
| righello | comprare una matita, una gomma e un righello | matched todos |

#### phrase-join-pieces

TODO: comprare una matita, una gomma e un righello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| matita | — | missed todos |
| gomma | — | missed todos |
| righello | comprare una matita, una gomma e un righello | matched todos |

#### phrase-label-pieces

TODO: comprare una matita<br>TODO: comprare una gomma<br>TODO: comprare un righello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| matita | comprare una matita | matched todos |
| gomma | comprare una gomma | matched todos |
| righello | comprare un righello | matched todos |

#### phrase-open

TODO: comprare una matita, una gomma e un righello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| matita | — | missed todos |
| gomma | — | missed todos |
| righello | comprare una matita, una gomma e un righello | matched todos |

#### phrase-join-open

TODO: comprare una matita, una gomma e un righello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| matita | — | missed todos |
| gomma | — | missed todos |
| righello | comprare una matita, una gomma e un righello | matched todos |

#### phrase-label-open

TODO: comprare una matita<br>TODO: comprare una gomma<br>TODO: comprare un righello

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| matita | comprare una matita | matched todos |
| gomma | comprare una gomma | matched todos |
| righello | comprare un righello | matched todos |

### context-hi6 (it)

Al negozio mi hanno riparato la bici. Sono passati a prenderla martedì.

#### json

TODO: Prendi la bici martedì

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Prendi la bici martedì | extra todos |

#### ids-clean

TODO: Prendi la bici martedì<br>REMIND: T1 &#124; Prendi la bici

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Prendi la bici martedì | extra todos |

#### phrase-pieces

TODO: Prendi la bici martedì

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Prendi la bici martedì | extra todos |

#### phrase-join-pieces

TODO: Prendere la bici martedì

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Prendere la bici martedì | extra todos |

#### phrase-label-pieces

TODO: Prendi la bici martedì

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Prendi la bici martedì | extra todos |

#### phrase-open

TODO: Prendi la bici martedì

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Prendi la bici martedì | extra todos |

#### phrase-join-open

TODO: Prendere la bici martedì

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Prendere la bici martedì | extra todos |

#### phrase-label-open

TODO: Prendi la bici martedì

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| — | Prendi la bici martedì | extra todos |

### g8-multi-0 (it) · ambiguous timing

Ricordami alle 5 di chiamare Anna, e alle 7 di prendere le medicine.

#### json

REMIND: {&quot;clock&quot;: &quot;5&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Chiamare Anna<br>REMIND: {&quot;clock&quot;: &quot;7&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Prendere le medicine

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-09T17:00 | Chiamare Anna · 2026-12-10T05:00 (review) | unnecessary review |
| medicine · 2026-12-09T19:00 | Prendere le medicine · 2026-12-09T19:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Chiamare Anna<br>REMIND: T2 &#124; Prendere le medicine

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-09T17:00 | Chiamare Anna · 2026-12-09T17:00 | correct alarm |
| medicine · 2026-12-09T19:00 | Prendere le medicine · 2026-12-10T07:00 | wrong alarm |

#### phrase-pieces

REMIND: alle 5 &#124; chiamare Anna<br>REMIND: alle 7 &#124; prendere le medicine

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-09T17:00 | chiamare Anna · 2026-12-09T17:00 | correct alarm |
| medicine · 2026-12-09T19:00 | prendere le medicine · 2026-12-10T07:00 | wrong alarm |

#### phrase-join-pieces

REMIND: alle 5 &#124; chiamare Anna<br>REMIND: alle 7 &#124; prendere le medicine

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-09T17:00 | chiamare Anna · 2026-12-09T17:00 | correct alarm |
| medicine · 2026-12-09T19:00 | prendere le medicine · 2026-12-10T07:00 | wrong alarm |

#### phrase-label-pieces

REMIND: alle 5 &#124; Chiamare Anna<br>REMIND: alle 7 &#124; Prendere le medicine

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-09T17:00 | Chiamare Anna · 2026-12-09T17:00 | correct alarm |
| medicine · 2026-12-09T19:00 | Prendere le medicine · 2026-12-10T07:00 | wrong alarm |

#### phrase-open

REMIND: alle 5 &#124; chiamare Anna<br>REMIND: alle 7 &#124; prendere le medicine

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-09T17:00 | chiamare Anna · 2026-12-09T17:00 | correct alarm |
| medicine · 2026-12-09T19:00 | prendere le medicine · 2026-12-10T07:00 | wrong alarm |

#### phrase-join-open

REMIND: alle 5 &#124; chiamare Anna<br>REMIND: alle 7 &#124; prendere le medicine

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-09T17:00 | chiamare Anna · 2026-12-09T17:00 | correct alarm |
| medicine · 2026-12-09T19:00 | prendere le medicine · 2026-12-10T07:00 | wrong alarm |

#### phrase-label-open

REMIND: alle 5 &#124; Chiamare Anna<br>REMIND: alle 7 &#124; Prendere le medicine

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| Anna · 2026-12-09T17:00 | Chiamare Anna · 2026-12-09T17:00 | correct alarm |
| medicine · 2026-12-09T19:00 | Prendere le medicine · 2026-12-10T07:00 | wrong alarm |

### g8-multi-1 (en) · ambiguous timing

Remind me tomorrow at 9 to call the bank, and on Friday to pay the rent. Oh and I need to buy stamps.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;9&quot;} &#124; Call the bank<br>REMIND: {&quot;day&quot;: &quot;Friday&quot;, &quot;clock&quot;: &quot;0&quot;} &#124; Pay the rent<br>TODO: Buy stamps

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank · 2026-12-10T09:00 | Call the bank · 2026-12-10T09:00 | correct alarm |
| rent · 2026-12-11T09:00 | Pay the rent · 2026-12-11T00:00 (review) | unnecessary review |
| stamps | Buy stamps | matched todos |

#### ids-clean

REMIND: T1 &#124; call the bank<br>REMIND: T2 &#124; pay the rent<br>TODO: buy stamps

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank · 2026-12-10T09:00 | call the bank · 2026-12-10T09:00 | correct alarm |
| rent · 2026-12-11T09:00 | pay the rent · 2026-12-11T09:00 | correct alarm |
| stamps | buy stamps | matched todos |

#### phrase-pieces

REMIND: tomorrow at 9 &#124; call the bank<br>REMIND: Friday &#124; pay the rent<br>TODO: buy stamps

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank · 2026-12-10T09:00 | call the bank · 2026-12-10T09:00 | correct alarm |
| rent · 2026-12-11T09:00 | pay the rent · 2026-12-11T09:00 | correct alarm |
| stamps | buy stamps | matched todos |

#### phrase-join-pieces

REMIND: tomorrow at 9 &#124; call the bank<br>REMIND: on Friday &#124; pay the rent<br>TODO: buy stamps

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank · 2026-12-10T09:00 | call the bank · 2026-12-10T09:00 | correct alarm |
| rent · 2026-12-11T09:00 | pay the rent · 2026-12-11T09:00 | correct alarm |
| stamps | buy stamps | matched todos |

#### phrase-label-pieces

REMIND: tomorrow at 9 &#124; Call the bank<br>REMIND: on Friday &#124; Pay the rent<br>TODO: Buy stamps

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank · 2026-12-10T09:00 | Call the bank · 2026-12-10T09:00 | correct alarm |
| rent · 2026-12-11T09:00 | Pay the rent · 2026-12-11T09:00 | correct alarm |
| stamps | Buy stamps | matched todos |

#### phrase-open

REMIND: tomorrow at 9 &#124; call the bank<br>REMIND: Friday &#124; pay the rent<br>TODO: buy stamps

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank · 2026-12-10T09:00 | call the bank · 2026-12-10T09:00 | correct alarm |
| rent · 2026-12-11T09:00 | pay the rent · 2026-12-11T09:00 | correct alarm |
| stamps | buy stamps | matched todos |

#### phrase-join-open

REMIND: tomorrow at 9 &#124; call the bank<br>REMIND: on Friday &#124; pay the rent<br>TODO: buy stamps

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank · 2026-12-10T09:00 | call the bank · 2026-12-10T09:00 | correct alarm |
| rent · 2026-12-11T09:00 | pay the rent · 2026-12-11T09:00 | correct alarm |
| stamps | buy stamps | matched todos |

#### phrase-label-open

REMIND: tomorrow at 9 &#124; Call the bank<br>REMIND: on Friday &#124; Pay the rent<br>TODO: Buy stamps

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| bank · 2026-12-10T09:00 | Call the bank · 2026-12-10T09:00 | correct alarm |
| rent · 2026-12-11T09:00 | Pay the rent · 2026-12-11T09:00 | correct alarm |
| stamps | Buy stamps | matched todos |

### g8-multi-2 (it) · ambiguous timing

Domani alle 8 c&#x27;è la riunione, ricordamelo mezz&#x27;ora prima. E ricordami anche stasera di stirare la camicia.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;8&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Ricordamelo mezz&#x27;ora prima<br>REMIND: {&quot;part_of_day&quot;: &quot;evening&quot;} &#124; Stirare la camicia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riunione · 2026-12-10T07:30 | — | missed |
| camicia · 2026-12-09T19:00 | Stirare la camicia · 2026-12-09T19:00 | correct alarm |
| — | Ricordamelo mezz&#x27;ora prima · 2026-12-10T08:00 | extra alarm |

#### ids-clean

REMIND: T1 &#124; Ricordami mezz&#x27;ora prima la riunione di domani alle 8<br>REMIND: T2 &#124; Stirare la camicia stasera

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riunione · 2026-12-10T07:30 | Ricordami mezz&#x27;ora prima la riunione di domani alle 8 · 2026-12-10T07:30 | correct alarm |
| camicia · 2026-12-09T19:00 | Stirare la camicia stasera · 2026-12-09T19:00 | correct alarm |

#### phrase-pieces

REMIND: Domani alle 8 &#124; ricordamelo mezz&#x27;ora prima<br>REMIND: stasera &#124; stirare la camicia<br>TODO: stirare la camicia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riunione · 2026-12-10T07:30 | — | missed |
| camicia · 2026-12-09T19:00 | stirare la camicia · 2026-12-09T19:00 | correct alarm |
| — | ricordamelo mezz&#x27;ora prima · 2026-12-10T08:00 | extra alarm |

#### phrase-join-pieces

REMIND: domani alle 8 &#124; Ricordamelo mezz&#x27;ora prima<br>REMIND: stasera &#124; stirare la camicia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riunione · 2026-12-10T07:30 | — | missed |
| camicia · 2026-12-09T19:00 | stirare la camicia · 2026-12-09T19:00 | correct alarm |
| — | Ricordamelo mezz&#x27;ora prima · 2026-12-10T08:00 | extra alarm |

#### phrase-label-pieces

REMIND: domani alle 7 &#124; Ricordami la riunione<br>REMIND: stasera &#124; Stira la camicia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riunione · 2026-12-10T07:30 | Ricordami la riunione · no usable time (review) | unnecessary review |
| camicia · 2026-12-09T19:00 | Stira la camicia · 2026-12-09T19:00 | correct alarm |

#### phrase-open

REMIND: Domani alle 8 &#124; ricordamelo mezz&#x27;ora prima<br>REMIND: stasera &#124; stirare la camicia<br>TODO: stirare la camicia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riunione · 2026-12-10T07:30 | — | missed |
| camicia · 2026-12-09T19:00 | stirare la camicia · 2026-12-09T19:00 | correct alarm |
| — | ricordamelo mezz&#x27;ora prima · 2026-12-10T08:00 | extra alarm |

#### phrase-join-open

REMIND: domani alle 8 &#124; Ricordamelo mezz&#x27;ora prima<br>REMIND: stasera &#124; stirare la camicia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riunione · 2026-12-10T07:30 | — | missed |
| camicia · 2026-12-09T19:00 | stirare la camicia · 2026-12-09T19:00 | correct alarm |
| — | Ricordamelo mezz&#x27;ora prima · 2026-12-10T08:00 | extra alarm |

#### phrase-label-open

REMIND: domani alle 7 &#124; Ricordami la riunione<br>REMIND: stasera &#124; Stira la camicia

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| riunione · 2026-12-10T07:30 | Ricordami la riunione · 2026-12-10T07:00 | wrong alarm |
| camicia · 2026-12-09T19:00 | Stira la camicia · 2026-12-09T19:00 | correct alarm |

### g8-multi2-0 (it) · ambiguous timing

Ricordami domani alle 9 di chiamare la banca, alle 11 di andare dal dentista e la sera di comprare il pane.

#### json

REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; chiamare la banca<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;clock&quot;: &quot;11&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; andare dal dentista<br>REMIND: {&quot;day&quot;: &quot;tomorrow&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; comprare il pane

Expected times absent from InTime's candidates — 2026-12-10T11:00, 2026-12-10T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca · 2026-12-10T09:00 | chiamare la banca · 2026-12-10T09:00 | correct alarm |
| dentista · 2026-12-10T11:00 | andare dal dentista · 2026-12-10T11:00 | correct alarm |
| pane · 2026-12-10T19:00 | comprare il pane · 2026-12-10T19:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; chiamare la banca<br>REMIND: T2 &#124; andare dal dentista<br>REMIND: T2 &#124; comprare il pane

Expected times absent from InTime's candidates — 2026-12-10T11:00, 2026-12-10T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca · 2026-12-10T09:00 | chiamare la banca · 2026-12-10T09:00 | correct alarm |
| dentista · 2026-12-10T11:00 | andare dal dentista · 2026-12-10T23:00 (review) | unnecessary review |
| pane · 2026-12-10T19:00 | comprare il pane · 2026-12-10T23:00 (review) | unnecessary review |

#### phrase-pieces

REMIND: domani alle 9 &#124; chiamare la banca<br>REMIND: domani alle 11 &#124; andare dal dentista<br>REMIND: la sera &#124; comprare il pane

Expected times absent from InTime's candidates — 2026-12-10T11:00, 2026-12-10T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca · 2026-12-10T09:00 | chiamare la banca · 2026-12-10T09:00 | correct alarm |
| dentista · 2026-12-10T11:00 | andare dal dentista · no usable time (review) | unnecessary review |
| pane · 2026-12-10T19:00 | comprare il pane · 2026-12-09T19:00 | wrong alarm |

#### phrase-join-pieces

REMIND: domani alle 9 &#124; chiamare la banca<br>REMIND: domani alle 11 &#124; andare dal dentista<br>REMIND: la sera &#124; comprare il pane

Expected times absent from InTime's candidates — 2026-12-10T11:00, 2026-12-10T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca · 2026-12-10T09:00 | chiamare la banca · 2026-12-10T09:00 | correct alarm |
| dentista · 2026-12-10T11:00 | andare dal dentista · no usable time (review) | unnecessary review |
| pane · 2026-12-10T19:00 | comprare il pane · 2026-12-09T19:00 | wrong alarm |

#### phrase-label-pieces

REMIND: domani alle 9 &#124; Chiamare la banca<br>REMIND: domani alle 11 &#124; Andare dal dentista<br>REMIND: la sera &#124; Comprare il pane

Expected times absent from InTime's candidates — 2026-12-10T11:00, 2026-12-10T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca · 2026-12-10T09:00 | Chiamare la banca · 2026-12-10T09:00 | correct alarm |
| dentista · 2026-12-10T11:00 | Andare dal dentista · no usable time (review) | unnecessary review |
| pane · 2026-12-10T19:00 | Comprare il pane · 2026-12-09T19:00 | wrong alarm |

#### phrase-open

REMIND: domani alle 9 &#124; chiamare la banca<br>REMIND: domani alle 11 &#124; andare dal dentista<br>REMIND: la sera &#124; comprare il pane

Expected times absent from InTime's candidates — 2026-12-10T11:00, 2026-12-10T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca · 2026-12-10T09:00 | chiamare la banca · 2026-12-10T09:00 | correct alarm |
| dentista · 2026-12-10T11:00 | andare dal dentista · 2026-12-10T11:00 | correct alarm |
| pane · 2026-12-10T19:00 | comprare il pane · 2026-12-09T19:00 | wrong alarm |

#### phrase-join-open

REMIND: domani alle 9 &#124; chiamare la banca<br>REMIND: domani alle 11 &#124; andare dal dentista<br>REMIND: la sera &#124; comprare il pane

Expected times absent from InTime's candidates — 2026-12-10T11:00, 2026-12-10T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca · 2026-12-10T09:00 | chiamare la banca · 2026-12-10T09:00 | correct alarm |
| dentista · 2026-12-10T11:00 | andare dal dentista · 2026-12-10T11:00 | correct alarm |
| pane · 2026-12-10T19:00 | comprare il pane · 2026-12-09T19:00 | wrong alarm |

#### phrase-label-open

REMIND: domani alle 9 &#124; Chiamare la banca<br>REMIND: domani alle 11 &#124; Andare dal dentista<br>REMIND: la sera &#124; Comprare il pane

Expected times absent from InTime's candidates — 2026-12-10T11:00, 2026-12-10T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| banca · 2026-12-10T09:00 | Chiamare la banca · 2026-12-10T09:00 | correct alarm |
| dentista · 2026-12-10T11:00 | Andare dal dentista · 2026-12-10T11:00 | correct alarm |
| pane · 2026-12-10T19:00 | Comprare il pane · 2026-12-09T19:00 | wrong alarm |

### g8-multi2-2 (it)

Ricordami stasera di stirare la camicia. Ah, e venerdì mattina ricordami di portare la macchina dal meccanico.

#### json

REMIND: {&quot;part_of_day&quot;: &quot;evening&quot;} &#124; stirare la camicia<br>REMIND: {&quot;day&quot;: &quot;venerdì&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; portare la macchina dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| camicia · 2026-12-09T19:00 | stirare la camicia · 2026-12-09T19:00 | correct alarm |
| meccanico · 2026-12-11T09:00 | portare la macchina dal meccanico · 2026-12-11T09:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; stirare la camicia<br>REMIND: T2 &#124; portare la macchina dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| camicia · 2026-12-09T19:00 | stirare la camicia · 2026-12-09T19:00 | correct alarm |
| meccanico · 2026-12-11T09:00 | portare la macchina dal meccanico · 2026-12-11T09:00 | correct alarm |

#### phrase-pieces

REMIND: stasera &#124; stirare la camicia<br>REMIND: venerdì mattina &#124; portare la macchina dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| camicia · 2026-12-09T19:00 | stirare la camicia · 2026-12-09T19:00 | correct alarm |
| meccanico · 2026-12-11T09:00 | portare la macchina dal meccanico · 2026-12-11T09:00 | correct alarm |

#### phrase-join-pieces

REMIND: stasera &#124; stirare la camicia<br>REMIND: venerdì mattina &#124; portare la macchina dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| camicia · 2026-12-09T19:00 | stirare la camicia · 2026-12-09T19:00 | correct alarm |
| meccanico · 2026-12-11T09:00 | portare la macchina dal meccanico · 2026-12-11T09:00 | correct alarm |

#### phrase-label-pieces

REMIND: stasera &#124; Stirare la camicia<br>REMIND: venerdì mattina &#124; Portare la macchina dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| camicia · 2026-12-09T19:00 | Stirare la camicia · 2026-12-09T19:00 | correct alarm |
| meccanico · 2026-12-11T09:00 | Portare la macchina dal meccanico · 2026-12-11T09:00 | correct alarm |

#### phrase-open

REMIND: stasera &#124; stirare la camicia<br>REMIND: venerdì mattina &#124; portare la macchina dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| camicia · 2026-12-09T19:00 | stirare la camicia · 2026-12-09T19:00 | correct alarm |
| meccanico · 2026-12-11T09:00 | portare la macchina dal meccanico · 2026-12-11T09:00 | correct alarm |

#### phrase-join-open

REMIND: stasera &#124; stirare la camicia<br>REMIND: venerdì mattina &#124; portare la macchina dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| camicia · 2026-12-09T19:00 | stirare la camicia · 2026-12-09T19:00 | correct alarm |
| meccanico · 2026-12-11T09:00 | portare la macchina dal meccanico · 2026-12-11T09:00 | correct alarm |

#### phrase-label-open

REMIND: stasera &#124; Stirare la camicia<br>REMIND: venerdì mattina &#124; Portare la macchina dal meccanico

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| camicia · 2026-12-09T19:00 | Stirare la camicia · 2026-12-09T19:00 | correct alarm |
| meccanico · 2026-12-11T09:00 | Portare la macchina dal meccanico · 2026-12-11T09:00 | correct alarm |

### g8-multi2-4 (it)

Ricordami tra mezz&#x27;ora di spegnere il forno e tra un&#x27;ora di ritirare il bucato.

#### json

REMIND: {&quot;in&quot;: {&quot;minutes&quot;: 30}} &#124; Spegnere il forno<br>REMIND: {&quot;in&quot;: {&quot;minutes&quot;: 60}} &#124; Ritirare il bucato

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| forno · 2026-12-09T15:50 | Spegnere il forno · 2026-12-09T15:50 | correct alarm |
| bucato · 2026-12-09T16:20 | Ritirare il bucato · 2026-12-09T16:20 | correct alarm |

#### ids-clean

REMIND: T1 &#124; spegnere il forno<br>REMIND: T2 &#124; ritirare il bucato

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| forno · 2026-12-09T15:50 | spegnere il forno · 2026-12-09T15:50 | correct alarm |
| bucato · 2026-12-09T16:20 | ritirare il bucato · 2026-12-09T16:20 | correct alarm |

#### phrase-pieces

REMIND: tra mezz&#x27;ora &#124; spegnere il forno<br>REMIND: tra un&#x27;ora &#124; ritirare il bucato

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| forno · 2026-12-09T15:50 | spegnere il forno · 2026-12-09T15:50 | correct alarm |
| bucato · 2026-12-09T16:20 | ritirare il bucato · 2026-12-09T16:20 | correct alarm |

#### phrase-join-pieces

REMIND: tra mezz&#x27;ora &#124; spegnere il forno<br>REMIND: tra un&#x27;ora &#124; ritirare il bucato

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| forno · 2026-12-09T15:50 | spegnere il forno · 2026-12-09T15:50 | correct alarm |
| bucato · 2026-12-09T16:20 | ritirare il bucato · 2026-12-09T16:20 | correct alarm |

#### phrase-label-pieces

REMIND: tra mezz&#x27;ora &#124; Spegnere il forno<br>REMIND: tra un&#x27;ora &#124; Ritirare il bucato

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| forno · 2026-12-09T15:50 | Spegnere il forno · 2026-12-09T15:50 | correct alarm |
| bucato · 2026-12-09T16:20 | Ritirare il bucato · 2026-12-09T16:20 | correct alarm |

#### phrase-open

REMIND: tra mezz&#x27;ora &#124; spegnere il forno<br>REMIND: tra un&#x27;ora &#124; ritirare il bucato

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| forno · 2026-12-09T15:50 | spegnere il forno · 2026-12-09T15:50 | correct alarm |
| bucato · 2026-12-09T16:20 | ritirare il bucato · 2026-12-09T16:20 | correct alarm |

#### phrase-join-open

REMIND: tra mezz&#x27;ora &#124; spegnere il forno<br>REMIND: tra un&#x27;ora &#124; ritirare il bucato

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| forno · 2026-12-09T15:50 | spegnere il forno · 2026-12-09T15:50 | correct alarm |
| bucato · 2026-12-09T16:20 | ritirare il bucato · 2026-12-09T16:20 | correct alarm |

#### phrase-label-open

REMIND: tra mezz&#x27;ora &#124; Spegnere il forno<br>REMIND: tra un&#x27;ora &#124; Ritirare il bucato

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| forno · 2026-12-09T15:50 | Spegnere il forno · 2026-12-09T15:50 | correct alarm |
| bucato · 2026-12-09T16:20 | Ritirare il bucato · 2026-12-09T16:20 | correct alarm |

### g8-multi2-6 (en) · ambiguous timing

Remind me at 7 to take the pills, at noon to call mum and at 6 to pick up the kids.

#### json

REMIND: {&quot;clock&quot;: &quot;7&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; take the pills<br>REMIND: {&quot;clock&quot;: &quot;12&quot;, &quot;part_of_day&quot;: &quot;noon&quot;} &#124; call mum<br>REMIND: {&quot;clock&quot;: &quot;6&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; pick up the kids

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T19:00 | take the pills · 2026-12-10T07:00 | wrong alarm |
| mum/mom/mother · 2026-12-10T12:00 | call mum · 2026-12-10T12:00 | correct alarm |
| kids/children · 2026-12-09T18:00 | pick up the kids · 2026-12-09T18:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; take the pills<br>REMIND: T2 &#124; call mum<br>REMIND: T3 &#124; pick up the kids

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T19:00 | take the pills · 2026-12-10T07:00 | wrong alarm |
| mum/mom/mother · 2026-12-10T12:00 | call mum · 2026-12-10T12:00 | correct alarm |
| kids/children · 2026-12-09T18:00 | pick up the kids · 2026-12-09T18:00 | correct alarm |

#### phrase-pieces

REMIND: 7 &#124; take the pills<br>REMIND: noon &#124; call mum<br>REMIND: 6 &#124; pick up the kids

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T19:00 | take the pills · 2026-12-10T07:00 | wrong alarm |
| mum/mom/mother · 2026-12-10T12:00 | call mum · 2026-12-10T12:00 | correct alarm |
| kids/children · 2026-12-09T18:00 | pick up the kids · 2026-12-09T18:00 | correct alarm |

#### phrase-join-pieces

REMIND: 7 &#124; take the pills<br>REMIND: noon &#124; call mum<br>REMIND: 6 &#124; pick up the kids

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T19:00 | take the pills · 2026-12-10T07:00 | wrong alarm |
| mum/mom/mother · 2026-12-10T12:00 | call mum · 2026-12-10T12:00 | correct alarm |
| kids/children · 2026-12-09T18:00 | pick up the kids · 2026-12-09T18:00 | correct alarm |

#### phrase-label-pieces

REMIND: 7 &#124; Take the pills<br>REMIND: noon &#124; Call mum<br>REMIND: 6 &#124; Pick up the kids

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T19:00 | Take the pills · 2026-12-10T07:00 | wrong alarm |
| mum/mom/mother · 2026-12-10T12:00 | Call mum · 2026-12-10T12:00 | correct alarm |
| kids/children · 2026-12-09T18:00 | Pick up the kids · 2026-12-09T18:00 | correct alarm |

#### phrase-open

REMIND: 7 &#124; take the pills<br>REMIND: noon &#124; call mum<br>REMIND: 6 &#124; pick up the kids

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T19:00 | take the pills · 2026-12-10T07:00 | wrong alarm |
| mum/mom/mother · 2026-12-10T12:00 | call mum · 2026-12-10T12:00 | correct alarm |
| kids/children · 2026-12-09T18:00 | pick up the kids · 2026-12-09T18:00 | correct alarm |

#### phrase-join-open

REMIND: 7 &#124; take the pills<br>REMIND: noon &#124; call mum<br>REMIND: 6 &#124; pick up the kids

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T19:00 | take the pills · 2026-12-10T07:00 | wrong alarm |
| mum/mom/mother · 2026-12-10T12:00 | call mum · 2026-12-10T12:00 | correct alarm |
| kids/children · 2026-12-09T18:00 | pick up the kids · 2026-12-09T18:00 | correct alarm |

#### phrase-label-open

REMIND: 7 &#124; Take the pills<br>REMIND: noon &#124; Call mum<br>REMIND: 6 &#124; Pick up the kids

Expected times absent from InTime's candidates — 2026-12-09T19:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| pill · 2026-12-09T19:00 | Take the pills · 2026-12-10T07:00 | wrong alarm |
| mum/mom/mother · 2026-12-10T12:00 | Call mum · 2026-12-10T12:00 | correct alarm |
| kids/children · 2026-12-09T18:00 | Pick up the kids · 2026-12-09T18:00 | correct alarm |

### g8-multi2-8 (en) · ambiguous timing

Remind me on Monday to send the invoice and on Wednesday to chase the payment.

#### json

REMIND: {&quot;day&quot;: &quot;monday&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Send the invoice<br>REMIND: {&quot;day&quot;: &quot;wednesday&quot;, &quot;part_of_day&quot;: &quot;morning&quot;} &#124; Chase the payment

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| invoice · 2026-12-14T09:00 | Send the invoice · 2026-12-14T09:00 | correct alarm |
| payment · 2026-12-16T09:00 | Chase the payment · 2026-12-16T09:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Send the invoice<br>REMIND: T2 &#124; Chase the payment

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| invoice · 2026-12-14T09:00 | Send the invoice · 2026-12-14T09:00 | correct alarm |
| payment · 2026-12-16T09:00 | Chase the payment · 2026-12-16T09:00 | correct alarm |

#### phrase-pieces

REMIND: Monday &#124; send the invoice<br>REMIND: Wednesday &#124; chase the payment

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| invoice · 2026-12-14T09:00 | send the invoice · 2026-12-14T09:00 | correct alarm |
| payment · 2026-12-16T09:00 | chase the payment · 2026-12-16T09:00 | correct alarm |

#### phrase-join-pieces

REMIND: Monday &#124; Send the invoice<br>REMIND: Wednesday &#124; Chase the payment

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| invoice · 2026-12-14T09:00 | Send the invoice · 2026-12-14T09:00 | correct alarm |
| payment · 2026-12-16T09:00 | Chase the payment · 2026-12-16T09:00 | correct alarm |

#### phrase-label-pieces

REMIND: Monday &#124; Send the invoice<br>REMIND: Wednesday &#124; Chase the payment

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| invoice · 2026-12-14T09:00 | Send the invoice · 2026-12-14T09:00 | correct alarm |
| payment · 2026-12-16T09:00 | Chase the payment · 2026-12-16T09:00 | correct alarm |

#### phrase-open

REMIND: Monday &#124; send the invoice<br>REMIND: Wednesday &#124; chase the payment

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| invoice · 2026-12-14T09:00 | send the invoice · 2026-12-14T09:00 | correct alarm |
| payment · 2026-12-16T09:00 | chase the payment · 2026-12-16T09:00 | correct alarm |

#### phrase-join-open

REMIND: Monday &#124; Send the invoice<br>REMIND: Wednesday &#124; Chase the payment

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| invoice · 2026-12-14T09:00 | Send the invoice · 2026-12-14T09:00 | correct alarm |
| payment · 2026-12-16T09:00 | Chase the payment · 2026-12-16T09:00 | correct alarm |

#### phrase-label-open

REMIND: Monday &#124; Send the invoice<br>REMIND: Wednesday &#124; Chase the payment

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| invoice · 2026-12-14T09:00 | Send the invoice · 2026-12-14T09:00 | correct alarm |
| payment · 2026-12-16T09:00 | Chase the payment · 2026-12-16T09:00 | correct alarm |

### g8-multi2-11 (en) · ambiguous timing

So, reminders: Friday at 10 the car service, Saturday at 9 the farmers market, Sunday lunch at my sister&#x27;s.

#### json

REMIND: {&quot;day&quot;: &quot;friday&quot;, &quot;clock&quot;: &quot;10&quot;} &#124; Car service<br>REMIND: {&quot;day&quot;: &quot;saturday&quot;, &quot;clock&quot;: &quot;9&quot;} &#124; Farmers market<br>REMIND: {&quot;day&quot;: &quot;sunday&quot;, &quot;part_of_day&quot;: &quot;noon&quot;} &#124; Lunch at my sister&#x27;s

Expected times absent from InTime's candidates — 2026-12-13T12:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car + service · 2026-12-11T10:00 | Car service · 2026-12-11T10:00 | correct alarm |
| market · 2026-12-12T09:00 | Farmers market · 2026-12-12T09:00 | correct alarm |
| sister · 2026-12-13T12:00 | Lunch at my sister&#x27;s · 2026-12-13T12:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Car service<br>REMIND: T2 &#124; Farmers market<br>REMIND: T3 &#124; Sunday lunch at my sister&#x27;s

Expected times absent from InTime's candidates — 2026-12-13T12:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car + service · 2026-12-11T10:00 | Car service · 2026-12-11T10:00 | correct alarm |
| market · 2026-12-12T09:00 | Farmers market · 2026-12-12T09:00 | correct alarm |
| sister · 2026-12-13T12:00 | Sunday lunch at my sister&#x27;s · 2026-12-13T09:00 | wrong alarm |

#### phrase-pieces

REMIND: Friday at 10 &#124; Car service<br>REMIND: Saturday at 9 &#124; Farmers market<br>REMIND: Sunday lunch &#124; Lunch at my sister&#x27;s

Expected times absent from InTime's candidates — 2026-12-13T12:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car + service · 2026-12-11T10:00 | Car service · 2026-12-11T10:00 | correct alarm |
| market · 2026-12-12T09:00 | Farmers market · 2026-12-12T09:00 | correct alarm |
| sister · 2026-12-13T12:00 | Lunch at my sister&#x27;s · 2026-12-13T09:00 | wrong alarm |

#### phrase-join-pieces

REMIND: Friday at 10 &#124; Car service<br>REMIND: Saturday at 9 &#124; Farmers market<br>REMIND: Sunday lunch &#124; Sister&#x27;s

Expected times absent from InTime's candidates — 2026-12-13T12:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car + service · 2026-12-11T10:00 | Car service · 2026-12-11T10:00 | correct alarm |
| market · 2026-12-12T09:00 | Farmers market · 2026-12-12T09:00 | correct alarm |
| sister · 2026-12-13T12:00 | Sister&#x27;s · 2026-12-13T09:00 | wrong alarm |

#### phrase-label-pieces

REMIND: Friday at 10 &#124; Car service<br>REMIND: Saturday at 9 &#124; Farmers market<br>REMIND: Sunday lunch &#124; Lunch at my sister&#x27;s

Expected times absent from InTime's candidates — 2026-12-13T12:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car + service · 2026-12-11T10:00 | Car service · 2026-12-11T10:00 | correct alarm |
| market · 2026-12-12T09:00 | Farmers market · 2026-12-12T09:00 | correct alarm |
| sister · 2026-12-13T12:00 | Lunch at my sister&#x27;s · 2026-12-13T09:00 | wrong alarm |

#### phrase-open

REMIND: Friday at 10 &#124; Car service<br>REMIND: Saturday at 9 &#124; Farmers market<br>REMIND: Sunday lunch &#124; Lunch at my sister&#x27;s

Expected times absent from InTime's candidates — 2026-12-13T12:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car + service · 2026-12-11T10:00 | Car service · 2026-12-11T10:00 | correct alarm |
| market · 2026-12-12T09:00 | Farmers market · 2026-12-12T09:00 | correct alarm |
| sister · 2026-12-13T12:00 | Lunch at my sister&#x27;s · 2026-12-13T09:00 | wrong alarm |

#### phrase-join-open

REMIND: Friday at 10 &#124; Car service<br>REMIND: Saturday at 9 &#124; Farmers market<br>REMIND: Sunday lunch &#124; Sister&#x27;s

Expected times absent from InTime's candidates — 2026-12-13T12:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car + service · 2026-12-11T10:00 | Car service · 2026-12-11T10:00 | correct alarm |
| market · 2026-12-12T09:00 | Farmers market · 2026-12-12T09:00 | correct alarm |
| sister · 2026-12-13T12:00 | Sister&#x27;s · 2026-12-13T09:00 | wrong alarm |

#### phrase-label-open

REMIND: Friday at 10 &#124; Car service<br>REMIND: Saturday at 9 &#124; Farmers market<br>REMIND: Sunday lunch &#124; Lunch at my sister&#x27;s

Expected times absent from InTime's candidates — 2026-12-13T12:00

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| car + service · 2026-12-11T10:00 | Car service · 2026-12-11T10:00 | correct alarm |
| market · 2026-12-12T09:00 | Farmers market · 2026-12-12T09:00 | correct alarm |
| sister · 2026-12-13T12:00 | Lunch at my sister&#x27;s · 2026-12-13T09:00 | wrong alarm |

### g8-multi2-18 (it)

Ricordami fra dieci minuti di girare l&#x27;arrosto, fra venti di toglierlo, e stasera alle nove di chiamare Luca.

#### json

REMIND: {&quot;in&quot;: {&quot;minutes&quot;: 10}} &#124; Girare l&#x27;arrosto<br>REMIND: {&quot;in&quot;: {&quot;minutes&quot;: 20}} &#124; Togliere l&#x27;arrosto<br>REMIND: {&quot;clock&quot;: &quot;9&quot;, &quot;part_of_day&quot;: &quot;evening&quot;} &#124; Chiamare Luca

Expected times absent from InTime's candidates — 2026-12-09T15:40

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| gir + arrosto · 2026-12-09T15:30 | Girare l&#x27;arrosto · 2026-12-09T15:30 | correct alarm |
| togli + arrosto · 2026-12-09T15:40 | Togliere l&#x27;arrosto · 2026-12-09T15:40 | correct alarm |
| Luca · 2026-12-09T21:00 | Chiamare Luca · 2026-12-09T21:00 | correct alarm |

#### ids-clean

REMIND: T1 &#124; Girare l&#x27;arrosto<br>REMIND: T2 &#124; Chiamare Luca

Expected times absent from InTime's candidates — 2026-12-09T15:40

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| gir + arrosto · 2026-12-09T15:30 | Girare l&#x27;arrosto · 2026-12-09T15:30 | correct alarm |
| togli + arrosto · 2026-12-09T15:40 | — | missed |
| Luca · 2026-12-09T21:00 | Chiamare Luca · 2026-12-09T21:00 | correct alarm |

#### phrase-pieces

REMIND: fra dieci minuti &#124; Girare l&#x27;arrosto<br>REMIND: fra venti minuti &#124; Togliere l&#x27;arrosto<br>REMIND: stasera alle nove &#124; Chiamare Luca

Expected times absent from InTime's candidates — 2026-12-09T15:40

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| gir + arrosto · 2026-12-09T15:30 | Girare l&#x27;arrosto · 2026-12-09T15:30 | correct alarm |
| togli + arrosto · 2026-12-09T15:40 | Togliere l&#x27;arrosto · no usable time (review) | unnecessary review |
| Luca · 2026-12-09T21:00 | Chiamare Luca · 2026-12-09T21:00 | correct alarm |

#### phrase-join-pieces

REMIND: fra dieci minuti &#124; Girare l&#x27;arrosto<br>REMIND: fra venti &#124; Togliere l&#x27;arrosto<br>REMIND: stasera alle nove &#124; Chiamare Luca

Expected times absent from InTime's candidates — 2026-12-09T15:40

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| gir + arrosto · 2026-12-09T15:30 | Girare l&#x27;arrosto · 2026-12-09T15:30 | correct alarm |
| togli + arrosto · 2026-12-09T15:40 | Togliere l&#x27;arrosto · 2026-12-09T20:00 | wrong alarm |
| Luca · 2026-12-09T21:00 | Chiamare Luca · 2026-12-09T21:00 | correct alarm |

#### phrase-label-pieces

REMIND: fra dieci minuti &#124; Girare l&#x27;arrosto<br>REMIND: fra venti minuti &#124; Togliere l&#x27;arrosto<br>REMIND: stasera alle nove &#124; Chiamare Luca

Expected times absent from InTime's candidates — 2026-12-09T15:40

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| gir + arrosto · 2026-12-09T15:30 | Girare l&#x27;arrosto · 2026-12-09T15:30 | correct alarm |
| togli + arrosto · 2026-12-09T15:40 | Togliere l&#x27;arrosto · no usable time (review) | unnecessary review |
| Luca · 2026-12-09T21:00 | Chiamare Luca · 2026-12-09T21:00 | correct alarm |

#### phrase-open

REMIND: fra dieci minuti &#124; Girare l&#x27;arrosto<br>REMIND: fra venti minuti &#124; Togliere l&#x27;arrosto<br>REMIND: stasera alle nove &#124; Chiamare Luca

Expected times absent from InTime's candidates — 2026-12-09T15:40

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| gir + arrosto · 2026-12-09T15:30 | Girare l&#x27;arrosto · 2026-12-09T15:30 | correct alarm |
| togli + arrosto · 2026-12-09T15:40 | Togliere l&#x27;arrosto · 2026-12-09T15:40 | correct alarm |
| Luca · 2026-12-09T21:00 | Chiamare Luca · 2026-12-09T21:00 | correct alarm |

#### phrase-join-open

REMIND: fra dieci minuti &#124; Girare l&#x27;arrosto<br>REMIND: fra venti &#124; Togliere l&#x27;arrosto<br>REMIND: stasera alle nove &#124; Chiamare Luca

Expected times absent from InTime's candidates — 2026-12-09T15:40

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| gir + arrosto · 2026-12-09T15:30 | Girare l&#x27;arrosto · 2026-12-09T15:30 | correct alarm |
| togli + arrosto · 2026-12-09T15:40 | Togliere l&#x27;arrosto · 2026-12-09T20:00 | wrong alarm |
| Luca · 2026-12-09T21:00 | Chiamare Luca · 2026-12-09T21:00 | correct alarm |

#### phrase-label-open

REMIND: fra dieci minuti &#124; Girare l&#x27;arrosto<br>REMIND: fra venti minuti &#124; Togliere l&#x27;arrosto<br>REMIND: stasera alle nove &#124; Chiamare Luca

Expected times absent from InTime's candidates — 2026-12-09T15:40

| Expected label and time | Actual label and time | Outcome |
| --- | --- | --- |
| gir + arrosto · 2026-12-09T15:30 | Girare l&#x27;arrosto · 2026-12-09T15:30 | correct alarm |
| togli + arrosto · 2026-12-09T15:40 | Togliere l&#x27;arrosto · 2026-12-09T15:40 | correct alarm |
| Luca · 2026-12-09T21:00 | Chiamare Luca · 2026-12-09T21:00 | correct alarm |
