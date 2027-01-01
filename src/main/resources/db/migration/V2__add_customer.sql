CREATE TABLE customer (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    login_id      VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_customer_login_id UNIQUE (login_id)
);

ALTER TABLE booking
    ADD COLUMN customer_id BIGINT NULL,
    ADD CONSTRAINT fk_booking_customer FOREIGN KEY (customer_id) REFERENCES customer (id);
