package com.shopsavvy.shopshavvy.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopsavvy.shopshavvy.dto.SearchFilters;
import com.shopsavvy.shopshavvy.dto.product.AiProductDto;
import com.shopsavvy.shopshavvy.dto.product.AiSearchResponseDto;
import com.shopsavvy.shopshavvy.model.category.Category;
import com.shopsavvy.shopshavvy.model.product.Product;
import com.shopsavvy.shopshavvy.model.product.ProductVariation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AiProductSearchService {

    private final OllamaChatService ollamaChatService;
    private final ObjectMapper objectMapper;
    private final ProductService productService;
    private final CategoryService categoryService;

    public AiProductSearchService(OllamaChatService ollamaChatService,
                                  ObjectMapper objectMapper,
                                  ProductService productService,
                                  CategoryService categoryService) {
        this.ollamaChatService = ollamaChatService;
        this.objectMapper = objectMapper;
        this.productService = productService;
        this.categoryService = categoryService;
    }

    public AiSearchResponseDto searchWithAi(String userQuery) {
        // 1\) let LLM extract structured filters (price, color, sort, maybe category)
        String filtersJson = extractSearchFiltersJson(userQuery);
        SearchFilters filters = parseFilters(filtersJson);
        if (filters.getSortBy() == null || filters.getSortBy().isBlank()) {
            filters.setSortBy("relevance");
        }

        // 2\) tokenize query (generic: works for "mobile", "laptops", "headphones", etc.)
        String normalizedQuery = (userQuery == null ? "" : userQuery.toLowerCase(Locale.ROOT));
        List<String> queryTokens = Arrays.stream(normalizedQuery.split("\\s+"))
                .filter(t -> t != null && !t.trim().isEmpty())
                .toList();

        // 3\) category detection from tokens if LLM did not already set one
        if (filters.getCategory() == null || filters.getCategory().isBlank()) {
            Optional<Category> matchedCategory = queryTokens.stream()
                    .map(categoryService::findCategoryForToken)
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .findFirst();

            matchedCategory.ifPresent(cat -> filters.setCategory(cat.getName()));
        }
        log.info("Matched category: {}", filters.getCategory());

        // 4\) get variations
        List<ProductVariation> variations;
        if (filters.getCategory() != null && !filters.getCategory().isBlank()) {
            // category found -> ProductService should restrict products to this category
            variations = productService.searchByFilters(filters);
        } else {
            // no category -> search globally (implement accordingly in ProductService)
            variations = productService.searchByFilters(filters);
        }

        log.info("Variations found after DB search: {}", variations.size());
        // 5\) apply variation-level filter/ranking based on name/description + other filters
        List<ProductVariation> filteredVariations =
                applyFilterLogicOnVariations(variations, filters, userQuery);
        log.info("Variations remaining after applying filter logic: {}", filteredVariations.size());

        // 6\) dedupe to products
        List<Product> resultProducts = filteredVariations.stream()
                .map(ProductVariation::getProduct)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        // 7\) AI explanation
        String explanation = buildAiExplanation(userQuery, resultProducts, filters);

        // 8\) map to DTOs
        List<AiProductDto> productDtos = resultProducts.stream()
                .map(this::toAiProductDto)
                .toList();

        return AiSearchResponseDto.builder()
                .query(userQuery)
                .filters(filters)
                .products(productDtos)
                .aiExplanation(explanation)
                .build();
    }

    private List<ProductVariation> applyFilterLogicOnVariations(List<ProductVariation> variations,
                                                                SearchFilters filters,
                                                                String userQuery) {

        String normalizedQuery = (userQuery == null ? "" : userQuery.toLowerCase(Locale.ROOT));
        List<String> queryTokens = Arrays.stream(normalizedQuery.split("\\s+"))
                .filter(t -> t != null && !t.trim().isEmpty())
                .collect(Collectors.toList());

        List<ProductVariation> filtered = variations.stream()
                .filter(v -> {
                    if (v.getProduct() == null) {
                        return false;
                    }
                    Product p = v.getProduct();
                    BigDecimal price = v.getPrice();

                    if (filters.getMinPrice() != null && price != null &&
                            price.doubleValue() < filters.getMinPrice()) {
                        return false;
                    }
                    if (filters.getMaxPrice() != null && price != null &&
                            price.doubleValue() > filters.getMaxPrice()) {
                        return false;
                    }

                    String name = (p.getName() == null ? "" : p.getName()).toLowerCase(Locale.ROOT);
                    String desc = (p.getDescription() == null ? "" : p.getDescription()).toLowerCase(Locale.ROOT);

                    if (filters.getColor() != null && !filters.getColor().isBlank()) {
                        String wantedColor = filters.getColor().toLowerCase(Locale.ROOT);
                        if (!name.contains(wantedColor) && !desc.contains(wantedColor)) {
                            return false;
                        }
                    }

                    if (!queryTokens.isEmpty()) {
                        boolean anyMatch = queryTokens.stream()
                                .anyMatch(t -> name.contains(t) || desc.contains(t));
                        if (!anyMatch) {
                            return false;
                        }
                    }

                    return true;
                })
                .collect(Collectors.toList());

        if (!queryTokens.isEmpty()) {
            filtered.sort((a, b) -> {
                int scoreB = matchScore(b.getProduct(), queryTokens);
                int scoreA = matchScore(a.getProduct(), queryTokens);
                return Integer.compare(scoreB, scoreA); // desc
            });
        }

        return filtered;
    }

    private int matchScore(Product p, List<String> tokens) {
        if (p == null) {
            return 0;
        }
        String name = (p.getName() == null ? "" : p.getName()).toLowerCase(Locale.ROOT);
        String desc = (p.getDescription() == null ? "" : p.getDescription()).toLowerCase(Locale.ROOT);

        int score = 0;
        for (String t : tokens) {
            if (name.contains(t) || desc.contains(t)) {
                score++;
            }
        }
        return score;
    }

    private AiProductDto toAiProductDto(Product p) {
        BigDecimal price = findDisplayPrice(p);
        String sellerName = (p.getSeller() != null)
                ? p.getSeller().getFirstName() + " " + p.getSeller().getLastName()
                : null;

        return AiProductDto.builder()
                .id(p.getId())
                .name(p.getName())
                .description(p.getDescription())
                .price(price)
                .sellerName(sellerName)
                .build();
    }

    private String extractSearchFiltersJson(String userQuery) {
        String systemPrompt = """
            You are a JSON API for ecommerce product search.
            Extract filters from user text and return ONLY compact JSON:
            {
              "category": "string or null",
              "minPrice": number or null,
              "maxPrice": number or null,
              "color": "string or null",
              "sortBy": "price_asc" | "price_desc" | "relevance" | null
            }
            Do not add any explanation, just the JSON object.
            """;

        String fullPrompt = systemPrompt + "\nUser query: " + userQuery;
        return ollamaChatService.chat("phi3:mini", fullPrompt);
    }

    private String buildAiExplanation(String userQuery,
                                      List<Product> products,
                                      SearchFilters filters) {

        String productsSummary = products.stream()
                .limit(10)
                .map(p -> {
                    BigDecimal price = findDisplayPrice(p);
                    String priceText = (price != null) ? "₹" + price : "price not available";
                    return String.format("%s [%s]", p.getName(), priceText);
                })
                .collect(Collectors.joining("; "));

        String promptText = """
        You are an assistant that explains ecommerce search results.

        User search query: "%s"
        Parsed filters (JSON): %s
        Matching products (up to 10, name and price): %s

        Rules:
        - Only talk about the products listed in "Matching products".
        - Do not invent or assume any other products, brands, or past queries.
        - If the product list is empty, say clearly that no products were found for this query and filters.
        - If there are products, in 2-3 short sentences explain:
          * how they relate to the query and filters (category, price range, color, etc.),
          * which ones are the best matches and why.
        - Be concise and neutral, avoid marketing language.
        """.formatted(userQuery, safeToJson(filters), productsSummary);

        return ollamaChatService.chat("phi3:mini", promptText);
    }

    private SearchFilters parseFilters(String filtersJson) {
        try {
            return objectMapper.readValue(filtersJson, SearchFilters.class);
        } catch (Exception e) {
            SearchFilters filters = new SearchFilters();
            filters.setSortBy("relevance");
            return filters;
        }
    }

    private BigDecimal findDisplayPrice(Product product) {
        if (product.getProductVariations() == null || product.getProductVariations().isEmpty()) {
            return null;
        }

        Optional<ProductVariation> maybeVariation = product.getProductVariations().stream()
                .filter(ProductVariation::isActive)
                .filter(v -> v.getPrice() != null)
                .min(Comparator.comparing(ProductVariation::getPrice));

        return maybeVariation.map(ProductVariation::getPrice).orElse(null);
    }

    private String safeToJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }
}
