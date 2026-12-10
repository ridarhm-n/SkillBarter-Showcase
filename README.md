# SkillBarter Desktop

**Find a student who can teach what you want to learn, and who wants to learn something you can teach.**

A Java 21 desktop app with a Swing interface and a MySQL database accessed through JDBC.

[Watch the 60-second demo](docs/SkillBarter-Demo.mp4) · [Setup and test notes](docs/SETUP.md)

![SkillBarter match screen: Maya can teach Java and learn UI design from Arun. Both accounts are synthetic.](docs/mutual-match.png)

## What it does

- Students list the skills they can teach and want to learn, with self-reported levels.
- The app finds two-way matches and lets a student request one specific skill exchange.
- The recipient can accept or decline. Both students can see the saved status after signing back in.

## One design decision worth a closer look

A request is tied to two **specific skills**, not just two people. The same pair of students can have different exchanges, but the app blocks duplicate active requests for the same exchange. See [RequestDao.java](src/skillbarter/RequestDao.java) for the transaction and [ExchangeIntegrationTest.java](tests/ExchangeIntegrationTest.java) for the corresponding test cases.

## How the app is organized

- Swing screens and background tasks: [SkillBarterDesktop.java](src/skillbarter/SkillBarterDesktop.java)
- Skill matching and levels: [SkillDao.java](src/skillbarter/SkillDao.java)
- Exchange requests and acceptance: [RequestDao.java](src/skillbarter/RequestDao.java)
- Database setup and updates: [schema.sql](db/schema.sql) and [Schema.java](src/skillbarter/Schema.java)

The demo uses synthetic accounts. It was captured from the running Java app with an isolated database in MySQL compatibility mode; the standard MySQL setup was not exercised in that run.
