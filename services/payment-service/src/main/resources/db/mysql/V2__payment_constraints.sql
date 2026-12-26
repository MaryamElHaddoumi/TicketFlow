-- V2 - Payment data integrity constraints

ALTER TABLE payments
    ADD CONSTRAINT chk_payments_amount
    CHECK (amount > 0);

ALTER TABLE payment_attempts
    ADD CONSTRAINT fk_payment_attempts_payment
    FOREIGN KEY (payment_id)
    REFERENCES payments(id)
    ON DELETE CASCADE;
