package com.video_streaming.streamingservice.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class PlaylistPathValidator {

    public void validate(String movieId, String path) {
        if (movieId == null || !movieId.matches("[A-Za-z0-9-]+")) {
            throw reject("Invalid movie id");
        }
        String requiredPrefix = "encoded/" + movieId + "/";
        if (path == null
                || !path.startsWith(requiredPrefix)
                || !path.endsWith(".m3u8")
                || path.contains("..")
                || path.contains("\\")
                || path.contains("//")) {
            throw reject("Invalid playlist path");
        }
    }

    private ResponseStatusException reject(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}