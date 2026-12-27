<?php
declare(strict_types=1);

class CategoryController
{
    // GET /categories (FR-024) - any logged-in role
    public function index(Request $req, array $ctx): array
    {
        Auth::user($req, $ctx['config']);
        $rows = $ctx['pdo']->query(
            'SELECT c.id, c.name, c.group_type, c.description,
                    (SELECT COUNT(*) FROM places p WHERE p.category_id = c.id) AS place_count
             FROM categories c ORDER BY c.id'
        )->fetchAll();
        foreach ($rows as &$r) {
            $r['id'] = (int) $r['id'];
            $r['place_count'] = (int) $r['place_count'];
        }
        return [200, 'OK', ['categories' => $rows]];
    }
}
