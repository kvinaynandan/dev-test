package com.example.authorhistory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.authorhistory.service.AuthorHistoryService;
import com.example.authorhistory.service.AuthorNotFoundException;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Calls the real https://jsonmock.hackerrank.com API. Excluded from the default build;
 * run with {@code mvn test -Plive}.
 */
@Tag("live")
@SpringBootTest
class LiveJsonMockSmokeTest {

    @Autowired
    private AuthorHistoryService service;

    @Test
    void fetchesRealHistoryForColoneltcb() {
        List<String> history = service.getAuthorHistory("coloneltcb");

        assertThat(history).hasSize(15);
        assertThat(history.getFirst()).startsWith("I work at Twilio");
    }

    @Test
    void unknownAuthorIsNotFound() {
        assertThatThrownBy(() -> service.getAuthorHistory("no-such-author-xyz"))
                .isInstanceOf(AuthorNotFoundException.class);
    }
}
