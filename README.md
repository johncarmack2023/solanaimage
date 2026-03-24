# Solana Image

`Solana Image` is an Android image toolkit with built-in Solana wallet support. The app combines practical image editing tools with wallet sign-in, donation flows, and NFT minting from selected images.

## Highlights

- Image editing, conversion, resize, crop, compression, and enhancement tools
- Solana wallet connection and signature-based login
- In-app donation flow with wallet payment support
- NFT minting flow for selected images
- Android real-device release configuration with signed APK output

## Package And App Info

- App name: `Solana Image`
- Package name: `com.solanaimage`
- Primary release target: Android real devices (`arm64-v8a`)

## Legal Documents

- [License](./license.md)
- [Privacy Policy](./privacy-policy.md)
- [Copyright](./copyright.md)
- [Terms and Conditions](./terms-and-conditons.md)

The full Apache 2.0 license text is also available in [LICENSE](./LICENSE).

## Contact

For business, legal, or support inquiries, contact: `johncarmack2023@proton.me`

## Build

1. Make sure Java 21 is installed.
2. Build the signed release APK with:

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home ./gradlew :app:assembleFossRelease
```

3. The release APK is generated under `app/build/outputs/apk/foss/release/`.

## Notes

- This repository should not include private signing files or secrets.
- For public source distribution, keep files like `keystore.properties`, `.jks`, local screenshots, and private service credentials out of the repository.
