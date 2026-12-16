package com.example.authorhistory.service;

/** Raised when the requested author does not exist in {@code article_users}. */
public class AuthorNotFoundException extends RuntimeException {

    private final String author;

    public AuthorNotFoundException(String author) {
        super("Author '%s' was not found".formatted(author));
        this.author = author;
    }

    public String getAuthor() {
        return author;
    }
}
