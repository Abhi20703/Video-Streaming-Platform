package com.video_streaming.streamingservice;

import com.video_streaming.streamingservice.service.PlaylistPathValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class PlaylistPathValidatorTest {

    private final PlaylistPathValidator validator = new PlaylistPathValidator();

    @Test
    void allowsPlaylistInsideTheMoviesFolder() {
        assertDoesNotThrow(() ->
                validator.validate("abc-123", "encoded/abc-123/720p/playlist.m3u8"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "encoded/other-movie/720p/playlist.m3u8",
            "encoded/abc-123/../other-movie/master.m3u8",
            "raw/abc-123/video.mp4",
            "encoded/abc-123/720p/segment0.ts"
    })
    void rejectsPathsOutsideTheMoviesPlaylists(String path) {
        assertThrows(ResponseStatusException.class,
                () -> validator.validate("abc-123", path));
    }
}