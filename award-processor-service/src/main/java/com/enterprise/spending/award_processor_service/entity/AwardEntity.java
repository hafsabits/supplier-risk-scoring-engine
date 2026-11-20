package com.enterprise.spending.award_processor_service.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

// One row per award in the "awards" table.
// The @JsonProperty names must match the keys in the harvester's AwardMessage.
@Entity
@Table(name = "awards")
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true) // don't crash if the harvester adds a field later
public class AwardEntity {

    @Id
    @JsonProperty("award_id")
    private String awardId;

    @JsonProperty("recipient_uei")
    private String recipientUei;

    @JsonProperty("recipient_name")
    private String recipientName;

    @JsonProperty("awarding_agency")
    private String awardingAgency;

    @JsonProperty("award_amount")
    private BigDecimal awardAmount;

    @JsonProperty("start_date")
    private LocalDate startDate;

    @JsonProperty("last_modified_date")
    private LocalDate lastModifiedDate;
}