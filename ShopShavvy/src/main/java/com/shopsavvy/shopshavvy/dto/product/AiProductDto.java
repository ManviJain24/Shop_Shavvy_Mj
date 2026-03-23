package com.shopsavvy.shopshavvy.dto.product;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AiProductDto {

    private String id;
    private String name;
    private String description;
    private BigDecimal price;      // display price
    private String sellerName;     // optional, flat field
}
