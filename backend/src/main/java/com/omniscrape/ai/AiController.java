package com.omniscrape.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {
    private final AiExtractionService service;

    public AiController(AiExtractionService service) {
        this.service = service;
    }

    @PostMapping("/extract")
    public AiExtractionService.AiExtractionResponse extract(@Valid @RequestBody Request request) {
        return service.extract(request.url(), request.maxPages(), request.instruction());
    }

    public record Request(
            @NotBlank String url,
            @Min(1) @Max(3) int maxPages,
            @NotBlank @Size(max = 2000) String instruction
    ) {}
}
