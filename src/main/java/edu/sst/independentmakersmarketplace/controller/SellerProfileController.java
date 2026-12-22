package edu.sst.independentmakersmarketplace.controller;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.service.SellerProfileService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/profiles")
public class SellerProfileController {

    private final SellerProfileService service;

    public SellerProfileController(SellerProfileService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<SellerProfileResponse> create(
            @Valid @RequestBody SellerProfileCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping
    public ResponseEntity<List<SellerProfileResponse>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SellerProfileResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SellerProfileResponse> replace(
            @PathVariable Long id,
            @Valid @RequestBody SellerProfileReplaceRequest request) {
        return ResponseEntity.ok(service.replace(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<SellerProfileResponse> patch(
            @PathVariable Long id,
            @Valid @RequestBody SellerProfilePatchRequest request) {
        return ResponseEntity.ok(service.patch(id, request));
    }

    @GetMapping("/search")
    public ResponseEntity<List<SellerProfileResponse>> searchByTag(
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String q) {
        String value = tag != null ? tag : q;
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Query parameter 'tag' is required");
        }
        return ResponseEntity.ok(service.searchByTag(value));
    }
}
