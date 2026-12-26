# StudyMate AI

An Android study assistant for students. Upload study material (PDF, text or image notes) and get:

- **Short & sweet summary** — the important points in simple language
- **Important keywords** — key terms to remember
- **Predicted exam questions with answers** — generated from your material

Everything runs on-device: text is extracted from PDF/text files, and image notes are read with on-device OCR (ML Kit). No account or API key needed.

## Download the APK

Go to the **Actions** tab → latest **Build APK** run → download the `studymate-ai-debug-apk` artifact, unzip it, and install `app-debug.apk` on your Android phone (allow "install from unknown sources" if asked).

## Build locally

Open in Android Studio, or:

```bash
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## How it works

1. Pick a PDF, .txt file, or an image of your notes.
2. StudyMate extracts the text (PDFBox for PDFs, ML Kit OCR for images).
3. It ranks sentences by keyword importance to build a simple summary, lists the top keywords, and turns definition-style sentences into predicted exam Q&A.
