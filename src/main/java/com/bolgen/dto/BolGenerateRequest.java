package com.bolgen.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class BolGenerateRequest {

    // ── Header ────────────────────────────────────────────────────────────────
    @NotBlank
    private String shipper;

    private String destinationLine1;
    private String destinationLine2;
    private String destinationLine3;

    @NotBlank
    private String date;          // Display string e.g. "2026-07-11"

    private String po;            // Purchase Order number

    /** FREEZER, COOLER, or OTHER */
    private String storageType;

    // ── Line Items ─────────────────────────────────────────────────────────────
    @NotNull
    @Size(min = 1, message = "At least one line item is required")
    @Valid
    private List<LineItem> lineItems;

    // ── Summary (auto-calculated on frontend but accepted from client) ─────────
    private Integer totalCases;
    private Double  totalWeightLb;

    // ── Time ──────────────────────────────────────────────────────────────────
    private String timeOfPickUp;
    private String timeOfDelivery;

    // ── Checklist ─────────────────────────────────────────────────────────────
    private boolean packingIsClean;
    private boolean labelsApplied;
    private boolean tempIsAcceptable;
    private boolean countAndWeight;
    private boolean packagingNotBroken;
    private boolean msc;
    private boolean receivedInGoodOrder;

    // ── Carrier / Signature ────────────────────────────────────────────────────
    private String pcpApproved;
    private String signature;
    private String nameOfCarrier;
    private String driversPrintNameSign;
    private String consignee;

    // ── Bottom ────────────────────────────────────────────────────────────────
    private String truckTemperaturePreLoading;

    // ── Formatting (optional, from PDF editor toolbar) ────────────────────────
    /** Font size in points for body text. Defaults to 10 if null. */
    private Integer fontSize;

    /** Hex text color e.g. "#ff0000". Defaults to black if null or invalid. */
    private String textColor;
}
