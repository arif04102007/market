package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Service
@Transactional
public class SellerProfileService {

    private final SellerProfileRepository repository;

    public SellerProfileService(SellerProfileRepository repository) {
        this.repository = repository;
    }

    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        requireNonBlank(request.getShopName(), "shopName");
        requireNonBlank(request.getEmail(), "email");
        checkEmailAvailable(request.getEmail().trim(), null);

        SellerProfile profile = new SellerProfile();
        profile.setShopName(request.getShopName().trim());
        profile.setEmail(request.getEmail().trim());
        profile.setDescription(request.getDescription());
        profile.setTags(normalizeTags(request.getTags()));
        return toResponse(repository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<SellerProfileResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SellerProfileResponse findById(Long id) {
        return toResponse(findOr404(id));
    }

    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        SellerProfile profile = findOr404(id);
        requireNonBlank(request.getShopName(), "shopName");
        requireNonBlank(request.getEmail(), "email");
        checkEmailAvailable(request.getEmail().trim(), profile.getId());

        profile.setShopName(request.getShopName().trim());
        profile.setEmail(request.getEmail().trim());
        profile.setDescription(request.getDescription());
        profile.setTags(normalizeTags(request.getTags()));
        return toResponse(repository.save(profile));
    }

    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        SellerProfile profile = findOr404(id);

        // Explicit null = not supplied: only non-null fields are applied.
        if (request.getShopName() != null) {
            requireNonBlank(request.getShopName(), "shopName");
            profile.setShopName(request.getShopName().trim());
        }
        if (request.getEmail() != null) {
            requireNonBlank(request.getEmail(), "email");
            checkEmailAvailable(request.getEmail().trim(), profile.getId());
            profile.setEmail(request.getEmail().trim());
        }
        if (request.getDescription() != null) {
            profile.setDescription(request.getDescription());
        }
        if (request.getTags() != null) {
            profile.setTags(normalizeTags(request.getTags()));
        }
        return toResponse(repository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<SellerProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            return List.of();
        }
        return repository.findDistinctByTag(tag.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    // ---- helpers ----

    private SellerProfile findOr404(Long id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "id is required");
        }
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "SellerProfile not found: " + id));
    }

    private void checkEmailAvailable(String email, Long excludingId) {
        repository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (excludingId == null || !existing.getId().equals(excludingId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "A seller profile with email " + email + " already exists");
            }
        });
    }

    private void requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must not be blank");
        }
    }

    private List<String> normalizeTags(List<String> tags) {
        if (tags == null) {
            return new ArrayList<>();
        }
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String tag : tags) {
            if (tag != null && !tag.isBlank()) {
                unique.add(tag.trim());
            }
        }
        return new ArrayList<>(unique);
    }

    private SellerProfileResponse toResponse(SellerProfile profile) {
        return new SellerProfileResponse(
                profile.getId(),
                profile.getShopName(),
                profile.getEmail(),
                profile.getDescription(),
                profile.getTags());
    }
}
