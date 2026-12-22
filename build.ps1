param(
    [ValidateSet('App','Trial','Live','Audio','RecoveryPreview','RecoveryCheck')]
    [string]$Target = 'App',
    [switch]$SeparateTrial,
    [switch]$UnsignedRelease,
    [string]$AndroidSdk,
    [string]$Jdk
)
$ErrorActionPreference='Stop'
$PSNativeCommandUseErrorActionPreference=$true
Set-Location $PSScriptRoot
& "$PSScriptRoot/tests/CheckTranslations.ps1"
if($UnsignedRelease -and $Target -ne 'App'){throw 'Only the app can be prepared for release signing.'}
$sdk="$PSScriptRoot/work/reader-sdk"
if($AndroidSdk){
    $tools="$AndroidSdk/build-tools/36.0.0"
    $platform="$AndroidSdk/platforms/android-36/android.jar"
}else{
    $tools="$sdk/android-16"
    $platform="$sdk/android-36/android.jar"
}
$java=if($Jdk){"$Jdk/bin"}else{(Get-Item "$sdk/jdk-21*/bin").FullName}
foreach($file in "$java/javac.exe","$tools/aapt2.exe",$platform){
    if(!(Test-Path -LiteralPath $file)){throw "Missing $file. See Development build in CONTRIBUTING.md."}
}
$work=New-Item -ItemType Directory -Force -Path "$PSScriptRoot/work"
if($work.Attributes -band [IO.FileAttributes]::ReparsePoint){throw 'Expected a local work directory'}
$out=New-Item -ItemType Directory -Path "$work/build-$([guid]::NewGuid().ToString('N'))"
try {
$key="$sdk/local-preview.p12"
if(!$UnsignedRelease -and !(Test-Path $key)){
    New-Item -ItemType Directory -Force -Path $sdk | Out-Null
    & "$java/keytool.exe" -genkeypair -keystore $key -storepass android -keypass android -alias preview -keyalg RSA -keysize 3072 -validity 3650 -dname 'CN=Local Reader Preview'
}

# Every target runs the same standalone regression suite with assertions enabled.
$checks = 'VolumeChecks','Checks','MotionChecks','AssignmentChecks','ShortcutChecks','SpeechLanguageChecks'
$checkFiles = @('tests/TestReaders.java') + @($checks | ForEach-Object { "tests/$_.java" })
& "$java/javac.exe" -encoding UTF-8 --release 11 -d "$out/checks" src/LaunchVolume.java src/Readers.java src/Gestures.java src/Assignments.java src/ShortcutChange.java src/SpeechLanguage.java @checkFiles
foreach ($check in $checks) {
    & "$java/java.exe" -ea -cp "$out/checks" "org.accessible.bounceback.$check"
}

$package = 'org.accessible.bounceback'
$manifest = 'AndroidManifest.xml'
$resources = @()
$sources = @()
if ($Target -in 'App','Trial','RecoveryPreview') {
    $options = @()
    if ($Target -eq 'Trial') { $options += '--pseudo-localize' }
    & "$tools/aapt2.exe" compile @options --dir res -o "$out/res.zip"
    $resources += "$out/res.zip"
    $sources += (Get-ChildItem src -Filter *.java).FullName
    $sources += "$out/generated/org/accessible/bounceback/R.java"
}

switch ($Target) {
    'RecoveryCheck' {
        $manifest = 'tests/recovery-check.xml'
        $sources = 'src/Readers.java','src/ServiceCatalog.java','tests/Live.java','tests/RecoveryCheck.java','tests/Unavailable.java'
        & "$tools/aapt2.exe" compile --dir tests/recovery-res -o "$out/recovery.zip"
        $resources += "$out/recovery.zip"
        $apk = "$PSScriptRoot/work/recovery-check.apk"
    }
    'RecoveryPreview' {
        $manifest = 'tests/recovery-preview.xml'
        $sources += 'tests/RecoveryPreview.java'
        $apk = "$PSScriptRoot/work/recovery-preview.apk"
    }
    'App' {
        New-Item -ItemType Directory -Force -Path ./outputs | Out-Null
        $version = ([xml](Get-Content -Raw $manifest)).manifest.versionName
        if (!$version) { throw 'Missing app version' }
        $apk = "$PSScriptRoot/outputs/BounceBack-$version.apk"
    }
    'Trial' {
        # Use a distinct application ID and strip all device-setting permissions.
        [xml]$doc = Get-Content -Raw $manifest
        $root = $doc.DocumentElement
        $android = 'http://schemas.android.com/apk/res/android'
        # Keep an interactive preview intact while running fresh-install checks.
        $trialId = if ($SeparateTrial) { "$package.checks.uitest" } else { "$package.uitest" }
        $root.SetAttribute('package', $trialId)
        foreach ($permission in @($root.SelectNodes('uses-permission'))) {
            [void]$root.RemoveChild($permission)
        }
        $app = $root.SelectSingleNode('application')
        [void]$app.SetAttribute('label',$android,'Isolated gesture check')
        foreach ($node in $app.SelectNodes('activity|receiver|service')) {
            $name = $node.GetAttribute('name',$android)
            if ($name.StartsWith('.')) { [void]$node.SetAttribute('name',$android,"$package$name") }
        }
        foreach ($name in 'VoicePreview','Large','RecoveryPreview') {
            $node = $app.AppendChild($doc.CreateElement('activity'))
            [void]$node.SetAttribute('name',$android,"$package.$name")
            [void]$node.SetAttribute('exported',$android,'false')
            if ($name -eq 'VoicePreview') { [void]$node.SetAttribute('launchMode',$android,'singleTask') }
            $sources += "tests/$name.java"
        }
        foreach ($name in 'Trial','VoiceTrial','LaunchTrial','ProfileTrial','HandoffTrial','IconTrial') {
            $node = $root.AppendChild($doc.CreateElement('instrumentation'))
            [void]$node.SetAttribute('name',$android,"$package.$name")
            [void]$node.SetAttribute('targetPackage',$android,$trialId)
            $sources += "tests/$name.java"
        }
        $manifest = "$out/test.xml"
        $doc.Save($manifest)
        $apk = if ($SeparateTrial) { "$PSScriptRoot/work/gesture-checks.apk" } else { "$PSScriptRoot/work/gesture-test.apk" }
    }
    'Live' {
        $manifest = 'tests/manifest.xml'
        $sources = 'src/Readers.java','src/ServiceCatalog.java','tests/Live.java'
        $apk = "$PSScriptRoot/work/live-test.apk"
    }
    'Audio' {
        $manifest = 'tests/audio-manifest.xml'
        $sources = @('tests/AudioProbe.java')
        $apk = "$PSScriptRoot/work/audio-test.apk"
    }
}
if($Target -in 'Trial','Live','RecoveryCheck'){ $sources += 'tests/TestReaders.java' }
& "$tools/aapt2.exe" link @resources --java "$out/generated" -I $platform --manifest $manifest --custom-package $package -o "$out/base.apk"
& "$java/javac.exe" -encoding UTF-8 --release 11 -classpath $platform -d "$out/classes" @sources
$classes=@(Get-ChildItem "$out/classes" -Filter *.class -Recurse | ForEach-Object FullName)
& "$java/java.exe" -cp "$tools/lib/d8.jar" com.android.tools.r8.D8 --lib $platform --min-api 30 --output $out.FullName @classes
& "$java/jar.exe" uf "$out/base.apk" -C $out.FullName classes.dex
& "$tools/zipalign.exe" -f 4 "$out/base.apk" "$out/aligned.apk"
if($UnsignedRelease){
    $unsigned="$PSScriptRoot/outputs/BounceBack-$version-unsigned.apk"
    Copy-Item -LiteralPath "$out/aligned.apk" -Destination $unsigned
    & "$tools/aapt2.exe" dump permissions $unsigned
    Get-FileHash $unsigned
    return
}
& "$java/java.exe" -jar "$tools/lib/apksigner.jar" sign --ks $key --ks-pass pass:android --out $apk "$out/aligned.apk"
& "$java/java.exe" -jar "$tools/lib/apksigner.jar" verify --verbose $apk
& "$tools/aapt2.exe" dump permissions $apk
Get-FileHash $apk | Select-Object -ExpandProperty Hash
} finally {
    # Remove only the unique scratch directory created by this invocation.
    $scratch=Get-Item -LiteralPath $out.FullName
    if($scratch.Parent.FullName -eq $work.FullName -and $scratch.Name -match '^build-[0-9a-f]{32}$' -and
        !($scratch.Attributes -band [IO.FileAttributes]::ReparsePoint)){
        Remove-Item -LiteralPath $scratch.FullName -Recurse -Force
    }
}
