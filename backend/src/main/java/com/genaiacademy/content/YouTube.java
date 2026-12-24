package com.genaiacademy.content;

import com.genaiacademy.common.ApiException;
import java.util.regex.Pattern;

public final class YouTube {
    private YouTube() {}

    private static final Pattern URL = Pattern.compile(
            "^(?:https?://)?(?:(?:www\\.|m\\.)?youtube\\.com/(?:watch\\?(?:[^#]*&)?v=|embed/|shorts/|live/)"
            + "|youtu\\.be/|(?:www\\.)?youtube-nocookie\\.com/embed/)([A-Za-z0-9_-]{11})(?:[?&#/].*)?$");

    /** Returns the video id, or null for a blank input. */
    public static String parseId(String url) {
        if (url == null || url.isBlank()) return null;
        var m = URL.matcher(url.trim());
        if (!m.matches()) throw ApiException.badRequest("Not a recognised YouTube video URL");
        return m.group(1);
    }
}
