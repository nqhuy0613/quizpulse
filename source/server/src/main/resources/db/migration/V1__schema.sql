CREATE TABLE quiz_sets (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(140) NOT NULL,
    description VARCHAR(600) NOT NULL DEFAULT '',
    category VARCHAR(60) NOT NULL,
    seconds_per_question INT NOT NULL DEFAULT 15,
    published BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
);

CREATE TABLE questions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    quiz_set_id BIGINT NOT NULL,
    position INT NOT NULL,
    prompt VARCHAR(800) NOT NULL,
    option_a VARCHAR(350) NOT NULL,
    option_b VARCHAR(350) NOT NULL,
    option_c VARCHAR(350) NOT NULL,
    option_d VARCHAR(350) NOT NULL,
    correct_option INT NOT NULL,
    difficulty VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    CONSTRAINT fk_questions_quiz FOREIGN KEY (quiz_set_id) REFERENCES quiz_sets(id) ON DELETE CASCADE,
    INDEX idx_questions_quiz_position (quiz_set_id, position)
);

CREATE TABLE game_sessions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    room_code VARCHAR(8) NOT NULL,
    quiz_set_id BIGINT NOT NULL,
    quiz_title VARCHAR(140) NOT NULL,
    question_count INT NOT NULL,
    started_at DATETIME(3) NOT NULL,
    finished_at DATETIME(3) NOT NULL,
    INDEX idx_game_sessions_finished (finished_at)
);

CREATE TABLE game_players (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    game_session_id BIGINT NOT NULL,
    player_id VARCHAR(36) NOT NULL,
    nickname VARCHAR(30) NOT NULL,
    score INT NOT NULL,
    correct_count INT NOT NULL,
    answered_count INT NOT NULL,
    CONSTRAINT fk_game_players_session FOREIGN KEY (game_session_id) REFERENCES game_sessions(id) ON DELETE CASCADE,
    UNIQUE KEY uk_game_player (game_session_id, player_id)
);

CREATE TABLE game_answers (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    game_session_id BIGINT NOT NULL,
    player_id VARCHAR(36) NOT NULL,
    question_number INT NOT NULL,
    selected_option INT NOT NULL,
    correct_option INT NOT NULL,
    is_correct BOOLEAN NOT NULL,
    earned_points INT NOT NULL,
    response_ms BIGINT NOT NULL,
    submitted_at DATETIME(3) NOT NULL,
    CONSTRAINT fk_game_answers_session FOREIGN KEY (game_session_id) REFERENCES game_sessions(id) ON DELETE CASCADE,
    UNIQUE KEY uk_game_answer (game_session_id, player_id, question_number)
);
