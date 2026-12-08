# NINOH AI AGENT • HUMANIZER

An Android-first offline AI app. It runs local GGUF models through llama.cpp; after the app and model are installed, the core AI features work without an internet connection.

## Features
- Offline chat and coding assistant
- **Humanizer / writing editor:** improves clarity, flow, and natural readability while preserving the author's meaning
- **Text pattern estimator:** shows a rough text-regularity indicator, not a reliable AI-origin detector
- Import plain-text files from the Android file picker
- Custom system rules saved on-device
- Import a local `.gguf` model; model files remain on-device
- GitHub Actions builds a debug APK

## Important limitations
- AI-origin detectors cannot reliably prove whether a text was written by AI or a person. The built-in indicator is only a heuristic and may be wrong.
- The current offline import supports plain-text files. PDF extraction, image OCR, and video transcription are not included in this build.
- The Humanizer improves writing quality; it does not guarantee that a text will evade AI detectors or academic checks.

## Requirements
- Android 8.0+ (API 26)
- 64-bit ARM Android device (arm64-v8a)
- A GGUF instruction model. Performance and memory use depend on the selected model and device. Small quantized models are recommended.

## Build
Open this repository in Android Studio, or use **Actions → Android APK**. The workflow builds a debug APK and publishes it as an artifact.

## First launch
1. Install the APK.
2. Open **Model** and import a GGUF file already on your phone.
3. Choose **Chat**, **Coding**, or **Humanizer**.
4. Paste text or use **Import TXT**, then tap **DÉMARRER**.
5. Use **Detector** for a rough text-pattern estimate. Do not treat it as proof.

The model is not bundled into the APK because model files are large and have separate licenses. Choose and import a model yourself.

## Privacy
Inference is performed locally by the bundled llama.cpp native runtime. The app does not require an account or remote AI API for local inference.
