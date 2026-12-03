<?php

/*
 * Writes app/src/main/assets/prep/policy.json: what the app's Prep tab needs from the website's test-levels system
 * (SpaceBook-Web-main: config/test_policy.php, config/levels.php, config/pst.php; docs/pst-levels-rules.md).
 *
 * Run it again whenever those files change:   php tools/export_prep_policy.php C:/xampp/htdocs/SpaceBook-Web-main
 *
 * For every ready test it writes the steps in policy order (name, weight, required MCQs), the MCQ-bank book keys each step draws on at each of
 * the 12 levels (Level N = the Class N books; the website's reuse rules and per-level stand-ins are applied here), the past paper of each level,
 * the vocabulary size of each level and the free levels. Nothing is invented here: every number comes from those config files.
 */

if (!function_exists('env')) { function env($k, $d = null) { return $d; } }

$web = rtrim($argv[1] ?? 'C:/xampp/htdocs/SpaceBook-Web-main', '/');
$policy = require "$web/config/test_policy.php";
$levels = require "$web/config/levels.php";
$pst = require "$web/config/pst.php";

// PST subject code => the book keys of the app's MCQ bank (assets/classtests/index.json: "cls9-bio" has the key "bio")
$pstKeys = [
    'en' => ['eng'], 'ma' => ['math'], 'gs' => ['sci', 'bio', 'chem', 'phy'], 'ss' => ['sst', 'geo', 'hist', 'civics'],
    'pe' => ['ped'], 'ps' => ['pakstudy', 'pak'], 'is' => ['isl', 'islopt'], 'hp' => ['hpe'], 'dr' => ['drawing'],
];
// the cadre's own subject codes
$cadreKeys = [
    'dr' => ['drawing'], 'tj' => ['nazira', 'quran'], 'ur' => ['urdu'], 'ar' => ['arabic'], 'it' => ['comp', 'cs'], 'ph' => ['hpe'],
    'bio' => ['bio'], 'chem' => ['chem'], 'phy' => ['phy'], 'st' => ['stat'],
];
$reuse = $levels['reuse'];
$byLevel = $reuse['pst_subjects_by_level'] ?? [];

function pstKeysAt($code, $level, $pstKeys, $byLevel) {
    $codes = [$code];
    if (isset($byLevel[$code][$level])) $codes = $byLevel[$code][$level];
    $out = [];
    foreach ($codes as $c) foreach ($pstKeys[$c] ?? [] as $k) $out[] = $k;
    return $out;
}

function keysFor($test, $code, $level, $reuse, $pstKeys, $cadreKeys, $byLevel, $levels, $testCfg) {
    $out = [];
    // the SST main subject: a pool of PST subjects and cadre codes (and per-level stand-ins)
    if ($code === 'sub') {
        $pool = $testCfg['pool']['sub'] ?? [[], []];
        if (isset($testCfg['pool_by_level']['sub'][$level])) $pool = $testCfg['pool_by_level']['sub'][$level];
        foreach ($pool[0] as $c) { foreach (pstKeysAt($c, $level, $pstKeys, $byLevel) as $k) $out[] = $k; foreach ($cadreKeys[$c] ?? [] as $k) $out[] = $k; }
        foreach ($pool[1] as $c) foreach ($cadreKeys[$c] ?? [] as $k) $out[] = $k;
        return array_values(array_unique($out));
    }
    $map = $reuse['pst_subjects'][$code] ?? 'same';
    if ($map === 'same') $map = [$code];
    if ($map !== null) foreach ($map as $c) foreach (pstKeysAt($c, $level, $pstKeys, $byLevel) as $k) $out[] = $k;
    foreach ($reuse['cadre_codes'][$code] ?? [] as $c) foreach ($cadreKeys[$c] ?? [] as $k) $out[] = $k;
    return array_values(array_unique($out));
}

$portal = [];
$tests = [];
foreach ($levels['tests'] as $key => $cfg) {
    $p = $policy[$key] ?? null;
    if (!$p) continue;
    $weights = $p['weights'];
    $names = $p['subjects'];
    // PST keeps its own detailed settings (config/pst.php): ETEA's GK 10% is split into Pakistan Studies 5 + Islamic Studies 5
    if ($key === 'pst') {
        $weights = []; $names = [];
        foreach ($pst['subjects'] as $c => $s) { $weights[$c] = $s['weight']; $names[$c] = $s['name']; }
    }
    $steps = [];
    foreach ($weights as $code => $w) {
        $keysByLevel = [];
        for ($l = 1; $l <= 12; $l++) $keysByLevel[] = keysFor($key, $code, $l, $reuse, $pstKeys, $cadreKeys, $byLevel, $levels, $cfg);
        $steps[] = [
            'code' => $code, 'name' => $names[$code] ?? $code, 'weight' => $w,
            'quota' => (int) round($w * $levels['step_base'] / 25),
            'classBound' => $code !== 'pe',
            'keys' => $keysByLevel,
        ];
    }
    $papers = [];
    foreach ($p['past_papers'] ?? [] as $l => $ids) $papers[(string) $l] = array_values($ids);
    $tests[] = [
        'key' => $cfg['portal_id'], 'webKey' => $key, 'name' => $p['name'] ?? $key, 'fullName' => $cfg['name'], 'bps' => $p['bps'] ?? 0,
        'steps' => $steps, 'papers' => $papers,
    ];
}

$out = [
    'v' => 1,
    'levels' => $levels['levels'],
    'stepBase' => $levels['step_base'],
    'freeLevels' => $pst['free_levels'],
    'freeSteps' => $pst['free_steps'],
    'vocab' => $pst['vocab']['levels'],
    'tests' => $tests,
];
$file = __DIR__ . '/../app/src/main/assets/prep/policy.json';
@mkdir(dirname($file), 0777, true);
file_put_contents($file, json_encode($out, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES));
echo "wrote $file: " . count($tests) . " tests, " . filesize($file) . " bytes\n";
