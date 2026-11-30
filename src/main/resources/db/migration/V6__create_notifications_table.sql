CREATE TABLE notifications (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    tipo VARCHAR(30) NOT NULL,
    referencia_id BIGINT NOT NULL,
    titulo VARCHAR(150) NOT NULL,
    mensagem VARCHAR(500) NOT NULL,
    lida BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_notifications_tipo CHECK (
        tipo IN ('EVENTO', 'COMUNICADO')
    ),
    CONSTRAINT chk_notifications_read_state CHECK (
        (
            lida = FALSE
            AND read_at IS NULL
        )
        OR (
            lida = TRUE
            AND read_at IS NOT NULL
        )
    )
);

CREATE INDEX idx_notifications_user_created_at ON notifications (
    user_id,
    created_at DESC,
    id DESC
);

CREATE INDEX idx_notifications_user_unread ON notifications (user_id)
WHERE
    lida = FALSE;