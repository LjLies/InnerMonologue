import json
T3 = ("This voice note mentions a time to come. Answer what the speaker has to do by then as a REMIND with that time, "
      "also when the time is a deadline (\"for tomorrow\", \"by Friday\", \"within a week\"). "
      "Keep it a TODO only when the time isn't when it is due, such as something that already happened.\n\n")
T4 = ("This voice note mentions a time to come. Answer what the speaker has to do then, or by then, as a REMIND with that time. "
      "Keep it a TODO only when the time isn't when it is due, such as something that already happened.\n\n")
L = {"en": "English", "it": "Italian"}
notes = [json.loads(l) for l in open("timed.jsonl")]
notes += [{"id": "t21", "lang": "it", "note": "Devo davvero andare dal medico tra una settimana al massimo.", "want": "R"},
          {"id": "t22", "lang": "en", "note": "I really need to see the doctor within a week at most.", "want": "R"}]
multi = json.load(open("multi.json"))
out = open("jobs7.jsonl", "w")
for name, h in [("T3", T3), ("T4", T4)]:
    for n in notes:
        out.write(json.dumps({"key": f"{name}|{n['id']}", "system": "/tmp/exp/actions.txt", "user": h + f"Voice note, in {L[n['lang']]}:\n{n['note']}"}, ensure_ascii=False) + "\n")
    for m in multi:
        out.write(json.dumps({"key": f"{name}|{m[0]}", "system": "/tmp/exp/actions.txt", "user": h + f"Voice note, in {L[m[1]]}:\n{m[2]}"}, ensure_ascii=False) + "\n")
T1 = "This voice note mentions a time to come. If the speaker means to do this at that time, answer it as a REMIND with that time; if the time is only a deadline or a detail, keep it a TODO.\n\n"
for n in notes[-2:]:
    for name, h in [("T1", T1), ("plain", "")]:
        out.write(json.dumps({"key": f"{name}|{n['id']}", "system": "/tmp/exp/actions.txt", "user": h + f"Voice note, in {L[n['lang']]}:\n{n['note']}"}, ensure_ascii=False) + "\n")
