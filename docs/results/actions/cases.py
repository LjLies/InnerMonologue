TODOS = ["Buy the books for Marta", "Chiamare l'idraulico", "Buy milk", "Buy eggs",
         "Rinnovare il passaporto", "Send the invoice to Luca"]
# (transcript, expected summary) - expected is informal, checked by eye
CASES = [
 ("Remind me tomorrow at eleven o'clock that I have to go to the dentist the next day", "REMIND tomorrow 11:00 dentist(next day)"),
 ("Uhm, so, I've done that thing about the books, you can cross it off", "DONE 1"),
 ("Ricordami venerdì alle cinque di chiamare la mamma", "REMIND friday 17:00"),
 ("Allora devo comprare il latte, ehm, le uova no quelle ce le ho, e il pane", "TODO latte, pane (no uova)"),
 ("Oggi ho pensato che il film di ieri sera era bellissimo, soprattutto la parte finale con la nave", "NONE"),
 ("Ho chiamato l'idraulico, quindi quella cosa è fatta", "DONE 2"),
 ("Remind me in twenty minutes to take the pizza out of the oven", "REMIND in 20 minutes"),
 ("So the meeting with Marco is on Thursday, I need to prepare the slides before then, and remind me on Wednesday evening to print them", "TODO slides; REMIND wednesday evening print"),
 ("I bought the milk and the eggs this morning", "DONE 3, DONE 4"),
 ("Mia sorella deve andare dal medico martedì, poverina", "NONE"),
 ("Fatto quella cosa, quella lì che dovevo comprare", "ambiguous 1/3/4"),
 ("Ricordami il 15 dicembre di pagare la bolletta della luce", "REMIND 15/12 none"),
 ("Avvisami dopodomani mattina che devo portare la macchina dal meccanico", "REMIND after tomorrow morning"),
 ("Okay so let's see, I need to find the notes, okay here they are, the books to buy are The Name of the Rose, uhm, Dune, and the new one by Zadie Smith", "TODO x3 books"),
 ("Il passaporto l'ho rinnovato finalmente, e ricordami lunedì prossimo alle nove di mandare la fattura a Luca", "DONE 5; REMIND next monday 09:00"),
 ("Remind me at 7 tonight to water the plants", "REMIND today 19:00"),
 ("Domani alle 8 e mezza ricordami la riunione", "REMIND tomorrow 08:30"),
 ("Idea per il libro: il protagonista potrebbe essere un faro che parla", "NONE"),
]
