package com.shopsavvy.shopshavvy.dto.product;

import com.shopsavvy.shopshavvy.dto.SearchFilters;
import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AiSearchResponseDto {

    private String query;
    private SearchFilters filters;
    private List<AiProductDto> products;
    private String aiExplanation;
}
