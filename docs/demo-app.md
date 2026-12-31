# Run the demo app alone

[Back to the README](../README.md)

The demo app is a small clinic booking site. Its top bar shows the environment and commit it runs,
so a reviewer always knows which version is open.

Start it with its database, then open <http://localhost:8090>:

```powershell
docker compose -f demo-app/docker-compose.yml up --build
```

Run the tests. They need Java 21, Maven and Docker, and start their own PostgreSQL:

```powershell
mvn -f demo-app/pom.xml verify
```
