CREATE TABLE property (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    name       VARCHAR(100) NOT NULL,
    created_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE room_type (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    property_id BIGINT       NOT NULL,
    name        VARCHAR(100) NOT NULL,
    price       BIGINT       NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_room_type_property FOREIGN KEY (property_id) REFERENCES property (id)
);

CREATE TABLE room_stock (
    room_type_id       BIGINT NOT NULL,
    stay_date          DATE   NOT NULL,
    total_quantity     INT    NOT NULL,
    remaining_quantity INT    NOT NULL,
    PRIMARY KEY (room_type_id, stay_date),
    CONSTRAINT fk_room_stock_room_type FOREIGN KEY (room_type_id) REFERENCES room_type (id)
);

CREATE TABLE booking (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    booking_number CHAR(15)     NOT NULL,
    property_id    BIGINT       NOT NULL,
    room_type_id   BIGINT       NOT NULL,
    guest_name     VARCHAR(100) NOT NULL,
    check_in       DATE         NOT NULL,
    check_out      DATE         NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    amount         BIGINT       NOT NULL,
    expires_at     DATETIME(6)  NOT NULL,
    created_at     DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_booking_booking_number UNIQUE (booking_number),
    CONSTRAINT fk_booking_property FOREIGN KEY (property_id) REFERENCES property (id),
    CONSTRAINT fk_booking_room_type FOREIGN KEY (room_type_id) REFERENCES room_type (id)
);

CREATE TABLE payment (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    booking_id     BIGINT      NOT NULL,
    status         VARCHAR(20) NOT NULL,
    amount         BIGINT      NOT NULL,
    transaction_id VARCHAR(64) NOT NULL,
    created_at     DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_payment_booking FOREIGN KEY (booking_id) REFERENCES booking (id)
);

CREATE TABLE admin_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    login_id      VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    property_id   BIGINT       NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_admin_user_login_id UNIQUE (login_id),
    CONSTRAINT fk_admin_user_property FOREIGN KEY (property_id) REFERENCES property (id)
);
