@echo off
setlocal

cd /d "%~dp0.."

for %%F in (framework.jar servlet-api.jar gson-2.11.0.jar) do (
    if not exist "lib\%%F" (
        echo ERREUR : lib\%%F introuvable.
        exit /b 1
    )
)

if not exist "lib\mysql-connector-j-*.jar" (
    echo ERREUR : pilote MySQL absent de lib.
    exit /b 1
)

if not exist "application\WebContent\WEB-INF\web.xml" (
    echo ERREUR : web.xml introuvable.
    exit /b 1
)

echo Nettoyage...

if exist "build\webapp" rmdir /s /q "build\webapp"
if exist "build\classes" rmdir /s /q "build\classes"

if exist "build\webapp" goto :error
if exist "build\classes" goto :error

mkdir "build\classes"
mkdir "build\webapp\WEB-INF\classes"
mkdir "build\webapp\WEB-INF\lib"

REM Ecrire les chemins Java entre guillemets.
powershell -NoProfile -Command "$sources = @(Get-ChildItem -LiteralPath 'application/src' -Recurse -Filter '*.java' | ForEach-Object { [char]34 + $_.FullName.Replace('\', '/') + [char]34 }); $utf8 = New-Object System.Text.UTF8Encoding($false); [System.IO.File]::WriteAllLines((Join-Path (Get-Location).Path 'build/sources.txt'), [string[]]$sources, $utf8)"
if errorlevel 1 goto :error

echo Compilation...

javac --release 17 -encoding UTF-8 ^
    -cp "lib\*" ^
    -d "build\classes" ^
    @"build\sources.txt"

if errorlevel 1 goto :error

xcopy "application\WebContent\*" "build\webapp\" /E /I /Y
if errorlevel 1 goto :error

xcopy "build\classes\*" "build\webapp\WEB-INF\classes\" /E /I /Y
if errorlevel 1 goto :error

copy /Y "lib\framework.jar" "build\webapp\WEB-INF\lib\"
if errorlevel 1 goto :error

copy /Y "lib\gson-2.11.0.jar" "build\webapp\WEB-INF\lib\"
if errorlevel 1 goto :error

copy /Y "lib\mysql-connector-j-*.jar" "build\webapp\WEB-INF\lib\"
if errorlevel 1 goto :error

echo Creation du WAR...

jar cf "build\Patient.war" -C "build\webapp" .
if errorlevel 1 goto :error

echo BUILD REUSSI : build\Patient.war
exit /b 0

:error
echo ECHEC : verifier les erreurs ci-dessus.
exit /b 1