-- Each player's best run per course, a course being a game's variant ('' for the game itself) on an arena: a row per split,
-- the time since the start in milliseconds at each point of the way that counted, numbered from 0, the finish last.
CREATE TABLE best_runs (
    player TEXT NOT NULL,
    game TEXT NOT NULL,
    variant TEXT NOT NULL,
    arena TEXT NOT NULL,
    split INTEGER NOT NULL,
    millis INTEGER NOT NULL,
    PRIMARY KEY (player, game, variant, arena, split)
);
