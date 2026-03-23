package com.shopsavvy.shopshavvy.dto;


import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SearchFilters {
    private String category;
    private Double minPrice;
    private Double maxPrice;
    private String color;
    private String sortBy;
}
