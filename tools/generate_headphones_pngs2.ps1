# Regenerate launcher PNGs from assets/headphones_logo.svg.
# Render path: rasterize the SVG paths to a point grid in Bun (even-odd), save a
# 512x512 black-on-transparent PNG, then compose launcher PNGs here with System.Drawing.
$ErrorActionPreference='Stop'
Add-Type -AssemblyName System.Drawing
$root = (Get-Location).Path
$markPath = Join-Path $root "assets/headphones_mark.png"
if (-not (Test-Path $markPath)) { throw "missing $markPath - run bun tools/render_headphones_mark.mjs first" }
$mark = [System.Drawing.Bitmap]::new($markPath)
# mark bbox in the 512 canvas: x 36.6..475.3, y 26.9..476.6
$bx=[double]36.6; $by=[double]26.9; $bw=[double]438.7; $bh=[double]449.7
$crop = $mark.Clone([System.Drawing.Rectangle]::new([int]$bx,[int]$by,[int]$bw,[int]$bh), $mark.PixelFormat)
$mark.Dispose()
Write-Host "mark crop $($crop.Width)x$($crop.Height)"

function New-Canvas($size, $bg) {
  $b = [System.Drawing.Bitmap]::new($size,$size,[System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  $g = [System.Drawing.Graphics]::FromImage($b)
  $g.Clear($bg)
  $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
  $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
  $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
  return @($b,$g)
}
function Draw-Mark($g, $size, $fillFrac) {
  $scale = [Math]::Min(($size*$fillFrac)/$bw, ($size*$fillFrac)/$bh)
  $w = [int]($bw*$scale); $h = [int]($bh*$scale)
  $x = [int](($size-$w)/2); $y = [int](($size-$h)/2)
  $g.DrawImage($crop, $x, $y, $w, $h)
}
function Save-Png($bmp, $path) {
  $dir = [System.IO.Path]::GetDirectoryName($path)
  if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Force $dir | Out-Null }
  $bmp.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
  $bmp.Dispose()
}
function Mono-Png($crop, $size, $fillFrac) {
  # black silhouette of the mark on transparent
  $bmp = [System.Drawing.Bitmap]::new($size,$size,[System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  $g = [System.Drawing.Graphics]::FromImage($bmp)
  $g.Clear([System.Drawing.Color]::FromArgb(0,0,0,0))
  $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
  $scale = [Math]::Min(($size*$fillFrac)/$bw, ($size*$fillFrac)/$bh)
  $w = [int]($bw*$scale); $h = [int]($bh*$scale)
  $x = [int](($size-$w)/2); $y = [int](($size-$h)/2)
  $g.DrawImage($crop, $x, $y, $w, $h); $g.Dispose()
  for ($yy=0; $yy -lt $size; $yy++) { for ($xx=0; $xx -lt $size; $xx++) {
    $c = $bmp.GetPixel($xx,$yy)
    if ($c.A -gt 8) { $bmp.SetPixel($xx,$yy, [System.Drawing.Color]::FromArgb($c.A,0,0,0)) }
    else { $bmp.SetPixel($xx,$yy, [System.Drawing.Color]::FromArgb(0,0,0,0)) }
  }}
  return $bmp
}

$densities = @{ "mdpi"=48; "hdpi"=72; "xhdpi"=96; "xxhdpi"=144; "xxxhdpi"=192 }
$white = [System.Drawing.Color]::White
$transparent = [System.Drawing.Color]::FromArgb(0,0,0,0)
$accents = @("blue","purple","pink","orange")

foreach ($d in $densities.Keys) {
  $s = $densities[$d]
  $dir = Join-Path $root "base/app/src/main/res/mipmap-$d"

  $pair = New-Canvas $s $white; Draw-Mark $pair[1] $s 0.82; $pair[1].Dispose(); Save-Png $pair[0] (Join-Path $dir "ic_launcher.png")
  $pair = New-Canvas $s $transparent; $pair[1].FillEllipse([System.Drawing.Brushes]::White, 0, 0, $s, $s)
  Draw-Mark $pair[1] $s 0.70; $pair[1].Dispose(); Save-Png $pair[0] (Join-Path $dir "ic_launcher_round.png")
  $pair = New-Canvas $s $transparent; Draw-Mark $pair[1] $s 0.66; $pair[1].Dispose(); Save-Png $pair[0] (Join-Path $dir "ic_launcher_foreground.png")
  Save-Png (Mono-Png $crop $s 0.66) (Join-Path $dir "ic_launcher_monochrome.png")
  $bb = [System.Drawing.Bitmap]::new($s,$s); $bg=[System.Drawing.Graphics]::FromImage($bb); $bg.Clear($white); $bg.Dispose(); Save-Png $bb (Join-Path $dir "ic_launcher_background.png")
  foreach ($a in $accents) {
    $pair = New-Canvas $s $white; Draw-Mark $pair[1] $s 0.82; $pair[1].Dispose(); Save-Png $pair[0] (Join-Path $dir "ic_launcher_$a.png")
  }
}
# assets/sunaa_logo.png: black mark centred on white at 512
$pair = New-Canvas 512 $white; Draw-Mark $pair[1] 512 0.87; $pair[1].Dispose()
$pair[0].Save((Join-Path $root "assets/sunaa_logo.png"), [System.Drawing.Imaging.ImageFormat]::Png); $pair[0].Dispose()
$crop.Dispose()
Write-Output "headphones launcher PNGs regenerated (v2)"
