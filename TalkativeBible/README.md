# Talkative Bible — Android source project

Native Android starter project using Kotlin, Jetpack Compose, Android TextToSpeech, Navigation Compose, and GitHub Actions.

## Build
1. Open this folder in Android Studio (recent version).
2. Use JDK 17 and allow Gradle sync.
3. Run the `app` configuration on an Android device, or run `gradle assembleDebug`.
4. The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## GitHub Actions
Create a GitHub repository, upload this project, and push to `main`. The workflow also supports manual runs from Actions. Download the `talkative-bible-debug-apk` artifact from a successful run.

## Current implementation status — important
This is a compilable foundation, not a finished release. It currently includes the Compose navigation shell, home screen, language selector, sample Bible passages, basic Android TTS playback, prayer cards, and an APK workflow.

The following are not yet implemented: full Douay-Rheims and Latin Vulgate text corpus; verified complete Tagalog and Cebuano Bible translations; full Gospel calendar/readings and reflections; complete Rosary/prayer texts; persistent user preferences; scheduled prayer notifications and boot rescheduling; downloadable/offline audio; reading progress/book-chapter-verse navigation; audio highlighting; signed release build and device QA.

Do not market this starter as containing the complete Bible or complete scheduled prayer system. The Bible screen intentionally labels its passages as samples. Add only public-domain or properly licensed texts and verify translation and liturgical sources before release.

## TTS notes
Android TextToSpeech uses voices installed on the device. Availability for Filipino, Cebuano, and Latin varies by device/engine. The app must gracefully handle unavailable voices and offer an appropriate fallback in a production release.

## Package
`com.outhebuilder.talkativebible`
