package com.csit321g4.triplek.eduNest.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;

@Entity
@Table(name = "dorm")
@Data
public class Dorm {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer dormId;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private Student owner;

    @Transient
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public Integer getOwnerId() {
        return owner == null ? null : owner.getStudentId();
    }

    private String name;
    private String address;
    private BigDecimal distanceToCampusKm;
    private BigDecimal basePrice;
    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;
    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;
    private String overallNoiseLevel;
    private String contactEmail;

    /** Optional photo shown on listing cards. When empty, the app shows a stock placeholder photo. */
    @Column(length = 1000)
    private String imageUrl;
}