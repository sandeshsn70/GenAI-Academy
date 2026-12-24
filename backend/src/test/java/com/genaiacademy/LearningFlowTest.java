package com.genaiacademy;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Uses the sample content from migration V5. */
@SpringBootTest
@AutoConfigureMockMvc
class LearningFlowTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private JsonNode read(MockHttpServletRequestBuilder request, int expected) throws Exception {
        var res = mvc.perform(request).andExpect(status().is(expected)).andReturn().getResponse();
        return res.getContentAsString().isEmpty() ? null : json.readTree(res.getContentAsString());
    }

    @Test
    void guestTakesAQuizAndAnswersStayHiddenUntilSubmit() throws Exception {
        long quiz = read(get("/api/v1/assessments?kind=QUIZ"), 200).get(0).get("id").asLong();
        String id = read(post("/api/v1/assessments/" + quiz + "/attempts"), 201).get("id").asText();
        JsonNode view = read(get("/api/v1/attempts/" + id), 200);
        JsonNode q = view.get("questions").get(0);
        org.junit.jupiter.api.Assertions.assertFalse(q.has("explanation"));
        org.junit.jupiter.api.Assertions.assertFalse(q.get("options").get(0).has("correct"));
        read(put("/api/v1/attempts/" + id + "/answers/" + q.get("id").asLong()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"selected\":[" + q.get("options").get(0).get("id").asLong() + "],\"marked\":true}"), 204);
        JsonNode result = read(post("/api/v1/attempts/" + id + "/submit"), 200);
        org.junit.jupiter.api.Assertions.assertTrue(result.get("questions").get(0).has("explanation"));
        read(put("/api/v1/attempts/" + id + "/answers/" + q.get("id").asLong()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"selected\":[],\"marked\":false}"), 409);
    }

    @Test
    void attemptsBelongToTheirOwner() throws Exception {
        long quiz = read(get("/api/v1/assessments?kind=QUIZ"), 200).get(0).get("id").asLong();
        String id = read(post("/api/v1/assessments/" + quiz + "/attempts").with(user("alice").roles("STUDENT")), 201)
                .get("id").asText();
        read(get("/api/v1/attempts/" + id), 404);
        read(get("/api/v1/attempts/" + id).with(user("bob").roles("STUDENT")), 404);
        read(get("/api/v1/attempts/" + id).with(user("alice").roles("STUDENT")), 200);
    }

    @Test
    void studentFeaturesNeedSignInAndCodeRunningCanBeOff() throws Exception {
        read(get("/api/v1/me/dashboard"), 401);
        read(get("/api/v1/me/dashboard").with(user("alice").roles("STUDENT")), 200);
        long challenge = read(get("/api/v1/challenges"), 200).get(0).get("id").asLong();
        String body = "{\"language\":\"python\",\"code\":\"print(1)\",\"samplesOnly\":true}";
        read(post("/api/v1/challenges/" + challenge + "/submissions").contentType(MediaType.APPLICATION_JSON).content(body), 401);
        read(post("/api/v1/challenges/" + challenge + "/submissions").with(user("alice").roles("STUDENT"))
                .contentType(MediaType.APPLICATION_JSON).content(body), 503);
    }

    @Test
    void unverifiedClaimsOfPreviousYearQuestionsAreRejected() throws Exception {
        read(post("/api/v1/admin/questions").with(user("a").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"kind":"SINGLE","classification":"VERIFIED_PYQ","prompt":"p",
                     "options":[{"body":"a","correct":true},{"body":"b","correct":false}]}"""), 400);
    }
}
