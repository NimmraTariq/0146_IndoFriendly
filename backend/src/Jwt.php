<?php
declare(strict_types=1);

/** Minimal HS256 JSON Web Token (NFR-005). */
class Jwt
{
    private static function b64(string $s): string
    {
        return rtrim(strtr(base64_encode($s), '+/', '-_'), '=');
    }

    private static function unb64(string $s): string|false
    {
        return base64_decode(strtr($s, '-_', '+/'), true);
    }

    public static function encode(array $claims, string $secret): string
    {
        $head = self::b64(json_encode(['alg' => 'HS256', 'typ' => 'JWT']));
        $body = self::b64(json_encode($claims));
        $sig  = self::b64(hash_hmac('sha256', "$head.$body", $secret, true));
        return "$head.$body.$sig";
    }

    /** Returns the claims or throws ApiException 401 (FR-008). */
    public static function decode(string $token, string $secret): array
    {
        $parts = explode('.', $token);
        if (count($parts) !== 3) {
            throw new ApiException(401, 'Invalid token');
        }
        [$h, $b, $s] = $parts;
        $header = json_decode((string) self::unb64($h), true);
        if (!is_array($header) || ($header['alg'] ?? '') !== 'HS256') {
            throw new ApiException(401, 'Invalid token');
        }
        $expected = self::b64(hash_hmac('sha256', "$h.$b", $secret, true));
        if (!hash_equals($expected, $s)) {
            throw new ApiException(401, 'Invalid token');
        }
        $claims = json_decode((string) self::unb64($b), true);
        if (!is_array($claims) || !isset($claims['exp']) || (int) $claims['exp'] < time()) {
            throw new ApiException(401, 'Token expired');
        }
        return $claims;
    }
}