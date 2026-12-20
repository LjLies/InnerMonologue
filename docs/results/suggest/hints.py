# The user-message prefixes tried. Keep in step with ActionPrompt.user.
def n(k, one, many): return f"{k} {one if k == 1 else many}"
E0 = lambda r, t: (f"{r + t} items are expected. Split lists into separate lines, repeating the shared verb and any shared reminder time. "
      "For example, 'Buy milk, bread, butter' gives 'TODO: Buy milk', 'TODO: Buy bread', 'TODO: Buy butter'. "
      "Keep the speaker's language. Never invent items to reach the count.\n\n")
def E1(r, t):
    return (f"This voice note was counted as having {n(r, 'reminder', 'reminders')} and {n(t, 'to-do', 'to-dos')}, more than were found. Look for them again. "
      "A reminder can be an appointment or something to do at a day or time the speaker gave, even without \"remind me\": write it as a REMIND with that time. "
      "Split lists into separate lines, repeating the shared verb and any shared reminder time. "
      "For example, 'Buy milk, bread, butter' gives 'TODO: Buy milk', 'TODO: Buy bread', 'TODO: Buy butter'. "
      "Keep the speaker's language. Never invent items to reach the counts.\n\n")
S1 = ("The speaker didn't ask for anything in this voice note. Still, suggest what they would likely want: a REMIND for an appointment or event of their own at a day or time they gave (with that time), "
      "or a TODO for something they clearly still have to do or get themselves. At most 2 lines. "
      "Ideas, thoughts, opinions, wishes about how something should be, plans only talked about, things already done and other people's plans are not suggestions. If nothing fits, answer NONE.\n\n")
S2 = ("The speaker didn't ask for anything in this voice note. Still, if they mention an appointment or event of their own at a future day or time, suggest a reminder for it: a REMIND with that time. "
      "If nothing like that is in the voice note, answer NONE.\n\n")
S3 = ("The speaker didn't ask for anything in this voice note. Still, if they mention an appointment or event they themselves will go to at a future day or time, suggest a reminder for it: a REMIND with that time. "
      "Someone else's appointment, something that already happened, or when a place opens or closes is not one. "
      "If nothing like that is in the voice note, answer NONE.\n\n")
IMPLIED = ("You can also suggest to-dos the voice note implies, when they seem relevant to it: for example, a recipe can give its ingredients to buy, "
           "such as 'TODO: Buy guanciale', 'TODO: Buy pecorino'. Ideas, opinions and things already done are not to-dos.")
S4 = S2.rstrip("\n").replace(" If nothing like that is in the voice note, answer NONE.", " " + IMPLIED + " If nothing like that is in the voice note, answer NONE.") + "\n\n"
def E2(r, t):
    return E1(r, t).replace(" Never invent items to reach the counts.", " " + IMPLIED + " Never invent items only to reach the counts.")
T1 = ("This voice note mentions a time to come. If the speaker means to do this at that time, answer it as a REMIND with that time; "
      "if the time is only a deadline or a detail, keep it a TODO.\n\n")
