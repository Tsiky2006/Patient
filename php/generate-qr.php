<?php

declare(strict_types=1);

use Endroid\QrCode\QrCode;
use Endroid\QrCode\Writer\PngWriter;

if (PHP_SAPI !== 'cli') {
    http_response_code(403);
    exit('Programme utilisable uniquement en ligne de commande.');
}

$autoload = __DIR__ . '/vendor/autoload.php';

if (!is_file($autoload)) {
    exit("ERREUR : bibliotheque QR absente. Installez les dependances Composer.\n");
}

require $autoload;

if (!extension_loaded('curl') || !extension_loaded('gd')) {
    exit("ERREUR : activez les extensions PHP curl et gd.\n");
}

function loadConfig(string $path): array
{
    $lines = @file($path, FILE_IGNORE_NEW_LINES);

    if ($lines === false) {
        throw new RuntimeException(
            'Configuration introuvable : ' . $path
        );
    }

    $config = [];

    foreach ($lines as $line) {
        $line = trim($line);

        // Accepter un eventuel marqueur UTF-8 au debut du fichier.
        $line = preg_replace('/^\xEF\xBB\xBF/', '', $line);

        if ($line === ''
                || str_starts_with($line, '#')
                || str_starts_with($line, '!')) {
            continue;
        }

        $parts = explode('=', $line, 2);

        if (count($parts) === 2) {
            $config[trim($parts[0])] = trim($parts[1]);
        }
    }

    return $config;
}

function requiredConfig(array $config, string $key): string
{
    $value = $config[$key] ?? '';

    if ($value === '') {
        throw new RuntimeException(
            'Configuration manquante : ' . $key
        );
    }

    return $value;
}

function getPatients(string $url, string $apiToken): array
{
    $curl = curl_init($url);

    if ($curl === false) {
        throw new RuntimeException(
            'Impossible de preparer l’appel vers Java.'
        );
    }

    curl_setopt_array($curl, [
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_CONNECTTIMEOUT => 5,
        CURLOPT_TIMEOUT => 15,
        CURLOPT_FOLLOWLOCATION => false,
        CURLOPT_HTTPHEADER => [
            'Accept: application/json',
            'X-Api-Key: ' . $apiToken
        ]
    ]);

    try {
        $body = curl_exec($curl);
        $status = (int) curl_getinfo(
            $curl,
            CURLINFO_HTTP_CODE
        );

        if ($body === false) {
            throw new RuntimeException(
                'Connexion a Java impossible : '
                    . curl_error($curl)
            );
        }

        if ($status !== 200) {
            throw new RuntimeException(
                'API Java inaccessible : HTTP ' . $status
            );
        }
    } finally {
        curl_close($curl);
    }

    $patients = json_decode(
        $body,
        true,
        512,
        JSON_THROW_ON_ERROR
    );

    if (!is_array($patients) || !array_is_list($patients)) {
        throw new RuntimeException(
            'La reponse Java doit etre une liste de patients.'
        );
    }

    return $patients;
}

// Signature compatible avec AppConfig.java.
function patientToken(int $id, string $secret): string
{
    $signature = hash_hmac(
        'sha256',
        'patient:' . $id,
        $secret,
        true
    );

    return rtrim(
        strtr(base64_encode($signature), '+/', '-_'),
        '='
    );
}

function ensureDirectory(string $directory): void
{
    if (!is_dir($directory)
            && !mkdir($directory, 0775, true)
            && !is_dir($directory)) {
        throw new RuntimeException(
            'Impossible de creer : ' . $directory
        );
    }
}

// Prepare une image complete avant de remplacer l'ancienne.
function createTemporaryJpeg(
    string $url,
    string $directory
): string {
    $qr = new QrCode(
        data: $url,
        size: 500,
        margin: 40
    );

    $result = (new PngWriter())->write($qr);

    $image = imagecreatefromstring(
        $result->getString()
    );

    if ($image === false) {
        throw new RuntimeException(
            'Impossible de preparer l’image QR.'
        );
    }

    $temporary = null;

    try {
        $temporary = tempnam($directory, 'qr-');

        if ($temporary === false) {
            throw new RuntimeException(
                'Impossible de creer le fichier temporaire.'
            );
        }

        if (!imagejpeg($image, $temporary, 95)) {
            throw new RuntimeException(
                'Impossible de creer le JPEG.'
            );
        }

        return $temporary;

    } catch (Throwable $e) {
        if (is_string($temporary) && is_file($temporary)) {
            unlink($temporary);
        }

        throw $e;

    } finally {
        imagedestroy($image);
    }
}

function updateQr(
    int $id,
    string $url,
    string $root
): bool {
    $directory = $root
        . '/patient/' . $id
        . '/qrcode';

    $target = $directory . '/' . $id . '-qrcode.jpg';

    // Ce fichier permet de savoir quelle URL contient l'image.
    $urlFile = $target . '.url';

    $previousUrl = is_file($urlFile)
        ? file_get_contents($urlFile)
        : false;

    if (is_file($target)
            && $previousUrl !== false
            && trim($previousUrl) === $url) {
        return false;
    }

    ensureDirectory($directory);

    $temporary = createTemporaryJpeg($url, $directory);
    $backup = null;
    $installed = false;

    try {
        // Conserver une sauvegarde de l'ancienne image.
        if (is_file($target)) {
            $backup = tempnam($directory, 'backup-');

            if ($backup === false) {
                throw new RuntimeException(
                    'Impossible de preparer la sauvegarde.'
                );
            }

            if (!copy($target, $backup)) {
                throw new RuntimeException(
                    'Impossible de sauvegarder l’ancien QR.'
                );
            }

            if (!unlink($target)) {
                throw new RuntimeException(
                    'Impossible de remplacer l’ancien QR.'
                );
            }
        }

        if (!rename($temporary, $target)) {
            throw new RuntimeException(
                'Impossible d’installer le nouveau QR.'
            );
        }

        $installed = true;

        if (file_put_contents(
                $urlFile,
                $url,
                LOCK_EX
        ) === false) {
            throw new RuntimeException(
                'Impossible de memoriser l’adresse du QR.'
            );
        }

        return true;

    } finally {
        // Si l'installation de l'image a echoue, restaurer l'ancienne.
        if (!$installed
                && !is_file($target)
                && is_string($backup)
                && is_file($backup)) {
            copy($backup, $target);
        }

        if (is_file($temporary)) {
            unlink($temporary);
        }

        // Une fois la nouvelle image installee, l'ancienne sauvegarde
        // reste dans le dossier externe.
    }
}

$lock = null;

try {
    $configPath = getenv('PATIENT_CONFIG');

    if ($configPath === false || trim($configPath) === '') {
        $home = getenv('USERPROFILE');

        if ($home === false || $home === '') {
            throw new RuntimeException(
                'Definissez PATIENT_CONFIG.'
            );
        }

        $configPath = $home
            . '/PatientConfig/patient.properties';
    }

    // Le dossier d'images reste fixe pendant cette execution.
    $initialConfig = loadConfig($configPath);

    $root = rtrim(
        requiredConfig($initialConfig, 'assets.directory'),
        '/\\'
    );

    ensureDirectory($root);

    $lock = fopen(
        $root . '/.php-qr-generator.lock',
        'c'
    );

    if ($lock === false
            || !flock($lock, LOCK_EX | LOCK_NB)) {
        throw new RuntimeException(
            'Un generateur PHP est deja actif.'
        );
    }

    echo "Generateur PHP actif. Arret : Ctrl + C.\n";
    echo "Verification toutes les 2 secondes.\n";
    echo "Les QR avec une ancienne adresse seront remplaces.\n";

    while (true) {
        try {
            // Relire la configuration pour prendre en compte
            // une modification de php.patient.base.url.
            $config = loadConfig($configPath);

            $apiUrl = requiredConfig($config, 'api.url');
            $apiToken = requiredConfig($config, 'api.token');
            $secret = requiredConfig($config, 'qr.secret');

            $baseUrl = rtrim(
                requiredConfig($config, 'php.patient.base.url'),
                '/'
            );

            $configuredRoot = rtrim(
                requiredConfig($config, 'assets.directory'),
                '/\\'
            );

            if ($configuredRoot !== $root) {
                throw new RuntimeException(
                    'Dossier images modifie : redemarrez le generateur.'
                );
            }

            if (strlen($secret) < 32) {
                throw new RuntimeException(
                    'qr.secret doit contenir au moins 32 caracteres.'
                );
            }

            $urlParts = parse_url($baseUrl);

            if ($urlParts === false
                    || !isset($urlParts['host'])
                    || !in_array(
                        $urlParts['scheme'] ?? '',
                        ['http', 'https'],
                        true
                    )
                    || isset($urlParts['query'])
                    || isset($urlParts['fragment'])) {
                throw new RuntimeException(
                    'php.patient.base.url doit etre une URL HTTP '
                        . 'sans parametres ni fragment.'
                );
            }

            $patients = getPatients(
                $apiUrl,
                $apiToken
            );

            foreach ($patients as $patient) {
                $id = false;

                try {
                    $id = filter_var(
                        $patient['id'] ?? null,
                        FILTER_VALIDATE_INT,
                        ['options' => ['min_range' => 1]]
                    );

                    if ($id === false) {
                        throw new RuntimeException(
                            'Identifiant patient invalide.'
                        );
                    }

                    $url = $baseUrl
                        . '/' . $id
                        . '?token=' . patientToken($id, $secret);

                    if (updateQr($id, $url, $root)) {
                        echo "QR PHP actualise pour le patient $id.\n";
                    }

                } catch (Throwable $e) {
                    $label = $id === false ? '?' : (string) $id;

                    fwrite(
                        STDERR,
                        "Erreur patient $label : "
                            . $e->getMessage()
                            . PHP_EOL
                    );
                }
            }

        } catch (Throwable $e) {
            fwrite(
                STDERR,
                $e->getMessage()
                    . ' Nouvelle tentative dans 2 secondes.'
                    . PHP_EOL
            );
        }

        sleep(2);
    }

} catch (Throwable $e) {
    fwrite(
        STDERR,
        'ERREUR : ' . $e->getMessage() . PHP_EOL
    );

    exit(1);

} finally {
    if (is_resource($lock)) {
        flock($lock, LOCK_UN);
        fclose($lock);
    }
}