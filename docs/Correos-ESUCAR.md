# Correos de ESUCAR

El registro y la recuperación con código ya se probaron. Los textos siguientes son ejemplos de referencia. No hace falta volver a configurar las plantillas.

## Reset Password

Asunto sugerido «Código para recuperar tu contraseña de ESUCAR»

    <h2>Recupera tu acceso a ESUCAR</h2>
    <p>En la aplicación elige «Ya tengo el correo de recuperación» e ingresa este código junto con tu correo y tu nueva contraseña.</p>
    <p><strong>{{ .Token }}</strong></p>
    <p>No compartas este código. Si no lo pediste, ignora este mensaje.</p>

## Confirm signup

Asunto sugerido «Confirma tu cuenta de ESUCAR»

    <h2>Confirma tu cuenta de ESUCAR</h2>
    <p>Abre «Confirmar cuenta» en la aplicación e ingresa tu correo y este código.</p>
    <p><strong>{{ .Token }}</strong></p>
    <p>No compartas este código. Si no creaste la cuenta, ignora este mensaje.</p>

## Verificación

La versión 1.2.1 acepta códigos numéricos de 6 a 10 dígitos. Para repetir la prueba, solicita un código nuevo e ingrésalo dentro de la app. Comprueba el acceso con la contraseña nueva.
