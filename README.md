# Delta Animation Studio 0.1.0
Persian, native Android (API 29+), independent implementation inspired by the requested workflow. No copied proprietary assets. No external API or credentials.

## Test
Open Actions > Build Android APK or Releases. Install the debug APK on Android 10+. Enter Persian story, generate scenes, edit scene parameters, preview, export silent MP4 to Movies/DeltaAnimation. Start with a 4-second scene at 720p. Test 1080p separately.

## Included
- Rule-based Persian sentence/keyword scene planning (not an LLM)
- Seven procedural settings, customizable character, eight motions, weather, camera, captions
- Local single-project save and scene editor
- Android TTS preview if Persian is supported by installed engine
- Canvas + EGL + hardware H.264 encoder + MediaStore MP4 export

## Limitations
No actual generative AI, audio track in exported video, sound effects bank, phoneme lip sync, advanced character rigs, horses, zombie assets, multiple saved projects, or professional timeline yet. No guarantee of identical visuals to reference videos. Build/lint and physical device export must be verified. Debug APK is a test build, not a production release; debug signing may change on CI runners, requiring uninstall before another test build (which deletes local project).
