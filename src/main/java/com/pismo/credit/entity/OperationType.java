package com.pismo.credit.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "operation_types")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OperationType {

    @Id
    private Integer id;

    @Column(nullable = false)
    private String description;

    @Column(name = "is_debit", nullable = false)
    private Boolean isDebit;
}