# 仅用于手动切换隔离实例的皮肤加载器。不会改动用户正式版和原包。
[CmdletBinding()]
param([ValidateSet('official','adapter','previous')][string]$Mode='official')
$ErrorActionPreference='Stop'
$work=(Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
$mods=(Resolve-Path -LiteralPath (Join-Path $work 'rig7\mods')).Path
if ($mods -ne (Join-Path $work 'rig7\mods')) {throw '不是隔离实例'}
$proc=(Get-Content -LiteralPath (Join-Path $work 'pid.json') -Raw -Encoding utf8|ConvertFrom-Json)
$idx=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'run_state.json') -Raw -Encoding utf8|ConvertFrom-Json)
$last=$idx.([System.IO.Path]::GetFileName($proc.log))
if ($null -eq $last.结束码 -or (Get-Process -Id $proc.pid -ErrorAction SilentlyContinue|Where-Object {$_.Name -in 'java','javaw'})) {throw '仍有隔离实例未结束'}
$old=(Resolve-Path -LiteralPath (Join-Path $work 'a\mods\CustomSkinLoader_ForgeV1-14.28.jar')).Path
$latest=(Resolve-Path -LiteralPath (Join-Path $PSScriptRoot 'skin\CustomSkinLoader_Universal-15.2.jar')).Path
$bridge=(Resolve-Path -LiteralPath (Join-Path $PSScriptRoot 'swarm\skin\mods\Jurassic-Skin-1.16.5-1.0.0.jar')).Path
if ((Get-FileHash -LiteralPath $latest -Algorithm SHA256).Hash -ne '043d0828483746391209f948d36bed8d14b86b7aece87dca83e60fec6d802a6c') {throw '15.2 成品不匹配'}
$wanted=@($latest)
if($Mode -eq 'previous'){$wanted=@($old)}
if($Mode -eq 'adapter'){$wanted+=@($bridge)}
$keep=Join-Path $PSScriptRoot ('skin\saved-'+[DateTime]::Now.ToString('yyyyMMdd-HHmmss-fff'))
foreach($p in @($old,$latest,$bridge)){
    $to=Join-Path $mods ([System.IO.Path]::GetFileName($p))
    if(Test-Path -LiteralPath $to){
        if(($p -in $wanted) -and (Get-FileHash -LiteralPath $p).Hash -eq (Get-FileHash -LiteralPath $to).Hash){continue}
        New-Item -ItemType Directory -Path $keep -Force|Out-Null
        Move-Item -LiteralPath $to -Destination (Join-Path $keep ([System.IO.Path]::GetFileName($p)))
    }
    if($p -in $wanted){
        Copy-Item -LiteralPath $p -Destination $to
        if((Get-FileHash -LiteralPath $to).Hash -ne (Get-FileHash -LiteralPath $p).Hash){throw "未能同步 $p"}
    }
}
Get-ChildItem -LiteralPath $mods -File | Where-Object {$_.Name -match '^(CustomSkinLoader_|Jurassic-Skin-)'}|Select-Object -ExpandProperty Name
