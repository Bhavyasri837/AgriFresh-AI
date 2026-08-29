package com.agrifresh.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/** A farm owned/operated by a User (typically role FARMER). */
@Entity
@Table(
    name = "farms",
    indexes = {
        @Index(name = "idx_farms_owner_id", columnList = "owner_id")
    }
)
@Getter
@Setter
@ToString(exclude = "owner")
@EqualsAndHashCode(callSuper = false, of = "id")
public class Farm extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @NotBlank
    @Size(max = 150)
    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Size(max = 150)
    @Column(name = "village", length = 150)
    private String village;

    @Size(max = 150)
    @Column(name = "district", length = 150)
    private String district;

    @Size(max = 100)
    @Column(name = "state", length = 100)
    private String state;

    @Size(max = 10)
    @Column(name = "pincode", length = 10)
    private String pincode;

    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;
}
