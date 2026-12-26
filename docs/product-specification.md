# Product specification

Name: Buuk, from *book* (previously Foks). Version 2, after the [adversarial review](adversarial-review.md). This document describes the intended app. What already exists is in [project-status.md](../project-status.md), and the build order is in the [implementation plan](implementation-plan.md).

The user interface is in Brazilian Portuguese; labels are quoted as they appear, with a translation.

## Goal

Help one person read a little faster **without understanding less**, practice a few minutes a day, and see honestly whether it is working.

The app promises no multiplier. Research finds a trade-off between speed and comprehension and considers doubling or tripling speed without loss unlikely ([Rayner et al., 2016](https://doi.org/10.1177/1529100615623267)).

## Techniques

| Technique | What it does | Purpose | Limits |
|---|---|---|---|
| **Leitura livre** (Free reading) | The whole text, no help | Habit; the only one that measures speed | None |
| **Guia** (Guide) | A highlight moves word by word at the target pace | Steady pace | Up to twice the measured speed, never above 600 wpm |
| **Blocos** (Phrases) | The highlight moves by groups of two to four words | Reading ideas instead of words | Same |
| **Visão geral** (Overview) | The first sentence of each paragraph stands out | Deciding whether to read it all | Does not count as speed |
| **Uma por vez** (One at a time, RSVP) | Words replace each other in the center | Focus on short texts | Only if chosen; up to 450 wpm |

Guided techniques can be paused and moved back one sentence. Rereading supports comprehension ([Schotter et al., 2014](https://doi.org/10.1177/0956797614531148)).

Left out: eye exercises, number grids, and "eliminating the inner voice". The research consulted gave no solid support for them.

## Measurement

**Medição** (Measurement): three unseen texts of 230 to 260 words, read freely, each followed by five questions with the text hidden.

- **Speed:** words per minute, as the geometric mean of the three texts.
- **Comprehension:** correct answers out of 15. Shown next to speed, never merged with it.
- The first measurement is the baseline. The next is offered after 14 days **and** five days of practice.
- A reading above 700 wpm or below 60 wpm does not count, and the app says why.

The app compares the baseline with the latest measurement (from the fourth on, the latest two together) and computes how much could be chance:

| Verdict | When |
|---|---|
| Subiu (Improved) | Speed rose beyond the margin and comprehension held |
| Mais rápido, entendendo menos (Faster, understanding less) | Speed rose, but comprehension fell 10 points or more, or fell below 70% |
| Igual (Same) | The difference fits within the margin |
| Caiu (Dropped) | Speed fell beyond the margin |

The margin starts from an assumed 12% variation between texts and adapts to the user's own data. With three texts per measurement it starts near 17%.

There is no comparison with other people: no reliable norm for adults reading in Portuguese was found.

## Training pace

Starts at the measured speed, or at 200 wpm before the first measurement. After a practice text with four questions: all correct raises it 5%, one wrong keeps it, two or more wrong lower it 10%. Each technique has its own pace.

During a guided reading, **Mais devagar** (Slower) and **Mais rápido** (Faster) change the pace by 10 wpm without losing the place, within the same limits. The chosen pace is kept, and the next adjustment starts from it. Free reading has no buttons, because its pace belongs to the reader.

## Daily progress

- **Goal:** 5, 10, 15, or 20 minutes of reading a day; 10 by default. Questions do not count, and a forgotten phone does not add time.
- **Week:** the minutes of each of the last seven days.
- **Streak:** one minute keeps it, and one day off every seven does not break it.
- **Progress screen:** today, week, streak, each measurement, the verdict in one sentence, and recent sessions.

- **Lembrete** (Reminder): off by default; once a day at a chosen time, only if the goal is not met.

## Texts

- **Curiosidades** (Curiosities): 9 measurement texts and 8 practice texts, with 77 questions.
- **Meus textos** (My texts): pasted, shared or selected in another app, from a link, or PDF. From a link, only the article is kept. The PDF is read on the phone and only its text is stored.
- Long texts are split into sessions of about 500 words and resume where they stopped.
- The user's own texts count toward time but **not** toward measured progress, because they have no questions.
- A scanned PDF has no text: the app says so and points to Skan.

## Screens

The [family layout](adr/family/0004-three-usage-modes.md), without exceptions.

| Mode | Home screen | Buttons |
|---|---|---|
| **Zen** | Minutes read today; tap opens progress | **Ler agora** (Read now); link to the texts |
| **Minimal** | Search, today's row, texts | **Adicionar** (Add) and **Ler agora** |
| **Pro** | Plus filters, and Progress at the top | The same |

**Ler agora** picks the text, the technique, and the pace. Opening a text from the list allows choosing the technique. A one-tap widget does the same as **Ler agora**.

## Privacy

Internet is used only to open links the user sends ([decision](adr/app/0004-internet-only-for-links.md)). No account and no usage reporting.
