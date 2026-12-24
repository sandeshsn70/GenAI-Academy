package com.genaiacademy;

import static org.junit.jupiter.api.Assertions.*;

import com.genaiacademy.common.ApiException;
import com.genaiacademy.content.YouTube;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class YouTubeTest {
    @ParameterizedTest
    @ValueSource(strings = {"https://www.youtube.com/watch?v=abcdefghijk", "https://youtu.be/abcdefghijk?t=10",
            "youtube.com/shorts/abcdefghijk", "https://www.youtube.com/watch?list=x&v=abcdefghijk",
            "https://www.youtube.com/live/abcdefghijk"})
    void accepts(String url) {
        assertEquals("abcdefghijk", YouTube.parseId(url));
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://vimeo.com/1", "https://youtube.com.evil.com/watch?v=abcdefghijk", "javascript:alert(1)"})
    void rejects(String url) {
        assertThrows(ApiException.class, () -> YouTube.parseId(url));
    }
}
