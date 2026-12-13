<?php
// Copy this file to config/config.php and put your real values there.
// config.php is listed in .gitignore and must never be committed.
return [
    'db' => [
        'dsn'  => 'mysql:host=127.0.0.1;port=3306;dbname=indofriendly;charset=utf8mb4',
        'user' => 'root',
        'pass' => '',
    ],
    'jwt' => [
        'secret'      => 'CHANGE_ME_to_a_long_random_string_of_at_least_32_characters',
        'access_ttl'  => 900,     // 15 minutes
        'refresh_ttl' => 604800,  // 7 days
        'issuer'      => 'indofriendly',
    ],
    'gemini' => [                 // used in a later step (UC-04)
        'api_key' => '',
        'model'   => '',
        'timeout' => 30,
    ],
    'debug' => false,
];