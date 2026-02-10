# John - Quick Start Script
# Run this to check if everything is ready

Write-Host "╔═══════════════════════════════════════════╗" -ForegroundColor Cyan
Write-Host "║   John - System Check                     ║" -ForegroundColor Cyan
Write-Host "╚═══════════════════════════════════════════╝" -ForegroundColor Cyan
Write-Host ""

$allGood = $true

# Check Node.js
Write-Host "Checking Node.js..." -NoNewline
try {
    $nodeVersion = node --version
    if ($nodeVersion -match "v(\d+)\.") {
        $major = [int]$Matches[1]
        if ($major -ge 18) {
            Write-Host " ✅ $nodeVersion" -ForegroundColor Green
        }
        else {
            Write-Host " ❌ Version $nodeVersion (need 18+)" -ForegroundColor Red
            $allGood = $false
        }
    }
}
catch {
    Write-Host " ❌ Not installed" -ForegroundColor Red
    $allGood = $false
}

# Check Python
Write-Host "Checking Python..." -NoNewline
try {
    $pythonVersion = python --version
    if ($pythonVersion -match "Python (\d+)\.(\d+)") {
        $major = [int]$Matches[1]
        $minor = [int]$Matches[2]
        if ($major -eq 3 -and $minor -ge 10) {
            Write-Host " ✅ $pythonVersion" -ForegroundColor Green
        }
        else {
            Write-Host " ❌ $pythonVersion (need 3.10+)" -ForegroundColor Red
            $allGood = $false
        }
    }
}
catch {
    Write-Host " ❌ Not installed" -ForegroundColor Red
    $allGood = $false
}

# Check .env files
Write-Host "Checking configuration..." -NoNewline
$envFiles = @(
    ".env",
    "backend\agent\.env"
)
$envMissing = $false
foreach ($file in $envFiles) {
    if (-not (Test-Path $file)) {
        $envMissing = $true
    }
}
if ($envMissing) {
    Write-Host " ⚠️  Missing .env files" -ForegroundColor Yellow
    Write-Host "  Run: cp .env.example .env" -ForegroundColor Yellow
    Write-Host "  Run: cp backend\agent\.env.example backend\agent\.env" -ForegroundColor Yellow
}
else {
    Write-Host " ✅ Found" -ForegroundColor Green
}

# Check dependencies
Write-Host "Checking Node dependencies..." -NoNewline
if (Test-Path "node_modules") {
    Write-Host " ✅ Installed" -ForegroundColor Green
}
else {
    Write-Host " ⚠️  Not installed" -ForegroundColor Yellow
    Write-Host "  Run: npm install" -ForegroundColor Yellow
}

Write-Host "Checking Python venv..." -NoNewline
if (Test-Path "backend\agent\venv") {
    Write-Host " ✅ Created" -ForegroundColor Green
}
else {
    Write-Host " ⚠️  Not created" -ForegroundColor Yellow
    Write-Host "  Run: cd backend\agent; python -m venv venv" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "═══════════════════════════════════════════" -ForegroundColor Cyan
Write-Host ""

if ($allGood) {
    Write-Host "✅ System ready! Follow these steps:" -ForegroundColor Green
    Write-Host ""
    Write-Host "1. Terminal 1 - Token Server:" -ForegroundColor Cyan
    Write-Host "   npm run dev" -ForegroundColor White
    Write-Host ""
    Write-Host "2. Terminal 2 - Agent:" -ForegroundColor Cyan
    Write-Host "   cd backend\agent" -ForegroundColor White
    Write-Host "   venv\Scripts\activate" -ForegroundColor White
    Write-Host "   python agent.py dev" -ForegroundColor White
    Write-Host ""
    Write-Host "3. Android Studio:" -ForegroundColor Cyan
    Write-Host "   Open android\John project and run" -ForegroundColor White
    Write-Host ""
    Write-Host "See docs\TESTING.md for detailed instructions" -ForegroundColor Gray
}
else {
    Write-Host "❌ Please install missing dependencies" -ForegroundColor Red
}

Write-Host ""
