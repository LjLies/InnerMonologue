# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Prompt variants for the second timing comparison."""

SPOKEN = {
    "phrase-complete": "Use the speaker's complete time words to describe when the reminder should ring. Keep relative times as spoken.",
    "phrase-details": "Use the speaker's time words with all the available details needed to tell when the reminder should ring. Keep relative times as spoken.",
    "phrase-standalone": "Use the speaker's own time words to describe when the reminder should ring on its own. Keep relative times as spoken.",
}
ROUTES = (*SPOKEN, "phrase-join", "phrase-label", "ids-clean", "ids-json", "spoken-json", "json-spoken")


def build(baseline, phrase, ids):
    head = 'For "when", '
    label = 'For "what to remind", '
    old_label = 'write it short, in the language of the voice note, so that it makes sense on its own when it rings.'
    new_label = ("write a reminder in the language of the voice note that makes sense on its own. "
                 "Name what a pronoun refers to when the note makes it clear. "
                 "Write the action itself, leaving out lead-ins such as “remind me”.")
    json_rule = baseline[baseline.index(head):baseline.index(label)].strip()
    json_rule = json_rule[:json_rule.index(" If you aren't sure")]
    json_example = '{"day": "saturday", "clock": "10"}'
    spoken_example = "on Saturday at ten"
    phrase_slot = "REMIND: spoken time | what to remind"

    def time_rule(prompt, rule):
        return prompt[:prompt.index(head)] + rule + " " + prompt[prompt.index(label):]

    result = {
        name: time_rule(phrase, f'{head}{rule} Write UNRESOLVED for time words the note does not supply.')
        for name, rule in SPOKEN.items()
    }
    result["phrase-label"] = result["phrase-standalone"].replace(old_label, new_label)
    result["phrase-join"] = time_rule(
        phrase,
        'For "when", copy the speaker’s time words. You can join time words from separate parts of the note. '
        'Keep relative times in the speaker’s words. Write UNRESOLVED for time words the note does not supply.',
    )
    clean = 'For "when", write the matching candidate ID, or UNRESOLVED for a reminder without a clear match.'
    result["ids-clean"] = time_rule(ids, clean)
    result["ids-json"] = time_rule(
        ids.replace("candidate ID or UNRESOLVED", "candidate ID, time JSON, or UNRESOLVED"),
        'For "when", use the matching candidate ID. For a reminder without a matching candidate, '
        + json_rule.replace(head, "", 1) + " Use UNRESOLVED for an unspecified time.",
    )
    spoken_rule = SPOKEN["phrase-standalone"] + " Write UNRESOLVED for time words the note does not supply."
    json_field_rule = json_rule.replace('For "when", ', "", 1)
    for name, spoken_first in (("spoken-json", True), ("json-spoken", False)):
        fields = ["spoken time", "time JSON"]
        example = [spoken_example, json_example]
        rules = ['For "spoken time", ' + spoken_rule,
                 'For "time JSON", ' + json_field_rule + " Use {} for an unspecified time."]
        if not spoken_first:
            fields.reverse()
            example.reverse()
            rules.reverse()
        variant = phrase.replace(phrase_slot, "REMIND: " + " | ".join([*fields, "what to remind"]))
        variant = variant.replace("REMIND: " + spoken_example, "REMIND: " + " | ".join(example))
        result[name] = time_rule(variant, " ".join(rules)).replace(old_label, new_label)
    return result
