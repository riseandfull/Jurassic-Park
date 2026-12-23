# 从当前工作区根目录运行 .\work\r7\swarm\food\check.ps1
$ErrorActionPreference='Stop'
$a='work/a/ports/applecore'
$b='work/b/ports/src/jurassic/diet'
$wd='work/r7/swarm/food'
$old='D:\Minecraft\Hello Minecraft Launcher\Jurassic\.minecraft'
$src=Get-ChildItem "$a/*.java" | Select-Object -ExpandProperty FullName; $cp=(Get-Content work/a/ports/compilecp.txt -Raw).Trim()+';'+(Get-ChildItem work/a/mods/Cooking*.jar).FullName; New-Item -ItemType Directory -Path "$wd/classes" -Force | Out-Null; & 'E:\All_Java\jdk1.8.0_261\bin\javac.exe' '-J-Duser.language=en' -encoding UTF-8 -source 8 -target 8 -proc:none -d "$wd/classes" -classpath $cp $src
if ($LASTEXITCODE -ne 0) { throw "AppleCore 编译失败" }
$cp=(Get-Content work/compilecp.txt -Raw).Trim()+';'+(Resolve-Path "$wd/classes").Path; & 'E:\All_Java\jdk1.8.0_261\bin\javac.exe' '-J-Duser.language=en' -encoding UTF-8 -proc:none -d "$wd/classes" -classpath $cp "$wd/AsmCheck.java"; if ($LASTEXITCODE -eq 0){& 'E:\All_Java\jdk1.8.0_261\bin\java.exe' -cp $cp AsmCheck "$a/applecore.js"}
if ($LASTEXITCODE -ne 0) { throw "核心补丁静态验证失败" }
$cpFile=Join-Path $wd 'a-cp.txt'
[IO.File]::WriteAllText((Join-Path (Get-Location) $cpFile),((Get-Content work/a/ports/compilecp.txt -Raw).Trim()+';'+(Get-ChildItem work/a/mods/Cooking*.jar).FullName))
python -X utf8 work/a/ports/build.py --old "$old/mods" --only applecore --out $wd --cp $cpFile
if ($LASTEXITCODE -ne 0) { throw "AppleCore 打包失败" }
python -X utf8 work/b/ports/build.py --original "$old/mods" --out $wd --only diet
if ($LASTEXITCODE -ne 0) { throw "饮食模组编译失败" }
$original=(Get-ChildItem "$old/mods" -Filter '*Spice*jar' | Select-Object -First 1).FullName
$cp=(Resolve-Path $wd).Path+'\*;'+(Get-Content work/compilecp.txt -Raw).Trim()+';'+$original
& 'E:\All_Java\jdk1.8.0_261\bin\javac.exe' '-J-Duser.language=en' -proc:none -encoding UTF-8 -cp $cp -d "$wd/classes" work/qa/Checks.java work/qa/FoodPortChecks.java "$wd/FormulaCheck.java" "$wd/CompareCurve.java"
if ($LASTEXITCODE -ne 0) { throw "联测类编译失败" }
& 'E:\All_Java\jdk1.8.0_261\bin\java.exe' -cp "$cp;$wd/classes" jurassic.diet.FormulaCheck
if ($LASTEXITCODE -ne 0) { throw "营养曲线验证失败" }
& 'E:\All_Java\jdk1.8.0_261\bin\java.exe' '-Dfile.encoding=UTF-8' -cp "$cp;$wd/classes" jurassic.diet.CompareCurve strict
if ($LASTEXITCODE -ne 0) { throw "未与旧包曲线对齐" }
python -X utf8 -c "import sys,pathlib,zipfile; js=list(pathlib.Path(sys.argv[1]).glob('*.jar')); assert len(js)==2 and all(zipfile.ZipFile(j).testzip() is None for j in js);print('FOODPORT_CRC OK')" $wd
if ($LASTEXITCODE -ne 0) { throw "JAR 校验失败" }
