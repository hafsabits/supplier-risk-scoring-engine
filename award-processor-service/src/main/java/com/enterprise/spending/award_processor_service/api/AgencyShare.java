package com.enterprise.spending.award_processor_service.api;

import java.math.BigDecimal;

// SUMMARY: How much one agency pays a vendor, in dollars and as a % of the vendor's total.
public record AgencyShare(String agency, BigDecimal dollars, double pct) {
}