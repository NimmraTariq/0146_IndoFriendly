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
    /** [method, path, controller class, action] - later steps add more rows. */
    private const ROUTES = [
        ['GET',  '/health',        'HealthController', 'show'],
    ];

    /** Returns [httpStatus, envelope]. Never throws. */
    public static function handle(Request $req, array $config, ?PDO $pdo = null): array
    {
        try {
            $matchedPath = false;
            foreach (self::ROUTES as [$method, $path, $class, $action]) {
                if ($path !== $req->path) {
                    continue;
                }
                $matchedPath = true;
                if ($method !== $req->method) {
                    continue;
                }
                $ctx = ['config' => $config, 'pdo' => $pdo ?? Database::connect($config['db'])];
                [$status, $message, $data] = (new $class())->$action($req, $ctx);
                return [$status, ['success' => true, 'message' => $message, 'data' => $data, 'errors' => null]];
            }
            throw $matchedPath
                ? new ApiException(405, 'Method not allowed')
                : new ApiException(404, 'Endpoint not found');
        } catch (ApiException $e) {
            return [$e->status, ['success' => false, 'message' => $e->getMessage(), 'data' => null,
                'errors' => $e->errors ?: null]];
        } catch (Throwable $e) {
            error_log('[IndoFriendly] ' . $e);
            $msg = !empty($config['debug']) ? $e->getMessage() : 'Server error';
            return [500, ['success' => false, 'message' => $msg, 'data' => null, 'errors' => null]];
        }
    }
}