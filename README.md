# Voxa for Android

**Hold the bubble. Speak. Let go.** Clean text lands in whatever field has focus.

This is the Android port of [Voxa](https://github.com/bennettc1213/voxa), the Windows
push-to-talk dictation app. Same pipeline, same look, rebuilt for a phone.

## What changed, and what did not

The desktop app holds a key, records, sends the audio to Groq Whisper, cleans the transcript
and pastes it at the cursor. Android has no global hotkey and no way for a background app to
paste into another app, so the two ends are different:

| Desktop | Android |
| --- | --- |
| Global hotkey (hold) | Floating bubble over every app (hold, or quick-tap to lock) |
| Tray icon | Foreground notification + the bubble |
| Paste at the cursor via PowerShell | Accessibility service types into the focused field |
| `~/.voxa/voxa-data.json` | App-private storage on the phone |

Everything in the middle is a straight port:

- 16 kHz mono WAV capture, `whisper-large-v3-turbo` on Groq with your dictionary words as the prompt hint
- Clean / Email / Chat / AI prompt / Notes / Custom / Raw styles, with the same system prompts
- Backtrack ("2, actually 3"), smart lists, filler removal, "new line" / "new paragraph" / "press enter"
- Dictionary replacements, snippets, wake word Command Mode ("Hey Voxa, make this formal")
- History with word counts and seconds, usage bars against Groq's free-tier audio limits
- AI cleanup on `openai/gpt-oss-20b`, `openai/gpt-oss-120b` for Email and Custom

## What's new in 1.1

- **Hindi to English.** Speak Hindi, read English. Settings → *Turn my Hindi into English* uses
  Groq's `/audio/translations` endpoint (Whisper large-v3 — the turbo model cannot translate).
- **Audio to subtitles.** The *Subtitles* tab takes any recording and writes a word-timed English
  `.srt`, saved straight to `Downloads/Voxa` on your phone, or shared anywhere.
- **A copy button you can trust.** It turns pink, pops, ticks and says *Copied* for a second,
  with a haptic tap.
- **A smaller, friendlier app.** Five tabs in a floating bottom pill — Home, Subtitles, History,
  Words, Settings — one big talk button, and a plain-language "How Voxa works" screen.

## Install

1. Download `voxa-android.apk` from
   [Releases](https://github.com/itsrawdevvvvvv-arch/Apk-Creator-1-/releases).
2. Open it on the phone and allow installs from your browser or file manager when asked.
3. Open Voxa, go to **Settings** and paste a free Groq key from
   [console.groq.com/keys](https://console.groq.com/keys).
4. Allow the three permissions in Settings: **Microphone**, **Draw over other apps**,
   and — for automatic typing — **Voxa auto-paste** in Accessibility.
5. Hold the pink bubble, speak, let go. A quick tap locks recording on; tap again to finish.

Without the Accessibility service, Voxa copies the finished text to the clipboard and shows
it in a notification, so you paste it yourself.

## Build

Every push to `main` compiles the APK on GitHub Actions and attaches it to a release.

```
./gradlew assembleDebug
```

Kotlin + Jetpack Compose, `minSdk 26`, no third-party UI or networking dependencies beyond
OkHttp. Audio never leaves the phone except to Groq, with your own key.

## Privacy

Audio is sent to Groq only to be transcribed, using your key. History, dictionary and
snippets are stored on the device. Nothing else is collected.
