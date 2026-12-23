SET search_path TO project;

TRUNCATE TABLE
    performs, played_for, player_positions, players, competes_in,
    real_life_event_topics, bet_selections, transactions, bets,
    bet_options, betting_markets, messages, chat_rooms, disputes, mutes,
    matches, real_life_events, events, seasons, clubs, competitions,
    sports, real_life_topics, topics, customers, employees, users
RESTART IDENTITY CASCADE;

INSERT INTO users (user_id, email, username, password, date_of_birth) VALUES
(1,  'anna.admin@betting.example',  'admin_anna',    'hash_9f2a41c7', '1985-03-12'),
(2,  'marko.mod@betting.example',   'mod_marko',     'hash_71b3d0e5', '1990-07-25'),
(3,  'ivana.odds@betting.example',  'odds_ivana',    'hash_c44e8a92', '1992-11-02'),
(4,  'petar.k@mail.example',        'petar_k',       'hash_a1d90b33', '1995-01-18'),
(5,  'sara.m@mail.example',         'sara_m',        'hash_5e7c2f18', '1998-06-30'),
(6,  'nikola.t@mail.example',       'nikola_t',      'hash_08bb61d4', '1989-09-09'),
(7,  'elena.d@mail.example',        'elena_d',       'hash_d2f4a7c0', '2000-12-21'),
(8,  'filip.s@mail.example',        'filip_s',       'hash_3c19e8b6', '1993-04-05'),
(9,  'nina.reports@betting.example','reporter_nina', 'hash_6b2e90f1', '1994-02-08'),
(10, 'luka.p@mail.example',         'luka_p',        'hash_e83a1c57', '1997-10-14'),
(11, 'mia.j@mail.example',          'mia_j',         'hash_47d5b2a9', '2002-05-27'),
(12, 'david.v@mail.example',        'david_v',       'hash_b90f6e34', '1986-08-19');

INSERT INTO employees (user_id, role) VALUES
(1, 'admin'),
(2, 'moderator'),
(3, 'odds_manager'),
(9, 'event_reporter');

INSERT INTO customers (user_id, balance, daily_limit) VALUES
(4,   97.00, 100.00),
(5,   25.00,  50.00),
(6,   62.58, 200.00),
(7,  150.00, 500.00),
(8,   60.00, 100.00),
(10, 156.00,   NULL),
(11,  30.00, 100.00),
(12,  25.00,   NULL);

INSERT INTO topics (topic_id, name) VALUES
(1, 'Football'),
(2, 'Basketball'),
(3, 'Politics'),
(4, 'Economy');

INSERT INTO sports (topic_id)           VALUES (1), (2);
INSERT INTO real_life_topics (topic_id) VALUES (3), (4);

INSERT INTO competitions (competition_id, name, type, country, sport_id) VALUES
(1, 'Premier League',         'league',     'England', 1),
(2, 'La Liga',                'league',     'Spain',   1),
(3, 'UEFA Champions League',  'tournament', NULL,      1);

INSERT INTO seasons (season_id, name, start_date, end_date, competition_id) VALUES
(1, '2026/27', '2026-08-15', '2027-05-25', 1),
(2, '2026/27', '2026-08-16', '2027-05-30', 2),
(3, '2026/27', '2026-09-15', '2027-06-06', 3);

INSERT INTO clubs (club_id, name, logo, country, stadium) VALUES
(1, 'Arsenal',          'https://betting.example/logos/arsenal.png',     'England', 'Emirates Stadium'),
(2, 'Chelsea',          'https://betting.example/logos/chelsea.png',     'England', 'Stamford Bridge'),
(3, 'Real Madrid',      'https://betting.example/logos/real_madrid.png', 'Spain',   'Santiago Bernabeu'),
(4, 'FC Barcelona',     'https://betting.example/logos/barcelona.png',   'Spain',   'Estadi Olimpic Lluis Companys'),
(5, 'Manchester City',  'https://betting.example/logos/man_city.png',    'England', 'Etihad Stadium');

INSERT INTO competes_in (season_id, club_id) VALUES
(1, 1), (1, 2), (1, 5),
(2, 3), (2, 4),
(3, 1), (3, 3), (3, 4), (3, 5);

INSERT INTO players (player_id, first_name, last_name, date_of_birth, nationality) VALUES
(1, 'Bukayo',   'Saka',       '2001-09-05', 'England'),
(2, 'Declan',   'Rice',       '1999-01-14', 'England'),
(3, 'Cole',     'Palmer',     '2002-05-06', 'England'),
(4, 'Erling',   'Haaland',    '2000-07-21', 'Norway'),
(5, 'Vinicius', 'Junior',     '2000-07-12', 'Brazil'),
(6, 'Jude',     'Bellingham', '2003-06-29', 'England'),
(7, 'Lamine',   'Yamal',      '2007-07-13', 'Spain'),
(8, 'Robert',   'Lewandowski','1988-08-21', 'Poland'),
(9, 'David', 'Raya', '1995-09-15', 'Spain'),
(10, 'William', 'Saliba', '2001-03-24', 'France'),
(11, 'Gabriel', 'Magalhaes', '1997-12-19', 'Brazil'),
(12, 'Ben', 'White', '1997-10-08', 'England'),
(13, 'Jurrien', 'Timber', '2001-06-17', 'Netherlands'),
(14, 'Martin', 'Odegaard', '1998-12-17', 'Norway'),
(15, 'Mikel', 'Merino', '1996-06-22', 'Spain'),
(16, 'Gabriel', 'Martinelli', '2001-06-18', 'Brazil'),
(17, 'Kai', 'Havertz', '1999-06-11', 'Germany'),
(18, 'Leandro', 'Trossard', '1994-12-04', 'Belgium'),
(19, 'Gabriel', 'Jesus', '1997-04-03', 'Brazil'),
(20, 'Riccardo', 'Calafiori', '2002-05-19', 'Italy'),
(21, 'Robert', 'Sanchez', '1997-11-18', 'Spain'),
(22, 'Reece', 'James', '1999-12-08', 'England'),
(23, 'Levi', 'Colwill', '2003-02-26', 'England'),
(24, 'Wesley', 'Fofana', '2000-12-17', 'France'),
(25, 'Marc', 'Cucurella', '1998-07-22', 'Spain'),
(26, 'Moises', 'Caicedo', '2001-11-02', 'Ecuador'),
(27, 'Enzo', 'Fernandez', '2001-01-17', 'Argentina'),
(28, 'Pedro', 'Neto', '2000-03-09', 'Portugal'),
(29, 'Jamie', 'Gittens', '2004-08-08', 'England'),
(30, 'Joao', 'Pedro', '2001-09-26', 'Brazil'),
(31, 'Malo', 'Gusto', '2003-05-19', 'France'),
(32, 'Liam', 'Delap', '2003-02-08', 'England'),
(33, 'Romeo', 'Lavia', '2004-01-06', 'Belgium');

INSERT INTO player_positions (player_id, position) VALUES
(1, 'Right Winger'), (1, 'Forward'),
(2, 'Midfielder'),
(3, 'Attacking Midfielder'), (3, 'Right Winger'),
(4, 'Striker'),
(5, 'Left Winger'),
(6, 'Midfielder'), (6, 'Attacking Midfielder'),
(7, 'Right Winger'),
(8, 'Striker'),
(9, 'Goalkeeper'),
(10, 'Defender'),
(11, 'Defender'),
(12, 'Defender'),
(13, 'Defender'),
(14, 'Midfielder'), (14, 'Attacking Midfielder'),
(15, 'Midfielder'),
(16, 'Left Winger'),
(17, 'Forward'), (17, 'Attacking Midfielder'),
(18, 'Left Winger'), (18, 'Forward'),
(19, 'Striker'),
(20, 'Defender'),
(21, 'Goalkeeper'),
(22, 'Defender'),
(23, 'Defender'),
(24, 'Defender'),
(25, 'Defender'),
(26, 'Midfielder'),
(27, 'Midfielder'),
(28, 'Right Winger'), (28, 'Left Winger'),
(29, 'Left Winger'),
(30, 'Forward'), (30, 'Striker'),
(31, 'Defender'),
(32, 'Striker'),
(33, 'Midfielder');

INSERT INTO played_for (player_id, club_id, start_date, end_date) VALUES
(1, 1, '2019-07-01', NULL),
(2, 1, '2023-07-15', NULL),
(3, 5, '2020-07-01', '2023-09-01'),
(3, 2, '2023-09-01', NULL),
(4, 5, '2022-07-01', NULL),
(5, 3, '2018-07-12', NULL),
(6, 3, '2023-06-14', NULL),
(7, 4, '2023-07-01', NULL),
(8, 4, '2022-07-19', NULL),
(9, 1, '2023-08-15', NULL),
(10, 1, '2019-07-25', NULL),
(11, 1, '2020-09-01', NULL),
(12, 1, '2021-07-30', NULL),
(13, 1, '2023-07-14', NULL),
(14, 1, '2021-08-20', NULL),
(15, 1, '2024-08-27', NULL),
(16, 1, '2019-07-02', NULL),
(17, 1, '2023-06-28', NULL),
(18, 1, '2023-01-20', NULL),
(19, 1, '2022-07-04', NULL),
(20, 1, '2024-07-29', NULL),
(21, 2, '2023-08-05', NULL),
(22, 2, '2018-07-01', NULL),
(23, 2, '2021-07-01', NULL),
(24, 2, '2022-08-31', NULL),
(25, 2, '2022-08-05', NULL),
(26, 2, '2023-08-14', NULL),
(27, 2, '2023-01-31', NULL),
(28, 2, '2024-08-11', NULL),
(29, 2, '2025-07-05', NULL),
(30, 2, '2025-07-02', NULL),
(31, 2, '2023-01-29', NULL),
(32, 2, '2025-06-04', NULL),
(33, 2, '2023-08-18', NULL);

INSERT INTO events (event_id, name, description, status, start_time, entered_by) VALUES
(1, 'Arsenal vs Chelsea',           'Premier League matchday 10',          'finished',  '2026-11-02 16:30', 9),
(2, 'Manchester City vs Arsenal',   'Premier League matchday 17',          'scheduled', '2026-12-20 17:30', 9),
(3, 'Real Madrid vs FC Barcelona',  'El Clasico, La Liga matchday 9',      'finished',  '2026-10-26 21:00', 9),
(4, 'FC Barcelona vs Arsenal',      'Champions League league phase',       'scheduled', '2026-12-15 21:00', 9),
(5, 'Central bank interest rate decision December 2026',
                                    'Will the central bank cut the base rate?', 'finished',  '2026-11-20 09:00', 1),
(6, 'Parliament adopts 2027 budget','Will the 2027 budget be adopted by 31 Dec 2026?', 'live', '2026-11-25 09:00', 1),
(7, 'Chelsea vs Manchester City',   'Premier League matchday 14. Cancelled because of a frozen pitch.', 'cancelled', '2026-11-29 17:30', 9),
(8, 'FC Barcelona vs Real Madrid',  'La Liga matchday 16. Postponed by the league, new date to be announced.', 'postponed', '2026-12-13 21:00', 9),
(9, 'Inflation below 3% in November 2026',
                                    'Will the statistics office report yearly inflation below 3% for November 2026?', 'finished', '2026-11-01 09:00', 1),
(10, 'Real Madrid vs Manchester City', 'Champions League league phase',      'live', CURRENT_TIMESTAMP - INTERVAL '75' MINUTE, 9);

INSERT INTO matches (event_id, round, home_score, away_score, season_id, home_club_id, away_club_id) VALUES
(1, 'Matchday 10', 2, 1, 1, 1, 2),
(2, 'Matchday 17', NULL, NULL, 1, 5, 1),
(3, 'Matchday 9',  1, 1, 2, 3, 4),
(4, 'League phase - Matchday 6', NULL, NULL, 3, 4, 1),
(7, 'Matchday 14', NULL, NULL, 1, 2, 5),
(8, 'Matchday 16', NULL, NULL, 2, 4, 3),
(10, 'League phase - Matchday 7', 1, 1, 3, 3, 5);

INSERT INTO real_life_events (event_id, location, rules, resolution_deadline, resolution_source,
                              closes_at, resolved_at, outcome_note, resolved_by) VALUES
(5, 'National Bank', 'Resolves YES if the base rate is lowered at the December meeting.',
    '2026-12-06 12:00', 'Official central bank press release',
    '2026-12-03 23:59', '2026-12-05 10:00', 'Base rate held at 4.00%, no cut.', 9),
(6, 'National Parliament', 'Resolves YES if the budget law is published in the official gazette by 31 Dec 2026.',
    '2027-01-05 12:00', 'Official gazette',
    '2026-12-30 23:59', NULL, NULL, NULL),
(9, NULL, 'Resolves YES if the final report of the statistics office shows yearly inflation below 3.0% for November 2026.',
    '2026-12-08 23:59', 'Statistics office monthly report',
    '2026-11-30 23:59', '2026-12-04 12:00',
    'First resolved NO from the preliminary figure. Re-resolved YES after dispute 3 was accepted: the final report shows 2.8%.', 9);

INSERT INTO real_life_event_topics (event_id, topic_id) VALUES
(5, 4),
(6, 3),
(6, 4),
(9, 4);

INSERT INTO performs (match_id, player_id, club_id, started, minutes, yellow_cards, red_card, goals, assists) VALUES
(1, 1, 1, TRUE,  90, 0, FALSE, 1, 1),
(1, 2, 1, TRUE,  90, 1, FALSE, 1, 0),
(1, 3, 2, TRUE,  85, 0, FALSE, 1, 0),
(3, 5, 3, TRUE,  90, 0, FALSE, 1, 0),
(3, 6, 3, TRUE,  78, 1, FALSE, 0, 0),
(3, 7, 4, TRUE,  90, 0, FALSE, 0, 1),
(3, 8, 4, TRUE,  88, 0, FALSE, 1, 0),
(1, 9, 1, TRUE, 90, 0, FALSE, 0, 0),
(1, 10, 1, TRUE, 90, 0, FALSE, 0, 0),
(1, 11, 1, TRUE, 90, 1, FALSE, 0, 0),
(1, 12, 1, TRUE, 90, 0, FALSE, 0, 0),
(1, 13, 1, TRUE, 80, 0, FALSE, 0, 0),
(1, 14, 1, TRUE, 90, 0, FALSE, 0, 0),
(1, 15, 1, TRUE, 90, 0, FALSE, 0, 0),
(1, 16, 1, TRUE, 65, 0, FALSE, 0, 0),
(1, 17, 1, TRUE, 75, 0, FALSE, 0, 0),
(1, 18, 1, FALSE, 25, 0, FALSE, 0, 0),
(1, 19, 1, FALSE, 15, 0, FALSE, 0, 0),
(1, 20, 1, FALSE, 10, 0, FALSE, 0, 0),
(1, 21, 2, TRUE, 90, 0, FALSE, 0, 0),
(1, 22, 2, TRUE, 60, 0, FALSE, 0, 0),
(1, 23, 2, TRUE, 90, 0, FALSE, 0, 0),
(1, 24, 2, TRUE, 90, 1, FALSE, 0, 0),
(1, 25, 2, TRUE, 90, 0, FALSE, 0, 0),
(1, 26, 2, TRUE, 70, 2, TRUE, 0, 0),
(1, 27, 2, TRUE, 90, 0, FALSE, 0, 0),
(1, 28, 2, TRUE, 90, 0, FALSE, 0, 0),
(1, 29, 2, TRUE, 90, 0, FALSE, 0, 0),
(1, 30, 2, TRUE, 65, 0, FALSE, 0, 0),
(1, 31, 2, FALSE, 30, 0, FALSE, 0, 0),
(1, 32, 2, FALSE, 25, 0, FALSE, 0, 0),
(1, 33, 2, FALSE, 5, 0, FALSE, 0, 0),
(10, 5, 3, TRUE,  60, 0, FALSE, 1, 0),
(10, 6, 3, TRUE,  60, 0, FALSE, 0, 1),
(10, 4, 5, TRUE,  60, 0, FALSE, 1, 0);

INSERT INTO chat_rooms (chat_id, status, created_at, event_id) VALUES
(1, 'closed',   '2026-10-30 09:00', 1),
(2, 'archived', '2026-10-20 09:00', 3),
(3, 'closed',   '2026-11-25 09:00', 5),
(4, 'open',     '2026-12-01 09:00', 2);

INSERT INTO messages (chat_id, message_id, content, sent_at, sender_id, removed_by) VALUES
(1, 1, 'Big match tonight, who are you backing?',                       '2026-11-02 14:10', 4,  NULL),
(1, 2, 'Arsenal all the way, 2-1 for me.',                              '2026-11-02 14:15', 5,  NULL),
(1, 3, '[offensive content removed by moderator]',                      '2026-11-02 14:20', 8,  2),
(2, 1, 'Clasico always ends in a draw lately.',                         '2026-10-26 19:30', 6,  NULL),
(3, 1, 'I think the bank will hold the rate this time.',                '2026-11-30 11:00', 7,  NULL),
(4, 1, 'City at home are favourites, but Arsenal won the last one.',    '2026-12-05 10:15', 6,  NULL),
(4, 2, 'Took the cash out on my Arsenal bet, the odds dropped a lot.',  '2026-12-08 18:05', 6,  NULL),
(4, 3, 'Free betting tips in my channel, message me!!!',                '2026-12-08 19:00', 12, 2);

INSERT INTO betting_markets (market_id, name, description, status, event_id, created_by) VALUES
(1,  'Match Winner',  'Result after 90 minutes',          'settled',   1, 3),
(2,  'Total Goals',   'Over / under 2.5 goals',           'settled',   1, 3),
(3,  'Match Winner',  'Result after 90 minutes',          'settled',   3, 3),
(4,  'Budget adopted by 31 Dec', 'Will the budget be adopted in time?', 'open', 6, 3),
(5,  'Rate cut',      'Will the base rate be cut?',       'settled',   5, 3),
(6,  'Match Winner',  'Result after 90 minutes',          'settled',   7, 3),
(7,  'Match Winner',  'Result after 90 minutes',          'open',      2, 3),
(8,  'Match Winner',  'Result after 90 minutes',          'suspended', 8, 3),
(9,  'Inflation below 3%', 'Will November inflation be below 3%?', 'settled', 9, 3),
(10, 'Match Winner',  'Result after 90 minutes',          'open',      4, 3);

INSERT INTO bet_options (option_id, name, odds, result, market_id) VALUES
(1,  'Arsenal win',         2.10, 'won',     1),
(2,  'Draw',                3.40, 'lost',    1),
(3,  'Chelsea win',         3.60, 'lost',    1),
(4,  'Over 2.5 goals',      1.85, 'won',     2),
(5,  'Under 2.5 goals',     1.95, 'lost',    2),
(6,  'Real Madrid win',     2.30, 'lost',    3),
(7,  'Draw',                3.30, 'won',     3),
(8,  'Barcelona win',       3.00, 'lost',    3),
(9,  'Yes',                 1.70, 'pending', 4),
(10, 'No',                  2.10, 'pending', 4),
(11, 'Yes',                 2.60, 'lost',    5),
(12, 'No',                  1.45, 'won',     5),
(13, 'Chelsea win',         2.90, 'void',    6),
(14, 'Draw',                3.40, 'void',    6),
(15, 'Manchester City win', 2.30, 'void',    6),
(16, 'Manchester City win', 1.95, 'pending', 7),
(17, 'Draw',                3.60, 'pending', 7),
(18, 'Arsenal win',         3.70, 'pending', 7),
(19, 'Barcelona win',       2.05, 'pending', 8),
(20, 'Draw',                3.80, 'pending', 8),
(21, 'Real Madrid win',     3.20, 'pending', 8),
(22, 'Yes',                 2.40, 'won',     9),
(23, 'No',                  1.55, 'lost',    9),
(24, 'Barcelona win',       2.20, 'pending', 10),
(25, 'Draw',                3.50, 'pending', 10),
(26, 'Arsenal win',         3.10, 'pending', 10);

INSERT INTO bets (bet_id, status, stake, time_placed, customer_id) VALUES
(1,  'won',        20.00, '2026-11-01 18:00', 4),
(2,  'lost',       10.00, '2026-10-25 20:00', 5),
(3,  'won',        15.00, '2026-10-25 20:30', 6),
(4,  'open',       25.00, '2026-12-08 10:00', 4),
(5,  'void',       30.00, '2026-11-28 12:00', 7),
(6,  'won',        40.00, '2026-11-10 14:00', 10),
(7,  'lost',       50.00, '2026-11-12 09:30', 11),
(8,  'cashed_out', 20.00, '2026-12-05 10:00', 6),
(9,  'open',       25.00, '2026-12-07 20:00', 12),
(10, 'open',       15.00, '2026-12-06 16:00', 5),
(11, 'open',       50.00, '2026-11-30 12:00', 7);

INSERT INTO bet_selections (selection_id, odds_at_placement, bet_id, option_id) VALUES
(1,  2.10, 1,  1),
(2,  3.40, 2,  2),
(3,  3.30, 2,  7),
(4,  1.85, 3,  4),
(5,  3.30, 3,  7),
(6,  1.70, 4,  9),
(7,  2.90, 5,  13),
(8,  2.40, 6,  22),
(9,  1.55, 7,  23),
(10, 3.70, 8,  18),
(11, 1.95, 9,  16),
(12, 2.20, 9,  24),
(13, 2.05, 10, 19),
(14, 2.10, 11, 10);

INSERT INTO transactions (transaction_id, amount, type, made_at, customer_id, bet_id) VALUES
(1,  100.00, 'deposit',    '2026-10-20 12:00', 4,  NULL),
(2,   50.00, 'deposit',    '2026-10-21 12:00', 5,  NULL),
(3,   80.00, 'deposit',    '2026-10-22 12:00', 6,  NULL),
(4,  200.00, 'deposit',    '2026-11-10 12:00', 7,  NULL),
(5,   60.00, 'deposit',    '2026-11-11 12:00', 8,  NULL),
(6,   20.00, 'bet_stake',  '2026-11-01 18:00', 4,  1),
(7,   10.00, 'bet_stake',  '2026-10-25 20:00', 5,  2),
(8,   15.00, 'bet_stake',  '2026-10-25 20:30', 6,  3),
(9,   25.00, 'bet_stake',  '2026-12-08 10:00', 4,  4),
(10,  42.00, 'bet_payout', '2026-11-02 19:00', 4,  1),
(11,  91.58, 'bet_payout', '2026-11-02 19:00', 6,  3),
(12, 100.00, 'withdrawal', '2026-11-05 09:00', 6,  NULL),
(13, 100.00, 'deposit',    '2026-11-09 18:00', 10, NULL),
(14,  40.00, 'bet_stake',  '2026-11-10 14:00', 10, 6),
(15,  80.00, 'deposit',    '2026-11-11 20:00', 11, NULL),
(16,  50.00, 'bet_stake',  '2026-11-12 09:30', 11, 7),
(17,  30.00, 'bet_stake',  '2026-11-28 12:00', 7,  5),
(18,  30.00, 'refund',     '2026-11-29 16:00', 7,  5),
(19,  50.00, 'bet_stake',  '2026-11-30 12:00', 7,  11),
(20,  20.00, 'bet_stake',  '2026-12-05 10:00', 6,  8),
(21,  96.00, 'bet_payout', '2026-12-06 12:05', 10, 6),
(22,  50.00, 'deposit',    '2026-12-06 15:00', 12, NULL),
(23,  15.00, 'bet_stake',  '2026-12-06 16:00', 5,  10),
(24,  25.00, 'bet_stake',  '2026-12-07 20:00', 12, 9),
(25,  26.00, 'bet_payout', '2026-12-08 18:00', 6,  8);

INSERT INTO mutes (mute_id, starts_at, ends_at, reason, customer_id, issued_by) VALUES
(1, '2026-11-02 14:30', '2026-11-09 14:30', 'Offensive language in match chat', 8, 2),
(2, '2026-12-08 19:05', NULL,               'Advertising external tipster channels in the chat', 12, 2);

INSERT INTO disputes (dispute_id, reason, status, created_at, reviewed_at, raised_by, event_id, reviewed_by) VALUES
(1, 'Outcome note does not match the stated resolution source.', 'rejected',
    '2026-12-05 11:00', '2026-12-06 09:00', 5, 5, 2),
(2, 'The press release came out after betting closed, so the market should be checked again.', 'open',
    '2026-12-06 18:30', NULL, 7, 5, NULL),
(3, 'The final report shows 2.8% inflation for November, which is below 3%. The event should resolve YES.', 'accepted',
    '2026-12-03 16:00', '2026-12-04 11:00', 10, 9, 1);

SELECT setval(pg_get_serial_sequence('users', 'user_id'),                 (SELECT MAX(user_id)        FROM users));
SELECT setval(pg_get_serial_sequence('topics', 'topic_id'),               (SELECT MAX(topic_id)       FROM topics));
SELECT setval(pg_get_serial_sequence('competitions', 'competition_id'),   (SELECT MAX(competition_id) FROM competitions));
SELECT setval(pg_get_serial_sequence('seasons', 'season_id'),             (SELECT MAX(season_id)      FROM seasons));
SELECT setval(pg_get_serial_sequence('clubs', 'club_id'),                 (SELECT MAX(club_id)        FROM clubs));
SELECT setval(pg_get_serial_sequence('players', 'player_id'),             (SELECT MAX(player_id)      FROM players));
SELECT setval(pg_get_serial_sequence('events', 'event_id'),               (SELECT MAX(event_id)       FROM events));
SELECT setval(pg_get_serial_sequence('chat_rooms', 'chat_id'),            (SELECT MAX(chat_id)        FROM chat_rooms));
SELECT setval(pg_get_serial_sequence('betting_markets', 'market_id'),     (SELECT MAX(market_id)      FROM betting_markets));
SELECT setval(pg_get_serial_sequence('bet_options', 'option_id'),         (SELECT MAX(option_id)      FROM bet_options));
SELECT setval(pg_get_serial_sequence('bets', 'bet_id'),                   (SELECT MAX(bet_id)         FROM bets));
SELECT setval(pg_get_serial_sequence('bet_selections', 'selection_id'),   (SELECT MAX(selection_id)   FROM bet_selections));
SELECT setval(pg_get_serial_sequence('transactions', 'transaction_id'),   (SELECT MAX(transaction_id) FROM transactions));
SELECT setval(pg_get_serial_sequence('mutes', 'mute_id'),                 (SELECT MAX(mute_id)        FROM mutes));
SELECT setval(pg_get_serial_sequence('disputes', 'dispute_id'),           (SELECT MAX(dispute_id)     FROM disputes));
