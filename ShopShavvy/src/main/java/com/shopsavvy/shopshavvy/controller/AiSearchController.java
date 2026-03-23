package com.shopsavvy.shopshavvy.controller;

import com.shopsavvy.shopshavvy.dto.product.AiSearchResponseDto;
import com.shopsavvy.shopshavvy.service.AiProductSearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/ai/search")
public class AiSearchController {

    private final AiProductSearchService aiProductSearchService;

    public AiSearchController(AiProductSearchService aiProductSearchService) {
        this.aiProductSearchService = aiProductSearchService;
    }

    public static class AiSearchRequestDto {
        private String query;

        public String getQuery() {
            return query;
        }

        public void setQuery(String query) {
            this.query = query;
        }
    }

    @PostMapping
    public ResponseEntity<AiSearchResponseDto> search(@RequestBody AiSearchRequestDto request) {
        AiSearchResponseDto response = aiProductSearchService.searchWithAi(request.getQuery());
        return ResponseEntity.ok(response);
    }
}

