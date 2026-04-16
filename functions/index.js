const { onCall } = require("firebase-functions/v2/https");
const { setGlobalOptions } = require("firebase-functions");

// Permitimos que la función sea pública para que tu App la encuentre
setGlobalOptions({ maxInstances: 10, region: "us-central1" });

exports.consultarCelularReal = onCall((request) => {
    // Obtenemos el número que envía la App
    const numero = request.data.numeroCelular;

    // Esta es tu "Base de Datos" real en el servidor
    const baseDeDatos = {
        "987654321": "Juan Perez",
        "912345678": "Maria Lopez",
        "900000000": "Usuario de Prueba NeoPay"
    };

    const nombreEncontrado = baseDeDatos[numero];

    if (nombreEncontrado) {
        return {
            success: true,
            nombre: nombreEncontrado
        };
    } else {
        return {
            success: false,
            message: "Usuario no encontrado"
        };
    }
});