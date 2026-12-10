package br.com.ottimizza.pluggysync.entity;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "pluggy_connections")
@Getter
@Setter
public class PluggyConnection {

    // id do item na Pluggy.
    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "connector_id")
    private Integer connectorId;

    @Column(name = "connector_name", length = 120)
    private String connectorName;

    @Column(name = "execution_status", length = 60)
    private String executionStatus;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "information", columnDefinition = "jsonb")
    private String information;

    @Column(name = "connector_type", length = 40)
    private String connectorType;

    @Column(name = "client_user_id", length = 64)
    private String clientUserId;

    @Column(length = 40)
    private String status;

    @Column(length = 500)
    private String products;

    @Column(name = "pluggy_created_at")
    private Instant pluggyCreatedAt;

    @Column(name = "pluggy_updated_at")
    private Instant pluggyUpdatedAt;

    @Column(name = "synced_at", nullable = false)
    private Instant syncedAt;
}
