package org.acme.infra.panache.models;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.acme.domain.enums.PixTransactionStatusEnum;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "pix_payment")
public class PanachePixPayment extends PanacheEntityBase {

    @Id
    public UUID id;

    @Column(nullable = false)
    public String pixKey;

    @Column(nullable = false)
    public BigDecimal amount;

    public String debitAccount;
    public String remittanceInformation;

    public Long transactionId;
    public String endToEndId;
    public String celcoinCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public PixTransactionStatusEnum status;
}
