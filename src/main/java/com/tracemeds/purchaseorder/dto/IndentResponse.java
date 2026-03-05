package com.tracemeds.purchaseorder.dto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class IndentResponse {
    private String indentNumber;
    private String hospitalId;
    private String status;
    private List<IndentItemsDto> items;
}
