# Startup profile

`app/src/main/baseline-prof.txt` tells Android which of our code to precompile when the app is installed,
so the first launch is faster. Compose, lifecycle and the other AndroidX libraries ship their own profiles,
so only our code and Kotlin are listed.

To record it again (after big changes, with an emulator or phone running API 33+):

1. Temporarily set `isMinifyEnabled = false` and `isShrinkResources = false` in the `preview` build type
   (so the names in the profile match the source), then `gradlew assemblePreview`.
2. `adb install -r -d app\build\outputs\apk\preview\app-preview.apk`, `adb shell pm clear com.grabprep.app`.
3. Use the app: tutorial, add foods, scroll Cook tonight, open a recipe, Start cooking, Saved, settings, search.
   Keep the app on screen.
4. `adb shell am broadcast -a androidx.profileinstaller.action.SAVE_PROFILE -n com.grabprep.app/androidx.profileinstaller.ProfileInstallReceiver`
5. `adb shell cmd package dump-profiles com.grabprep.app`, then
   `adb shell cat /data/misc/profman/com.grabprep.app-primary.prof.txt > prof.txt`
6. `python tools\profile\convert_profile.py prof.txt app\src\main\baseline-prof.txt`, and put the minify settings back.
