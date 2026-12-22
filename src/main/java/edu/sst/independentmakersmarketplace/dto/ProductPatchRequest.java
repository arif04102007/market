package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

/**
 * PATCH DTO: every field is optional.
 * A null field (omitted or explicit JSON null) is treated as "not supplied"
 * and the stored value is preserved. Send an empty array [] for tags to clear them.
 */
public class ProductPatchRequest {

    private String name;
    private String description;
    private List<String> tags;
    private Long ownerId;

    public ProductPatchRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
