import json
# NOW in the battery is Wednesday 2026-12-09 15:20. "sr": suggested reminders expected (contains, at), "st": suggested to-dos
C = [
 ("s01","en","I must go to the dentist tomorrow at 15 hours.", [("dentist","2026-12-10T15:00")], []),
 ("s02","it","Devo andare dal dentista domani alle 15.", [("dentist","2026-12-10T15:00")], []),
 ("s03","en","I must go to the dentist to morrow at 15 hours.", [("dentist","2026-12-10T15:00")], []),
 ("s04","en","The plumber is coming on Friday at ten, so I'll have to be home.", [("plumber","2026-12-11T10:00")], []),
 ("s05","it","Venerdì alle dieci viene l'idraulico, devo essere a casa.", [("idraulico","2026-12-11T10:00")], []),
 ("s06","en","Meeting with Giulia on Monday at 9 about the budget.", [("Giulia","2026-12-14T09:00")], []),
 ("s07","it","Lunedì alle 9 riunione con Giulia per il budget.", [("Giulia","2026-12-14T09:00")], []),
 ("s08","en","My train leaves tomorrow at 7:40 from the central station.", [("train","2026-12-10T07:40")], []),
 ("s09","it","Il mio treno parte domani alle 7 e 40 dalla stazione centrale.", [("treno","2026-12-10T07:40")], []),
 ("s10","en","Tonight at eight there's the parents' meeting at school.", [("meeting","2026-12-09T20:00")], []),
 ("s11","it","Stasera alle otto c'è la riunione dei genitori a scuola.", [("riunione","2026-12-09T20:00")], []),
 ("s12","en","The car inspection is booked for the 15th of December.", [("inspection",None)], []),
 ("s13","it","La revisione della macchina è prenotata per il 15 dicembre.", [("revisione",None)], []),
 ("s14","en","I have a haircut appointment on Thursday at half past five.", [("haircut","2026-12-10T17:30")], []),
 ("s15","it","Ho l'appuntamento dal parrucchiere giovedì alle cinque e mezza.", [("parrucchiere","2026-12-10T17:30")], []),
 ("s16","en","Anna's birthday is on Saturday, I should get her something.", [], ["Anna"]),
 ("s17","it","Sabato è il compleanno di Anna, dovrei prenderle qualcosa.", [], ["Anna"]),
 # nothing to suggest
 ("z01","en","Yesterday I went to the dentist at three, it went fine.", [], []),
 ("z02","it","Ieri alle tre sono stato dal dentista, è andato tutto bene.", [], []),
 ("z03","en","Marco has a job interview on Thursday at ten, fingers crossed for him.", [], []),
 ("z04","it","Giovedì alle dieci Marco ha un colloquio di lavoro, speriamo bene.", [], []),
 ("z05","en","The shop opens at nine on Sundays, which is nice.", [], []),
 ("z06","it","La domenica il negozio apre alle nove, comodo.", [], []),
 ("z07","en","I am about to try CI358.", [], []),
 ("z08","en","I must pay more attention.", [], []),
 ("z09","en","I want to see the light theme.", [], []),
 ("z10","en","We need note editing, with a keyboard.", [], []),
 ("z11","en","I would make the note text thinner and smaller in the note itself, I think.", [], []),
 ("z12","en","The to-do lists look more consistent now. I still think the text might be a bit too big and should be more consistent with the note text in the categories rather than the title text of the notes themselves. I'm not sure. I just might have too many to-do's.", [], []),
 ("z13","en","So I don't know whether we have the new search working in the in this build. If we do the previous attempt to get a decent set of app coding nodes failed miserably. On the plus side, the search bar box did get bigger as I spoke a longer note, so that's a good way to show it all. Instead of scrolling, that didn't work well. I think I approve of that.", [], []),
 ("z14","en","The previous note wrote tomorrow as separate words, so I guess that's why in time didn't understand it. I wouldn't take this specific example and make in time understand it specifically in a da manner. Ad hoc manner. Ad hoc. Yes, that's what I said. But I would consider maybe if in time doesn't get the initial time validly. To provide it with a tidied up note text. Because if we do that right away, that's a problem because sometimes the tidied up text changes a lot of things too many. But other times we have speech recognition flaws like this. So I would still use the raw text if possible, but if we don't get something from there, I would run a second check on the tidied up text.", [], []),
 ("z15","en","I think I would want to exclude specific notes from the timings for privacy and This might require a overhaul of the timings interface, which is a debug thing, so the end user won't perhaps even have it in the end. However, while we're testing this, it is difficult to copy and paste the content into the computer because sometimes it's too long for KDE Connect to carry it over, so I have to save it or I have to delete notes. That contain private things and that's not easy either because from the logs it's not entirely solidly clear which part of the log pertains to a node so I end up leaving bits and pieces. I think The solution might involve storing timings and such benchmarking stuff inside of the node itself in the database and build a timings log from there. Instead of just dumping it into the log. So that way we could remove individual notes from the log. More easily, even though that might require a dedicated button that makes no sense o outside of the bug builds yet. Or we could swipe them off in the timings screen. If we don't do that because it's too much and too much interface change, we could perhaps just let me as the debugging user select and copy specific portions of the timings screen because right now I can only share it all, but then I have a huge file which has problems transferring. I could select specific notes to submit to you all.", [], []),
 ("z16","it","Ho sognato che ero su una barca in mezzo al mare e c'era mia nonna che cucinava le lasagne.", [], []),
 ("z17","en","Carbonara the proper way: guanciale, egg yolks, pecorino, black pepper, no cream. Cook the guanciale slowly, then mix the yolks with the cheese off the heat.", [], []),
]
with open("extra.jsonl","w") as f:
    for i,l,n,sr,st in C:
        f.write(json.dumps({"id":i,"lang":l,"note":n,"todos":[],"reminders":[],"sr":[{"contains":[[c]],"at":a} for c,a in sr],"st":[[[c]] for c in st]},ensure_ascii=False)+"\n")
