// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

/**
 * Tracker free FOSS stub used when building with {@code -Pfoss=true}.
 * Keeps imported recipe metadata in its original language without bundling
 * proprietary Google ML Kit libraries.
 */
public final class MlKitMetadataTranslator implements ImportTranslationUtil.Translator, AutoCloseable {

    @Override
    public String identifyLanguage(String sample) {
        return "und";
    }

    @Override
    public String translate(String text, String sourceLanguage, String targetLanguage) {
        return text;
    }

    @Override
    public void close() {
        // No native clients allocated in FOSS builds.
    }
}
