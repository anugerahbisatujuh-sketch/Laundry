@echo off
setlocal
chcp 65001 >nul
title Kirim Kasir Omega ke GitHub dan Build APK

set "REPO_URL=https://github.com/anugerahbisatujuh-sketch/Laundry.git"
set "REPO_SLUG=anugerahbisatujuh-sketch/Laundry"
set "BRANCH=main"

cd /d "%~dp0"

echo ==================================================
echo   KIRIM KE GITHUB + BUILD APK OTOMATIS
echo   Repo: %REPO_SLUG%
echo ==================================================
echo.

where git >nul 2>&1
if errorlevel 1 (
  echo [GAGAL] Git belum terpasang di komputer ini.
  echo Pasang dulu dari https://git-scm.com/download/win lalu klik file ini lagi.
  start "" https://git-scm.com/download/win
  goto selesai
)

if not exist "app\build.gradle.kts" (
  echo [GAGAL] File ini harus ada di folder proyek, sejajar dengan folder "app".
  goto selesai
)

if not exist ".github\workflows\build.yml" (
  echo [GAGAL] File .github\workflows\build.yml tidak ditemukan di folder ini.
  goto selesai
)

if not exist ".git" (
  echo Menyiapkan git untuk pertama kali...
  git init
  git branch -M %BRANCH%
)

git remote get-url origin >nul 2>&1
if errorlevel 1 (
  git remote add origin %REPO_URL%
) else (
  git remote set-url origin %REPO_URL%
)

git config user.name >nul 2>&1
if errorlevel 1 git config user.name "anugerahbisatujuh-sketch"
git config user.email >nul 2>&1
if errorlevel 1 git config user.email "363266019+anugerahbisatujuh-sketch@users.noreply.github.com"

echo.
echo Mengambil kondisi terbaru dari GitHub...
git fetch origin %BRANCH%
if errorlevel 1 (
  echo Repo di GitHub belum punya cabang %BRANCH% atau gagal terhubung. Lanjut kirim sebagai commit pertama.
) else (
  rem Samakan riwayat dengan GitHub tanpa mengubah isi folder kamu.
  git reset --soft origin/%BRANCH%
)

git checkout -B %BRANCH% >nul 2>&1

echo.
echo Menyimpan semua perubahan...
git add -A
git commit --allow-empty -m "Update aplikasi %date% %time%"

echo.
echo Mengirim ke GitHub...
echo (Kalau muncul jendela login GitHub, login dengan akun anugerahbisatujuh-sketch, lalu klik Authorize.)

rem Pakai akun pemilik repo dan hindari peringatan LF/CRLF.
git config credential.https://github.com.username anugerahbisatujuh-sketch
git config core.autocrlf false

git push -u origin %BRANCH%
if not errorlevel 1 goto push_ok

echo.
echo Pengiriman ditolak. Kemungkinan komputer ini masih menyimpan login akun GitHub lain.
echo Menghapus login lama, lalu mencoba lagi...
echo PENTING: login dengan akun anugerahbisatujuh-sketch (pemilik repo).
echo Jika browser otomatis masuk ke akun lain, keluar (Sign out) dulu di github.com atau pakai jendela Incognito.
(echo protocol=https& echo host=github.com& echo.) | git credential reject
git push -u origin %BRANCH%
if errorlevel 1 (
  echo.
  echo [GAGAL] Pengiriman ke GitHub masih gagal. Baca pesan error di atas.
  echo Jika tertulis 403 atau denied: akun yang dipakai login bukan pemilik repo.
  echo Solusi lain: di GitHub buka Settings repo Laundry, Collaborators, lalu tambahkan akun yang kamu pakai.
  goto selesai
)

:push_ok
echo.
echo [OK] Kode sudah masuk ke GitHub. Build APK berjalan otomatis di GitHub Actions.

rem ---- Opsional: bila GitHub CLI (gh) terpasang dan sudah login, tunggu build lalu unduh APK ----
where gh >nul 2>&1
if errorlevel 1 goto buka_browser
gh auth status >nul 2>&1
if errorlevel 1 goto buka_browser

echo.
echo Menunggu build selesai (biasanya 5 sampai 10 menit)...
timeout /t 12 /nobreak >nul
set "RUNID="
for /f "usebackq delims=" %%i in (`gh run list --repo %REPO_SLUG% --workflow build.yml --limit 1 --json databaseId --jq ".[0].databaseId"`) do set "RUNID=%%i"
if "%RUNID%"=="" goto buka_browser

gh run watch %RUNID% --repo %REPO_SLUG% --exit-status
if errorlevel 1 (
  echo.
  echo [GAGAL] Build di GitHub gagal. Buka halaman Actions untuk melihat penyebabnya.
  goto buka_browser
)

if exist "APK" rmdir /s /q "APK"
gh run download %RUNID% --repo %REPO_SLUG% --dir "APK"
if errorlevel 1 goto buka_browser
echo.
echo [SELESAI] APK sudah diunduh ke folder APK.
start "" "%~dp0APK"
goto selesai

:buka_browser
echo.
echo Membuka halaman Actions. Klik build paling atas, lalu unduh APK di bagian Artifacts
echo (kasir-omega-lokal-debug-apk).
start "" https://github.com/%REPO_SLUG%/actions

:selesai
echo.
pause
endlocal
