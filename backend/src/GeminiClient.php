<?php
declare(strict_types=1);

/** Calls the Gemini API from the server only (FR-014 to FR-016). The API key never leaves the server. */
class GeminiClient
{
    private const SYSTEM = 'You are a friendly Indonesian language and culture buddy for international students. '
        . 'When translating, give the casual everyday Indonesian that young people really say, not textbook-formal Indonesian. '
        . 'Add a formal alternative, with a one-line note on when to use it, only when the situation involves a lecturer, '
        . 'an older person or an official setting. Always add a short English explanation of the meaning and usage. '
        . 'For the topic CULTURE, explain the custom simply and add short Do and Don\'t lists. Keep answers short and clear.';

    /** @return string answer text. Throws ApiException 502 or 504. */
    public static function ask(array $gemini, string $topic, string $question): string
    {
        if (empty($gemini['api_key']) || empty($gemini['model'])) {
            throw new ApiException(502, 'The AI service is not configured on the server');
        }
        $timeout = (int) ($gemini['timeout'] ?? 30);
        $url = 'https://generativelanguage.googleapis.com/v1beta/models/' . rawurlencode($gemini['model']) . ':generateContent';
        $payload = json_encode([
            'system_instruction' => ['parts' => [['text' => self::SYSTEM]]],
            'contents' => [['role' => 'user', 'parts' => [['text' => "Topic: $topic\nQuestion: $question"]]]],
        ]);
        $ch = curl_init($url);
        curl_setopt_array($ch, [
            CURLOPT_POST => true,
            CURLOPT_POSTFIELDS => $payload,
            CURLOPT_HTTPHEADER => ['Content-Type: application/json', 'x-goog-api-key: ' . $gemini['api_key']],
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_TIMEOUT => $timeout,
            CURLOPT_CONNECTTIMEOUT => 10,
        ]);
        $body = curl_exec($ch);
        $errno = curl_errno($ch);
        $code = (int) curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);

        if ($errno === 28) {
            throw new ApiException(504, 'The AI service took too long to answer. Please try again.');
        }
        if ($body === false || $code !== 200) {
            error_log("[IndoFriendly] Gemini HTTP $code errno $errno");   // never log the key
            throw new ApiException(502, 'The AI service returned an error. Please try again.');
        }
        $json = json_decode((string) $body, true);
        $text = trim((string) ($json['candidates'][0]['content']['parts'][0]['text'] ?? ''));
        if ($text === '') {
            throw new ApiException(502, 'The AI service returned an empty answer. Please try again.');
        }
        return $text;
    }
}
