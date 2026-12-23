-- Only adds rows, for a database that already has data. data_load.sql deletes everything first.
begin;
set local search_path to project;

create temp table squad (
    first_name varchar(60), last_name varchar(60), date_of_birth date, nationality varchar(60),
    club varchar(100), since date, positions varchar(30)[],
    started boolean, minutes int, yellow_cards int, red_card boolean
) on commit drop;

insert into squad values
    ('David', 'Raya', '1995-09-15', 'Spain', 'Arsenal', '2023-08-15', '{Goalkeeper}', true, 90, 0, false),
    ('William', 'Saliba', '2001-03-24', 'France', 'Arsenal', '2019-07-25', '{Defender}', true, 90, 0, false),
    ('Gabriel', 'Magalhaes', '1997-12-19', 'Brazil', 'Arsenal', '2020-09-01', '{Defender}', true, 90, 1, false),
    ('Ben', 'White', '1997-10-08', 'England', 'Arsenal', '2021-07-30', '{Defender}', true, 90, 0, false),
    ('Jurrien', 'Timber', '2001-06-17', 'Netherlands', 'Arsenal', '2023-07-14', '{Defender}', true, 80, 0, false),
    ('Martin', 'Odegaard', '1998-12-17', 'Norway', 'Arsenal', '2021-08-20', '{Midfielder,Attacking Midfielder}', true, 90, 0, false),
    ('Mikel', 'Merino', '1996-06-22', 'Spain', 'Arsenal', '2024-08-27', '{Midfielder}', true, 90, 0, false),
    ('Gabriel', 'Martinelli', '2001-06-18', 'Brazil', 'Arsenal', '2019-07-02', '{Left Winger}', true, 65, 0, false),
    ('Kai', 'Havertz', '1999-06-11', 'Germany', 'Arsenal', '2023-06-28', '{Forward,Attacking Midfielder}', true, 75, 0, false),
    ('Leandro', 'Trossard', '1994-12-04', 'Belgium', 'Arsenal', '2023-01-20', '{Left Winger,Forward}', false, 25, 0, false),
    ('Gabriel', 'Jesus', '1997-04-03', 'Brazil', 'Arsenal', '2022-07-04', '{Striker}', false, 15, 0, false),
    ('Riccardo', 'Calafiori', '2002-05-19', 'Italy', 'Arsenal', '2024-07-29', '{Defender}', false, 10, 0, false),
    ('Robert', 'Sanchez', '1997-11-18', 'Spain', 'Chelsea', '2023-08-05', '{Goalkeeper}', true, 90, 0, false),
    ('Reece', 'James', '1999-12-08', 'England', 'Chelsea', '2018-07-01', '{Defender}', true, 60, 0, false),
    ('Levi', 'Colwill', '2003-02-26', 'England', 'Chelsea', '2021-07-01', '{Defender}', true, 90, 0, false),
    ('Wesley', 'Fofana', '2000-12-17', 'France', 'Chelsea', '2022-08-31', '{Defender}', true, 90, 1, false),
    ('Marc', 'Cucurella', '1998-07-22', 'Spain', 'Chelsea', '2022-08-05', '{Defender}', true, 90, 0, false),
    ('Moises', 'Caicedo', '2001-11-02', 'Ecuador', 'Chelsea', '2023-08-14', '{Midfielder}', true, 70, 2, true),
    ('Enzo', 'Fernandez', '2001-01-17', 'Argentina', 'Chelsea', '2023-01-31', '{Midfielder}', true, 90, 0, false),
    ('Pedro', 'Neto', '2000-03-09', 'Portugal', 'Chelsea', '2024-08-11', '{Right Winger,Left Winger}', true, 90, 0, false),
    ('Jamie', 'Gittens', '2004-08-08', 'England', 'Chelsea', '2025-07-05', '{Left Winger}', true, 90, 0, false),
    ('Joao', 'Pedro', '2001-09-26', 'Brazil', 'Chelsea', '2025-07-02', '{Forward,Striker}', true, 65, 0, false),
    ('Malo', 'Gusto', '2003-05-19', 'France', 'Chelsea', '2023-01-29', '{Defender}', false, 30, 0, false),
    ('Liam', 'Delap', '2003-02-08', 'England', 'Chelsea', '2025-06-04', '{Striker}', false, 25, 0, false),
    ('Romeo', 'Lavia', '2004-01-06', 'Belgium', 'Chelsea', '2023-08-18', '{Midfielder}', false, 5, 0, false);

do $$
begin
    if exists (select 1 from players join squad using (first_name, last_name, date_of_birth)) then
        raise exception 'some of these players already exist, nothing was added';
    end if;
end $$;

insert into players (first_name, last_name, date_of_birth, nationality)
select first_name, last_name, date_of_birth, nationality from squad;

insert into player_positions (player_id, position)
select p.player_id, unnest(s.positions)
from squad s join players p using (first_name, last_name, date_of_birth);

insert into played_for (player_id, club_id, start_date)
select p.player_id, c.club_id, s.since
from squad s
join players p using (first_name, last_name, date_of_birth)
join clubs c on c.name = s.club;

insert into performs (match_id, player_id, club_id, started, minutes, yellow_cards, red_card)
select e.event_id, p.player_id, c.club_id, s.started, s.minutes, s.yellow_cards, s.red_card
from squad s
join players p using (first_name, last_name, date_of_birth)
join clubs c on c.name = s.club
join events e on e.name = 'Arsenal vs Chelsea' and e.start_time = '2026-11-02 16:30';

with event as (
    insert into events (name, description, status, start_time, entered_by)
    select 'Real Madrid vs Manchester City', 'Champions League league phase', 'live',
           current_timestamp - interval '75 minutes', user_id
    from users where username = 'reporter_nina'
    returning event_id
)
insert into matches (event_id, round, home_score, away_score, season_id, home_club_id, away_club_id)
select event.event_id, 'League phase - Matchday 7', 1, 1, s.season_id, h.club_id, a.club_id
from event
join competitions c on c.name = 'UEFA Champions League'
join seasons s on s.competition_id = c.competition_id and s.name = '2026/27'
join clubs h on h.name = 'Real Madrid'
join clubs a on a.name = 'Manchester City';

insert into performs (match_id, player_id, club_id, started, minutes, goals, assists)
select e.event_id, p.player_id, c.club_id, true, 60, v.goals, v.assists
from (values ('Vinicius', 'Junior', 'Real Madrid', 1, 0),
             ('Jude', 'Bellingham', 'Real Madrid', 0, 1),
             ('Erling', 'Haaland', 'Manchester City', 1, 0)) as v (first_name, last_name, club, goals, assists)
join players p using (first_name, last_name)
join clubs c on c.name = v.club
join events e on e.name = 'Real Madrid vs Manchester City' and e.status = 'live';

do $$
begin
    if (select count(*) from performs f join events e on e.event_id = f.match_id
        where e.name = 'Arsenal vs Chelsea') <> 28
       or (select count(*) from performs f join events e on e.event_id = f.match_id
           where e.name = 'Real Madrid vs Manchester City') <> 3 then
        raise exception 'unexpected number of players, nothing was added';
    end if;
end $$;

commit;
