-- Accounts are independent from ephemeral guest/browser sessions.
CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(40) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(12) NOT NULL DEFAULT 'USER',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_users_username (username)
);

-- NULL identifies a guest's historic result, intentionally not claimable after registration.
ALTER TABLE game_players ADD COLUMN account_id BIGINT NULL;
ALTER TABLE game_players ADD CONSTRAINT fk_game_players_account
    FOREIGN KEY (account_id) REFERENCES users(id) ON DELETE SET NULL;
CREATE INDEX idx_game_players_account ON game_players(account_id, game_session_id);
