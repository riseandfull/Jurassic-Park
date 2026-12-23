# 仅处理此整合包升级清单中的普通文件。默认预览，支持中断后按哈希继续。
[CmdletBinding()]
param([ValidateSet('Preview','Install','Rollback')][string]$Mode='Preview',[string]$Stage='')
$ErrorActionPreference='Stop'
$stamp=[DateTime]::Now.ToString('yyyyMMdd-HHmmss-fff')
$kit=[IO.Path]::GetFullPath($PSScriptRoot)
$docs=Split-Path -LiteralPath $kit
$base=Split-Path -LiteralPath $docs
$game=[IO.Path]::GetFullPath((Join-Path $base '.minecraft\versions\Jurassic-1.16.5'))
$entry=Get-Content -LiteralPath (Join-Path $kit '变更清单.json') -Encoding UTF8 -Raw|ConvertFrom-Json
$plan=$entry.计划
if($game -ne $plan.实例 -or (Split-Path -Leaf $base) -ne 'Jurassic-1.16.5' -or (Split-Path -Leaf $docs) -ne '升级记录'){throw '实例位置不符，请在正确实例的升级记录中使用。'}
if($plan.用途 -notin '封存','演练'){throw '不接受未封存的清单。'}
function Get-ScopedFile([string]$Root,[string]$Rel){
 if([string]::IsNullOrWhiteSpace($Rel) -or $Rel -match '[\\:*?"<>|]' -or $Rel -match '(^|/)\.{1,2}(/|$)' -or [IO.Path]::IsPathRooted($Rel)){throw "非法相对文件 $Rel"}
 $anchor=[IO.Path]::GetFullPath($Root).TrimEnd('\')
 $target=[IO.Path]::GetFullPath((Join-Path $anchor $Rel))
 if(!$target.StartsWith($anchor+'\',[StringComparison]::OrdinalIgnoreCase)){throw "越出目录 $Rel"}
 $part=$target
 while($part.Length -ge $anchor.Length){
  if(Test-Path -LiteralPath $part){
   if(((Get-Item -LiteralPath $part -Force).Attributes -band [IO.FileAttributes]::ReparsePoint) -ne 0){throw "发现链接，已停止 $part"}
  }
  $part=[IO.Path]::GetDirectoryName($part)
 }
 return $target
}
function Get-FileStamp([string]$File){
 if(!(Test-Path -LiteralPath $File)){return ''}
 if(!(Test-Path -LiteralPath $File -PathType Leaf)){throw "目标必须是文件 $File"}
 return (Get-FileHash -LiteralPath $File -Algorithm SHA256).Hash.ToLowerInvariant()
}
function New-CheckedFolder([string]$Path){
 [void][IO.Directory]::CreateDirectory($Path)
}
function Copy-CheckedFile([string]$From,[string]$To,[string]$Hash){
 if((Get-FileStamp $From) -ne $Hash){throw "源文件已变化 $From"}
 New-CheckedFolder ([IO.Path]::GetDirectoryName($To))
 $temporary=$To+'.part-'+$stamp
 if(Test-Path -LiteralPath $temporary){throw '暂存冲突'}
 Copy-Item -LiteralPath $From -Destination $temporary
 if((Get-FileStamp $temporary) -ne $Hash){throw "临时文件校验失败 $temporary"}
 if(Test-Path -LiteralPath $To){throw "目标已被写入 $To"}
 Move-Item -LiteralPath $temporary -Destination $To
 if((Get-FileStamp $To) -ne $Hash){throw "校验失败 $To"}
}
$info=$entry.备份
$archive=Get-ScopedFile $docs $info.名称
if((Get-FileStamp $archive) -ne $info.SHA256){throw '0.6.0 回退包缺失或发生变化。'}
$dryrun=($Mode -eq 'Preview')
$install=($Mode -eq 'Install' -or ($dryrun -and $Stage))
if(!$dryrun){
 $running=Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='javaw.exe'"|Where-Object {
  ($_.CommandLine -match [regex]::Escape($game)) -or ($_.CommandLine -match 'Jurassic-1\.16\.5' -and $_.CommandLine -notmatch '--gameDir\s+"?[^"]*?\\rig7(\s|"|$)')}
 if($running){throw '请先正常退出本实例。'}
}
$history=Join-Path $kit ('保留原件\'+$Mode+'-'+$stamp)
if($install){
 if(!$Stage){throw '缺少封存目录'}
 $Stage=(Resolve-Path -LiteralPath $Stage).Path
 $inputDir=Get-ScopedFile $Stage '文件'
 $record=Get-Content -LiteralPath (Get-ScopedFile $Stage '清单.json') -Encoding UTF8 -Raw|ConvertFrom-Json
 if($record.实例 -ne $game -or $record.用途 -ne $plan.用途){throw '暂存与交付目录不匹配'}
 foreach($item in $plan.保留.PSObject.Properties){
  if((Get-FileStamp (Get-ScopedFile $game $item.Name)) -ne [string]$item.Value){throw "基线变动 $($item.Name)"}
 }
}else{
 $inputDir=Join-Path $kit '回退暂存'
 if(!$dryrun){
  Add-Type -AssemblyName System.IO.Compression.FileSystem
  $zip=[IO.Compression.ZipFile]::OpenRead($archive)
  try{
   foreach($item in $plan.变更.PSObject.Properties){
    if(!$item.Value.原始){continue}
    $to=Get-ScopedFile $inputDir $item.Name
    if((Get-FileStamp $to) -eq $item.Value.原始){continue}
    New-CheckedFolder ([IO.Path]::GetDirectoryName($to))
    $source=$zip.GetEntry('游戏/'+$item.Name)
    if(!$source){throw "缺失 $($item.Name)"}
    [IO.Compression.ZipFileExtensions]::ExtractToFile($source,$to,$true)
   }
  }finally{$zip.Dispose()}
 }
}
$ops=@()
$left=@()
foreach($item in $plan.变更.PSObject.Properties){
 $name=$item.Name
 if($name -notmatch '^(mods/[^/]+\.jar|shaderpacks/[^/]+\.zip|resourcepacks/Jurassic-Fixes-1\.16\.5\.zip|config/[^:]+|journeymap/config/6\.0/journeymap\.\w+\.config|options(shaders|of)?\.txt|modules\.cfg|CustomSkinLoader/(CustomSkinLoader\.json|Core/CustomSkinLoader-Common\.jar))$'){throw "不是允许的游戏文件 $name"}
 $path=Get-ScopedFile $game $name
 $have=Get-FileStamp $path
 $old=[string]$item.Value.原始
 $new=[string]$item.Value.新版
 $auto=[bool]$item.Value.启动时生成
 if($install -and $auto){continue}
 if($install){$target=$new;$previous=$old}else{$target=$old;$previous=$new}
 if($have -eq $target){continue}
 $asset=$name -match '^(mods|resourcepacks|shaderpacks)/'
 if($have -and $have -ne $previous){
  if($asset -or $install){throw "发现其他版本，已停止 $name"}
  # 启动后 Forge 会重写配置。回退时完整保留每个被替换的当前文件。
  $left+=$name
 }
 if($target){
  $from=Get-ScopedFile $inputDir $name
  if(($install -or !$dryrun) -and (Get-FileStamp $from) -ne $target){throw "源数据校验失败 $name"}
 }else{$from=''}
 $ops+=[pscustomobject]@{Rel=$name;To=$path;From=$from;Was=$have;Want=$target;Save=(Get-ScopedFile $history $name)}
}
Write-Output ("本次共处理 "+$ops.Count+" 个文件。修改过的配置 "+$left.Count+" 个，替换时保留现场。")
if($dryrun){Write-Output '预览结束，未替换游戏文件。';return}
foreach($op in $ops){
 if((Get-FileStamp $op.To) -ne $op.Was){throw "文件已发生变化 $($op.Rel)"}
 if($op.Was){
  New-CheckedFolder ([IO.Path]::GetDirectoryName($op.Save))
  if(Test-Path -LiteralPath $op.Save){throw '备份重名'}
  Move-Item -LiteralPath $op.To -Destination $op.Save
  if((Get-FileStamp $op.Save) -ne $op.Was){throw "移动后的校验失败 $($op.Rel)"}
 }
 if($op.Want){Copy-CheckedFile $op.From $op.To $op.Want}
}
foreach($item in $plan.变更.PSObject.Properties){
 if($install -and $item.Value.启动时生成){continue}
 $expect=if($install){[string]$item.Value.新版}else{[string]$item.Value.原始}
 if((Get-FileStamp (Get-ScopedFile $game $item.Name)) -ne $expect){throw "最终哈希不符 $($item.Name)"}
}
if($install){
 foreach($item in $plan.游戏文件.PSObject.Properties){
  if((Get-FileStamp (Get-ScopedFile $game $item.Name)) -ne $item.Value){throw "交付校验异常 $($item.Name)"}
 }
}
Write-Output ("逐项校验通过。运行目录 "+$game)
if($ops.Count){Write-Output ("保留原件 "+$history)}

