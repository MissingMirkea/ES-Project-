param([string]$BaseUrl = 'http://localhost:18080')
$ErrorActionPreference = 'Stop'

function DemoSession([string]$Email) {
    $credentials = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("${Email}:FoodWise2026!"))
    $headers = @{ Authorization = "Basic $credentials"; Accept = 'application/json' }
    $session = New-Object Microsoft.PowerShell.Commands.WebRequestSession
    $identity = Invoke-RestMethod "$BaseUrl/api/session" -Headers $headers -WebSession $session
    $headers[$identity.csrfHeader] = $identity.csrfToken
    return @{ Headers = $headers; Session = $session }
}

$admin = DemoSession 'admin@foodwise.ro'
$product = @{
    name = 'Presentation API product'; category = 'Demo'
    proteinPer100g = 10; fatPer100g = 3; carbsPer100g = 4
    caloriesPer100g = 90; recommendedCutGrams = 1000; recommendedBulkGrams = 1500
}
$createdId = $null
try {
    $created = Invoke-WebRequest "$BaseUrl/api/products" -Method Post -Headers $admin.Headers -WebSession $admin.Session -ContentType 'application/json' -Body ($product | ConvertTo-Json) -UseBasicParsing
    $createdId = ($created.Content | ConvertFrom-Json).id
    Write-Output "POST /api/products: $($created.StatusCode), ID=$createdId"
    $read = Invoke-WebRequest "$BaseUrl/api/products/$createdId" -UseBasicParsing
    Write-Output "GET /api/products/$createdId : $($read.StatusCode)"
    $product.name = 'Updated presentation product'
    $product.fatPer100g = 7
    $updated = Invoke-WebRequest "$BaseUrl/api/products/$createdId" -Method Put -Headers $admin.Headers -WebSession $admin.Session -ContentType 'application/json' -Body ($product | ConvertTo-Json) -UseBasicParsing
    if (($updated.Content | ConvertFrom-Json).fatPer100g -ne 7) { throw 'Update did not persist fat.' }
    Write-Output "PUT /api/products/$createdId : $($updated.StatusCode), fat=7"

    $client = DemoSession 'client@foodwise.ro'
    try {
        Invoke-WebRequest "$BaseUrl/api/products?role=ADMIN" -Method Post -Headers $client.Headers -WebSession $client.Session -ContentType 'application/json' -Body ($product | ConvertTo-Json) -UseBasicParsing | Out-Null
        throw 'Client unexpectedly received admin access.'
    } catch {
        if ($_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 403) {
            Write-Output 'CLIENT POST with ?role=ADMIN: 403 (correctly forbidden)'
        } else { throw }
    }
    $jdbc = Invoke-RestMethod "$BaseUrl/api/database/demo" -Headers $admin.Headers -WebSession $admin.Session
    Write-Output "JDBC: $($jdbc.productCount) products in $($jdbc.database)"
    $tcp = Invoke-RestMethod "$BaseUrl/api/demo/catalog-socket" -Headers $admin.Headers -WebSession $admin.Session
    Write-Output "TCP socket: $($tcp.catalogue.productCount) products, port $($tcp.port)"
} finally {
    if ($createdId) {
        $deleted = Invoke-WebRequest "$BaseUrl/api/products/$createdId" -Method Delete -Headers $admin.Headers -WebSession $admin.Session -UseBasicParsing
        Write-Output "DELETE /api/products/$createdId : $($deleted.StatusCode)"
    }
}
Write-Output 'API demonstration passed.'
