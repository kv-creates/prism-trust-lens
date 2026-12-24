$ErrorActionPreference = "Stop"

$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "../..")).Path
$ApiRoot = Join-Path $RepoRoot "services/api"
$VenvRoot = Join-Path $ApiRoot ".venv"
$Python = Join-Path $VenvRoot "Scripts/python.exe"

if (-not (Get-Command python -ErrorAction SilentlyContinue)) {
    throw "Python 3.11 is required. Install it from python.org, then run this script again."
}

if (-not (Test-Path $Python)) {
    Write-Host "Creating the PRISM Python environment..."
    python -m venv $VenvRoot
}

Write-Host "Installing the CPU inference stack. This is a one-time setup and may take several minutes."
& $Python -m pip install --upgrade pip
if ($LASTEXITCODE -ne 0) { throw "Could not update pip." }
& $Python -m pip install -r (Join-Path $ApiRoot "requirements.txt")
if ($LASTEXITCODE -ne 0) { throw "Could not install PRISM API requirements." }
& $Python -m pip install torch==2.6.0 torchvision==0.21.0 --index-url https://download.pytorch.org/whl/cpu
if ($LASTEXITCODE -ne 0) { throw "Could not install the CPU PyTorch runtime." }
& $Python -m pip install -r (Join-Path $ApiRoot "requirements-inference.txt")
if ($LASTEXITCODE -ne 0) { throw "Could not install PRISM inference requirements." }

$addresses = @()
try {
    $addresses = Get-NetIPAddress -AddressFamily IPv4 -ErrorAction Stop |
        Where-Object { $_.IPAddress -ne "127.0.0.1" -and $_.IPAddress -notlike "169.254*" -and $_.AddressState -eq "Preferred" } |
        Select-Object -ExpandProperty IPAddress -Unique
} catch { }

Write-Host ""
Write-Host "PRISM local inference server" -ForegroundColor Cyan
Write-Host "This computer runs the AI models. No cloud account or paid API key is used."
Write-Host "On this computer: http://127.0.0.1:8000/health"
if ($addresses.Count -gt 0) {
    foreach ($address in $addresses) { Write-Host ("On your phone: http://" + $address + ":8000") -ForegroundColor Green }
} else {
    Write-Host "No LAN IPv4 address detected. Connect to Wi-Fi and run this script again." -ForegroundColor Yellow
}
Write-Host "Keep this window open while scanning. Allow Python on Private networks only if Windows Firewall asks."
Write-Host "The first image/video scan downloads model weights; allow several GB of free disk space."
Write-Host "Do not port-forward this server or expose it to the public internet."
Write-Host ""

Push-Location $ApiRoot
try {
    & $Python -m uvicorn app.main:app --host 0.0.0.0 --port 8000 --workers 1
    if ($LASTEXITCODE -ne 0) { throw "PRISM API server stopped with an error." }
} finally {
    Pop-Location
}
