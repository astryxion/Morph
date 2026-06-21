@echo off
setlocal
set ROOT=%~dp0
set ASM=%USERPROFILE%\.gradle\caches\modules-2\files-2.1\org.ow2.asm\asm\9.5\dc6ea1875f4d64fbc85e1691c95b96a3d8569c90\asm-9.5.jar
for /f "delims=" %%i in ('dir /s /b "%USERPROFILE%\.gradle\caches\modules-2\files-2.1\org.ow2.asm\asm-tree\9.5\*.jar" 2^>nul ^| findstr /v sources') do set ASM_TREE=%%i

if not exist "%ROOT%libs\Morph-Beta-0.9.3.jar" (
  echo Missing libs\Morph-Beta-0.9.3.jar
  exit /b 1
)

pushd "%ROOT%"
if not exist build\tools\PatchMorphState.class (
  javac -cp "%ASM%;%ASM_TREE%" -d build\tools tools\PatchMorphState.java
)
if errorlevel 1 exit /b 1

jar xf libs\Morph-Beta-0.9.3.jar morph/common/morph/MorphState.class
java -cp "build\tools;%ASM%;%ASM_TREE%" PatchMorphState morph\common\morph\MorphState.class build\patched\morph\common\morph\MorphState.class
if errorlevel 1 exit /b 1

set VERSION=0.9.4
if not exist build\libs mkdir build\libs
copy /y libs\Morph-Beta-0.9.3.jar build\libs\Morph-Beta-%VERSION%.jar >nul
pushd build\patched
jar uf ..\libs\Morph-Beta-%VERSION%.jar morph/common/morph/MorphState.class
popd

powershell -NoProfile -Command ^
  "$jar=Join-Path '%ROOT%' 'build\libs\Morph-Beta-%VERSION%.jar'; $tmp=Join-Path '%ROOT%' 'build\tmp_patch'; Remove-Item -Recurse -Force $tmp -ErrorAction SilentlyContinue; New-Item -ItemType Directory -Force -Path $tmp | Out-Null; Push-Location $tmp; jar xf $jar; $morph=Join-Path $tmp 'morph\common\Morph.class'; $bytes=[IO.File]::ReadAllBytes($morph); $old=[Text.Encoding]::ASCII.GetBytes('0.9.3'); $new=[Text.Encoding]::ASCII.GetBytes('%VERSION%'); for($i=0;$i -le $bytes.Length-$old.Length;$i++){ $m=$true; for($j=0;$j -lt $old.Length;$j++){ if($bytes[$i+$j]-ne $old[$j]){$m=$false;break} }; if($m){ for($j=0;$j -lt $new.Length;$j++){$bytes[$i+$j]=$new[$j]} } }; [IO.File]::WriteAllBytes($morph,$bytes); jar uf $jar morph/common/Morph.class; (Get-Content mcmod.info -Raw).Replace('0.9.3','%VERSION%') | Set-Content mcmod.info -NoNewline; jar uf $jar mcmod.info; Pop-Location"

echo Built build\libs\Morph-Beta-%VERSION%.jar
popd
endlocal
