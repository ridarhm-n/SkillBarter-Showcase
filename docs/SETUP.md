# Run SkillBarter Desktop locally

Use a local demo database and test accounts, not real student records.

1. Install a Java 21 JDK, put its tools on your PATH, and check that both java and javac report version 21. Install and start a local MySQL server on port 3306.
2. As a MySQL administrator, run db/schema.sql from this repository. Create the local app user skillbarter_user that can connect on localhost. Choose your own password; do not put it in the repo. Grant only SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER and REFERENCES on skillbarter.* to that account. The app creates its other tables as needed.
3. Obtain MySQL Connector/J 9.7.0 from its [Maven Central listing](https://central.sonatype.com/artifact/com.mysql/mysql-connector-j/9.7.0). Put the JAR into an untracked lib directory.
4. Set the DB_PASSWORD environment variable for the current terminal session to your local app-user password. In PowerShell 7, use $env:DB_PASSWORD = Read-Host -MaskInput 'Local MySQL password'. On Bash, use read -rsp 'Local MySQL password: ' DB_PASSWORD; export DB_PASSWORD; echo.
5. From the repository root, compile and launch:

Windows PowerShell:
~~~powershell
New-Item -ItemType Directory -Force build | Out-Null
$sources = Get-ChildItem src/skillbarter -Filter '*.java' | ForEach-Object FullName
javac -encoding UTF-8 -d build $sources
java -cp 'build;lib/*' skillbarter.SkillBarterDesktop
~~~

Linux/macOS Bash:
~~~bash
mkdir -p build
javac -encoding UTF-8 -d build src/skillbarter/*.java
java -cp 'build:lib/*' skillbarter.SkillBarterDesktop
~~~

## Try a mutual exchange

Register two demo accounts with example.test addresses. Set the first account to teach Java and learn UI Design, and the second account to teach UI Design and learn Java. Send a request from the first account, accept it in the second, then return to the first to see Partners.

## Verification notes

The source and existing Java test files compile with Java 21. The supplied integration harness targets a throwaway MySQL server on port 33317; never run it against a personal or production database. The 60-second demo used a separate compatibility-mode database and verified the application flow through the UI, not the standard MySQL installation.
