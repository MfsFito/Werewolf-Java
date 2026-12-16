-- Skema database MySQL untuk Werewolf: Hollow Night

CREATE DATABASE IF NOT EXISTS werewolf
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE werewolf;

CREATE TABLE IF NOT EXISTS player_accounts (
    account_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    display_name VARCHAR(80) NOT NULL,
    password_hash VARBINARY(32) NOT NULL,
    password_salt VARBINARY(16) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS player_statistics (
    account_id INT PRIMARY KEY,
    total_matches INT NOT NULL DEFAULT 0,
    wins INT NOT NULL DEFAULT 0,
    losses INT NOT NULL DEFAULT 0,
    draws INT NOT NULL DEFAULT 0,
    hero_wins INT NOT NULL DEFAULT 0,
    villain_wins INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_stats_account
        FOREIGN KEY (account_id) REFERENCES player_accounts(account_id)
        ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS matches (
    match_id INT AUTO_INCREMENT PRIMARY KEY,
    source_match_id INT NOT NULL,
    winner VARCHAR(20) NULL,
    outcome VARCHAR(20) NOT NULL,
    started_at DATETIME NOT NULL,
    finished_at DATETIME NOT NULL,
    total_rounds INT NOT NULL DEFAULT 0,
    duration_seconds BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS match_participants (
    match_id INT NOT NULL,
    account_id INT NOT NULL,
    faction VARCHAR(20) NOT NULL,
    role_type VARCHAR(30) NOT NULL,
    individual_result VARCHAR(10) NOT NULL,
    PRIMARY KEY (match_id, account_id),
    CONSTRAINT fk_part_match
        FOREIGN KEY (match_id) REFERENCES matches(match_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_part_account
        FOREIGN KEY (account_id) REFERENCES player_accounts(account_id)
        ON DELETE CASCADE
);
