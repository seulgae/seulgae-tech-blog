# 개발 PC에서 dev VM(192.168.250.10)의 techblog DB에 붙는 환경 변수를 현재 PowerShell에 넣는다.
# 사용: . .\deploy\dev-env.ps1   (비밀번호 파일은 %USERPROFILE%\.config\seulgae-tech-blog\)
$ErrorActionPreference = 'Stop'

$credentialDirectory = Join-Path $env:USERPROFILE '.config\seulgae-tech-blog'

$env:SPRING_PROFILES_ACTIVE = 'local'
$env:DB_URL = 'jdbc:postgresql://192.168.250.10:5432/techblog?currentSchema=techblog'
$env:TEST_DB_URL = 'jdbc:postgresql://192.168.250.10:5432/techblog_test?currentSchema=techblog'

$env:DB_USERNAME = 'techblog_app'
$env:DB_PASSWORD = [IO.File]::ReadAllText((Join-Path $credentialDirectory 'techblog_app.password')).Trim()

$env:DB_MIGRATOR_USERNAME = 'techblog_migrator'
$env:DB_MIGRATOR_PASSWORD = [IO.File]::ReadAllText((Join-Path $credentialDirectory 'techblog_migrator.password')).Trim()

Write-Host 'Tech blog local environment loaded. Passwords are not printed.'
