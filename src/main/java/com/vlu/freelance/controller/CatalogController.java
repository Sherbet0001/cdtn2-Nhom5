package com.vlu.freelance.controller;

import com.vlu.freelance.entity.Category;
import com.vlu.freelance.entity.Location;
import com.vlu.freelance.service.CatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Catalog Module", description = "Danh mục ngành nghề và địa điểm (FR-09, FR-28, FR-29)")
public class CatalogController {

    @Autowired
    private CatalogService catalogService;

    @GetMapping("/categories")
    @Operation(summary = "Lấy danh sách tất cả ngành nghề (FR-09)")
    public ResponseEntity<List<Category>> getCategories() {
        return ResponseEntity.ok(catalogService.getAllCategories());
    }

    @PostMapping("/categories")
    @Operation(summary = "Thêm ngành nghề mới (FR-28) - Admin")
    public ResponseEntity<Category> createCategory(@RequestBody Map<String, String> body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createCategory(body.get("name")));
    }

    @PutMapping("/categories/{id}")
    @Operation(summary = "Cập nhật ngành nghề (FR-28) - Admin")
    public ResponseEntity<Category> updateCategory(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(catalogService.updateCategory(id, body.get("name")));
    }

    @DeleteMapping("/categories/{id}")
    @Operation(summary = "Xóa ngành nghề (FR-28) - Admin")
    public ResponseEntity<Void> deleteCategory(@PathVariable Long id) {
        catalogService.deleteCategory(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/locations")
    @Operation(summary = "Lấy danh sách tất cả địa điểm làm việc (FR-09)")
    public ResponseEntity<List<Location>> getLocations() {
        return ResponseEntity.ok(catalogService.getAllLocations());
    }

    @PostMapping("/locations")
    @Operation(summary = "Thêm địa điểm làm việc mới (FR-29) - Admin")
    public ResponseEntity<Location> createLocation(@RequestBody Map<String, String> body) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(catalogService.createLocation(body.get("city"), body.get("district")));
    }

    @PutMapping("/locations/{id}")
    @Operation(summary = "Cập nhật địa điểm làm việc (FR-29) - Admin")
    public ResponseEntity<Location> updateLocation(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(catalogService.updateLocation(id, body.get("city"), body.get("district")));
    }

    @DeleteMapping("/locations/{id}")
    @Operation(summary = "Xóa địa điểm làm việc (FR-29) - Admin")
    public ResponseEntity<Void> deleteLocation(@PathVariable Long id) {
        catalogService.deleteLocation(id);
        return ResponseEntity.noContent().build();
    }
}
