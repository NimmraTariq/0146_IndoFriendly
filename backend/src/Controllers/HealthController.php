<?php
declare(strict_types=1);

class HealthController
{
    public function show(Request $req, array $ctx): array
    {
        return [200, 'IndoFriendly API is running', ['time' => gmdate('c')]];
    }
}