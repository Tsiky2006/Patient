<?php

declare(strict_types=1);

$formatHtml = ($_GET['format'] ?? null) === 'html';

header(
    'Content-Type: '
        . ($formatHtml
            ? 'text/html'
            : 'application/json')
        . '; charset=UTF-8'
);
header('Cache-Control: no-store');
header('Referrer-Policy: no-referrer');
header('X-Content-Type-Options: nosniff');

function escapeHtml(mixed $valeur): string
{
    return htmlspecialchars(
        (string) ($valeur ?? ''),
        ENT_QUOTES | ENT_SUBSTITUTE,
        'UTF-8'
    );
}

function erreur(
    int $statut,
    string $message,
    bool $formatHtml
): never
{
    http_response_code($statut);

    if (!$formatHtml) {
        echo json_encode(
            ['error' => $message],
            JSON_PRETTY_PRINT
                | JSON_UNESCAPED_UNICODE
                | JSON_INVALID_UTF8_SUBSTITUTE
        );

        exit;
    }

    echo '<!DOCTYPE html>';
    echo '<html lang="fr">';
    echo '<head>';
    echo '<meta charset="UTF-8">';
    echo '<meta name="viewport" content="width=device-width, initial-scale=1">';
    echo '<title>Patient</title>';
    echo '</head>';
    echo '<body><h1>Patient</h1><p>';
    echo escapeHtml($message);
    echo '</p></body></html>';

    exit;
}

if (($_SERVER['REQUEST_METHOD'] ?? '') !== 'GET') {
    header('Allow: GET');
    erreur(405, "M\u{00E9}thode non autoris\u{00E9}e.", $formatHtml);
}

$chemin = parse_url(
    $_SERVER['REQUEST_URI'] ?? '/',
    PHP_URL_PATH
);

if (!is_string($chemin)
    || !preg_match(
        '~^/patient/([1-9][0-9]*)/?$~D',
        $chemin,
        $correspondances
    )) {
    erreur(404, 'Page introuvable.', $formatHtml);
}

$id = $correspondances[1];
$token = $_GET['token'] ?? '';

if (!is_string($token)
    || !preg_match('/^[A-Za-z0-9_-]{43}$/D', $token)) {
    erreur(403, 'Lien patient invalide.', $formatHtml);
}

if (!function_exists('curl_init')) {
    erreur(500, "Activez l'extension PHP cURL.", $formatHtml);
}

// PHP appelle Java sur le PC.
// Le telephone contacte uniquement le serveur PHP.
$urlApi = 'http://127.0.0.1:8080/Patient/api/patient?'
    . http_build_query([
        'id' => $id,
        'token' => $token
    ]);

$appel = curl_init($urlApi);

if ($appel === false) {
    erreur(502, "Impossible de pr\u{00E9}parer l'appel vers Java.", $formatHtml);
}

curl_setopt_array($appel, [
    CURLOPT_RETURNTRANSFER => true,
    CURLOPT_CONNECTTIMEOUT => 5,
    CURLOPT_TIMEOUT => 15,
    CURLOPT_FOLLOWLOCATION => false,
    CURLOPT_HTTPHEADER => [
        'Accept: application/json'
    ]
]);

$reponse = curl_exec($appel);
$statut = (int) curl_getinfo($appel, CURLINFO_HTTP_CODE);

curl_close($appel);

if ($reponse === false) {
    erreur(
        502,
        "Impossible de joindre Java. V\u{00E9}rifiez que Tomcat est d\u{00E9}marr\u{00E9}.",
        $formatHtml
    );
}

if ($statut === 401 || $statut === 403) {
    erreur(
        403,
        "Ce lien patient est invalide ou n'est plus autoris\u{00E9}.",
        $formatHtml
    );
}

if ($statut === 400) {
    erreur(400, 'Identifiant patient invalide.', $formatHtml);
}

if ($statut === 404) {
    erreur(404, 'Patient ou route API introuvable.', $formatHtml);
}

if ($statut !== 200) {
    erreur(
        502,
        "L'API Java a retourn\u{00E9} une erreur HTTP " . $statut . '.',
        $formatHtml
    );
}

try {
    $patient = json_decode(
        $reponse,
        true,
        512,
        JSON_THROW_ON_ERROR
    );
} catch (JsonException $e) {
    erreur(
        502,
        "La r\u{00E9}ponse de Java n'est pas un JSON valide.",
        $formatHtml
    );
}

if ($patient === null) {
    erreur(404, 'Patient introuvable.', $formatHtml);
}

if (!is_array($patient)
    || !isset($patient['id'])
    || (string) $patient['id'] !== $id) {
    erreur(
        502,
        "Les informations re\u{00E7}ues sont incorrectes.",
        $formatHtml
    );
}

$champsJson = [
    'id',
    'nom',
    'prenom',
    'date_naissance',
    'lieu_naissance',
    'sexe',
    'adresse',
    'telephone'
];

if (!$formatHtml) {
    $donneesPatient = [];

    foreach ($champsJson as $champ) {
        $donneesPatient[$champ] = $patient[$champ] ?? null;
    }

    echo json_encode(
        $donneesPatient,
        JSON_PRETTY_PRINT
            | JSON_UNESCAPED_UNICODE
            | JSON_INVALID_UTF8_SUBSTITUTE
    );

    exit;
}

$champs = [
    'nom' => 'Nom',
    'prenom' => "Pr\u{00E9}nom",
    'date_naissance' => 'Date de naissance',
    'lieu_naissance' => 'Lieu de naissance',
    'sexe' => 'Sexe',
    'adresse' => 'Adresse',
    'telephone' => "T\u{00E9}l\u{00E9}phone"
];

?>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">

    <title>Fiche patient</title>

    <style>
        * {
            box-sizing: border-box;
        }

        body {
            margin: 0;
            padding: 24px 16px;
            background: #f1f5f9;
            color: #172b4d;
            font-family: "Segoe UI", Arial, sans-serif;
            line-height: 1.6;
        }

        main {
            max-width: 720px;
            margin: 20px auto;
            padding: 28px;
            background: white;
            border: 1px solid #e2e8f0;
            border-radius: 20px;
        }

        .badge {
            display: inline-block;
            padding: 6px 12px;
            color: #2563eb;
            background: #eff6ff;
            border-radius: 8px;
            font-weight: 600;
        }

        h1 {
            margin-bottom: 6px;
            overflow-wrap: anywhere;
        }

        .subtitle {
            margin-top: 0;
            color: #64748b;
        }

        dl {
            margin-top: 24px;
        }

        .field {
            padding: 14px 0;
            border-bottom: 1px solid #e2e8f0;
        }

        dt {
            color: #64748b;
            font-size: 14px;
        }

        dd {
            margin: 4px 0 0;
            font-weight: 600;
            overflow-wrap: anywhere;
        }
    </style>
</head>

<body>
<main>
    <span class="badge">Patient</span>

    <h1>
        <?= escapeHtml($patient['prenom'] ?? '') ?>
        <?= escapeHtml($patient['nom'] ?? '') ?>
    </h1>

    <p class="subtitle">
        Fiche du patient n&deg; <?= escapeHtml($patient['id']) ?>
    </p>

    <dl>
        <?php foreach ($champs as $cle => $libelle): ?>
            <div class="field">
                <dt><?= escapeHtml($libelle) ?></dt>
                <dd><?= escapeHtml($patient[$cle] ?? '') ?></dd>
            </div>
        <?php endforeach; ?>
    </dl>
</main>
</body>
</html>