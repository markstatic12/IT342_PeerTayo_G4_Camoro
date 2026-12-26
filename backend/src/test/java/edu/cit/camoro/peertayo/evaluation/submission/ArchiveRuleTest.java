package edu.cit.camoro.peertayo.evaluation.submission;

import com.jayway.jsonpath.JsonPath;
import edu.cit.camoro.peertayo.TestHelper;
import edu.cit.camoro.peertayo.evaluation.entity.EvaluationForm;
import edu.cit.camoro.peertayo.evaluation.repository.EvaluationFormRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("BR-006: a form that still needs rating can't be archived")
class ArchiveRuleTest {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    @Autowired MockMvc mockMvc;
    @Autowired EvaluationFormRepository forms;

    private String facilitator;
    private String rater;
    private long formId;

    /** One rater with two people to rate. */
    @BeforeEach
    void setUp() throws Exception {
        facilitator = TestHelper.promoteAndGetToken(mockMvc, TestHelper.registerAndGetToken(mockMvc, "fac@arch.com", "pass123"));
        var raterInfo = TestHelper.register(mockMvc, "rater@arch.com", "pass123");
        rater = raterInfo.token();
        Long a = TestHelper.registerAndGetUserId(mockMvc, "a@arch.com", "pass123");
        Long b = TestHelper.registerAndGetUserId(mockMvc, "b@arch.com", "pass123");

        String json = send(post("/api/v1/evaluations"), facilitator, """
                {"title":"Archive Test","description":"Test","deadline":"%s","evaluationMode":"ANONYMOUS","evaluateeIds":[%d,%d],"evaluatorIds":[%d]}
                """.formatted(LocalDateTime.now().plusDays(7).format(FORMAT), a, b, raterInfo.id()))
                .andReturn().getResponse().getContentAsString();
        formId = ((Number) JsonPath.read(json, "$.data.evaluation.id")).longValue();
    }

    @Test
    @DisplayName("To rate: refused while the form is open, allowed after the deadline")
    void pending() throws Exception {
        refused(archivePending());

        setDeadline(LocalDateTime.now().minusDays(1));
        archivePending().andExpect(status().isOk());
        pendingCount(false, 0);
        pendingCount(true, 2);
    }

    @Test
    @DisplayName("To rate: an archived form comes back when its deadline is extended")
    void extendedFormComesBack() throws Exception {
        setDeadline(LocalDateTime.now().minusDays(1));
        archivePending().andExpect(status().isOk());

        setDeadline(LocalDateTime.now().plusDays(3));
        pendingCount(false, 2);
        pendingCount(true, 0);

        // Once rated it belongs with the current submitted forms, not the archived ones
        submitOne();
        send(get("/api/v1/evaluations/completed?archived=false"), rater, null)
                .andExpect(jsonPath("$.data.completed.forms.length()").value(1));
    }

    @Test
    @DisplayName("Submitted: refused until everyone on the form is rated")
    void completed() throws Exception {
        submitOne();
        refused(archiveCompleted());

        submitOne();
        archiveCompleted().andExpect(status().isOk());
    }

    @Test
    @DisplayName("Forms: the facilitator can't archive until all ratings are in")
    void facilitatorWaitsForRatings() throws Exception {
        refused(archiveForm());
        submitOne();
        refused(archiveForm());
        submitOne();
        archiveForm().andExpect(status().isOk()).andExpect(jsonPath("$.data.evaluation.status").value("ARCHIVED"));
    }

    @Test
    @DisplayName("Forms: the facilitator can archive an unfinished form after the deadline")
    void facilitatorAfterDeadline() throws Exception {
        setDeadline(LocalDateTime.now().minusDays(1));
        archiveForm().andExpect(status().isOk());
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        request.header("Authorization", "Bearer " + token);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(body);
        return mockMvc.perform(request);
    }

    private void refused(ResultActions result) throws Exception {
        result.andExpect(status().is4xxClientError()).andExpect(jsonPath("$.error.code").value("BR-006"));
    }

    private ResultActions archivePending() throws Exception {
        return send(post("/api/v1/evaluations/pending/" + formId + "/archive"), rater, null);
    }

    private ResultActions archiveCompleted() throws Exception {
        return send(post("/api/v1/evaluations/completed/" + formId + "/archive"), rater, null);
    }

    private ResultActions archiveForm() throws Exception {
        String deadline = forms.findById(formId).orElseThrow().getDeadline().format(FORMAT);
        return send(put("/api/v1/evaluations/" + formId), facilitator, """
                {"title":"Archive Test","description":"Test","deadline":"%s","status":"ARCHIVED"}
                """.formatted(deadline));
    }

    private void pendingCount(boolean archived, int count) throws Exception {
        send(get("/api/v1/evaluations/pending?archived=" + archived), rater, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.evaluations.length()").value(count));
    }

    private void submitOne() throws Exception {
        String json = send(get("/api/v1/evaluations/pending"), rater, null).andReturn().getResponse().getContentAsString();
        List<Number> ids = JsonPath.read(json, "$.data.evaluations[*].assignmentId");
        String answers = LongStream.rangeClosed(1, 10)
                .mapToObj("{\"criteriaId\":%d,\"rating\":4}"::formatted).collect(Collectors.joining(","));
        send(post("/api/v1/evaluations/" + ids.get(0) + "/submit"), rater, "{\"responses\":[" + answers + "]}")
                .andExpect(status().isOk());
    }

    private void setDeadline(LocalDateTime deadline) {
        EvaluationForm form = forms.findById(formId).orElseThrow();
        form.setDeadline(deadline);
        forms.saveAndFlush(form);
    }
}
