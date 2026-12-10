# Runs the local recipe translation for one or more languages as a long job, independent of any Claude session.
# Resumable: finished recipes are skipped on every start, so it is safe to stop and start again.
#
#   powershell -ExecutionPolicy Bypass -File tools\local\translate-run.ps1 -Langs de -Model qwen3:8b
#
# Progress goes to tools\recipes\translations\run-<lang>.log; recipes that kept failing are listed in
# tools\recipes\translations\failed-<lang>.txt.
param(
  [string[]]$Langs = @('de'),
  [string]$Model = 'qwen3:8b',
  [string]$ApiHost = 'http://localhost:11434'
)
$repo = Split-Path (Split-Path $PSScriptRoot)
$dir = Join-Path $repo 'tools\recipes\translations'
foreach ($lang in $Langs) {
  $log = Join-Path $dir "run-$lang.log"
  for ($attempt = 1; $attempt -le 20; $attempt++) {
    $env:PYTHONIOENCODING = 'utf-8'
    & python (Join-Path $dir 'local_translate.py') $lang --model $Model --host $ApiHost *>> $log
    if ($LASTEXITCODE -eq 0) { break }
    Start-Sleep -Seconds 30   # server hiccup or crash: pick up where it stopped
  }
}
