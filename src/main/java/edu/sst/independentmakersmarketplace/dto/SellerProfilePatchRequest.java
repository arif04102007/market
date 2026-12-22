package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;

import java.util.List;

/**
 * PATCH DTO: every field is optional.
 * A null field (omitted or explicit JSON null) is treated as "not supplied"
 * and the stored value is preserved. Send an empty array [] for tags to clear them.
 */
public class SellerProfilePatchRequest {

    private String shopName;

    @Email(message = "email must be a valid email address")
    private String email;

    private String description;
    private List<String> tags;

    public SellerProfilePatchRequest() {
    }

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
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
}
