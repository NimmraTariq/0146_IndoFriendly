<?php
declare(strict_types=1);

require_once __DIR__ . '/../GeminiClient.php';

class AiController
{
    private const TOPICS = ['TRANSLATION', 'CULTURE'];

    private function student(Request $req, array $ctx): array
    {
        $u = Auth::user($req, $ctx['config']);
        Auth::requireRole($u, 'STUDENT');          // FR-009: AI endpoints are for students only
        return $u;
    }

    // POST /ai/ask (FR-013 to FR-016)
    public function ask(Request $req, array $ctx): array
    {
        $user = $this->student($req, $ctx);
        $in = $req->json();
        $topic = strtoupper(trim((string) ($in['topic'] ?? 'TRANSLATION')));
        $question = trim((string) ($in['question'] ?? ''));
        $e = [];
        if (!in_array($topic, self::TOPICS, true)) {
            $e['topic'] = 'Use TRANSLATION or CULTURE';
        }
        if (mb_strlen($question) < 1 || mb_strlen($question) > 500) {
            $e['question'] = 'Question must be 1 to 500 characters';
        }
        if ($e) {
            throw new ApiException(422, 'Validation failed', $e);
        }

        // Only the topic and the question are sent (NFR-010). Nothing is saved if this throws (FR-016).
                $answer = isset($ctx['gemini'])
            ? ($ctx['gemini'])($topic, $question)
            : GeminiClient::ask($ctx['config']['gemini'] ?? [], $topic, $question);

        $now = gmdate('Y-m-d H:i:s');
        $pdo = $ctx['pdo'];
        $pdo->prepare('INSERT INTO ai_explanations (user_id, topic, question, answer, personal_note, created_at, updated_at)
                       VALUES (?, ?, ?, ?, NULL, ?, ?)')->execute([$user['id'], $topic, $question, $answer, $now, $now]);
        return [201, 'Answer saved', ['entry' => $this->find($pdo, (int) $pdo->lastInsertId(), $user['id'])]];
    }

    // GET /ai/history (FR-018)
    public function index(Request $req, array $ctx): array
    {
        $user = $this->student($req, $ctx);
        $where = ['user_id = ?'];
        $args = [$user['id']];
        $topic = strtoupper(trim((string) ($req->query['topic'] ?? '')));
        if ($topic !== '') {
            if (!in_array($topic, self::TOPICS, true)) {
                throw new ApiException(422, 'Validation failed', ['topic' => 'Use TRANSLATION or CULTURE']);
            }
            $where[] = 'topic = ?';
            $args[] = $topic;
        }
        $q = trim((string) ($req->query['q'] ?? ''));
        if ($q !== '') {
            $like = '%' . strtolower(str_replace(['!', '%', '_'], ['!!', '!%', '!_'], $q)) . '%';
            $where[] = "(LOWER(question) LIKE ? ESCAPE '!' OR LOWER(answer) LIKE ? ESCAPE '!' OR LOWER(COALESCE(personal_note, '')) LIKE ? ESCAPE '!')";
            array_push($args, $like, $like, $like);
        }
        $stmt = $ctx['pdo']->prepare('SELECT * FROM ai_explanations WHERE ' . implode(' AND ', $where) . ' ORDER BY created_at DESC, id DESC');
        $stmt->execute($args);
        return [200, 'OK', ['entries' => array_map([$this, 'format'], $stmt->fetchAll())]];
    }

    // GET /ai/history/{id}
    public function show(Request $req, array $ctx): array
    {
        $user = $this->student($req, $ctx);
        return [200, 'OK', ['entry' => $this->find($ctx['pdo'], (int) $req->params['id'], $user['id'])]];
    }

    // PATCH /ai/history/{id} (FR-019) - only personal_note
    public function update(Request $req, array $ctx): array
    {
        $user = $this->student($req, $ctx);
        $id = (int) $req->params['id'];
        $this->find($ctx['pdo'], $id, $user['id']);
        $in = $req->json();
        $extra = array_diff(array_keys($in), ['personal_note']);
        if ($extra || !array_key_exists('personal_note', $in)) {
            throw new ApiException(422, 'Validation failed', ['personal_note' => 'Only personal_note can be changed']);
        }
        $note = trim((string) $in['personal_note']);
        if (mb_strlen($note) > 500) {
            throw new ApiException(422, 'Validation failed', ['personal_note' => 'Up to 500 characters']);
        }
        $ctx['pdo']->prepare('UPDATE ai_explanations SET personal_note = ?, updated_at = ? WHERE id = ? AND user_id = ?')
            ->execute([$note === '' ? null : $note, gmdate('Y-m-d H:i:s'), $id, $user['id']]);
        return [200, 'Note saved', ['entry' => $this->find($ctx['pdo'], $id, $user['id'])]];
    }

    // DELETE /ai/history/{id} (FR-020)
    public function destroy(Request $req, array $ctx): array
    {
        $user = $this->student($req, $ctx);
        $id = (int) $req->params['id'];
        $this->find($ctx['pdo'], $id, $user['id']);
        $ctx['pdo']->prepare('DELETE FROM ai_explanations WHERE id = ? AND user_id = ?')->execute([$id, $user['id']]);
        return [200, 'Entry deleted', null];
    }

    // The user_id match is inside the query (FR-010): another student's entry is simply "not found".
    private function find(PDO $pdo, int $id, int $userId): array
    {
        $stmt = $pdo->prepare('SELECT * FROM ai_explanations WHERE id = ? AND user_id = ?');
        $stmt->execute([$id, $userId]);
        $row = $stmt->fetch();
        if (!$row) {
            throw new ApiException(404, 'Entry not found');
        }
        return $this->format($row);
    }

    private function format(array $r): array
    {
        return [
            'id' => (int) $r['id'], 'topic' => $r['topic'], 'question' => $r['question'], 'answer' => $r['answer'],
            'answer_preview' => mb_strlen($r['answer']) > 120 ? mb_substr($r['answer'], 0, 120) . '...' : $r['answer'],
            'personal_note' => $r['personal_note'], 'created_at' => $r['created_at'], 'updated_at' => $r['updated_at'],
        ];
    }
}
