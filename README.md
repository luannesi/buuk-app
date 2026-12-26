# Foks

Android app for practicing reading a few minutes a day and measuring speed and comprehension honestly. Written in Kotlin and Jetpack Compose. The name is provisional.

The user interface is in Brazilian Portuguese.

## Features

- **Ler agora** (Read now): one tap picks the text, the technique, and the pace.
- Five techniques: free reading, guide, phrases, overview, and one word at a time.
- **Medição** (Measurement): three texts with questions. Progress is announced only when it exceeds what chance would explain.
- Your own texts: pasted, shared, selected in another app through **Ler no Foks** (Read in Foks), or from PDF.
- **Links:** share a page with the app and it keeps only the article.
- Internet is used only to open those links. Texts and results stay on the phone.

## Structure

```
regras/    pure Kotlin, testable without Android: words, pace, measurement, plan, progress, and PDF cleaning
app/       database, PDF reader, view model, widget, and screens (ui)
familia/   theme, components, icons, and modes, identical in every app of the family
```

## Development

```bash
./gradlew ktlintCheck testDebugUnitTest :regras:test   # style and tests; screenshots in app/build/screenshots
./gradlew :app:assemblePrevia                            # optimized build, the one published in releases
```

## Documentation

- [Product specification](docs/product-specification.md), [adversarial review](docs/adversarial-review.md), and [implementation plan](docs/implementation-plan.md)
- [Sources for the bundled texts](docs/text-sources.md)
- [Family decisions](docs/adr/family/README.md) and [decisions for this app](docs/adr/app/README.md)
- [project-status.md](project-status.md) and [CHANGELOG.md](CHANGELOG.md)
- [docs/apk-signing.md](docs/apk-signing.md): signing key and publishing

## Authorship

Luan Nesi, with Claude (Anthropic) as co-author.
