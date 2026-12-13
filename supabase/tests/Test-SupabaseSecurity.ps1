#Requires -Version 7.0
[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidateRange(1, [long]::MaxValue)][long]$MilestoneId,
    [Parameter(Mandatory)][switch]$DisposableTestProject
)

$ErrorActionPreference = 'Stop'
$case = 'Configuración'

function Request($method, $path, $session = $null, $body = $null) {
    $headers = @{ apikey = $key }
    if ($null -ne $session) { $headers.Authorization = "Bearer $($session.access_token)" }
    $requestOptions = @{
        Uri = "$base/$path"
        Method = $method
        Headers = $headers
        SkipHttpErrorCheck = $true
        MaximumRedirection = 0
        TimeoutSec = 30
        Verbose = $false
        Debug = $false
    }
    if ($body -is [byte[]]) {
        $requestOptions.ContentType = 'image/png'
        $requestOptions.Body = $body
    } elseif ($null -ne $body) {
        $requestOptions.ContentType = 'application/json'
        $requestOptions.Body = ConvertTo-Json -InputObject $body -Compress
    }
    Invoke-WebRequest @requestOptions
}

function ExpectStatus($response, [int[]]$codes) {
    if ($response.StatusCode -notin $codes) {
        throw "HTTP $($response.StatusCode); esperado $($codes -join ', ')."
    }
}

function ReadJson($response) {
    ExpectStatus $response 200
    ConvertFrom-Json -InputObject $response.Content -NoEnumerate
}

function ExpectRows($session, $path, $count) {
    $rows = ReadJson (Request GET "rest/v1/$path" $session)
    if ($rows -isnot [array] -or $rows.Count -ne $count) {
        throw 'Cantidad de filas distinta de la esperada.'
    }
    return ,$rows
}

function Login($alias) {
    $case = "Auth $alias"
    $session = ReadJson (Request POST 'auth/v1/token?grant_type=password' $null $credentials[$alias])
    if (-not $session.access_token -or $session.user.id -notmatch $uuid) {
        throw 'Respuesta de Auth incompleta.'
    }
    Write-Host "OK $case"
    $session
}

function Progress($session, $status) {
    Request POST 'rest/v1/rpc/set_my_submission' $session @{
        p_milestone_id = $MilestoneId
        p_status = $status
    }
}

function Review($session, $decision) {
    Request POST 'rest/v1/rpc/submit_review' $session @{
        p_submission_id = $submission.id
        p_decision = $decision
        p_comment = 'Prueba automatizada ESUCAR'
    }
}

function ExpectDatabaseDenied($response) {
    ExpectStatus $response @(401, 403)
    $errorBody = ConvertFrom-Json -InputObject $response.Content
    if ($errorBody.code -ne '42501') { throw 'Se esperaba un error PostgreSQL de permisos.' }
}

function ExpectDownload($session) {
    $response = Request GET $download $session
    ExpectStatus $response 200
    if ([Convert]::ToBase64String($response.Content) -cne $pngBase64) {
        throw 'Los bytes de Storage difieren del archivo de ensayo.'
    }
}

function TestCase($name, [scriptblock]$assertions) {
    try {
        & $assertions
        Write-Host "OK $name"
    } catch {
        Write-Host "FALLO $name"
        throw
    }
}

try {
    if (-not $DisposableTestProject) { throw 'Se requiere un proyecto desechable de ensayo.' }
    $base = ([string]$env:ESUCAR_TEST_URL).TrimEnd('/')
    $key = $env:ESUCAR_TEST_PUBLIC_KEY
    if ($base -cnotmatch '^https://[a-z0-9]+\.supabase\.co$') {
        throw 'Se requiere la URL HTTPS de un proyecto de ensayo alojado.'
    }
    if ($key -cnotmatch '^sb_publishable_[A-Za-z0-9_-]+$') {
        throw 'Se requiere una clave sb_publishable_ del proyecto de ensayo.'
    }

    $aliases = @('STUDENT_A', 'STUDENT_B', 'TEACHER_ASSIGNED', 'TEACHER_UNASSIGNED')
    $credentials = @{}
    foreach ($alias in $aliases) {
        $email = [Environment]::GetEnvironmentVariable("ESUCAR_TEST_${alias}_EMAIL")
        $password = [Environment]::GetEnvironmentVariable("ESUCAR_TEST_${alias}_PASSWORD")
        if (-not $email -or -not $password) { throw "Faltan credenciales de ensayo para $alias." }
        $credentials[$alias] = @{ email = $email; password = $password }
    }
    if (@($credentials.Values.email | Sort-Object -Unique).Count -ne 4) {
        throw 'Se requieren cuatro cuentas distintas.'
    }
} catch {
    # En esta etapa solo se validan parámetros locales y se emiten mensajes fijos.
    Write-Host "Configuración incompleta o inválida. Verifica el proyecto, la clave pública y las cuatro cuentas."
    exit 1
}

try {
    $case = 'Auth y precondiciones'
    $uuid = '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
    $sessions = @{}
    foreach ($alias in $aliases) {
        $session = Login $alias
        $role = if ($alias.StartsWith('STUDENT')) { 'STUDENT' } else { 'TEACHER' }
        $null = ExpectRows $session "profiles?select=id&id=eq.$($session.user.id)&role=eq.$role" 1
        $sessions[$alias] = $session
    }
    if (@($sessions.Values.user.id | Sort-Object -Unique).Count -ne 4) {
        throw 'Auth debe devolver cuatro usuarios distintos.'
    }

    $a = $sessions.STUDENT_A
    $b = $sessions.STUDENT_B
    $teacher = $sessions.TEACHER_ASSIGNED
    $otherTeacher = $sessions.TEACHER_UNASSIGNED
    $owner = $a.user.id
    $assignment = "tutor_assignments?select=student_id&student_id=eq.$owner"
    $null = ExpectRows $teacher "$assignment&teacher_id=eq.$($teacher.user.id)" 1
    $null = ExpectRows $otherTeacher "$assignment&teacher_id=eq.$($otherTeacher.user.id)" 0
    $null = ExpectRows $a "milestones?select=id&id=eq.$MilestoneId" 1
    $null = ExpectRows $a "submissions?select=id&student_id=eq.$owner&milestone_id=eq.$MilestoneId" 0
    Write-Host 'OK Auth y precondiciones'

    $case = 'Preparación de entrega sintética'
    $submission = ReadJson (Progress $a 'IN_PROGRESS')
    if ($submission.id -notmatch $uuid -or $submission.student_id -ne $owner -or
        $submission.milestone_id -ne $MilestoneId -or $submission.status -ne 'IN_PROGRESS') {
        throw 'La entrega sintética no coincide con la solicitada.'
    }
    $id = $submission.id
    $pngBase64 = 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aNuoAAAAASUVORK5CYII='
    $png = [Convert]::FromBase64String($pngBase64)
    $object = "$owner/$id/$([guid]::NewGuid()).png"
    $upload = "storage/v1/object/evidence/$object"
    $download = "storage/v1/object/authenticated/evidence/$object"
    $file = @{
        submission_id = $id; student_id = $owner; storage_path = $object
        file_name = 'ensayo.png'; mime_type = 'image/png'; byte_size = $png.Length
    }
    ExpectStatus (Request POST $upload $a $png) @(200, 201)
    ExpectStatus (Request POST 'rest/v1/submission_files' $a $file) 201
    $submissions = "submissions?select=id,status&id=eq.$id"
    $files = "submission_files?select=id&submission_id=eq.$id"
    $reviews = "reviews?select=id,decision&submission_id=eq.$id"
    $originalFile = (ExpectRows $a $files 1)[0]
    ExpectDownload $a
    TestCase 'Estudiante B no puede escribir en una entrega editable de A' {
        $crossObject = "$owner/$id/$([guid]::NewGuid()).png"
        $crossFile = $file.Clone()
        $crossFile.storage_path = $crossObject
        ExpectDatabaseDenied (Request POST 'rest/v1/submission_files' $b $crossFile)
        ExpectStatus (Request POST "storage/v1/object/evidence/$crossObject" $b $png) @(400, 401, 403)
        ExpectStatus (Request GET "storage/v1/object/authenticated/evidence/$crossObject" $a) @(400, 404)
        $null = ExpectRows $a $files 1
    }
    if ((ReadJson (Progress $a 'SUBMITTED')).status -ne 'SUBMITTED') { throw 'Envío fallido.' }
    $null = ExpectRows $a $reviews 0
    Write-Host 'OK Preparación de entrega sintética'

    $case = 'Matriz de seguridad'
    TestCase 'RLS y Storage para estudiante B y docente sin asignación' {
        $null = ExpectRows $teacher $submissions 1
        $null = ExpectRows $teacher $files 1
        ExpectDownload $teacher
        foreach ($session in @($b, $otherTeacher)) {
            $null = ExpectRows $session $submissions 0
            $null = ExpectRows $session $files 0
            ExpectStatus (Request GET $download $session) @(400, 401, 403, 404)
        }
    }
    TestCase 'Acceso anónimo a datos, RPC y Storage' {
        ExpectDatabaseDenied (Request GET "rest/v1/$submissions")
        ExpectDatabaseDenied (Request GET "rest/v1/$files")
        ExpectDatabaseDenied (Request GET "rest/v1/$reviews")
        ExpectDatabaseDenied (Review $null 'APPROVED')
        ExpectStatus (Request GET $download) @(400, 401, 403, 404)
        ExpectStatus (Request GET "storage/v1/object/public/evidence/$object") @(400, 401, 403, 404)
    }
    TestCase 'Aprobación denegada a estudiante y docente sin asignación' {
        ExpectDatabaseDenied (Progress $a 'APPROVED')
        ExpectDatabaseDenied (Review $a 'APPROVED')
        ExpectDatabaseDenied (Review $otherTeacher 'APPROVED')
        $null = ExpectRows $a $reviews 0
        if ((ExpectRows $a $submissions 1)[0].status -ne 'SUBMITTED') { throw 'El estado cambió.' }
    }
    TestCase 'Docente asignado observa y aprueba tras el reenvío' {
        if ((ReadJson (Review $teacher 'OBSERVED')).status -ne 'OBSERVED') { throw 'Observación fallida.' }
        ExpectStatus (Review $teacher 'APPROVED') 400
        $null = ExpectRows $a $reviews 1
        if ((ReadJson (Progress $a 'SUBMITTED')).status -ne 'SUBMITTED') { throw 'Reenvío fallido.' }
        if ((ReadJson (Review $teacher 'APPROVED')).status -ne 'APPROVED') { throw 'Aprobación fallida.' }
        $null = ExpectRows $teacher $reviews 2
        $null = ExpectRows $b $reviews 0
        $null = ExpectRows $otherTeacher $reviews 0
    }
    TestCase 'Entrega aprobada conserva estado, historial y archivo' {
        ExpectDatabaseDenied (Progress $a 'IN_PROGRESS')
        ExpectDatabaseDenied (Progress $a 'SUBMITTED')
        ExpectStatus (Review $teacher 'OBSERVED') 400
        $newObject = "$owner/$id/$([guid]::NewGuid()).png"
        ExpectStatus (Request POST "storage/v1/object/evidence/$newObject" $a $png) @(400, 401, 403)
        $file.storage_path = $newObject
        ExpectDatabaseDenied (Request POST 'rest/v1/submission_files' $a $file)
        ExpectStatus (Request DELETE "rest/v1/submission_files?id=eq.$($originalFile.id)" $a) 204
        # Storage puede rechazar el borrado o aceptar la llamada sin borrar filas visibles.
        ExpectStatus (Request DELETE $upload $a) @(200, 204, 400, 401, 403, 404)
        ExpectDownload $a
        if ((ExpectRows $a $files 1)[0].id -ne $originalFile.id) { throw 'El archivo registrado cambió.' }
        if ((ExpectRows $a $submissions 1)[0].status -ne 'APPROVED') { throw 'La aprobación cambió.' }
        $null = ExpectRows $a $reviews 2
        ExpectStatus (Request GET "storage/v1/object/authenticated/evidence/$newObject" $a) @(400, 404)
    }
    Write-Host 'OK Matriz completa'
    exit 0
} catch {
    # Excepciones HTTP y cuerpos pueden incluir identificadores o secretos.
    Write-Host "Ejecución detenida en: $case. Se omiten detalles de la excepción."
    exit 1
}
