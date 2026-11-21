# ==========================================
# Dockerfile triển khai Module Tin Tuyển Dụng & Quản Trị
# Đề tài: Nền tảng quản lý freelance cho sinh viên VLU
# Sinh viên: Đoàn Xuân Tiến - MSSV: 2374802010493
# ==========================================

FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /app

# Copy mã nguồn và cấu hình build
COPY pom.xml .
COPY src ./src

# Cài đặt maven và build ứng dụng
RUN apk add --no-cache maven && \
    mvn clean package -DskipTests

# Stage chạy ứng dụng (JRE tối giản và bảo mật)
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Tạo user không đặc quyền để tăng tính an toàn
RUN addgroup -S vlu && adduser -S vlu -G vlu
USER vlu

COPY --from=build /app/target/*.jar app.jar

# Expose cổng 8080 cho dịch vụ Web UI và RESTful API
EXPOSE 8080

# Chạy ứng dụng với cấu hình tối ưu bộ nhớ cho môi trường container
ENTRYPOINT ["java", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.jar"]
