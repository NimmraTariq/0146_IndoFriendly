<?php
declare(strict_types=1);

class MeController
{
    // GET /me (FR-012)
    public function show(Request $req, array $ctx): array
    {
        $auth = Auth::user($req, $ctx['config']);
        $stmt = $ctx['pdo']->prepare('SELECT * FROM users WHERE id = ?');
        $stmt->execute([$auth['id']]);
        $user = $stmt->fetch();
        if (!$user) {
            throw new ApiException(401, 'User no longer exists');
        }
        return [200, 'OK', ['user' => AuthController::publicUser($user)]];
    }
}
