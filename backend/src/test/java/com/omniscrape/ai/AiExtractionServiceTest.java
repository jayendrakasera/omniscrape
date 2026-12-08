package com.omniscrape.ai;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.omniscrape.website.WebsiteCrawler;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class AiExtractionServiceTest {
    @Test
    void disabledProviderDoesNotCrawlOrCallExternalService() {
        WebsiteCrawler crawler = mock(WebsiteCrawler.class);
        AiProperties properties = new AiProperties(
                false, "https://api.openai.com/v1", "", "gpt-4o-mini", Duration.ofSeconds(5));
        AiExtractionService service = new AiExtractionService(properties, crawler, new ObjectMapper());

        assertThrows(AiExtractionService.AiNotConfiguredException.class,
                () -> service.extract("https://example.com", 1, "Extract the title"));
        verifyNoInteractions(crawler);
    }
}
