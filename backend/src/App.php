<?php
declare(strict_types=1);

require_once __DIR__ . '/ApiException.php';
require_once __DIR__ . '/Database.php';
require_once __DIR__ . '/Jwt.php';
require_once __DIR__ . '/Request.php';
require_once __DIR__ . '/Auth.php';
foreach (glob(__DIR__ . '/Controllers/*.php') as $f) {
    require_once $f;
}

class App
{
    /**
     * All 17 REST endpoints from SRS Section 6.4.
     * Format: [HTTP method, path pattern after /api/v1, Controller class, action method]
     */
    private const ROUTES = [
        // Health (Public)
        ['GET',    '/health',          'HealthController',   'show'],

        // Auth (FR-001, FR-002, FR-003, FR-006)
        ['POST',   '/auth/register',   'AuthController',     'register'],
        ['POST',   '/auth/login',      'AuthController',     'login'],
        ['POST',   '/auth/refresh',    'AuthController',     'refresh'],
        ['POST',   '/auth/logout',     'AuthController',     'logout'],

        // Profile (FR-012 - any authenticated role)
        ['GET',    '/me',              'MeController',       'show'],

        // Categories (FR-024 - any authenticated role; read-only per SRS 6.9)
        ['GET',    '/categories',      'CategoryController', 'index'],

        // Places (FR-025 to FR-030 - read: any role; create/update/delete: ADMIN only)
        ['GET',    '/places',          'PlaceController',    'index'],
        ['GET',    '/places/{id}',     'PlaceController',    'show'],
        ['POST',   '/places',          'PlaceController',    'store'],
        ['PATCH',  '/places/{id}',     'PlaceController',    'update'],
        ['DELETE', '/places/{id}',     'PlaceController',    'destroy'],

        // AI Assistant & History (FR-013 to FR-020 - STUDENT only)
        ['POST',   '/ai/ask',          'AiController',       'ask'],
        ['GET',    '/ai/history',      'AiController',       'index'],
        ['GET',    '/ai/history/{id}', 'AiController',       'show'],
        ['PATCH',  '/ai/history/{id}', 'AiController',       'update'],
        ['DELETE', '/ai/history/{id}', 'AiController',       'destroy'],
    ];

    /**
     * Dispatches a request and returns [httpStatus, jsonEnvelope]. Never throws.
     *
     * @param ?PDO      $pdo    Optional PDO (used by in-memory SQLite tests)
     * @param ?callable $gemini Optional fake Gemini callback (used by tests)
     */
    public static function handle(
        Request $req,
        array $config,
        ?PDO $pdo = null,
        ?callable $gemini = null
    ): array {
        try {
            $matchedPath = false;

            foreach (self::ROUTES as [$method, $pattern, $class, $action]) {
                $params = self::matchPath($pattern, $req->path);
                if ($params === null) {
                    continue;
                }
                // Path exists; keep scanning in case another HTTP method matches this same path
                $matchedPath = true;
                if ($method !== $req->method) {
                    continue;
                }

                // Connect to MySQL only when a valid route is matched
                $ctx = [
                    'config' => $config,
                    'pdo'    => $pdo ?? Database::connect($config['db']),
                    'gemini' => $gemini,
                ];

                [$status, $message, $data] = (new $class())->$action($req->withParams($params), $ctx);
                return [
                    $status,
                    ['success' => true, 'message' => $message, 'data' => $data, 'errors' => null],
                ];
            }

            throw $matchedPath
                ? new ApiException(405, 'Method not allowed')
                : new ApiException(404, 'Endpoint not found');
        } catch (ApiException $e) {
            return [
                $e->status,
                [
                    'success' => false,
                    'message' => $e->getMessage(),
                    'data'    => null,
                    'errors'  => $e->errors ?: null,
                ],
            ];
        } catch (Throwable $e) {
            error_log('[IndoFriendly] ' . $e);
            $msg = !empty($config['debug']) ? $e->getMessage() : 'Server error';
            return [
                500,
                ['success' => false, 'message' => $msg, 'data' => null, 'errors' => null],
            ];
        }
    }

    /**
     * Matches a route pattern (e.g. '/places/{id}') against the request path.
     * Returns extracted params (e.g. ['id' => '5']), or null if it does not match.
     */
    private static function matchPath(string $pattern, string $path): ?array
    {
        // Fast path for routes without {param} placeholders
        if (!str_contains($pattern, '{')) {
            return $pattern === $path ? [] : null;
        }

        // All SRS resource IDs are INT UNSIGNED, so only match digits (\d+)
        $regex = '#^' . preg_replace('/\{(\w+)\}/', '(?P<$1>\d+)', $pattern) . '$#';
        if (!preg_match($regex, $path, $matches)) {
            return null;
        }

        // Keep only named parameter keys (discard numeric capture group indexes)
        return array_filter($matches, 'is_string', ARRAY_FILTER_USE_KEY);
    }
}