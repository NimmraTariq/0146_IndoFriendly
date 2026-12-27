<?php
// Usage:  php database/seed_admin.php admin@example.com "YourPassword1" "Admin Name"
// Creates the ADMIN account (FR-007). There is no admin registration in the app.
declare(strict_types=1);
date_default_timezone_set('UTC');
require_once __DIR__ . '/../src/Database.php';

[, $email, $password] = $argv + [null, null, null];
$name = $argv[3] ?? 'Administrator';
if (!$email || !$password || strlen($password) < 8) {
    fwrite(STDERR, "Usage: php database/seed_admin.php <email> <password (8+ chars)> [name]\n");
    exit(1);
}
$config = require getenv('INDOFRIENDLY_CONFIG') ?: __DIR__ . '/../config/config.php';
$pdo = Database::connect($config['db']);
$now = gmdate('Y-m-d H:i:s');
$stmt = $pdo->prepare('SELECT id FROM users WHERE email = ?');
$stmt->execute([strtolower($email)]);
if ($stmt->fetch()) {
    fwrite(STDERR, "An account with this email already exists.\n");
    exit(1);
}
$pdo->prepare('INSERT INTO users (name, email, password_hash, role, home_country, created_at, updated_at)
               VALUES (?, ?, ?, ?, NULL, ?, ?)')
    ->execute([$name, strtolower($email), password_hash($password, PASSWORD_BCRYPT), 'ADMIN', $now, $now]);
echo "Admin created: $email\n";
