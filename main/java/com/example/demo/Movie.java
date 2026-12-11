package com.example.demo;

import java.util.List;

public record Movie(String id, String title, String genre, int runtimeMinutes, String rating,
                    String synopsis, String poster, List<String> languages, String format,
                    String releaseLabel, String interest, String backdrop) {
    public Movie(String id, String title, String genre, int runtimeMinutes, String rating,
                 String synopsis, String poster, List<String> languages, String format,
                 String releaseLabel, String interest) {
        this(id, title, genre, runtimeMinutes, rating, synopsis, poster, languages, format,
                releaseLabel, interest, "");
    }
}
