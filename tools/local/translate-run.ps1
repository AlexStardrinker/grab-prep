# Long-running local recipe translation with llama.cpp (Qwen3.6 35B-A3B), meant to run as a scheduled task so it does
# not depend on any Claude session. Resumable: finished recipes are skipped on every start.
#
#   powershell -ExecutionPolicy Bypass -File tools\local\translate-run.ps1            # all languages in order
#   powershell -ExecutionPolicy Bypass -File tools\local\translate-run.ps1 -Langs de
#
# Starts llama-server when it needs the model and stops it when all languages are done (settings in
# ~/.claude/local-llm/config.json, helper ~/.claude/local-llm/ask.py load|unload).
# Log: tools\recipes\translations\run-<lang>.log (last line = progress). Failed recipes: failed-<lang>.txt.
param(
  [string[]]$Langs = @('de', 'fr', 'es', 'pt', 'it', 'ja'),
  [string]$Model = 'qwen35b'
)
$repo = Split-Path (Split-Path $PSScriptRoot)
$dir = Join-Path $repo 'tools\recipes\translations'
$ask = Join-Path $env:USERPROFILE '.claude\local-llm\ask.py'
$api = 'http://127.0.0.1:10101/v1'

# Keep the PC awake while this runs (the screen may still turn off).
Add-Type -Namespace Win -Name Power -MemberDefinition '[DllImport("kernel32.dll")] public static extern uint SetThreadExecutionState(uint f);'
[void][Win.Power]::SetThreadExecutionState([uint32]2147483649)  # ES_CONTINUOUS | ES_SYSTEM_REQUIRED

$env:PYTHONIOENCODING = 'utf-8'
# The graphics card can't run the image job and the model at once: wait until any image generation has finished.
while (Get-CimInstance Win32_Process -Filter "Name like 'python%'" | Where-Object { $_.CommandLine -match 'tools[\\/]art[\\/]generate\.py|local-llm[\\/]image\.py' }) { Start-Sleep -Seconds 300 }
foreach ($lang in $Langs) {
  $log = Join-Path $dir "run-$lang.log"
  for ($attempt = 1; $attempt -le 1000; $attempt++) {
    & python $ask load *>> $log          # no-op when the server is already up; --max skips recipes already in failed-<lang>.txt
    & python (Join-Path $dir 'local_translate.py') $lang --model $Model --host $api --workers 1 --max 100000 *>> $log
    if ($LASTEXITCODE -eq 0) { break }
    Start-Sleep -Seconds 30              # crash or server hiccup: pick up where it stopped
  }
}

# All languages done: free the RAM and GPU, and stop the task from starting itself again.
& python $ask unload *> $null
Disable-ScheduledTask -TaskName 'GrabPrep Translation' -ErrorAction SilentlyContinue | Out-Null

