<?php
declare(strict_types=1);

class Request
{
    public function __construct(
        public readonly string $method,
        public readonly string $path,       // path after /api/v1, e.g. /auth/login
        public readonly array $headers,     // lower-case header names
        public readonly string $rawBody,
        public readonly array $query = [],  // query string params (?q=...&topic=...)
        public readonly array $params = []  // path params extracted by router (e.g. ['id' => '5'])
    ) {
    }

    /** Returns a copy of this Request with matched route parameters attached. */
    public function withParams(array $params): self
    {
        return new self(
            $this->method,
            $this->path,
            $this->headers,
            $this->rawBody,
            $this->query,
            $params
        );
    }

    public static function fromGlobals(): self
    {
        $uri  = parse_url($_SERVER['REQUEST_URI'] ?? '/', PHP_URL_PATH) ?: '/';
        $pos  = strpos($uri, '/api/v1');
        $path = $pos === false ? '/' : (substr($uri, $pos + 7) ?: '/');
        $headers = [];
        foreach (function_exists('getallheaders') ? getallheaders() : [] as $k => $v) {
            $headers[strtolower($k)] = $v;
        }
        // Apache/XAMPP sometimes hides the Authorization header; .htaccess copies it here.
        if (!isset($headers['authorization'])) {
            $auth = $_SERVER['HTTP_AUTHORIZATION'] ?? $_SERVER['REDIRECT_HTTP_AUTHORIZATION'] ?? null;
            if ($auth) {
                $headers['authorization'] = $auth;
            }
        }
        return new self(
            strtoupper($_SERVER['REQUEST_METHOD'] ?? 'GET'),
            rtrim($path, '/') ?: '/',
            $headers,
            file_get_contents('php://input') ?: '',
            $_GET
        );
    }

    /** Decoded JSON object body. Throws 400 for invalid JSON. */
    public function json(): array
    {
        if (trim($this->rawBody) === '') {
            return [];
        }
        $data = json_decode($this->rawBody, true);
        if (!is_array($data)) {
            throw new ApiException(400, 'Request body must be a valid JSON object');
        }
        return $data;
    }

    public function bearer(): ?string
    {
        $h = $this->headers['authorization'] ?? '';
        return preg_match('/^Bearer\s+(\S+)$/i', $h, $m) ? $m[1] : null;
    }
}