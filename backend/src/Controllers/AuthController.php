<?php
declare(strict_types=1);

class AuthController
{
    // ---------- POST /auth/register (FR-001, FR-007) ----------
    public function register(Request $req, array $ctx): array
    {
        $in = $req->json();
        $errors = [];

        if (array_key_exists('role', $in)) {
            $errors['role'] = 'The role cannot be set';
        }
        $name    = trim((string) ($in['name'] ?? ''));
        $email   = strtolower(trim((string) ($in['email'] ?? '')));
        $country = trim((string) ($in['home_country'] ?? ''));
        $pass    = (string) ($in['password'] ?? '');

        if (mb_strlen($name) < 2 || mb_strlen($name) > 100) {
            $errors['name'] = 'Name must be 2 to 100 characters';
        }
        if (!filter_var($email, FILTER_VALIDATE_EMAIL) || strlen($email) > 191) {
            $errors['email'] = 'Enter a valid email address';
        }
        if (mb_strlen($country) < 2 || mb_strlen($country) > 80) {
            $errors['home_country'] = 'Home country must be 2 to 80 characters';
        }
        if (strlen($pass) < 8 || strlen($pass) > 72
            || !preg_match('/[A-Za-z]/', $pass) || !preg_match('/\d/', $pass)) {
            $errors['password'] = 'Password must be 8 to 72 characters with at least one letter and one digit';
        }
        if ($errors) {
            throw new ApiException(422, 'Validation failed', $errors);
        }

        $pdo = $ctx['pdo'];
        $exists = $pdo->prepare('SELECT id FROM users WHERE email = ?');
        $exists->execute([$email]);
        if ($exists->fetch()) {
            throw new ApiException(409, 'This email is already registered');
        }

        $now = gmdate('Y-m-d H:i:s');
        try {
            $ins = $pdo->prepare(
                'INSERT INTO users (name, email, password_hash, role, home_country, created_at, updated_at)
                 VALUES (?, ?, ?, ?, ?, ?, ?)'
            );
            $ins->execute([$name, $email, password_hash($pass, PASSWORD_BCRYPT), 'STUDENT', $country, $now, $now]);
        } catch (PDOException $e) {
            if ($e->getCode() === '23000') { // two requests registered the same email at once
                throw new ApiException(409, 'This email is already registered');
            }
            throw $e;
        }
        $id = (int) $pdo->lastInsertId();
        return [201, 'Registration successful', ['user' => self::publicUser(
            ['id' => $id, 'name' => $name, 'email' => $email, 'role' => 'STUDENT', 'home_country' => $country]
        )]];
    }

    // ---------- POST /auth/login (FR-002) ----------
    public function login(Request $req, array $ctx): array
    {
        $in    = $req->json();
        $email = strtolower(trim((string) ($in['email'] ?? '')));
        $pass  = (string) ($in['password'] ?? '');
        if ($email === '' || $pass === '') {
            $errors = [];
            if ($email === '') {
                $errors['email'] = 'Email is required';
            }
            if ($pass === '') {
                $errors['password'] = 'Password is required';
            }
            throw new ApiException(422, 'Validation failed', $errors);
        }

        $stmt = $ctx['pdo']->prepare('SELECT * FROM users WHERE email = ?');
        $stmt->execute([$email]);
        $user = $stmt->fetch();

        // Same work and same message for unknown email and wrong password.
        $hash = $user['password_hash'] ?? '$2y$10$abcdefghijklmnopqrstuuK7bM5oVQJ0nYQmQp8wP3sF0v1o0hCkK';
        if (!password_verify($pass, $hash) || !$user) {
            throw new ApiException(401, 'Invalid email or password');
        }
        return [200, 'Login successful', $this->issueTokens($ctx, $user)];
    }

    // ---------- POST /auth/refresh (FR-003) ----------
    public function refresh(Request $req, array $ctx): array
    {
        $token = (string) ($req->json()['refresh_token'] ?? '');
        if ($token === '') {
            throw new ApiException(422, 'Validation failed', ['refresh_token' => 'Refresh token is required']);
        }
        $pdo  = $ctx['pdo'];
        $now  = gmdate('Y-m-d H:i:s');
        $hash = hash('sha256', $token);

        $stmt = $pdo->prepare(
            'SELECT t.id AS token_id, u.* FROM auth_tokens t JOIN users u ON u.id = t.user_id
             WHERE t.token_hash = ? AND t.revoked_at IS NULL AND t.expires_at > ?'
        );
        $stmt->execute([$hash, $now]);
        $row = $stmt->fetch();
        if (!$row) {
            throw new ApiException(401, 'Invalid or expired refresh token');
        }

        // Rotation: revoke the presented token; the WHERE clause makes it single-use.
        $rev = $pdo->prepare('UPDATE auth_tokens SET revoked_at = ? WHERE id = ? AND revoked_at IS NULL');
        $rev->execute([$now, $row['token_id']]);
        if ($rev->rowCount() !== 1) {
            throw new ApiException(401, 'Invalid or expired refresh token');
        }
        return [200, 'Token refreshed', $this->issueTokens($ctx, $row)];
    }

    // ---------- POST /auth/logout (FR-006) ----------
    public function logout(Request $req, array $ctx): array
    {
        $token = (string) ($req->json()['refresh_token'] ?? '');
        if ($token === '') {
            throw new ApiException(422, 'Validation failed', ['refresh_token' => 'Refresh token is required']);
        }
        $stmt = $ctx['pdo']->prepare(
            'UPDATE auth_tokens SET revoked_at = ? WHERE token_hash = ? AND revoked_at IS NULL'
        );
        $stmt->execute([gmdate('Y-m-d H:i:s'), hash('sha256', $token)]);
        return [200, 'Logged out', null];   // same answer if the token was unknown or already revoked
    }

    // ---------- helpers ----------
    private function issueTokens(array $ctx, array $user): array
    {
        $jwt = $ctx['config']['jwt'];
        $now = time();
        $access = Jwt::encode([
            'iss' => $jwt['issuer'], 'sub' => (int) $user['id'], 'role' => $user['role'],
            'iat' => $now, 'exp' => $now + $jwt['access_ttl'],
        ], $jwt['secret']);

        $refresh = bin2hex(random_bytes(32));
        $ins = $ctx['pdo']->prepare(
            'INSERT INTO auth_tokens (user_id, token_hash, expires_at, created_at) VALUES (?, ?, ?, ?)'
        );
        $ins->execute([
            $user['id'], hash('sha256', $refresh),
            gmdate('Y-m-d H:i:s', $now + $jwt['refresh_ttl']), gmdate('Y-m-d H:i:s', $now),
        ]);

        return [
            'access_token'  => $access,
            'refresh_token' => $refresh,
            'token_type'    => 'Bearer',
            'expires_in'    => $jwt['access_ttl'],
            'role'          => $user['role'],
            'user'          => self::publicUser($user),
        ];
    }

    public static function publicUser(array $u): array
    {
        return [
            'id' => (int) $u['id'], 'name' => $u['name'], 'email' => $u['email'],
            'role' => $u['role'], 'home_country' => $u['home_country'] ?? null,
        ];
    }
}
