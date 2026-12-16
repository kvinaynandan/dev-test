package com.example.authorhistory.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.authorhistory.client.articles.Article;
import com.example.authorhistory.client.users.ArticleUser;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

class HistoryEntryResolverTest {

    @Nested
    class About {

        @Test
        void returnsAboutWhenPresent() {
            assertThat(HistoryEntryResolver.about(new ArticleUser("u", "bayesian optimist")))
                    .contains("bayesian optimist");
        }

        @ParameterizedTest
        @NullAndEmptySource
        void skipsNullOrEmptyAbout(String about) {
            assertThat(HistoryEntryResolver.about(new ArticleUser("u", about))).isEmpty();
        }

        @Test
        void returnsValueUnchanged() {
            String raw = "  line one<p>line two  ";
            assertThat(HistoryEntryResolver.about(new ArticleUser("u", raw))).contains(raw);
        }
    }

    @Nested
    class Title {

        // NULL marks a null field; '' is the empty string.
        @ParameterizedTest(name = "title={0}, story_title={1} -> {2}")
        @CsvSource(nullValues = "NULL", value = {
                "Title,      Story,  Title",
                "Title,      NULL,   Title",
                "Title,      '',     Title",
                "NULL,       Story,  Story",
                "'',         Story,  Story"
        })
        void picksTitleThenStoryTitle(String title, String storyTitle, String expected) {
            assertThat(HistoryEntryResolver.title(new Article(title, storyTitle, "a"))).contains(expected);
        }

        @ParameterizedTest(name = "title={0}, story_title={1} -> skipped")
        @CsvSource(nullValues = "NULL", value = {
                "NULL, NULL",
                "NULL, ''",
                "'',   NULL",
                "'',   ''"
        })
        void skipsRecordWhenBothMissing(String title, String storyTitle) {
            assertThat(HistoryEntryResolver.title(new Article(title, storyTitle, "a"))).isEmpty();
        }
    }
}
