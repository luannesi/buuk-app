# Implementation plan

An item is checked only when it exists and its tests pass. A phase is done only when CI passes and Luan has tried it on his phone.

## Phase 1: read and measure (0.1)

- [x] Rules in pure Kotlin with tests
- [x] First 17 texts with questions, structure checked by tests
- [x] Local database: own texts, reading position, and sessions
- [x] Home screen in the three modes, preparation, reader, questions, and result
- [x] Measurement and progress screens
- [x] Text pasted, shared, and from PDF
- [x] One-tap widget
- [x] Review of the screens by eye
- [ ] Final name and symbol, chosen by Luan
- [ ] One week of use on the phone

## Phase 2: read the web and keep the habit (0.2)

- [x] Open the article from a shared link. Internet is used only for links the user sends (decided by Luan on 2026-12-25). Tested with sample pages, not yet with real sites
- [x] Main facts checked in every bundled text, with [sources](text-sources.md)
- [ ] More measurement and practice texts
- [x] Optional daily reminder and text size
- [x] Slower and faster buttons while reading (0.3)

## Phase 3: join the family

- [ ] Backup to `foks-data` with the shared `RepoCopy`, including restore
- [ ] Klip and Skan send text to this app, a change to the shared base

## Phase 4: decide with data

- [ ] Compare techniques on the user's own data and drop what does not help
