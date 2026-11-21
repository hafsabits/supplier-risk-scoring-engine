package com.enterprise.spending.award_processor_service.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// SUMMARY: The REST API. Turns HTTP requests into service calls and results into JSON.
//   GET /api/vendors        -> every scored vendor, highest risk first
//   GET /api/vendors/{uei}  -> one vendor's full score, reasons and agency breakdown (404 if unknown)
@RestController
@RequestMapping("/api/vendors")
public class VendorController {

    private final VendorQueryService vendorQueryService;

    public VendorController(VendorQueryService vendorQueryService) {
        this.vendorQueryService = vendorQueryService;
    }

    @GetMapping
    public List<VendorSummary> listVendors() {
        return vendorQueryService.listVendors();
    }

    @GetMapping("/{uei}")
    public ResponseEntity<VendorDetail> getVendor(@PathVariable String uei) {
        return vendorQueryService.findVendor(uei)
                .map(ResponseEntity::ok)                          // found -> 200 with JSON body
                .orElse(ResponseEntity.notFound().build());       // not found -> 404
    }
}