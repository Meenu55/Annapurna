// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ShortVideoImportUrlTest {

    @Test
    public void shortsVariantsResolveToTheSameWatchUrl() {
        String id = "aB3_dE5-fG7";
        String base = "https://www.youtube.com/shorts/" + id;
        String query = "?feature=share&si=abc123";

        for (String url : new String[]{base, base + "/", base + query, base + "/" + query}) {
            assertEquals(url, LinkParserUtil.SOURCE_YOUTUBE, LinkParserUtil.detectSource(url));
            assertTrue(url, LinkParserUtil.isValidYouTubeVideoUrl(url));
            assertEquals(url, id, LinkParserUtil.extractYouTubeId(url));
            assertEquals(url, "https://www.youtube.com/watch?v=" + id,
                    LinkParserUtil.normalizeWebUrl(url));
        }
    }

    @Test
    public void reelVariantsResolveToTheSameCanonicalReel() {
        String base = "https://www.instagram.com/reel/C9xYz123abc";
        String query = "?igsh=abc123&utm_medium=share";

        for (String url : new String[]{base, base + "/", base + query, base + "/" + query}) {
            assertEquals(url, LinkParserUtil.SOURCE_INSTAGRAM, LinkParserUtil.detectSource(url));
            assertTrue(url, LinkParserUtil.isValidInstagramPostUrl(url));
            assertEquals(url, base + "/", LinkParserUtil.normalizeWebUrl(url));
        }
    }

    @Test
    public void lookalikeHostsCannotStartAShortsImport() {
        String path = "/shorts/aB3_dE5-fG7?feature=share";
        for (String host : new String[]{"youtube.com.example.org", "notyoutube.com"}) {
            String url = "https://" + host + path;
            assertEquals(url, LinkParserUtil.SOURCE_LOCAL, LinkParserUtil.detectSource(url));
            assertFalse(url, LinkParserUtil.isValidYouTubeVideoUrl(url));
            assertNull(url, LinkParserUtil.extractYouTubeId(url));
        }
    }

    @Test
    public void lookalikeHostsCannotStartAReelImport() {
        String path = "/reel/C9xYz123abc/?igsh=abc123";
        for (String host : new String[]{"instagram.com.example.org", "notinstagram.com"}) {
            String url = "https://" + host + path;
            assertEquals(url, LinkParserUtil.SOURCE_LOCAL, LinkParserUtil.detectSource(url));
            assertFalse(url, LinkParserUtil.isValidInstagramPostUrl(url));
        }
    }
}
