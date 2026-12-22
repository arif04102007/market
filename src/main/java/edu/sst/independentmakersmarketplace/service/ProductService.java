package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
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
public class ProductService {

    private final ProductRepository repository;
    private final SellerProfileRepository sellerProfileRepository;

    public ProductService(ProductRepository repository,
                          SellerProfileRepository sellerProfileRepository) {
        this.repository = repository;
        this.sellerProfileRepository = sellerProfileRepository;
    }

    public ProductResponse create(ProductCreateRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        requireNonBlank(request.getName(), "name");
        SellerProfile owner = findOwnerOr404(request.getOwnerId());

        Product product = new Product();
        product.setName(request.getName().trim());
        product.setDescription(request.getDescription());
        product.setTags(normalizeTags(request.getTags()));
        product.setOwner(owner);
        return toResponse(repository.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return toResponse(findOr404(id));
    }

    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        Product product = findOr404(id);
        requireNonBlank(request.getName(), "name");
        SellerProfile owner = findOwnerOr404(request.getOwnerId());

        product.setName(request.getName().trim());
        product.setDescription(request.getDescription());
        product.setTags(normalizeTags(request.getTags()));
        product.setOwner(owner);
        return toResponse(repository.save(product));
    }

    public ProductResponse patch(Long id, ProductPatchRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        Product product = findOr404(id);

        // Explicit null = not supplied: only non-null fields are applied.
        if (request.getName() != null) {
            requireNonBlank(request.getName(), "name");
            product.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            product.setDescription(request.getDescription());
        }
        if (request.getTags() != null) {
            product.setTags(normalizeTags(request.getTags()));
        }
        if (request.getOwnerId() != null) {
            product.setOwner(findOwnerOr404(request.getOwnerId()));
        }
        return toResponse(repository.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            return List.of();
        }
        return repository.findDistinctByTag(tag.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findByOwnerId(Long ownerId) {
        // Owner must exist first: unknown owner -> 404, existing owner with no listings -> []
        findOwnerOr404(ownerId);
        return repository.findByOwner_Id(ownerId).stream()
                .map(this::toResponse)
                .toList();
    }

    // ---- helpers ----

    private Product findOr404(Long id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "id is required");
        }
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Product not found: " + id));
    }

    private SellerProfile findOwnerOr404(Long ownerId) {
        if (ownerId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ownerId is required");
        }
        return sellerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "SellerProfile (owner) not found: " + ownerId));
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

    private ProductResponse toResponse(Product product) {
        Long ownerId = product.getOwner() == null ? null : product.getOwner().getId();
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getTags(),
                ownerId);
    }
}
