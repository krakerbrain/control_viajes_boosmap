<?php
require __DIR__ . '/seguridad/auth.php';

$idusuario = (int)$datosUsuario['idusuario'];
$nombreUsuario = preg_replace('/[^a-zA-Z0-9_-]/', '_', $datosUsuario['nombre'] ?? 'usuario');

try {
    // 1. Rutas del usuario
    $stmtRutas = $con->prepare("SELECT ruta, costoruta FROM rutas WHERE idusuario = :idusuario ORDER BY idruta ASC");
    $stmtRutas->bindParam(':idusuario', $idusuario, PDO::PARAM_INT);
    $stmtRutas->execute();
    $rutasRaw = $stmtRutas->fetchAll(PDO::FETCH_ASSOC);

    $rutas = [];
    foreach ($rutasRaw as $r) {
        $rutas[] = [
            'ruta' => (string)$r['ruta'],
            'costoRuta' => (int)$r['costoruta'],
        ];
    }

    // 2. Extras agrupados por idviaje
    $stmtExtras = $con->prepare("SELECT idviaje, monto FROM extras WHERE idusuario = :idusuario ORDER BY id ASC");
    $stmtExtras->bindParam(':idusuario', $idusuario, PDO::PARAM_INT);
    $stmtExtras->execute();
    $extrasByViaje = [];
    foreach ($stmtExtras->fetchAll(PDO::FETCH_ASSOC) as $e) {
        $extrasByViaje[(int)$e['idviaje']][] = (int)$e['monto'];
    }

    // 3. Peajes agrupados por idviaje
    $stmtPeajes = $con->prepare("SELECT idviaje, monto FROM peajes WHERE idusuario = :idusuario ORDER BY id ASC");
    $stmtPeajes->bindParam(':idusuario', $idusuario, PDO::PARAM_INT);
    $stmtPeajes->execute();
    $peajesByViaje = [];
    foreach ($stmtPeajes->fetchAll(PDO::FETCH_ASSOC) as $p) {
        $peajesByViaje[(int)$p['idviaje']][] = (int)$p['monto'];
    }

    // 4. Viajes del usuario
    $stmtViajes = $con->prepare("SELECT idviaje, destino, fecha, monto FROM viajes WHERE idusuario = :idusuario ORDER BY fecha ASC, idviaje ASC");
    $stmtViajes->bindParam(':idusuario', $idusuario, PDO::PARAM_INT);
    $stmtViajes->execute();
    $viajesRaw = $stmtViajes->fetchAll(PDO::FETCH_ASSOC);

    $viajes = [];
    foreach ($viajesRaw as $v) {
        $idViaje = (int)$v['idviaje'];
        $viajes[] = [
            'destino' => (string)$v['destino'],
            'fecha' => (string)$v['fecha'],
            'monto' => (int)$v['monto'],
            'extras' => $extrasByViaje[$idViaje] ?? [],
            'peajes' => $peajesByViaje[$idViaje] ?? [],
        ];
    }

    // 5. Tasas de retención desde islr.json (si existe)
    $tasas = [];
    $islrPath = __DIR__ . '/islr.json';
    if (file_exists($islrPath)) {
        $islrDecoded = json_decode(file_get_contents($islrPath), true);
        if (is_array($islrDecoded)) {
            foreach ($islrDecoded as $item) {
                if (isset($item['anio'], $item['impuesto'])) {
                    $tasas[] = [
                        'anio' => (int)$item['anio'],
                        'porcentaje' => (float)$item['impuesto'],
                    ];
                }
            }
        }
    }

    $payload = [
        'format' => 'boosmap-backup',
        'version' => 1,
        'exportedAt' => date('c'),
        'source' => 'web',
        'rutas' => $rutas,
        'viajes' => $viajes,
        'tasasImpuesto' => $tasas,
    ];

    $filename = 'boosmap_respaldo_' . $nombreUsuario . '_' . date('Y-m-d') . '.json';

    header('Content-Type: application/json; charset=utf-8');
    header('Content-Disposition: attachment; filename="' . $filename . '"');
    header('Cache-Control: no-store, no-cache, must-revalidate');

    echo json_encode($payload, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT);
} catch (Exception $e) {
    http_response_code(500);
    header('Content-Type: text/plain; charset=utf-8');
    echo 'Error al exportar datos: ' . $e->getMessage();
}
