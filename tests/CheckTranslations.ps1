param([string]$Resources = "$PSScriptRoot/../res")
$ErrorActionPreference = 'Stop'

function Read-Strings([string]$path, [bool]$source) {
    $doc = [System.Xml.XmlDocument]::new()
    $doc.XmlResolver = $null
    $reader = [System.Xml.XmlReader]::Create((Resolve-Path -LiteralPath $path).Path)
    try { $doc.Load($reader) } finally { $reader.Dispose() }
    if ($doc.DocumentElement.LocalName -cne 'resources') { throw "Expected resources in $path" }
    $entries = [hashtable]::new([StringComparer]::Ordinal)
    foreach ($node in $doc.SelectNodes('/resources/*')) {
        $key = $node.GetAttribute('name')
        if ($node.LocalName -cne 'string' -or !$key -or $entries.ContainsKey($key)) {
            throw "Unexpected or duplicate resource '$key' in $path"
        }
        if ($node.GetAttribute('translatable') -eq 'false') {
            if (!$source) { throw "Unexpected non-translatable resource '$key' in $path" }
            continue
        }
        $value = $node.InnerText
        if ([string]::IsNullOrWhiteSpace($value)) { throw "Empty '$key' in $path" }
        if ($key -ceq 'restore_volume') {
            if (!$value.Contains('65')) { throw "Missing 65 in '$key' in $path" }
        } elseif (($value -creplace '%[1-9][0-9]*\$[sd]', '').Contains('%')) {
            throw "Invalid placeholder in '$key' in $path"
        }
        $entries.Add($key,$value)
    }
    return $entries
}

function Get-Arguments([string]$value) {
    return (@([regex]::Matches($value, '%[1-9][0-9]*\$[sd]') | ForEach-Object Value | Sort-Object) -join ',')
}

$english = Read-Strings "$Resources/values/strings.xml" $true
if ($english.speech_language -cne 'en') { throw 'Expected English source speech language' }
$prompt = $english.prompt_request.Replace('%1$s','android.permission.WRITE_SECURE_SETTINGS').Replace('%2$s','org.accessible.bounceback') + ' ' + $english.prompt_steps
if (!(Get-Content "$PSScriptRoot/../GUIDE.md" -Raw).Contains("> $prompt")) {
    throw 'Update the English setup prompt in GUIDE.md to match strings.xml'
}

$count = 0
foreach ($dir in Get-ChildItem -LiteralPath $Resources -Directory -Filter 'values-*') {
    $path = Join-Path $dir.FullName 'strings.xml'
    if (!(Test-Path -LiteralPath $path)) { continue }
    $code = $dir.Name.Substring(7)
    if ($code -cmatch '^[a-z]{2,3}(-r([A-Z]{2}|[0-9]{3}))?$') {
        $tag = $code -creplace '-r','-'
    } elseif ($code -cmatch '^b\+[a-z]{2,3}(\+[A-Za-z0-9]+)*$') {
        $tag = $code.Substring(2).Replace('+','-')
    } else { throw "Unexpected language directory $dir" }
    $local = Read-Strings $path $false
    if ($local.speech_language -cne $tag) { throw "Set speech_language to $tag in $path" }
    foreach ($key in $local.Keys) {
        if (!$english.ContainsKey($key)) { throw "Unexpected '$key' in $path" }
    }
    foreach ($key in $english.Keys) {
        if (!$local.ContainsKey($key)) { throw "Missing '$key' in $path" }
        if ((Get-Arguments $english[$key]) -cne (Get-Arguments $local[$key])) {
            throw "Changed placeholders in '$key' in $path"
        }
    }
    $count++
}
Write-Output "PASS $($english.Count) English strings for translation, $count additional languages and English guide prompt"
