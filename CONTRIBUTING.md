# Contributing to Digital Wellbeing

Thank you for considering contributing to this project!

## Development Workflow

1. Fork the repository and create a feature branch from `main`:
   ```bash
   git checkout -b feat/your-feature-name
   ```
2. Make sure the project compiles and unit tests pass locally:
   ```bash
   ./gradlew :app:assembleDebug :app:testDebugUnitTest
   ```
3. Commit your changes with clear, descriptive commit messages and open a Pull Request.

## Code Guidelines

- Use **Kotlin** and **Jetpack Compose** with Material 3 tokens from `ui/theme/`.
- Follow the existing MVVM architecture (`data` -> `viewmodel` -> `ui`).
- Keep all user-facing strings in `app/src/main/res/values/strings.xml`.
- Never commit API keys, `.env` files, or `.jks` release keystores.
- Preserve minimum 48dp touch targets and meaningful `contentDescription` labels for accessibility.

## Reporting Bugs & Requesting Features

Please use the provided GitHub Issue Templates when filing a bug report or feature request, and include your Android version and device model when reporting usage-tracking discrepancies.
