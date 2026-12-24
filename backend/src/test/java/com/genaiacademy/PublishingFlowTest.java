package com.genaiacademy;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

/** Needs a PostgreSQL database; see docs/testing.md. */
@SpringBootTest
@AutoConfigureMockMvc
class PublishingFlowTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private long create(String url, String body) throws Exception {
        var res = mvc.perform(post(url).with(user("a").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        return json.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private static String lessonBody(String youtube) {
        return """
            {"title":"T","description":"","lessonNumber":1,"difficulty":"EASY","durationMinutes":10,
             "youtubeUrl":"%s","theory":"x","codeExamples":"","refLinks":""}""".formatted(youtube);
    }

    @Test
    void adminRoutesAreProtected() throws Exception {
        mvc.perform(get("/api/v1/admin/courses")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/courses").with(user("s").roles("STUDENT"))).andExpect(status().isForbidden());
    }

    @Test
    void draftIsHiddenUntilPublished() throws Exception {
        String slug = "t-" + UUID.randomUUID().toString().substring(0, 8);
        long course = create("/api/v1/admin/courses",
                "{\"slug\":\"" + slug + "\",\"title\":\"Test\",\"description\":\"\",\"status\":\"PUBLISHED\",\"position\":99}");
        long module = create("/api/v1/admin/courses/" + course + "/modules", "{\"title\":\"M\",\"position\":1}");
        long lesson = create("/api/v1/admin/modules/" + module + "/lessons", lessonBody("https://youtu.be/abcdefghijk"));
        var file = new MockMultipartFile("file", "v.html", "text/html", "<html><body>hi</body></html>".getBytes());
        mvc.perform(multipart("/api/v1/admin/lessons/" + lesson + "/visualizer").file(file).with(user("a").roles("ADMIN")))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/lessons/" + lesson)).andExpect(status().isNotFound());
        var preview = mvc.perform(get("/api/v1/admin/lessons/" + lesson).with(user("a").roles("ADMIN")))
                .andReturn().getResponse().getContentAsString();
        String url = json.readTree(preview).get("visualizerUrl").asText();
        String path = url.substring(url.indexOf("/content/"), url.indexOf('?'));
        String token = url.substring(url.indexOf("token=") + 6);
        mvc.perform(get(path)).andExpect(status().isNotFound());
        mvc.perform(get(path).param("token", token)).andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy", org.hamcrest.Matchers.startsWith("sandbox allow-scripts;")));

        mvc.perform(post("/api/v1/admin/lessons/" + lesson + "/publish").with(user("a").roles("ADMIN")))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/lessons/" + lesson)).andExpect(status().isOk())
                .andExpect(jsonPath("$.youtubeId").value("abcdefghijk"));
        mvc.perform(get(path)).andExpect(status().isOk());

        mvc.perform(delete("/api/v1/admin/courses/" + course).with(user("a").roles("ADMIN"))).andExpect(status().isNoContent());
        mvc.perform(get(path)).andExpect(status().isNotFound());
    }

    @Test
    void rejectsBadUploadAndBadYouTubeUrl() throws Exception {
        var exe = new MockMultipartFile("file", "v.exe", "text/html", "<html></html>".getBytes());
        mvc.perform(multipart("/api/v1/admin/lessons/1/visualizer").file(exe).with(user("a").roles("ADMIN")))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/admin/lessons/1").with(user("a").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                .content(lessonBody("https://evil.example/watch?v=abcdefghijk"))).andExpect(status().isBadRequest());
    }
}
