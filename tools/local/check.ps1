# Local replacement for the GitHub Actions checks. Run from any checkout or worktree:
#   powershell -ExecutionPolicy Bypass -File tools\local\check.ps1
#   ... -Publish   on an up-to-date main: also update the "latest" release with the new APK
# The APK is copied to ..\grabprep.apk (next to the checkout).
# Not covered: rebuilding recipes.db from raw sources (see .github/workflows/recipe-data.yml).
param([switch]$Publish)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path "$PSScriptRoot\..\..").Path
Set-Location $repo

function Invoke-Step([string]$name, [scriptblock]$cmd) {
    Write-Host "== $name"
    & $cmd
    if ($LASTEXITCODE -ne 0) { Write-Host "FAILED: $name"; exit 1 }
}

if (-not $env:JAVA_HOME) { $env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr' }
if (-not $env:ANDROID_HOME) { $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk" }
$env:PYTHONUTF8 = '1'
# Android only installs a build over an older one if its version number is higher.
# Minutes since 2026 is always higher than the old GitHub run numbers.
$env:GITHUB_RUN_NUMBER = [string][int]((Get-Date).ToUniversalTime() - [datetime]'2026-01-01').TotalMinutes

if ($Publish) {
    git fetch -q origin main
    if ((git rev-parse HEAD) -ne (git rev-parse origin/main) -or (git status --porcelain --untracked-files=no)) {
        Write-Host 'FAILED: -Publish needs a clean checkout of the latest origin/main'; exit 1
    }
}

Invoke-Step 'Recipe tool tests' { python -m unittest discover -q -s tools/recipes -p 'test_*.py' }
Invoke-Step 'Translation tool tests' { python -m unittest discover -q -s tools/recipes/translations -p 'test_*.py' }
Invoke-Step 'Check translations' { python tools/recipes/translations/texts.py check }
Invoke-Step 'Pack translations' { python tools/recipes/translations/texts.py pack }
Invoke-Step 'Pack descriptions' { python tools/recipes/descriptions/describe.py pack }
# Privacy policy: if this change touches it, the public page (separate public repo) must match.
if (git diff --name-only origin/main -- app/src/main/assets/privacy-policy.md tools/privacy) {
    Invoke-Step 'Privacy page matches the published one' {
        $out = Join-Path $env:TEMP 'grabprep-privacy-site'
        python tools/privacy/build_page.py $out
        if ($LASTEXITCODE -ne 0) { return }
        Invoke-WebRequest -UseBasicParsing https://alexstardrinker.github.io/grab-prep-privacy/ -OutFile "$out\published.html"
        $pub = [IO.File]::ReadAllText("$out\published.html").Replace("`r`n", "`n").Trim()
        $mine = [IO.File]::ReadAllText("$out\index.html").Replace("`r`n", "`n").Trim()
        if ($pub -ne $mine) {
            Write-Host "Public privacy page is out of date: copy $out\index.html to index.html in AlexStardrinker/grab-prep-privacy and push it."
            $global:LASTEXITCODE = 1
        } else { $global:LASTEXITCODE = 0 }
    }
}
Invoke-Step 'Build, tests, screenshot tests, lint' { .\gradlew.bat assembleDebug assemblePreview testDebugUnitTest :matching:test validateDebugScreenshotTest lintDebug --console=plain -q }

$apk = Join-Path (Split-Path $repo) 'grabprep.apk'
Copy-Item app\build\outputs\apk\preview\app-preview.apk $apk -Force
Write-Host "APK: $apk"

if ($Publish) {
    $gh = 'C:\Program Files\GitHub CLI\gh.exe'
    $sha = git rev-parse HEAD
    Invoke-Step 'Move the latest tag' { git push -q -f origin "${sha}:refs/tags/latest" }
    Invoke-Step 'Upload the APK' { & $gh release upload latest $apk --clobber }
    Invoke-Step 'Update release text' { & $gh release edit latest --title "Grab&Prep test build $($env:GITHUB_RUN_NUMBER)" --notes "Latest test build of main ($sha). Install grabprep.apk on an Android phone." }
}
Write-Host 'ALL CHECKS PASSED'
