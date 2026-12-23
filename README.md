# # About: DaedalusBet

DaedalusBet is a sports and real-world events platform where users follow live scores and statistics and bet on the outcome.

## Detailed description

### Who is the database and project intended for?

The database and the application are intended for a company. DaedalusBet will be owned and run by a company that offers it as a free online platform for sports fans and anyone who likes to predict outcomes of real life events.

The company will earn money from ads, sponsorships and premium features.

### What problems in the company or organization will you solve with your creation?

With DaedalusBet all the data (sports, leagues, teams, fixtures, live scores, real life events, odds, users, wallets and bets) will be in one database, so the staff always works with the same and up to date data. The system will check every bet and every payout, so users can't bet more than they have and no bet gets paid twice or lost. Bets will also be fair, because users won't be able to bet after an event has started, and the betting will close automatically when something big happens in a game. The staff's work will be faster, since odds managers can easily create markets and change odds, and all the bets on an event are settled automatically when a result is entered. Users will be able to set their own daily limits and the system will make sure they are respected, which protects both the users and the company's reputation. The company will also get reports about the most popular events, how users bet and how the odds perform, so it can improve the platform. Finally, moderators will keep the live chat friendly by removing reported messages and muting users who break the rules.

### What types of users will have access to the database and the project?

| User type | Role | Access |
| --- | --- | --- |
| Guest | Visitor | Sees live scores, odds and leaderboards without an account |
| Registered user | Client | Has a Daedalium wallet, places bets, uses the dashboard and live chat |
| Odds manager | Employee | Creates betting markets and sets the odds |
| Event reporter | Employee | Enters live events and final results |
| Chat moderator | Employee | Removes bad messages and mutes users |
| Administrator | Employee | Manages sports, users and limits, and views reports |

### How is our proposal different from existing solutions?

DaedalusBet combines betting, analysis and live scores all in one place, for both sports and real life events. It only uses Daedalium, a virtual currency, which can be earned, so there's a minimal risk to the clients.

### Is it a web, mobile and/or desktop application?

DaedalusBet will be a web application that works on both desktop and mobile browsers.

## Local test data (H2)

`src/main/resources/data.sql` is loaded only into the in-memory H2 database. It contains the same data as `data_load.sql`, but the two scheduled matches always start 3 and 4 days after the application starts.

`database/data_load.sql` deletes all existing rows before loading. To add the UC0003 lineups and live match to a database that is already in use, run `database/uc0003_data.sql` instead.

All users from the script have the password `daedalus123`, for example `petar_k` (client), `odds_ivana` (odds manager) and `admin_anna` (administrator).
