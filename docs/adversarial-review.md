# Adversarial review

Ten rounds against the first draft of the specification, on 2026-12-25. Each took the role of someone with a reason to prove the app wrong.

**How much to trust this.** The author of the draft also ran the rounds, with no independent reviewer. Only rounds 2, 3, and 5 measured the problem before and after. In 4, 6, and 7 the problem was found by reasoning and the new rule has automated tests. Rounds 1, 8, 9, and 10 are analysis only, and nothing has been tried by a real user yet.

| # | Attacker | Problem | Change | Evidence |
|---|---|---|---|---|
| 1 | Reading scientist | Promised up to 1000 wpm; eye exercises without solid support | Pace limits; exercises removed; one at a time only by choice | Literature |
| 2 | Statistician | One text and a merged index: 42% of unchanged readers appear to improve | Three texts, separate numbers, margin of chance: 4% | Simulation |
| 3 | Control engineer | With five questions, the pace settles at 67% comprehension | Four questions, all correct to rise: about 80% | Simulation |
| 4 | Cheater | Finishing at once, or leaving the phone open, would count | Validity limits; ceiling on credited time | Analysis; rule tested |
| 5 | Test taker who does not read | The longest option was correct in 52% of questions | Options rebalanced: 14% | Count over the 77 questions |
| 6 | User with ADHD | Too many choices before reading; one missed day resets everything | "Ler agora" decides; the streak forgives | Analysis; streak tested |
| 7 | Real PDF | Hyphens, headers, page numbers, long and scanned files | Cleaning, sessions, and a message | Analysis; tested on a made-up sample, not a real PDF |
| 8 | Guardian of the family | Progress was unreachable in Zen and Minimal | Opens from the Zen focus and today's row | Analysis |
| 9 | Privacy auditor | Private files; self-rated comprehension recorded as measurement | No internet permission at the time (later limited to links, decision 0004); only text kept; own texts not measured | Analysis |
| 10 | Android engineer | Adding waits makes the pace drift; interruptions lose the reading | The clock decides the highlight; leaving pauses | Analysis |

## Limits of the simulations

Both assume invented readers. Round 2 uses 12% variation between texts and 80% comprehension; round 3, a reader who loses comprehension above 280 wpm. They show how the rules behave, not how people read.

Caution has a cost: with three texts, a real gain of 20% is announced in only 43% of cases, and one of 40% in 70%.

## Open risks

- The 12% variation is an assumption.
- Nine measurement texts are enough for three measurements.
- Repeating the test brings familiarity with the format, which may explain part of a gain.
- The main facts of the 17 texts were checked against search results; see [the sources](text-sources.md).
- Some questions may be answerable from general knowledge.
