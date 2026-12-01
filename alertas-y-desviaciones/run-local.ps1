$env:SERVER_PORT = "8084"
$env:DB_URL = "jdbc:mariadb://localhost:3306/alertas_db"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = ""
$env:JWT_SECRET = ""
$env:ALERTAS_API_KEY = "alertas-interna-local"
$env:MEDICIONES_BASE_URL = "http://localhost:8083"

Write-Host "Ejecutando alertas-y-desviaciones en el puerto 8084"
.\mvnw.cmd spring-boot:run
