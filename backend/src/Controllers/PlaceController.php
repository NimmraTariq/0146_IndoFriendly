<?php
declare(strict_types=1);

class PlaceController
{
    private const PRICE = ['BUDGET', 'MODERATE', 'PREMIUM'];
    private const SELECT = 'SELECT p.id, p.category_id, c.name AS category_name, p.name, p.address, p.area,
        p.description, p.price_level, p.country_or_cuisine, p.taste_tag, p.opening_hours, p.contact_info,
        p.created_at, p.updated_at
        FROM places p JOIN categories c ON c.id = p.category_id';

    // GET /places (FR-025, FR-026) - any logged-in role
    public function index(Request $req, array $ctx): array
    {
        Auth::user($req, $ctx['config']);
        $where = [];
        $args = [];
        $q = trim((string) ($req->query['q'] ?? ''));
        if ($q !== '') {
            $like = '%' . strtolower(str_replace(['!', '%', '_'], ['!!', '!%', '!_'], $q)) . '%';
            $cols = ['p.name', 'p.description', 'p.address', 'p.area', 'p.country_or_cuisine', 'p.taste_tag'];
            $parts = [];
            foreach ($cols as $c) {
                $parts[] = "LOWER(COALESCE($c, '')) LIKE ? ESCAPE '!'";
                $args[] = $like;
            }
            $where[] = '(' . implode(' OR ', $parts) . ')';
        }
        if (($req->query['category_id'] ?? '') !== '') {
            $where[] = 'p.category_id = ?';
            $args[] = (int) $req->query['category_id'];
        }
        $price = strtoupper(trim((string) ($req->query['price_level'] ?? '')));
        if ($price !== '') {
            if (!in_array($price, self::PRICE, true)) {
                throw new ApiException(422, 'Validation failed', ['price_level' => 'Use BUDGET, MODERATE or PREMIUM']);
            }
            $where[] = 'p.price_level = ?';
            $args[] = $price;
        }
        $sql = self::SELECT . ($where ? ' WHERE ' . implode(' AND ', $where) : '') . ' ORDER BY p.name';
        $stmt = $ctx['pdo']->prepare($sql);
        $stmt->execute($args);
        return [200, 'OK', ['places' => array_map([$this, 'format'], $stmt->fetchAll())]];
    }

    // GET /places/{id} (FR-027)
    public function show(Request $req, array $ctx): array
    {
        Auth::user($req, $ctx['config']);
        return [200, 'OK', ['place' => $this->format($this->find($ctx['pdo'], (int) $req->params['id']))]];
    }

    // POST /places (FR-028) - admin only
    public function store(Request $req, array $ctx): array
    {
        $user = Auth::user($req, $ctx['config']);
        Auth::requireRole($user, 'ADMIN');
        $d = $this->validate($ctx['pdo'], $req->json());
        $now = gmdate('Y-m-d H:i:s');
        $ctx['pdo']->prepare(
            'INSERT INTO places (category_id, created_by, name, address, area, description, price_level,
                country_or_cuisine, taste_tag, opening_hours, contact_info, created_at, updated_at)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)'
        )->execute([$d['category_id'], $user['id'], $d['name'], $d['address'], $d['area'], $d['description'],
            $d['price_level'], $d['country_or_cuisine'], $d['taste_tag'], $d['opening_hours'], $d['contact_info'], $now, $now]);
        $id = (int) $ctx['pdo']->lastInsertId();
        return [201, 'Place created', ['place' => $this->format($this->find($ctx['pdo'], $id))]];
    }

    // PATCH /places/{id} (FR-029) - admin only; same rules as create
    public function update(Request $req, array $ctx): array
    {
        $user = Auth::user($req, $ctx['config']);
        Auth::requireRole($user, 'ADMIN');
        $id = (int) $req->params['id'];
        $current = $this->find($ctx['pdo'], $id);
        $d = $this->validate($ctx['pdo'], $req->json() + $current);
        $ctx['pdo']->prepare(
            'UPDATE places SET category_id = ?, name = ?, address = ?, area = ?, description = ?, price_level = ?,
                country_or_cuisine = ?, taste_tag = ?, opening_hours = ?, contact_info = ?, updated_at = ? WHERE id = ?'
        )->execute([$d['category_id'], $d['name'], $d['address'], $d['area'], $d['description'], $d['price_level'],
            $d['country_or_cuisine'], $d['taste_tag'], $d['opening_hours'], $d['contact_info'], gmdate('Y-m-d H:i:s'), $id]);
        return [200, 'Place updated', ['place' => $this->format($this->find($ctx['pdo'], $id))]];
    }

    // DELETE /places/{id} (FR-030) - admin only
    public function destroy(Request $req, array $ctx): array
    {
        $user = Auth::user($req, $ctx['config']);
        Auth::requireRole($user, 'ADMIN');
        $id = (int) $req->params['id'];
        $this->find($ctx['pdo'], $id);
        $ctx['pdo']->prepare('DELETE FROM places WHERE id = ?')->execute([$id]);
        return [200, 'Place deleted', null];
    }

    // ---------- helpers ----------
    private function find(PDO $pdo, int $id): array
    {
        $stmt = $pdo->prepare(self::SELECT . ' WHERE p.id = ?');
        $stmt->execute([$id]);
        $row = $stmt->fetch();
        if (!$row) {
            throw new ApiException(404, 'Place not found');
        }
        return $row;
    }

    private function validate(PDO $pdo, array $in): array
    {
        $e = [];
        $str = fn(string $k): string => trim((string) ($in[$k] ?? ''));
        $opt = function (string $k, int $max) use ($in, &$e): ?string {
            $v = trim((string) ($in[$k] ?? ''));
            if (mb_strlen($v) > $max) {
                $e[$k] = "Up to $max characters";
            }
            return $v === '' ? null : $v;
        };
        $name = $str('name');
        if (mb_strlen($name) < 3 || mb_strlen($name) > 150) {
            $e['name'] = 'Name must be 3 to 150 characters';
        }
        $address = $str('address');
        if ($address === '' || mb_strlen($address) > 255) {
            $e['address'] = 'Address is required (up to 255 characters)';
        }
        $area = $str('area');
        if ($area === '' || mb_strlen($area) > 100) {
            $e['area'] = 'Area is required (up to 100 characters)';
        }
        $desc = $str('description');
        if ($desc === '') {
            $e['description'] = 'Description is required';
        }
        $price = strtoupper($str('price_level'));
        if (!in_array($price, self::PRICE, true)) {
            $e['price_level'] = 'Use BUDGET, MODERATE or PREMIUM';
        }
        $cat = (int) ($in['category_id'] ?? 0);
        $exists = $pdo->prepare('SELECT id FROM categories WHERE id = ?');
        $exists->execute([$cat]);
        if (!$exists->fetch()) {
            $e['category_id'] = 'Choose an existing category';
        }
        $out = [
            'name' => $name, 'address' => $address, 'area' => $area, 'description' => $desc,
            'price_level' => $price, 'category_id' => $cat,
            'country_or_cuisine' => $opt('country_or_cuisine', 80), 'taste_tag' => $opt('taste_tag', 50),
            'opening_hours' => $opt('opening_hours', 100), 'contact_info' => $opt('contact_info', 100),
        ];
        if ($e) {
            throw new ApiException(422, 'Validation failed', $e);
        }
        return $out;
    }

    private function format(array $r): array
    {
        $r['id'] = (int) $r['id'];
        $r['category_id'] = (int) $r['category_id'];
        return $r;
    }
}
