-- How each stat's amounts make one, so the rows say it themselves, also for a game that is no longer loaded or one another
-- plugin keeps: aggregate is 'sum' (added up), 'lowest' or 'highest' (the best is kept, such as a fastest lap), and unit how
-- an amount shows: 'count', 'millis' or 'hundredths'. A stat's rows are written as the stat is declared at the time, so a
-- stat that changes how it combines needs its stats reset to make sense again.
ALTER TABLE player_stat_totals ADD COLUMN aggregate TEXT NOT NULL DEFAULT 'sum';
ALTER TABLE player_stat_totals ADD COLUMN unit TEXT NOT NULL DEFAULT 'count';
ALTER TABLE player_daily_stats ADD COLUMN aggregate TEXT NOT NULL DEFAULT 'sum';
ALTER TABLE player_daily_stats ADD COLUMN unit TEXT NOT NULL DEFAULT 'count';
