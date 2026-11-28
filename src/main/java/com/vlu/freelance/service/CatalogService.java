package com.vlu.freelance.service;

import com.vlu.freelance.entity.Category;
import com.vlu.freelance.entity.Location;
import com.vlu.freelance.exception.BusinessRuleException;
import com.vlu.freelance.exception.ResourceNotFoundException;
import com.vlu.freelance.repository.CategoryRepository;
import com.vlu.freelance.repository.LocationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CatalogService {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private LocationRepository locationRepository;

    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    public List<Location> getAllLocations() {
        return locationRepository.findAll();
    }

    /**
     * FR-28: Thêm, sửa, xóa ngành nghề (Quản trị viên)
     */
    @Transactional
    public Category createCategory(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new BusinessRuleException("Tên ngành nghề không được để trống");
        }
        return categoryRepository.save(new Category(null, name.trim()));
    }

    @Transactional
    public Category updateCategory(Long id, String name) {
        Category cat = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy ngành nghề với ID: " + id));
        if (name == null || name.trim().isEmpty()) {
            throw new BusinessRuleException("Tên ngành nghề không được để trống");
        }
        cat.setName(name.trim());
        return categoryRepository.save(cat);
    }

    @Transactional
    public void deleteCategory(Long id) {
        if (!categoryRepository.existsById(id)) {
            throw new ResourceNotFoundException("Không tìm thấy ngành nghề với ID: " + id);
        }
        categoryRepository.deleteById(id);
    }

    /**
     * FR-29: Thêm, sửa, xóa địa điểm làm việc (Quản trị viên)
     */
    @Transactional
    public Location createLocation(String city, String district) {
        if (city == null || city.trim().isEmpty() || district == null || district.trim().isEmpty()) {
            throw new BusinessRuleException("Thành phố và quận/huyện không được để trống");
        }
        return locationRepository.save(new Location(null, city.trim(), district.trim()));
    }

    @Transactional
    public Location updateLocation(Long id, String city, String district) {
        Location loc = locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy địa điểm với ID: " + id));
        if (city == null || city.trim().isEmpty() || district == null || district.trim().isEmpty()) {
            throw new BusinessRuleException("Thành phố và quận/huyện không được để trống");
        }
        loc.setCity(city.trim());
        loc.setDistrict(district.trim());
        return locationRepository.save(loc);
    }

    @Transactional
    public void deleteLocation(Long id) {
        if (!locationRepository.existsById(id)) {
            throw new ResourceNotFoundException("Không tìm thấy địa điểm với ID: " + id);
        }
        locationRepository.deleteById(id);
    }
}
