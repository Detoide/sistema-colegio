@echo off
setlocal EnableExtensions

set "SCRIPT_DIR=%~dp0"
if "%BACKUP_DIR%"=="" set "BACKUP_DIR=%SCRIPT_DIR%..\backups"
if "%LOG_FILE%"=="" set "LOG_FILE=%SCRIPT_DIR%..\logs\backup.log"
if "%DB_HOST%"=="" set "DB_HOST=localhost"
if "%DB_PORT%"=="" set "DB_PORT=5432"
if "%DB_NAME%"=="" set "DB_NAME=colegio_db"
if "%DB_USER%"=="" set "DB_USER=usr_admin"
if "%RETENTION_DAYS%"=="" set "RETENTION_DAYS=7"

if not exist "%BACKUP_DIR%" mkdir "%BACKUP_DIR%"
if not exist "%SCRIPT_DIR%..\logs" mkdir "%SCRIPT_DIR%..\logs"

if "%DB_PASSWORD%"=="" (
  call :log "ERROR: la variable DB_PASSWORD es obligatoria."
  exit /b 1
)

where pg_dump >nul 2>&1
if errorlevel 1 (
  call :log "ERROR: pg_dump no está disponible en PATH."
  exit /b 1
)

for /f %%I in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd_HHmmss"') do set "TIMESTAMP=%%I"
set "BACKUP_FILE=%BACKUP_DIR%\%DB_NAME%_%TIMESTAMP%.dump"

call :log "Iniciando backup de %DB_NAME% en %DB_HOST%:%DB_PORT%"
set "PGPASSWORD=%DB_PASSWORD%"
pg_dump -h "%DB_HOST%" -p "%DB_PORT%" -U "%DB_USER%" -d "%DB_NAME%" -Fc -f "%BACKUP_FILE%"
if errorlevel 1 (
  call :log "ERROR: pg_dump falló."
  exit /b 1
)

call :log "Backup generado: %BACKUP_FILE%"

forfiles /p "%BACKUP_DIR%" /m "%DB_NAME%_*.dump" /d -%RETENTION_DAYS% /c "cmd /c del @path" >nul 2>&1
call :log "Backup finalizado correctamente."
exit /b 0

:log
echo [%date% %time%] %~1>>"%LOG_FILE%"
echo [%date% %time%] %~1
exit /b 0
