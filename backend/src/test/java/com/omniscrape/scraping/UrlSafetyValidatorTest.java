package com.omniscrape.scraping;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class UrlSafetyValidatorTest {
    private final UrlSafetyValidator validator = new UrlSafetyValidator();

    @Test
    void rejectsNonHttpProtocols() {
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate("file:///etc/passwd"));
    }

    @Test
    void rejectsLoopbackAddress() {
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate("http://127.0.0.1"));
    }

    @Test
    void rejectsCloudMetadataAddress() {
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate("http://169.254.169.254/latest/meta-data"));
    }

    @Test
    void rejectsCredentialsEmbeddedInUrl() {
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate("https://user:pass@example.com"));
    }

    @Test
    void rejectsLocalhostName() {
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate("http://localhost:8080"));
    }
    @Test
    void rejectsNonStandardWebPorts() {
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate("http://example.com:8080"));
    }

}
