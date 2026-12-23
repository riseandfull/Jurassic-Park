# 从当前工作区根目录运行，先编模组，再编 QA，均不接触实例。
param([switch]$Quick)
$ErrorActionPreference = 'Stop'
$dir='work/r7/swarm/aa'
if (-not $Quick) {
    python -B -X utf8 work/aa/build.py --out "$dir/mods"
    if ($LASTEXITCODE -ne 0) {throw 'AA 构建未通过'}
}
$cp = (Resolve-Path $dir/mods).Path+'\*;'+(Get-Content work/compilecp.txt -Raw).Trim()
New-Item -ItemType Directory -Path "$dir/checks" -Force | Out-Null
& 'E:\All_Java\jdk1.8.0_261\bin\javac.exe' '-J-Duser.language=en' -encoding UTF-8 -proc:none -cp $cp -d "$dir/checks" work/qa/Checks.java work/qa/ActuallyChecks.java
if ($LASTEXITCODE -ne 0) {throw 'AA 验收类编译未通过'}
python -X utf8 -c "import sys,pathlib,zipfile; z=zipfile.ZipFile(next(pathlib.Path(sys.argv[1]).glob('*.jar'))); assert z.testzip() is None;print('AA CRC OK',sum(x.startswith('data/actuallyadditions/recipes/') for x in z.namelist()))" "$dir/mods"
if ($LASTEXITCODE -ne 0) {throw 'AA JAR 校验未通过'}
