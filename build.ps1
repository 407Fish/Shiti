param([string]$Tools,[string]$Platform,[string]$Key,[string]$Output)
$ErrorActionPreference='Stop'
function Invoke-BuildTool($toolPath){
 & $toolPath @args
 if($LASTEXITCODE -ne 0){throw "$toolPath failed"}
}
$jar=Join-Path $Platform android.jar
$dir=Join-Path $PSScriptRoot ("build-"+[guid]::NewGuid())
New-Item -ItemType Directory "$dir/classes","$dir/dex" | Out-Null
Push-Location $PSScriptRoot
try{
 Invoke-BuildTool javac -encoding UTF-8 --release 8 -cp "$jar;classes.jar" -d "$dir/classes" Seed.java Lines.java Choices.java Auto.java Main.java Reader.java Bank.java FloatService.java
 Invoke-BuildTool jar cf "$dir/app.jar" -C "$dir/classes" .
 Invoke-BuildTool java -cp "$Tools/lib/d8.jar" com.android.tools.r8.D8 --min-api 26 --lib $jar --output "$dir/dex" "$dir/app.jar" classes.jar
 Invoke-BuildTool "$Tools/aapt2.exe" compile --dir res -o "$dir/res.zip"
 Invoke-BuildTool "$Tools/aapt2.exe" link -A assets -I $jar --manifest AndroidManifest.xml -o "$dir/base.apk" "$dir/res.zip"
 Invoke-BuildTool jar uf "$dir/base.apk" -C "$dir/dex" classes.dex lib
 Invoke-BuildTool "$Tools/zipalign.exe" -f 4 "$dir/base.apk" "$dir/aligned.apk"
 Invoke-BuildTool java -jar "$Tools/lib/apksigner.jar" sign --ks $Key --ks-pass env:LAN_PASS --out $Output "$dir/aligned.apk"
 Invoke-BuildTool java -jar "$Tools/lib/apksigner.jar" verify --verbose $Output
}finally{Pop-Location}

