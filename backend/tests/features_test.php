<?php
// Run:  php backend/tests/features_test.php
// Tests categories, places and AI history in memory with SQLite (no MySQL, no real Gemini call).
declare(strict_types=1);
date_default_timezone_set('UTC');
require_once __DIR__ . '/../src/App.php';

$pdo = new PDO('sqlite::memory:', null, null, [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION, PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC]);
$pdo->exec('CREATE TABLE users (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, email TEXT UNIQUE, password_hash TEXT, role TEXT, home_country TEXT, created_at TEXT, updated_at TEXT)');
$pdo->exec('CREATE TABLE auth_tokens (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER, token_hash TEXT UNIQUE, expires_at TEXT, revoked_at TEXT, created_at TEXT)');
$pdo->exec('CREATE TABLE categories (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT UNIQUE, group_type TEXT, description TEXT, created_at TEXT)');
$pdo->exec('CREATE TABLE places (id INTEGER PRIMARY KEY AUTOINCREMENT, category_id INTEGER, created_by INTEGER, name TEXT, address TEXT, area TEXT, description TEXT,
  price_level TEXT, country_or_cuisine TEXT, taste_tag TEXT, opening_hours TEXT, contact_info TEXT, created_at TEXT, updated_at TEXT)');
$pdo->exec('CREATE TABLE ai_explanations (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER, topic TEXT, question TEXT, answer TEXT, personal_note TEXT, created_at TEXT, updated_at TEXT)');
$pdo->exec("INSERT INTO categories (name, group_type, description, created_at) VALUES ('Budget Groceries','GROCERY','d','x'),('Restaurants','RESTAURANT','d','x')");

$config = ['jwt' => ['secret' => 'test-secret-test-secret-test-secret-123', 'access_ttl' => 900, 'refresh_ttl' => 604800, 'issuer' => 'i'], 'debug' => true];
$fails = 0;
$gemini = fn(string $t, string $q): string => "Fake answer for $q";
function call(string $m, string $p, array $body = [], ?string $tok = null, array $query = [], ?callable $g = null): array
{
    global $pdo, $config, $gemini;
    $h = $tok ? ['authorization' => "Bearer $tok"] : [];
    return App::handle(new Request($m, $p, $h, $body ? json_encode($body) : '', $query), $config, $pdo, $g ?? $gemini);
}
function check(string $n, bool $ok): void { global $fails; echo ($ok ? 'PASS ' : 'FAIL ') . $n . "\n"; if (!$ok) { $fails++; } }
function token(string $role, string $email): string
{
    global $pdo, $config;
    $pdo->prepare('INSERT INTO users (name,email,password_hash,role,home_country,created_at,updated_at) VALUES (?,?,?,?,?,?,?)')
        ->execute(['U', $email, 'x', $role, 'PK', 'x', 'x']);
    return Jwt::encode(['sub' => (int) $pdo->lastInsertId(), 'role' => $role, 'exp' => time() + 600], $config['jwt']['secret']);
}
$admin = token('ADMIN', 'admin@t.co'); $s1 = token('STUDENT', 's1@t.co'); $s2 = token('STUDENT', 's2@t.co');

// categories
[$s] = call('GET', '/categories');                           check('categories need login 401', $s === 401);
[$s, $b] = call('GET', '/categories', [], $s1);              check('categories 200', $s === 200 && count($b['data']['categories']) === 2 && $b['data']['categories'][0]['place_count'] === 0);

// places
$place = ['name' => 'Warung Murah', 'category_id' => 1, 'address' => 'Jl. Contoh 1', 'area' => 'Sleman', 'description' => 'Cheap rice', 'price_level' => 'BUDGET', 'country_or_cuisine' => 'Indonesia', 'taste_tag' => 'spicy'];
[$s] = call('POST', '/places', $place, $s1);                 check('student cannot create place 403', $s === 403);
[$s] = call('POST', '/places', $place);                      check('create place without token 401', $s === 401);
[$s, $b] = call('POST', '/places', ['name' => 'ab', 'category_id' => 99, 'price_level' => 'X'], $admin);
check('invalid place 422 with field errors', $s === 422 && isset($b['errors']['name'], $b['errors']['category_id'], $b['errors']['price_level'], $b['errors']['address']));
[$s, $b] = call('POST', '/places', $place, $admin);          check('admin creates place 201', $s === 201 && $b['data']['place']['category_name'] === 'Budget Groceries');
$pid = $b['data']['place']['id'];
call('POST', '/places', ['name' => 'Indian Spice Shop', 'category_id' => 2, 'price_level' => 'PREMIUM', 'country_or_cuisine' => 'India'] + $place, $admin);
[$s, $b] = call('GET', '/places', [], $s1);                  check('list sorted by name', $s === 200 && $b['data']['places'][0]['name'] === 'Indian Spice Shop' && count($b['data']['places']) === 2);
[$s, $b] = call('GET', '/places', [], $s1, ['q' => 'INDIA']); check('search q is case-insensitive', count($b['data']['places']) === 1);
[$s, $b] = call('GET', '/places', [], $s1, ['q' => 'spicy', 'price_level' => 'BUDGET']); check('filters combine with AND', count($b['data']['places']) === 1);[$s, $b] = call('GET', '/places', [], $s1, ['category_id' => '2', 'price_level' => 'BUDGET']); check('AND gives empty list', $s === 200 && count($b['data']['places']) === 0);
[$s, $b] = call('GET', '/places', [], $s1, ['q' => '%']);    check('percent sign is literal', $s === 200 && count($b['data']['places']) === 0);
[$s, $b] = call('GET', "/places/$pid", [], $s1);             check('place detail 200', $s === 200 && $b['data']['place']['opening_hours'] === null);
[$s] = call('GET', '/places/9999', [], $s1);                 check('missing place 404', $s === 404);
[$s, $b] = call('PATCH', "/places/$pid", ['price_level' => 'MODERATE'], $admin); check('admin patch 200', $s === 200 && $b['data']['place']['price_level'] === 'MODERATE' && $b['data']['place']['name'] === 'Warung Murah');
[$s] = call('PATCH', "/places/$pid", ['price_level' => 'MODERATE'], $s1);        check('student patch 403', $s === 403);
[$s] = call('PATCH', '/places/9999', ['name' => 'Something'], $admin);           check('patch missing 404', $s === 404);
[$s] = call('PATCH', "/places/$pid", ['name' => 'x'], $admin);                   check('patch invalid 422', $s === 422);
[$s] = call('DELETE', "/places/$pid", [], $s1);              check('student delete 403', $s === 403);
[$s] = call('DELETE', "/places/$pid", [], $admin);           check('admin delete 200', $s === 200);
[$s] = call('DELETE', "/places/$pid", [], $admin);           check('delete twice 404', $s === 404);

// AI
[$s] = call('POST', '/ai/ask', ['question' => 'Hi'], $admin); check('admin cannot use AI 403', $s === 403);
[$s, $b] = call('POST', '/ai/ask', ['question' => '   '], $s1); check('empty question 422', $s === 422 && isset($b['errors']['question']));
[$s] = call('POST', '/ai/ask', ['question' => str_repeat('a', 501)], $s1); check('501 chars 422', $s === 422);
[$s] = call('POST', '/ai/ask', ['question' => 'Hi', 'topic' => 'MATH'], $s1); check('bad topic 422', $s === 422);
[$s, $b] = call('POST', '/ai/ask', ['question' => ' How to say thanks? '], $s1); check('ask 201 saved, default topic', $s === 201 && $b['data']['entry']['topic'] === 'TRANSLATION' && $b['data']['entry']['question'] === 'How to say thanks?');
$eid = $b['data']['entry']['id'];
call('POST', '/ai/ask', ['question' => 'What is salim?', 'topic' => 'CULTURE'], $s1);
$bad = fn() => throw new ApiException(504, 'The AI service took too long to answer. Please try again.');
[$s] = call('POST', '/ai/ask', ['question' => 'Timeout?'], $s1, [], $bad); check('Gemini timeout 504 and nothing saved', $s === 504 && (int) $pdo->query('SELECT COUNT(*) FROM ai_explanations')->fetchColumn() === 2);
[$s, $b] = call('GET', '/ai/history', [], $s1);              check('history newest first', $s === 200 && count($b['data']['entries']) === 2 && $b['data']['entries'][0]['question'] === 'What is salim?');
call('POST', '/ai/ask', ['question' => 'Other student secret'], $s2);
[$s, $b] = call('GET', '/ai/history', [], $s2);              check('student sees only own entries', count($b['data']['entries']) === 1);
[$s, $b] = call('GET', '/ai/history', [], $s1, ['q' => 'SALIM']); check('history search', count($b['data']['entries']) === 1);
[$s, $b] = call('GET', '/ai/history', [], $s1, ['topic' => 'CULTURE', 'q' => 'thanks']); check('history topic AND q', count($b['data']['entries']) === 0);
[$s, $b] = call('GET', "/ai/history/$eid", [], $s2);         check('other student entry 404', $s === 404);
[$s] = call('PATCH', "/ai/history/$eid", ['personal_note' => 'x'], $s2); check('other student patch 404', $s === 404);
[$s] = call('DELETE', "/ai/history/$eid", [], $s2);          check('other student delete 404', $s === 404);
[$s] = call('PATCH', "/ai/history/$eid", ['question' => 'hack'], $s1);   check('cannot change question 422', $s === 422);
[$s] = call('PATCH', "/ai/history/$eid", ['personal_note' => str_repeat('n', 501)], $s1); check('note too long 422', $s === 422);
[$s, $b] = call('PATCH', "/ai/history/$eid", ['personal_note' => 'Use with lecturer'], $s1); check('edit note 200', $s === 200 && $b['data']['entry']['personal_note'] === 'Use with lecturer');
[$s, $b] = call('GET', '/ai/history', [], $s1, ['q' => 'lecturer']); check('search matches note', count($b['data']['entries']) === 1);
[$s] = call('DELETE', "/ai/history/$eid", [], $s1);          check('delete own 200', $s === 200);
[$s] = call('GET', "/ai/history/$eid", [], $s1);             check('deleted entry 404', $s === 404);
[$s] = call('GET', '/ai/history', [], $admin);               check('admin history 403', $s === 403);

echo $fails === 0 ? "\nAll tests passed\n" : "\n$fails test(s) FAILED\n";
exit($fails === 0 ? 0 : 1);
