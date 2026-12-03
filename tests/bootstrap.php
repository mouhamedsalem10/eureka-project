<?php

declare(strict_types=1);

use Symfony\Component\Dotenv\Dotenv;

require dirname(__DIR__) . '/vendor/autoload.php';

$_SERVER['APP_ENV'] = $_SERVER['APP_ENV'] ?? 'test';
$_ENV['APP_ENV'] = $_SERVER['APP_ENV'];

if (method_exists(Dotenv::class, 'bootEnv')) {
    (new Dotenv())->bootEnv(dirname(__DIR__) . '/.env');
}

$projectDir = dirname(__DIR__);
$testDb = $projectDir . '/var/test.db';

if (is_file($testDb)) {
    unlink($testDb);
}

$console = $projectDir . '/bin/console';
foreach (['doctrine:schema:create --env=test --no-interaction', 'doctrine:fixtures:load --no-interaction --env=test'] as $command) {
    $fullCommand = sprintf('php "%s" %s 2>&1', $console, $command);
    $output = [];
    $status = 0;

    exec($fullCommand, $output, $status);

    if ($status !== 0) {
        throw new RuntimeException(sprintf("Failed to run '%s':\n%s", $command, implode("\n", $output)));
    }
}

if ($_SERVER['APP_DEBUG']) {
    umask(0000);
}
