# 双击脚本不会直接回退。带 -Apply 运行时替换清单中的文件，保留已替换的新版和当前配置。
[CmdletBinding()]
param([switch]$Apply)
$ErrorActionPreference='Stop'
$action=if($Apply){'Rollback'}else{'Preview'}
& (Join-Path $PSScriptRoot '替换.ps1') -Mode $action
if($Apply){
 Write-Output '游戏文件已回到 0.6.0。旧版说明、校验器与清单在回退压缩包的“记录”目录中。'
 Write-Output '请按创建存档时使用的版本打开世界。此操作没有转换世界、配置账号或复制个人皮肤。'
}else{
 Write-Output '若要回退，先退出游戏并备份存档，然后在本目录运行 .\回退.ps1 -Apply'
}
