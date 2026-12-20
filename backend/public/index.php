<?php
declare(strict_types=1);

date_default_timezone_set('UTC');
require_once __DIR__ . '/../src/App.php';

$configFile = getenv('INDOFRIENDLY_CONFIG') ?: __DIR__ . '/../config/config.php';
header('Content-Type: application/json; charset=utf-8');

if (!is_file($configFile)) {
    http_response_code(500);
    echo json_encode(['success' => false, 'message' => 'Server is not configured (config/config.php missing)',
        'data' => null, 'errors' => null]);
    exit;
}
$config = require $configFile;

[$status, $body] = App::handle(Request::fromGlobals(), $config);
http_response_code($status);
echo json_encode($body, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);