package br.com.ottimizza.pluggysync.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Uma falha ao apagar um item na Pluggy. Cada tentativa que falha gera uma linha. */
@Entity
@Table(name = "pluggy_delete_fails")
@Getter
@Setter
public class PluggyDeleteFail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** id do item que não foi apagado na Pluggy. */
    @Column(name = "item_id", length = 64, nullable = false)
    private String itemId;

    /** Status HTTP devolvido pela Pluggy, ou 0 quando não houve resposta. */
    @Column(name = "http_status")
    private Integer httpStatus;

    @Column(length = 300)
    private String message;

    @Column(name = "failed_at", nullable = false)
    private Instant failedAt;
}
