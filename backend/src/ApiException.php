<?php
declare(strict_types=1);

/** Thrown anywhere in the API to produce a JSON error response. */
class ApiException extends Exception
{
    public function __construct(
        public readonly int $status,
        string $message,
        public readonly array $errors = []
    ) {
        parent::__construct($message);
    }
}