package com.bolgen.dto;

import lombok.Data;

@Data
public class LineItem {

    private String lotNoMarking;
    private Integer quantity;
    private Integer packed;
    private Double netWeightPerCase;
    private Double totalLb;   // quantity * netWeightPerCase (may be overridden by user)
    private String size;
    private String description;
}
