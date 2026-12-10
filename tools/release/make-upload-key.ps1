# Makes the Play Store upload key ONCE. The key file is saved OUTSIDE the repo; keep two copies
# (for example a USB stick and a password manager). Losing it is recoverable through Play support,
# but slow, and anyone holding it can publish updates as you.
#   powershell -ExecutionPolicy Bypass -File tools\release\make-upload-key.ps1
$ErrorActionPreference = 'Stop'
$keytool = 'C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe'
$dir = Join-Path $env:USERPROFILE 'GrabPrepKeys'
$file = Join-Path $dir 'grabprep-upload.jks'
New-Item -ItemType Directory -Force $dir | Out-Null
if (Test-Path $file) { throw "$file already exists; not overwriting it." }
$pw = Read-Host 'Choose a password for the key (write it down somewhere safe)' -AsSecureString
$plain = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($pw))
& $keytool -genkeypair -v -keystore $file -alias upload -keyalg RSA -keysize 4096 -validity 10000 `
    -storepass $plain -keypass $plain -dname 'CN=Grab&Prep, O=Grab&Prep'
Write-Host "`nKey saved to $file"
Write-Host 'Next: put these four values into GitHub > repo Settings > Secrets and variables > Actions:'
Write-Host '  UPLOAD_KEYSTORE_BASE64  (the text copied to your clipboard now)'
Write-Host '  UPLOAD_KEYSTORE_PASSWORD, UPLOAD_KEY_PASSWORD  (the password you chose; same for both)'
Write-Host '  UPLOAD_KEY_ALIAS  (upload)'
[Convert]::ToBase64String([IO.File]::ReadAllBytes($file)) | Set-Clipboard
