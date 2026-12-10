<?php
header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: no-store, no-cache, must-revalidate');

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    echo json_encode(['ok' => false, 'error' => 'Método no permitido.']);
    exit;
}

require __DIR__ . '/config.php';

if (!isset($con) || !($con instanceof PDO)) {
    http_response_code(500);
    echo json_encode(['ok' => false, 'error' => 'Error de conexión con la base de datos.']);
    exit;
}

// Aceptar tanto JSON body como form-urlencoded
$rawBody = file_get_contents('php://input');
$jsonBody = json_decode($rawBody ?: '', true);

$usuarioInput = trim((string)($_POST['usuario'] ?? ($jsonBody['usuario'] ?? '')));
$passInput = (string)($_POST['contrasenia'] ?? ($jsonBody['contrasenia'] ?? ''));

if ($usuarioInput === '' || $passInput === '') {
    http_response_code(400);
    echo json_encode(['ok' => false, 'error' => 'Ingresa tu usuario y contraseña.']);
    exit;
}

try {
    $stmtUser = $con->prepare(
        "SELECT idusuario, nombre, clave, activo FROM usuarios WHERE nombre = :u OR correo = :u LIMIT 1"
    );
    $stmtUser->bindParam(':u', $usuarioInput);
    $stmtUser->execute();
    $user = $stmtUser->fetch(PDO::FETCH_ASSOC);

    if (!$user || !password_verify($passInput, $user['clave'])) {
        http_response_code(401);
        echo json_encode(['ok' => false, 'error' => 'Usuario o contraseña incorrectos.']);
        exit;
    }

    if ((int)$user['activo'] !== 1) {
        http_response_code(403);
        echo json_encode(['ok' => false, 'error' => 'Tu cuenta está inactiva.']);
        exit;
    }

    $idusuario = (int)$user['idusuario'];

    // 1. Rutas del usuario
    $stmtRutas = $con->prepare("SELECT ruta, costoruta FROM rutas WHERE idusuario = :idusuario ORDER BY idruta ASC");
    $stmtRutas->bindParam(':idusuario', $idusuario, PDO::PARAM_INT);
    $stmtRutas->execute();

    $rutas = [];
    foreach ($stmtRutas->fetchAll(PDO::FETCH_ASSOC) as $r) {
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
    $stmtViajes = $con->prepare(
        "SELECT idviaje, destino, fecha, monto FROM viajes WHERE idusuario = :idusuario ORDER BY fecha ASC, idviaje ASC"
    );
    $stmtViajes->bindParam(':idusuario', $idusuario, PDO::PARAM_INT);
    $stmtViajes->execute();

    $viajes = [];
    foreach ($stmtViajes->fetchAll(PDO::FETCH_ASSOC) as $v) {
        $idViaje = (int)$v['idviaje'];
        $viajes[] = [
            'destino' => (string)$v['destino'],
            'fecha' => (string)$v['fecha'],
            'monto' => (int)$v['monto'],
            'extras' => $extrasByViaje[$idViaje] ?? [],
            'peajes' => $peajesByViaje[$idViaje] ?? [],
        ];
    }

    // 5. Tasas de retención desde islr.json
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

    echo json_encode([
        'ok' => true,
        'usuario' => (string)$user['nombre'],
        'format' => 'boosmap-backup',
        'version' => 1,
        'exportedAt' => date('c'),
        'source' => 'web-direct',
        'rutas' => $rutas,
        'viajes' => $viajes,
        'tasasImpuesto' => $tasas,
    ], JSON_UNESCAPED_UNICODE);
} catch (Exception $e) {
    http_response_code(500);
    echo json_encode(['ok' => false, 'error' => 'Error interno al exportar los datos.']);
}
