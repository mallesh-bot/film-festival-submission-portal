package edu.sst.filmfestivalsubmissionportal;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:test")
@AutoConfigureMockMvc
class FilmFestivalSubmissionPortalApplicationTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    FilmEntryRepository entries;
    @Autowired
    FilmmakerProfileRepository profiles;

    int miraId;
    int marketId;

    @BeforeEach
    void createSample() throws Exception {
        entries.deleteAll();
        profiles.deleteAll();
        miraId = idOf(send(post("/api/profiles"), """
                {"name":"Mira Sen","email":"mira@example.test",
                 "bio":"Independent documentary filmmaker","tags":["documentary"]}""")
                .andExpect(status().isCreated()));
        marketId = idOf(send(post("/api/listings"), """
                {"title":"Night Market","synopsis":"Short documentary about an evening market",
                 "tags":["short-film"],"ownerId":%d}""".formatted(miraId))
                .andExpect(status().isCreated()));
    }

    @Test
    void listsAndFindsBothRecords() throws Exception {
        mvc.perform(get("/api/profiles")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/listings")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/profiles/" + miraId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("mira@example.test"));
        mvc.perform(get("/api/listings/" + marketId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerId").value(miraId))
                .andExpect(jsonPath("$.owner").doesNotExist());
    }

    @Test
    void searchIgnoresCaseAndMatchesTheWholeTag() throws Exception {
        for (String url : new String[] {"/api/profiles/search?tag=DocuMentary", "/api/listings/search?tag=SHORT-Film"}) {
            mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        }
        for (String url : new String[] {"/api/profiles/search?tag=docu", "/api/listings/search?tag=short"}) {
            mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        }
        mvc.perform(get("/api/profiles/search?tag= ")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/listings/search")).andExpect(status().isBadRequest());
    }

    @Test
    void sameTagInDifferentCaseIsStoredOnce() throws Exception {
        send(patch("/api/profiles/" + miraId), """
                {"tags":["Drama","drama"," DRAMA "]}""")
                .andExpect(status().isOk()).andExpect(jsonPath("$.tags", hasSize(1)));
        mvc.perform(get("/api/profiles/search?tag=drama")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void findsListingsByOwner() throws Exception {
        mvc.perform(get("/api/listings/by-owner/" + miraId)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Night Market"));
        mvc.perform(get("/api/listings/by-owner/999999")).andExpect(status().isNotFound());

        int newId = idOf(send(post("/api/profiles"), """
                {"name":"No Films","email":"none@example.test"}""").andExpect(status().isCreated()));
        mvc.perform(get("/api/listings/by-owner/" + newId)).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void putReplacesEverythingButTheId() throws Exception {
        send(put("/api/profiles/" + miraId), """
                {"id":12345,"name":"Mira S","email":"MIRA@example.test","bio":"","tags":[]}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(miraId))
                .andExpect(jsonPath("$.name").value("Mira S"))
                .andExpect(jsonPath("$.tags", hasSize(0)));
        send(put("/api/listings/" + marketId), """
                {"title":"Day Market","synopsis":"New","tags":["feature"],"ownerId":%d}""".formatted(miraId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(marketId))
                .andExpect(jsonPath("$.tags[0]").value("feature"));
        send(put("/api/profiles/" + miraId), """
                {"name":"Only name"}""").andExpect(status().isBadRequest());
        send(put("/api/listings/" + marketId), """
                {"title":"Only title"}""").andExpect(status().isBadRequest());
    }

    @Test
    void patchKeepsMissingAndNullFields() throws Exception {
        send(patch("/api/profiles/" + miraId), """
                {"bio":"Updated bio","name":null}""").andExpect(status().isOk());
        mvc.perform(get("/api/profiles/" + miraId))
                .andExpect(jsonPath("$.bio").value("Updated bio"))
                .andExpect(jsonPath("$.name").value("Mira Sen"))
                .andExpect(jsonPath("$.email").value("mira@example.test"))
                .andExpect(jsonPath("$.tags[0]").value("documentary"));

        send(patch("/api/listings/" + marketId), """
                {"title":"Night Market 2","tags":null}""").andExpect(status().isOk());
        mvc.perform(get("/api/listings/" + marketId))
                .andExpect(jsonPath("$.title").value("Night Market 2"))
                .andExpect(jsonPath("$.synopsis").value("Short documentary about an evening market"))
                .andExpect(jsonPath("$.tags[0]").value("short-film"))
                .andExpect(jsonPath("$.ownerId").value(miraId));
    }

    @Test
    void rejectsInvalidInput() throws Exception {
        String[] badProfiles = {"{}", "not json", """
                {"name":" ","email":"a@example.test"}""", """
                {"name":"A","email":"not-an-email"}""", """
                {"name":"A","email":"a@example.test","tags":[" "]}"""};
        for (String body : badProfiles) {
            send(post("/api/profiles"), body).andExpect(status().isBadRequest());
        }
        send(post("/api/listings"), """
                {"title":"No owner"}""").andExpect(status().isBadRequest());
        send(patch("/api/profiles/" + miraId), """
                {"name":" "}""").andExpect(status().isBadRequest());
        send(patch("/api/listings/" + marketId), """
                {"title":""}""").andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void missingRecordsAndOwnersReturn404() throws Exception {
        for (String url : new String[] {"/api/profiles/999999", "/api/listings/999999"}) {
            mvc.perform(get(url)).andExpect(status().isNotFound());
            send(patch(url), "{}").andExpect(status().isNotFound());
        }
        send(post("/api/listings"), """
                {"title":"Lost","ownerId":999999}""").andExpect(status().isNotFound());
        send(patch("/api/listings/" + marketId), """
                {"ownerId":999999}""").andExpect(status().isNotFound());
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        send(post("/api/profiles"), """
                {"name":"Copy","email":"MIRA@Example.test"}""").andExpect(status().isConflict());
        int otherId = idOf(send(post("/api/profiles"), """
                {"name":"Other","email":"other@example.test"}"""));
        send(patch("/api/profiles/" + otherId), """
                {"email":"mira@example.test"}""").andExpect(status().isConflict());
        send(put("/api/profiles/" + otherId), """
                {"name":"Other","email":"mira@example.test","bio":"","tags":[]}""").andExpect(status().isConflict());
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private int idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }
}
