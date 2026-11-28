package com.vlu.freelance.config;

import com.vlu.freelance.entity.Category;
import com.vlu.freelance.entity.Location;
import com.vlu.freelance.entity.Profile;
import com.vlu.freelance.entity.User;
import com.vlu.freelance.repository.CategoryRepository;
import com.vlu.freelance.repository.LocationRepository;
import com.vlu.freelance.repository.ProfileRepository;
import com.vlu.freelance.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProfileRepository profileRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private LocationRepository locationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        log.info("==> [DataInitializer] Kiểm tra và khởi tạo dữ liệu mẫu hệ thống...");

        // 1. Khởi tạo / cập nhật tài khoản demo với mật khẩu mặc định "123"
        initUser("admin@freelance.vlu.edu.vn", "123", "ADMIN", "Quản trị viên hệ thống");
        initUser("tien.sv@student.vlu.edu.vn", "123", "STUDENT", "Đoàn Xuân Tiến (Sinh viên VLU)");
        initUser("cafegocpho@gmail.com", "123", "EMPLOYER", "Cà Phê Góc Phố Tuyển Dụng");
        initUser("tuyendung@tiemtrathangtu.vn", "123", "EMPLOYER", "Tiệm Trà Tháng Tư");

        // 2. Khởi tạo danh mục ngành nghề nếu chưa có (Category: id, name)
        if (categoryRepository.count() == 0) {
            log.info("==> [DataInitializer] Nạp danh mục ngành nghề...");
            categoryRepository.saveAll(List.of(
                    new Category(null, "Phục vụ - Nhà hàng"),
                    new Category(null, "Bán hàng - Thu ngân"),
                    new Category(null, "Gia sư - Trợ giảng"),
                    new Category(null, "Tổ chức sự kiện"),
                    new Category(null, "Giao hàng - Kho vận"),
                    new Category(null, "Lập trình viên thực tập"),
                    new Category(null, "Thiết kế đồ họa"),
                    new Category(null, "Chăm sóc khách hàng")
            ));
        }

        // 3. Khởi tạo danh mục địa điểm nếu chưa có (Location: id, city, district)
        if (locationRepository.count() == 0) {
            log.info("==> [DataInitializer] Nạp danh mục địa điểm...");
            locationRepository.saveAll(List.of(
                    new Location(null, "TP.HCM", "Quận 1"),
                    new Location(null, "TP.HCM", "Quận 3"),
                    new Location(null, "TP.HCM", "Quận 7"),
                    new Location(null, "TP.HCM", "Quận Bình Thạnh"),
                    new Location(null, "TP.HCM", "Quận Gò Vấp"),
                    new Location(null, "TP.HCM", "TP. Thủ Đức"),
                    new Location(null, "TP.HCM", "Quận 10"),
                    new Location(null, "TP.HCM", "Quận Phú Nhuận"),
                    new Location(null, "TP.HCM", "Quận Tân Bình"),
                    new Location(null, "Toàn quốc", "Làm việc từ xa (Online)")
            ));
        }

        log.info("==> [DataInitializer] Hoàn tất khởi tạo dữ liệu! Mật khẩu cho mọi tài khoản là: 123");
    }

    private void initUser(String email, String rawPassword, String role, String fullName) {
        userRepository.findByEmail(email).ifPresentOrElse(
                user -> {
                    // Cập nhật lại mật khẩu thành mã BCrypt của "123" để luôn đăng nhập được
                    user.setPasswordHash(passwordEncoder.encode(rawPassword));
                    user.setStatus("ACTIVE");
                    userRepository.save(user);

                    // Đảm bảo có profile
                    if (profileRepository.findByUserId(user.getId()).isEmpty()) {
                        profileRepository.save(new Profile(user.getId(), fullName));
                    }
                },
                () -> {
                    // Tạo mới nếu chưa có
                    User newUser = new User();
                    newUser.setEmail(email);
                    newUser.setPasswordHash(passwordEncoder.encode(rawPassword));
                    newUser.setRole(role);
                    newUser.setStatus("ACTIVE");
                    User saved = userRepository.save(newUser);

                    profileRepository.save(new Profile(saved.getId(), fullName));
                    log.info("==> [DataInitializer] Đã tạo tài khoản mặc định: {} | Role: {} | Mật khẩu: {}", email, role, rawPassword);
                }
        );
    }
}
