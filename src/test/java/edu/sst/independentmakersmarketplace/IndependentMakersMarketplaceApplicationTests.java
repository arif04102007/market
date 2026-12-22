package edu.sst.independentmakersmarketplace;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class IndependentMakersMarketplaceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private JsonNode createProfile(String shopName, String email, String tag) throws Exception {
        String body = """
                {"shopName":"%s","email":"%s","description":"Makes ceramic kitchenware","tags":["%s"]}
                """.formatted(shopName, email, tag);
        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.shopName").value(shopName))
                .andExpect(jsonPath("$.email").value(email))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    @Test
    void sampleWalkthroughCreateSearchAndByOwner() throws Exception {
        JsonNode profile = createProfile("Clay Studio", "clay@example.test", "ceramics");
        long ownerId = profile.get("id").asLong();

        String productBody = """
                {"name":"Glazed tea mug","description":"Handmade blue stoneware mug","tags":["drinkware"],"ownerId":%d}
                """.formatted(ownerId);
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON).content(productBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Glazed tea mug"))
                .andExpect(jsonPath("$.ownerId").value(ownerId));

        // Mixed-case complete-tag search
        mockMvc.perform(get("/api/profiles/search").param("tag", "CERAMICS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].shopName").value("Clay Studio"));
        mockMvc.perform(get("/api/listings/search").param("tag", "Drinkware"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Glazed tea mug"));

        // No matches -> empty array, not an error
        mockMvc.perform(get("/api/listings/search").param("tag", "no-such-tag"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        // Retrieve through owner (existing -> list; unknown -> 404)
        mockMvc.perform(get("/api/listings/by-owner/" + ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Glazed tea mug"));
        mockMvc.perform(get("/api/listings/by-owner/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateEmailIs409MissingIs404InvalidIs400() throws Exception {
        createProfile("Dup Studio", "dup@example.test", "wood");

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shopName\":\"Other\",\"email\":\"DUP@example.test\",\"tags\":[]}"))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/profiles/999999"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/listings/999999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shopName\":\"\",\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest());

        // Product whose owner does not exist -> 404
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Orphan\",\"ownerId\":999999}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void replaceAndPatchSemantics() throws Exception {
        JsonNode profile = createProfile("Patch Studio", "patch@example.test", "glass");
        long id = profile.get("id").asLong();

        // PATCH one field: the rest are preserved; explicit null is ignored.
        mockMvc.perform(patch("/api/profiles/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":null,\"shopName\":\"Patched Studio\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Patched Studio"))
                .andExpect(jsonPath("$.description").value("Makes ceramic kitchenware"))
                .andExpect(jsonPath("$.tags[0]").value("glass"));

        // PUT supplies the full editable state.
        mockMvc.perform(put("/api/profiles/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopName":"Replaced Studio","email":"patch@example.test","description":"Replaced","tags":["metal"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Replaced Studio"))
                .andExpect(jsonPath("$.description").value("Replaced"))
                .andExpect(jsonPath("$.tags[0]").value("metal"));

        // Patch product preserves owner/name when only description is supplied.
        String productBody = """
                {"name":"Glazed tea mug","description":"Handmade","tags":["drinkware"],"ownerId":%d}
                """.formatted(id);
        MvcResult created = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON).content(productBody))
                .andExpect(status().isCreated())
                .andReturn();
        long productId = objectMapper.readTree(created.getResponse().getContentAsString())
                .get("id").asLong();
        mockMvc.perform(patch("/api/listings/" + productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Updated description\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Glazed tea mug"))
                .andExpect(jsonPath("$.description").value("Updated description"))
                .andExpect(jsonPath("$.ownerId").value(id));
    }
}
