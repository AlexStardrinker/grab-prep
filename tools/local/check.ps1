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
# The version comes from version.properties (docs/versioning.md); the test title below uses the commit.

if ($Publish) {
    git fetch -q origin main
    if ((git rev-parse HEAD) -ne (git rev-parse origin/main) -or (git status --porcelain --untracked-files=no)) {
        Write-Host 'FAILED: -Publish needs a clean checkout of the latest origin/main'; exit 1
    }
}

Invoke-Step 'Version and changelog' { python tools/release/version.py check }
Invoke-Step 'Version tool tests' { python -m unittest discover -q -s tools/release -p 'test_*.py' }
Invoke-Step 'Recipe tool tests' { python -m unittest discover -q -s tools/recipes -p 'test_*.py' }
Invoke-Step 'Translation tool tests' { python -m unittest discover -q -s tools/recipes/translations -p 'test_*.py' }
Invoke-Step 'Check translations' { python tools/recipes/translations/texts.py check }
Invoke-Step 'Pack translations' { python tools/recipes/translations/texts.py pack }
Invoke-Step 'Pack descriptions' { python tools/recipes/descriptions/describe.py pack }
# Privacy policy: the pages committed in docs/privacy (served by GitHub Pages) must match the policy files.
Invoke-Step 'Privacy pages in docs/privacy match the policy' {
    $out = Join-Path $env:TEMP 'grabprep-privacy-site'
    if (Test-Path $out) { Remove-Item -Recurse -Force $out }
    python tools/privacy/build_page.py $out | Out-Null
    if ($LASTEXITCODE -ne 0) { return }
    $global:LASTEXITCODE = 0
    foreach ($f in Get-ChildItem $out -Recurse -Filter index.html) {
        $rel = $f.FullName.Substring($out.Length).TrimStart('\')
        $mine = [IO.File]::ReadAllText($f.FullName).Replace("`r`n", "`n").Trim()
        $committed = Join-Path 'docs\privacy' $rel
        $pub = if (Test-Path $committed) { [IO.File]::ReadAllText((Resolve-Path $committed)).Replace("`r`n", "`n").Trim() } else { '' }
        if ($pub -ne $mine) {
            Write-Host "docs/privacy/$rel is out of date: run python tools/privacy/build_page.py docs/privacy and commit."
            $global:LASTEXITCODE = 1
        }
    }
}
Invoke-Step 'Build, tests, screenshot tests, lint' { .\gradlew.bat assembleDebug assemblePreview testDebugUnitTest :matching:test validateDebugScreenshotTest lintDebug assembleRelease bundleRelease --console=plain -q }
Invoke-Step 'Release guards (no test unlock, size)' { python tools/release/check_release.py }

$apk = Join-Path (Split-Path $repo) 'grabprep.apk'
Copy-Item app\build\outputs\apk\preview\app-preview.apk $apk -Force
Write-Host "APK: $apk"

if ($Publish) {
    $gh = 'C:\Program Files\GitHub CLI\gh.exe'
    $sha = git rev-parse HEAD
    Invoke-Step 'Move the latest tag' { git push -q -f origin "${sha}:refs/tags/latest" }
    Invoke-Step 'Upload the APK' { & $gh release upload latest $apk --clobber }
    Invoke-Step 'Update release text' { & $gh release edit latest --title "Grab&Prep test build $(Get-Content version.properties | Where-Object { $_ -like "VERSION_NAME=*" } | ForEach-Object { $_.Split("=")[1] }) ($($sha.Substring(0,7)))" --notes "Latest test build of main ($sha). Install grabprep.apk on an Android phone." }
}
Write-Host 'ALL CHECKS PASSED'
