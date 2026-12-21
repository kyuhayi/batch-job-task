CREATE TABLE IF NOT EXISTS ticket_result (
    ticket_id  BIGINT       NOT NULL PRIMARY KEY,
    customer   VARCHAR(100) NOT NULL,
    category   VARCHAR(20)  NOT NULL,
    sentiment  VARCHAR(20)  NOT NULL,
    summary    VARCHAR(500) NOT NULL
);
