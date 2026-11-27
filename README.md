# Learning GemFire with Apache Geode

Apache Geode is the open-source project that VMware/Broadcom Tanzu GemFire is built on.
The concepts, `gfsh` commands and Java API are almost identical — mostly only the package
changes (`org.apache.geode` → `com.vmware.gemfire`). Everything learned here carries over.

Versions: **Geode 2.0.4**, **Java 21** (Temurin, via SDKMAN), Maven 3.9, Docker.

```
.
├── docker/Dockerfile        # Geode 2.0.4 on eclipse-temurin:21-jre
├── docker-compose.yml       # 1 locator + 1 cache server
├── scripts/setup.gfsh       # creates the Customers region + sample data
├── scripts/setup.sh         # runs setup.gfsh inside the locator container
└── client/                  # Maven Java app that reads from Geode
```

---

## Phase 1 — Concepts (≈1 hour of reading)

| Concept | What it is |
|---|---|
| **Cluster / distributed system** | A group of Geode processes (members) sharing data in memory. |
| **Locator** | Discovery service (port `10334`). Members and clients ask it "where are the servers?". Also hosts the JMX manager and Pulse UI. |
| **Cache server** | A member that stores data and serves clients (port `40404`). Add more to scale out. |
| **Region** | A named, distributed key/value map — roughly a "table". |
| `REPLICATE` region | Every server holds a full copy. Good for small, read-heavy data. |
| `PARTITION` region | Data is split into buckets across servers (with optional redundant copies). Good for large data. |
| **Client cache** | How an application connects. `ClientRegionShortcut.PROXY` = no local copy; `CACHING_PROXY` = keeps a local near-cache. |
| **gfsh** | The admin CLI: start members, create regions, put/get/query data. |
| **OQL** | SQL-like query language over region values, e.g. `SELECT * FROM /Customers WHERE ...`. |
| **PDX** | Geode's portable serialization format for domain objects (lets you query fields without the class on the server). |

Read: <https://geode.apache.org/docs/> → *Getting Started* and *Basic Configuration*.

---

## Phase 2 — Run Geode in Docker

```bash
docker compose up -d --build      # builds the image the first time (~1 min)
docker compose ps                 # wait until both containers are up
docker logs geode-server          # look for "server1 is currently online"
./scripts/setup.sh                # create region /Customers and load 4 entries
```

Why a custom image? The official `apachegeode/geode` image stopped at 1.15.1 (2022, Java 8/11).
The Dockerfile here downloads the official 2.0.4 binary, verifies its checksum, and runs it on Java 21.

### Explore with gfsh

```bash
docker exec -it geode-locator gfsh
gfsh> connect --locator=localhost[10334]
gfsh> list members
gfsh> list regions
gfsh> describe region --name=/Customers
gfsh> get --region=/Customers --key=C001
gfsh> query --query="SELECT * FROM /Customers"
gfsh> put --region=/Customers --key=C005 --value="Eve Brown, Paris"
```

Pulse (web monitoring UI): <http://localhost:7070/pulse> — default login `admin` / `admin`.

### Networking note

The client runs on your machine, outside Docker. A client first asks the locator for the
server list and then connects to the servers *directly*. `--hostname-for-clients=localhost`
makes the locator hand out `localhost:40404`, which Docker forwards to the server container.

---

## Phase 3 — Java client that reads from Geode

`client/src/main/java/com/example/geode/App.java` shows three ways to read:

1. `region.get("C001")` — read one entry by key
2. `region.getAll(region.keySetOnServer())` — read every entry
3. OQL: `SELECT e.key, e.value FROM /Customers.entrySet e WHERE e.value LIKE '%London%'`

Run it with JDK 21:

```bash
cd client
sdk env                         # switches to Java 21 using ../.sdkmanrc (or: sdk use java 21.0.13.1+2-tem)
mvn compile exec:java
```

Expected output:

```
== get("C001") ==
C001 -> Alice Johnson, London

== all entries ==
C001 -> Alice Johnson, London
C002 -> Bob Smith, New York
C003 -> Chitra Rao, Hyderabad
C004 -> Diego Alvarez, London

== OQL: ... ==
C001 -> Alice Johnson, London
C004 -> Diego Alvarez, London
```

Note: `.sdkmanrc` lives in the project root; run `sdk env` from there (or `cd ..; sdk env; cd client`).

---

## Phase 4 — Next steps

Suggested order, each building on the last:

1. **Write from Java** — `region.put`, `putAll`, `remove`; watch the change in gfsh.
2. **Domain objects + PDX** — store a `Customer` class instead of strings; configure
   `ReflectionBasedAutoSerializer`; query fields: `SELECT * FROM /Customers c WHERE c.city = 'London'`.
3. **Partitioned regions** — `create region --type=PARTITION_REDUNDANT`; add a second server
   in `docker-compose.yml`; stop one and see data survive.
4. **CACHING_PROXY + interest registration** — local near-cache kept up to date by the server.
5. **Events** — `CacheListener` on the client, then **Continuous Queries** (subscription pools).
6. **Functions** — run code on the servers next to the data (`FunctionService`).
7. **Persistence** — `create disk-store`, `PARTITION_PERSISTENT`, restart the cluster.
8. **Spring** — Spring Data for Geode / Spring Boot for Geode (or Spring for Tanzu GemFire).
9. **Moving to Tanzu GemFire** — same code, new Maven coordinates and package names.

---

## Stop / clean up

```bash
docker compose down             # stop and remove containers (data is in memory, so it is lost)
docker compose up -d && ./scripts/setup.sh   # start fresh again
```
