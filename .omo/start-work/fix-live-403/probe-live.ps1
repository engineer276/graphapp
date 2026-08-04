$ErrorActionPreference = "Continue"
$base = "http://localhost:8080"
$ts = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()
$email = "fixprobe$ts@test.local"
$pass = "FixProbe123!"

# 1) register on the LIVE docker backend (port 8080)
$reg = curl.exe -s -X POST "$base/api/auth/register" -H "Content-Type: application/json" -d "{`"email`":`"$email`",`"password`":`"$pass`"}"
"REGISTER: $reg"

# 2) promote to CONTRIBUTOR directly in DB
docker exec graph-mysql mysql --host=127.0.0.1 --user=graphuser --password=graphpass --database=graph_db --batch --skip-column-names --execute="UPDATE users SET role='CONTRIBUTOR' WHERE email='$email'; SELECT id,email,role FROM users WHERE email='$email';" 2>$null
"PROMOTE: $?"

# 3) login on the live backend
$login = curl.exe -s -X POST "$base/api/auth/login" -H "Content-Type: application/json" -d "{`"email`":`"$email`",`"password`":`"$pass`"}"
try { $token = ($login | ConvertFrom-Json).token; "LOGIN token len: $($token.Length)" } catch { "LOGIN FAILED: $login"; exit 1 }

# 4) available list -> categories as served by the LIVE backend
$avail = curl.exe -s "$base/api/user/algorithms/available" -H "Authorization: Bearer $token"
$parsed = $avail | ConvertFrom-Json
"AVAILABLE count: $($parsed.Count)"
"AVAILABLE categories: $((($parsed | ForEach-Object { $_.category } | Sort-Object -Unique) -join ', '))"
$algo47 = $parsed | Where-Object { $_.id -eq 47 } | Select-Object -First 1
"ALGO47: $($algo47 | ConvertTo-Json -Compress)"

# 5) execute approved contributed algorithm id=47 on graph 37 -> expect 403 on stale backend
$exec = curl.exe -s -o NUL -w "%{http_code}" -X POST "$base/api/user/algorithms/execute" -H "Content-Type: application/json" -H "Authorization: Bearer $token" -d "{`"algorithmId`":47,`"graphId`":37}"
"EXECUTE 47/37 HTTP: $exec"

# 6) owner/submitter roles for context
docker exec graph-mysql mysql --host=127.0.0.1 --user=graphuser --password=graphpass --database=graph_db --batch --skip-column-names --execute="SELECT id,email,role FROM users WHERE id IN (15,17);" 2>$null
