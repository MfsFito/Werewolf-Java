USE werewolf;

CREATE TABLE IF NOT EXISTS player_profile_preferences (
    account_id INT NOT NULL,
    avatar_index TINYINT UNSIGNED NOT NULL DEFAULT 1,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (account_id),
    CONSTRAINT fk_profile_preferences_account
        FOREIGN KEY (account_id) REFERENCES player_accounts(account_id)
        ON DELETE CASCADE,
    CONSTRAINT chk_profile_avatar_index CHECK (avatar_index BETWEEN 1 AND 12)
) ENGINE=InnoDB;
