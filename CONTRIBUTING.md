# Contributing

Thanks for contributing to `Solana Image`.

## Before You Start

- Open an issue or discussion for significant feature changes
- Keep pull requests focused and easy to review
- Do not commit secrets, signing files, or private service credentials

## Development

```bash
git clone https://github.com/<your-username>/solana-image-android.git
cd solana-image-android
```

Build the Android release locally with:

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home ./gradlew :app:assembleFossRelease
```

## Pull Requests

- Create a topic branch for your change
- Describe what changed and why
- Include screenshots when the change affects UI
- Confirm the project still builds before opening the PR

## Security

If you discover a security issue or accidentally find sensitive material, do not publish it in a public issue. Contact `johncarmack2023@proton.me`.
