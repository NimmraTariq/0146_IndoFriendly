<?php
declare(strict_types=1);

/** Authentication and role checks used by protected endpoints (FR-008, FR-009). */
class Auth
{
    /** @return array{id:int, role:string} */
    public static function user(Request $req, array $config): array
    {
        $token = $req->bearer();
        if ($token === null) {
            throw new ApiException(401, 'Missing or malformed Authorization header');
        }
        $claims = Jwt::decode($token, $config['jwt']['secret']);
        return ['id' => (int) $claims['sub'], 'role' => (string) $claims['role']];
    }

    public static function requireRole(array $user, string $role): void
    {
        if ($user['role'] !== $role) {
            throw new ApiException(403, 'You are not allowed to do this');
        }
    }
}