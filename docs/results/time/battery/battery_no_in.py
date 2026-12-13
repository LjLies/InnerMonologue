# Relative times said without the word for "in": "30 minutes from now", "d'ici une heure"...
# Same notes and "now" (Thursday 2026-12-10 15:20) as battery.py.
from battery import T, M, A, NOTES, NAMES
EXPR = {
 "en": [
  ("30 minutes from now", [T+"15:50"]),
  ("two hours from now", [T+"17:20"]),
  ("an hour from now", [T+"16:20"]),
  ("half an hour from now", [T+"15:50"]),
  ("three days from now", ["2026-12-13 09:00", "2026-12-13 15:20"]),
  ("a week from now", ["2026-12-17 09:00", "2026-12-17 15:20"]),
  ("45 minutes from now", [T+"16:05"]),
  ("an hour and a half from now", [T+"16:50"]),
 ],
 "it": [
  ("da qui a mezz'ora", [T+"15:50"]),
  ("da qui a due ore", [T+"17:20"]),
  ("tra mezz'ora da adesso", [T+"15:50"]),
  ("fra un'ora da ora", [T+"16:20"]),
  ("da qui a tre giorni", ["2026-12-13 09:00", "2026-12-13 15:20"]),
  ("una settimana da oggi", ["2026-12-17 09:00", "2026-12-17 15:20"]),
 ],
 "de": [
  ("zwei Stunden ab jetzt", [T+"17:20"]),
  ("eine halbe Stunde ab jetzt", [T+"15:50"]),
 ],
 "fr": [
  ("d'ici une heure", [T+"16:20"]),
  ("d'ici deux heures", [T+"17:20"]),
  ("d'ici une demi-heure", [T+"15:50"]),
 ],
 "es": [
  ("de aquí a una hora", [T+"16:20"]),
  ("de aquí a dos horas", [T+"17:20"]),
  ("media hora a partir de ahora", [T+"15:50"]),
 ],
}
def cases():
    for l, exprs in EXPR.items():
        for i, (e, want) in enumerate(exprs):
            n = NOTES[l][i % len(NOTES[l])].format(e=e)
            if n[0].islower(): n = n[0].upper() + n[1:]
            yield n, NAMES[l], want, e
