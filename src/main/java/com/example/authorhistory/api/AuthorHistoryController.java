package com.example.authorhistory.api;

import com.example.authorhistory.service.AuthorHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/v1/authors", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Author history", description = "Author 'about' text and article titles")
public class AuthorHistoryController {

    private final AuthorHistoryService authorHistoryService;

    public AuthorHistoryController(AuthorHistoryService authorHistoryService) {
        this.authorHistoryService = authorHistoryService;
    }

    @GetMapping("/{author}/history")
    @Operation(
            summary = "Get an author's history",
            description = "Returns the author's 'about' text (if present) followed by the title of each of "
                    + "their articles across all upstream pages. When an article has no title, its "
                    + "story_title is used; when it has neither, it is skipped.")
    @ApiResponse(responseCode = "200", description = "History entries (may be empty)",
            content = @Content(array = @ArraySchema(schema = @Schema(type = "string")),
                    examples = @ExampleObject(value = "[\"bayesian optimist\", \"Switch from Chrome to Firefox\"]")))
    @ApiResponse(responseCode = "400", description = "Author is blank",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Author not found",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "502", description = "Upstream API failed or timed out",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public List<String> getAuthorHistory(
            @Parameter(description = "Author username, e.g. coloneltcb", example = "coloneltcb")
            @PathVariable @NotBlank String author) {
        return authorHistoryService.getAuthorHistory(author);
    }
}
