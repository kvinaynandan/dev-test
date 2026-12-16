package com.example.authorhistory.api;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.authorhistory.client.common.UpstreamClientException;
import com.example.authorhistory.service.AuthorHistoryService;
import com.example.authorhistory.service.AuthorNotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthorHistoryController.class)
class AuthorHistoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthorHistoryService service;

    @Test
    void returnsHistoryAsJsonArrayOfStrings() throws Exception {
        when(service.getAuthorHistory("coloneltcb")).thenReturn(List.of("About", "Title 1"));

        mockMvc.perform(get("/api/v1/authors/coloneltcb/history"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("[\"About\",\"Title 1\"]", JsonCompareMode.STRICT));
    }

    @Test
    void returnsEmptyArrayWhenAuthorHasNoEntries() throws Exception {
        when(service.getAuthorHistory("quiet")).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/authors/quiet/history"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void returns404ProblemForUnknownAuthor() throws Exception {
        when(service.getAuthorHistory("ghost")).thenThrow(new AuthorNotFoundException("ghost"));

        mockMvc.perform(get("/api/v1/authors/ghost/history"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Author not found"))
                .andExpect(jsonPath("$.detail").value("Author 'ghost' was not found"))
                .andExpect(jsonPath("$.author").value("ghost"))
                .andExpect(jsonPath("$.instance").value("/api/v1/authors/ghost/history"));
    }

    @Test
    void returns400ProblemForBlankAuthor() throws Exception {
        mockMvc.perform(get("/api/v1/authors/{author}/history", " "))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(service);
    }

    @Test
    void returns502ProblemWhenUpstreamFails() throws Exception {
        when(service.getAuthorHistory("coloneltcb")).thenThrow(new UpstreamClientException("down"));

        mockMvc.perform(get("/api/v1/authors/coloneltcb/history"))
                .andExpect(status().isBadGateway())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.title").value("Upstream service error"))
                .andExpect(jsonPath("$.detail", containsString("unavailable")))
                .andExpect(jsonPath("$.instance").value("/api/v1/authors/coloneltcb/history"));
    }
}
