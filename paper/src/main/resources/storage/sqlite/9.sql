-- What each player did per arena, of all time, so a stat that depends on the map, such as a fastest lap, has a board per
-- arena. arena is the arena's id as the matches store it. 'played' and 'wins' are stats here too, as per day. Rows carry
-- how their amounts make one and show, as in the other totals.
CREATE TABLE player_arena_stats (
    player TEXT NOT NULL,
    game TEXT NOT NULL,
    variant TEXT NOT NULL,
    arena TEXT NOT NULL,
    stat TEXT NOT NULL,
    amount INTEGER NOT NULL,
    aggregate TEXT NOT NULL,
    unit TEXT NOT NULL,
    PRIMARY KEY (player, game, variant, arena, stat)
);

-- The matches played so far, from the history; a stat combines as its totals say, and is added up if it has none. As in
-- migration 6, matches whose totals an admin has since reset come back here. Accepted, once.
INSERT INTO player_arena_stats (player, game, variant, arena, stat, amount, aggregate, unit)
SELECT s.player, m.game, m.variant, m.arena, s.stat,
    CASE COALESCE(k.aggregate, 'sum') WHEN 'lowest' THEN MIN(s.amount) WHEN 'highest' THEN MAX(s.amount) ELSE SUM(s.amount) END,
    COALESCE(k.aggregate, 'sum'), COALESCE(k.unit, 'count')
FROM match_stats s
JOIN matches m ON m.id = s.match_id
LEFT JOIN (SELECT game, stat, MAX(aggregate) AS aggregate, MAX(unit) AS unit FROM player_stat_totals GROUP BY game, stat) k
    ON k.game = m.game AND k.stat = s.stat
GROUP BY s.player, m.game, m.variant, m.arena, s.stat;

INSERT INTO player_arena_stats (player, game, variant, arena, stat, amount, aggregate, unit)
SELECT p.player, m.game, m.variant, m.arena, 'played', COUNT(*), 'sum', 'count'
FROM match_players p JOIN matches m ON m.id = p.match_id
GROUP BY p.player, m.game, m.variant, m.arena;

INSERT INTO player_arena_stats (player, game, variant, arena, stat, amount, aggregate, unit)
SELECT p.player, m.game, m.variant, m.arena, 'wins', COUNT(*), 'sum', 'count'
FROM match_players p JOIN matches m ON m.id = p.match_id
WHERE p.place = 1
GROUP BY p.player, m.game, m.variant, m.arena;
