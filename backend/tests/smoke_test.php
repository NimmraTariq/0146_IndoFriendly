<?php
// Run:  php backend/tests/smoke_test.php
// Tests the auth flow in memory with SQLite, so no MySQL server is needed.
declare(strict_types=1);
date_default_timezone_set('UTC');
require_once __DIR__ . '/../src/App.php';

$pdo = new PDO('sqlite::memory:', null, null, [
    PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
    PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
]);
$pdo->exec('CREATE TABLE users (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, email TEXT NOT NULL UNIQUE,
  password_hash TEXT NOT NULL, role TEXT NOT NULL DEFAULT "STUDENT", home_country TEXT, created_at TEXT NOT NULL, updated_at TEXT NOT NULL)');
$pdo->exec('CREATE TABLE auth_tokens (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL, token_hash TEXT NOT NULL UNIQUE,
  expires_at TEXT NOT NULL, revoked_at TEXT, created_at TEXT NOT NULL)');

$config = ['jwt' => ['secret' => 'test-secret-test-secret-test-secret-123', 'access_ttl' => 900,
    'refresh_ttl' => 604800, 'issuer' => 'indofriendly'], 'debug' => true];

$fails = 0;
function call(string $method, string $path, array $body = [], ?string $token = null): array
{
    global $pdo, $config;
    $headers = $token ? ['authorization' => "Bearer $token"] : [];
    return App::handle(new Request($method, $path, $headers, $body ? json_encode($body) : ''), $config, $pdo);
}
function check(string $name, bool $ok): void
{
    global $fails;
    echo ($ok ? 'PASS ' : 'FAIL ') . $name . "\n";
    if (!$ok) { $fails++; }
}

$good = ['name' => 'Aisha Khan', 'email' => 'Aisha@Example.com', 'home_country' => 'Pakistan', 'password' => 'Secret123'];

[$s] = call('GET', '/health');                                           check('health 200', $s === 200);
[$s] = call('GET', '/nope');                                             check('unknown path 404', $s === 404);
[$s] = call('GET', '/auth/login');                                       check('wrong method 405', $s === 405);
[$s, $b] = call('POST', '/auth/register', $good);                        check('register 201', $s === 201 && $b['data']['user']['role'] === 'STUDENT');
check('register does not return password', !str_contains(json_encode($b), 'password'));
[$s] = call('POST', '/auth/register', $good);                            check('duplicate email 409', $s === 409);
[$s, $b] = call('POST', '/auth/register', ['name' => 'A', 'email' => 'x', 'home_country' => '', 'password' => 'abc'] );
check('invalid fields 422', $s === 422 && isset($b['errors']['name'], $b['errors']['email'], $b['errors']['home_country'], $b['errors']['password']));
[$s] = call('POST', '/auth/register', ['email' => 'b@example.com', 'role' => 'ADMIN'] + $good);
check('register with role rejected 422', $s === 422);
[$s, $b] = call('POST', '/auth/register', ['email' => 'c@example.com', 'password' => 'allletters'] + $good);
check('password without digit 422', $s === 422 && isset($b['errors']['password']));

[$s, $b] = call('POST', '/auth/login', ['email' => 'aisha@example.com', 'password' => 'Wrong123']);
check('wrong password 401', $s === 401 && $b['message'] === 'Invalid email or password');
[$s, $b2] = call('POST', '/auth/login', ['email' => 'nobody@example.com', 'password' => 'Wrong123']);
check('unknown email gives same message', $s === 401 && $b2['message'] === $b['message']);
[$s, $b] = call('POST', '/auth/login', ['email' => 'AISHA@example.com', 'password' => 'Secret123']);
check('login 200 with tokens', $s === 200 && !empty($b['data']['access_token']) && strlen($b['data']['refresh_token']) === 64);
$access = $b['data']['access_token']; $refresh = $b['data']['refresh_token'];
check('refresh token stored only as hash', (int) $pdo->query("SELECT COUNT(*) FROM auth_tokens WHERE token_hash = '$refresh'")->fetchColumn() === 0
    && (int) $pdo->query("SELECT COUNT(*) FROM auth_tokens WHERE token_hash = '" . hash('sha256', $refresh) . "'")->fetchColumn() === 1);

[$s, $b] = call('GET', '/me');                                           check('/me without token 401', $s === 401);
[$s, $b] = call('GET', '/me', [], $access . 'x');                        check('/me tampered token 401', $s === 401);
[$s, $b] = call('GET', '/me', [], $access);                              check('/me 200', $s === 200 && $b['data']['user']['email'] === 'aisha@example.com');
$expired = Jwt::encode(['sub' => 1, 'role' => 'STUDENT', 'exp' => time() - 5], $config['jwt']['secret']);
[$s] = call('GET', '/me', [], $expired);                                 check('/me expired token 401', $s === 401);

[$s, $b] = call('POST', '/auth/refresh', ['refresh_token' => $refresh]);
check('refresh 200 with a new pair', $s === 200 && $b['data']['refresh_token'] !== $refresh);
$refresh2 = $b['data']['refresh_token'];
[$s] = call('POST', '/auth/refresh', ['refresh_token' => $refresh]);    check('old refresh token rejected (rotation)', $s === 401);
[$s] = call('POST', '/auth/refresh', ['refresh_token' => 'garbage']);   check('garbage refresh token 401', $s === 401);
[$s] = call('POST', '/auth/logout', ['refresh_token' => $refresh2]);    check('logout 200', $s === 200);
[$s] = call('POST', '/auth/refresh', ['refresh_token' => $refresh2]);   check('refresh after logout 401', $s === 401);
[$s] = call('POST', '/auth/logout', ['refresh_token' => $refresh2]);    check('logout twice still 200', $s === 200);
[$s] = call('POST', '/auth/logout', []);                                 check('logout without token 422', $s === 422);

echo $fails === 0 ? "\nAll tests passed\n" : "\n$fails test(s) FAILED\n";
exit($fails === 0 ? 0 : 1);
