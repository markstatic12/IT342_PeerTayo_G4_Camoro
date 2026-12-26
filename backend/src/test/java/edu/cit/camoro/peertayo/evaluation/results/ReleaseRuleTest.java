package edu.cit.camoro.peertayo.evaluation.results;

import com.jayway.jsonpath.JsonPath;
import edu.cit.camoro.peertayo.TestHelper;
import edu.cit.camoro.peertayo.evaluation.entity.EvaluationForm;
import edu.cit.camoro.peertayo.evaluation.repository.EvaluationFormRepository;
import edu.cit.camoro.peertayo.evaluation.shared.DeadlineManagementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("BR-007: results stay with the facilitator until released")
class ReleaseRuleTest {

    @Autowired MockMvc mockMvc;
    @Autowired EvaluationFormRepository forms;
    @Autowired DeadlineManagementService deadlines;

    private String maker;
    private String ben;
    private String carla;
    private long formId;

    /** The maker and Ben both rate Carla. */
    @BeforeEach
    void setUp() throws Exception {
        var makerInfo = TestHelper.register(mockMvc, "maker@rel.com", "pass123");
        maker = TestHelper.promoteAndGetToken(mockMvc, makerInfo.token());
        var benInfo = TestHelper.register(mockMvc, "ben@rel.com", "pass123");
        ben = benInfo.token();
        var carlaInfo = TestHelper.register(mockMvc, "carla@rel.com", "pass123");
        carla = carlaInfo.token();

        String json = send(post("/api/v1/evaluations"), maker, """
                {"title":"Release Test","description":"Test","deadline":"%s","evaluationMode":"IDENTIFIED","evaluateeIds":[%d],"evaluatorIds":[%d,%d]}
                """.formatted(LocalDateTime.now().plusDays(7).format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")),
                carlaInfo.id(), makerInfo.id(), benInfo.id())).andReturn().getResponse().getContentAsString();
        formId = ((Number) JsonPath.read(json, "$.data.evaluation.id")).longValue();
    }

    @Test
    @DisplayName("Makers aren't told about their own submissions, only other people's")
    void noNotificationAboutYourself() throws Exception {
        submit(maker);
        assertEquals(List.of(), notes(maker, "SUBMISSION_RECEIVED"));
    }

    @Test
    @DisplayName("Makers hear about others, and once when every rating is in")
    void makerHearsAboutOthers() throws Exception {
        submit(ben);
        assertEquals(1, notes(maker, "SUBMISSION_RECEIVED").size());

        submit(maker);
        List<String> notes = notes(maker, "SUBMISSION_RECEIVED");
        assertEquals(2, notes.size());
        assertTrue(notes.contains("Every rating is in for 'Release Test'. You can release the results now."));
    }

    @Test
    @DisplayName("The person rated hears nothing until the release, then once")
    void oneNotificationOnRelease() throws Exception {
        submit(ben);
        submit(maker);
        assertEquals(List.of(), notes(carla, "RESULTS_PUBLISHED"));

        release(maker).andExpect(status().isOk());
        release(maker).andExpect(status().isOk());
        assertEquals(List.of("Your results for 'Release Test' are out."), notes(carla, "RESULTS_PUBLISHED"));
        send(get("/api/v1/evaluations/created"), maker, null)
                .andExpect(jsonPath("$.data.evaluations[0].resultsReleased").value(true));
    }

    @Test
    @DisplayName("There has to be something to release")
    void nothingToRelease() throws Exception {
        release(maker).andExpect(status().is4xxClientError()).andExpect(jsonPath("$.error.code").value("BR-007"));
    }

    @Test
    @DisplayName("Only the maker can release")
    void onlyTheMaker() throws Exception {
        submit(ben);
        release(ben).andExpect(status().isForbidden());
        release(TestHelper.promoteAndGetToken(mockMvc, carla)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Makers hear when a form closes with only some of its ratings")
    void closedPartWay() throws Exception {
        submit(ben);
        EvaluationForm form = forms.findById(formId).orElseThrow();
        form.setDeadline(LocalDateTime.now().minusMinutes(5));
        forms.saveAndFlush(form);

        deadlines.processDeadlineManagement();
        assertTrue(notes(maker, "SUBMISSION_RECEIVED").contains("'Release Test' has closed with 1 of 2 ratings in. You can release the results now."));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        request.header("Authorization", "Bearer " + token);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(body);
        return mockMvc.perform(request);
    }

    private ResultActions release(String token) throws Exception {
        return send(post("/api/v1/evaluations/" + formId + "/release-results"), token, null);
    }

    private void submit(String token) throws Exception {
        String json = send(get("/api/v1/evaluations/pending"), token, null).andReturn().getResponse().getContentAsString();
        List<Number> ids = JsonPath.read(json, "$.data.evaluations[*].assignmentId");
        String answers = LongStream.rangeClosed(1, 10)
                .mapToObj("{\"criteriaId\":%d,\"rating\":4}"::formatted).collect(Collectors.joining(","));
        send(post("/api/v1/evaluations/" + ids.get(0) + "/submit"), token, "{\"responses\":[" + answers + "]}")
                .andExpect(status().isOk());
    }

    private List<String> notes(String token, String type) throws Exception {
        String json = send(get("/api/v1/notifications"), token, null).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.data.notifications[?(@.type=='" + type + "')].message");
    }
}
