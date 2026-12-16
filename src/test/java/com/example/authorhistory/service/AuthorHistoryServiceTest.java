package com.example.authorhistory.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.authorhistory.client.articles.Article;
import com.example.authorhistory.client.articles.ArticleClient;
import com.example.authorhistory.client.common.UpstreamClientException;
import com.example.authorhistory.client.users.ArticleUser;
import com.example.authorhistory.client.users.ArticleUserClient;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthorHistoryServiceTest {

    private static final String AUTHOR = "coloneltcb";

    @Mock
    private ArticleUserClient articleUserClient;

    @Mock
    private ArticleClient articleClient;

    @InjectMocks
    private AuthorHistoryService service;

    @Test
    void returnsAboutFollowedByTitlesInOrder() {
        when(articleUserClient.findByUsername(AUTHOR)).thenReturn(Optional.of(new ArticleUser(AUTHOR, "About me")));
        when(articleClient.findAllByAuthor(AUTHOR)).thenReturn(List.of(
                new Article("First", null, AUTHOR),
                new Article(null, "Second from story", AUTHOR),
                new Article("", null, AUTHOR),
                new Article("Third", "ignored story", AUTHOR)));

        assertThat(service.getAuthorHistory(AUTHOR))
                .containsExactly("About me", "First", "Second from story", "Third");
    }

    @Test
    void omitsEmptyAbout() {
        when(articleUserClient.findByUsername(AUTHOR)).thenReturn(Optional.of(new ArticleUser(AUTHOR, "")));
        when(articleClient.findAllByAuthor(AUTHOR)).thenReturn(List.of(new Article("Only", null, AUTHOR)));

        assertThat(service.getAuthorHistory(AUTHOR)).containsExactly("Only");
    }

    @Test
    void returnsEmptyListWhenAuthorExistsButHasNothingToReport() {
        when(articleUserClient.findByUsername(AUTHOR)).thenReturn(Optional.of(new ArticleUser(AUTHOR, null)));
        when(articleClient.findAllByAuthor(AUTHOR)).thenReturn(List.of(new Article(null, null, AUTHOR)));

        assertThat(service.getAuthorHistory(AUTHOR)).isEmpty();
    }

    @Test
    void throwsNotFoundAndSkipsArticleLookupForUnknownAuthor() {
        when(articleUserClient.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getAuthorHistory("ghost"))
                .isInstanceOf(AuthorNotFoundException.class)
                .hasMessageContaining("ghost")
                .extracting(ex -> ((AuthorNotFoundException) ex).getAuthor()).isEqualTo("ghost");
        verifyNoInteractions(articleClient);
    }

    @Test
    void propagatesUpstreamFailureWithoutPartialResult() {
        when(articleUserClient.findByUsername(AUTHOR)).thenReturn(Optional.of(new ArticleUser(AUTHOR, "About")));
        when(articleClient.findAllByAuthor(AUTHOR)).thenThrow(new UpstreamClientException("boom"));

        assertThatThrownBy(() -> service.getAuthorHistory(AUTHOR)).isInstanceOf(UpstreamClientException.class);
    }

    @Test
    void returnsUnmodifiableList() {
        when(articleUserClient.findByUsername(AUTHOR)).thenReturn(Optional.of(new ArticleUser(AUTHOR, "About")));
        when(articleClient.findAllByAuthor(AUTHOR)).thenReturn(List.of());

        assertThatThrownBy(() -> service.getAuthorHistory(AUTHOR).add("x"))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
