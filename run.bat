@echo off
chcp 65001 >nul
echo ===============================================================================
echo   CHUYEN DE TOT NGHIEP 2 - HE THONG QUAN LY FREELANCE SINH VIEN VLU
echo   Sinh vien: Doan Xuan Tien - MSSV: 2374802010493
echo   BUOI 9: Trien khai va Chay ung dung doc lap
echo ===============================================================================
echo.

cd /d "%~dp0"

echo [1/3] Kiem tra ket noi CSDL MySQL (XAMPP / Service)...
netstat -ano | findstr :3306 >nul
if %errorlevel% neq 0 (
    echo [CANH BAO] Cong 3306 chua mo. Dang khoi dong MySQL tu XAMPP...
    if exist "C:\xampp\mysql_start.bat" (
        call "C:\xampp\mysql_start.bat"
    ) else (
        echo Vui long mo XAMPP Control Panel va Start MySQL!
    )
) else (
    echo [OK] MySQL dang chay tai port 3306.
)
echo.

echo [2/3] Kiem tra Java Runtime Environment...
java -version
if %errorlevel% neq 0 (
    echo [LOI] Khong tim thay Java! Vui long cai dat JDK 17 tro len.
    pause
    exit /b 1
)
echo.

echo [3/3] Khoi chay he thong Spring Boot tren port 8080...
echo - Giao dien Web: http://localhost:8080
echo - Swagger Docs:  http://localhost:8080/swagger-ui.html
echo - Tai khoan Admin: admin@freelance.vlu.edu.vn  (Mat khau: 123)
echo - Tai khoan SV:    tien.sv@student.vlu.edu.vn  (Mat khau: 123)
echo.
echo ===============================================================================
echo Dang khoi dong may chu... Nhan Ctrl+C de dung.
echo ===============================================================================

REM Uu tien chay bang Maven Wrapper hoac mvn neu co
if exist "mvnw.cmd" (
    call mvnw.cmd spring-boot:run
) else (
    mvn spring-boot:run
)

if %errorlevel% neq 0 (
    echo.
    echo [HUONG DAN] Neu may chua cai Maven CLI trong PATH, ban co the:
    echo 1. Chay truc tiep class JobApplication.java trong VS Code / Eclipse / IntelliJ.
    echo 2. Hoac su dung Docker: docker-compose up --build
)
pause
