# Tests de l'atelier 3 (scénarios 1 à 4) - PowerShell 5.1 ou 7
# Prérequis : Eureka, Candidat, Job et Candidature lancés, CANDIDAT et JOB visibles dans Eureka.
# Ports par défaut : candidature 8086, job 8082. Adapter ci-dessous si besoin.
$candidature = "http://localhost:8086/mic3/candidature"
$job         = "http://localhost:8082/jobs"

$token = (Invoke-RestMethod -Method Post -Uri "http://localhost:8180/realms/JobBoardKeycloack/protocol/openid-connect/token" -Body @{
    grant_type = "password"; client_id = "candidat-service"; client_secret = "secret-demo"
    username = "ahmed"; password = "password" }).access_token

function Call($method, $url, $body) {
    try {
        $params = @{ Method = $method; Uri = $url; UseBasicParsing = $true; Headers = @{ Authorization = "Bearer $token" } }
        if ($body) { $params.Body = $body; $params.ContentType = "application/json" }
        $r = Invoke-WebRequest @params
        return @{ Code = [int]$r.StatusCode; Body = $r.Content }
    } catch {
        $code = 0
        if ($_.Exception.Response) { $code = [int]$_.Exception.Response.StatusCode }
        return @{ Code = $code; Body = $_.ErrorDetails.Message }
    }
}

function Check($label, $result, $expected) {
    $ok = if ($result.Code -eq $expected) { "OK  " } else { "ECHEC" }
    Write-Host ("[{0}] {1} -> HTTP {2} (attendu {3})" -f $ok, $label, $result.Code, $expected)
    Write-Host ("        " + $result.Body)
}

$post = '{"candidateId":1,"jobId":1,"motivation":"Je suis tres motive par ce poste."}'

Check "1. Postuler (candidat 1, job 1)"               (Call "POST" "$candidature/applications" $post) 201
Check "2. Postuler une 2e fois au meme job"           (Call "POST" "$candidature/applications" $post) 409

Call "PATCH" "$job/2/availability?available=false" $null | Out-Null
Check "3. Postuler a un job ferme (job 2)"            (Call "POST" "$candidature/applications" '{"candidateId":1,"jobId":2,"motivation":"Test job ferme"}') 409
Call "PATCH" "$job/2/availability?available=true" $null | Out-Null

Check "4. Postuler avec un candidat inexistant (999)" (Call "POST" "$candidature/applications" '{"candidateId":999,"jobId":1,"motivation":"Test candidat inconnu"}') 404

Write-Host ""
Write-Host "Scenario 5 (manuel) : arretez Candidat, attendez son retrait d'Eureka (~90 s), puis relancez le POST : attendu 503."
Write-Host "Scenario 6 : dans la console de Candidature, cherchez les lignes ---> GET http://candidat/..."
