# DLMS Control Panel – Java Swing prototype

Diskless Lab Management System (DLMS) · Software Engineering project · Al-Zaytoonah University of Jordan (ZUJ)
Phase 3 – prototype of the Phase 2 wireframes.

The control panel is a Java Swing desktop application built with the NetBeans GUI Builder.
The admin uses it to watch and control the lab. The panel talks to the **DLMS server API**, which
talks to FreeIPA (block/unblock users) and to the agent on each lab computer (status, log out, restart).
The panel never stores passwords.

## Frames (5)

| # | Frame | Class | Input fields |
|---|-------|-------|--------------|
| 1 | Login | `LoginFrame` | Username, Password, API key file |
| 2 | Dashboard | `DashboardFrame` | Auto refresh (checkbox), Refresh interval (spinner) |
| 3 | Computers | `ComputersFrame` | Search, Status filter, Name, IP address, MAC address, Logged-in user, Message to send |
| 4 | Users | `UsersFrame` | Search user, Username, Full name, State, Reason, Until date (checkbox), Until date (date spinner) |
| 5 | Logs | `LogsFrame` | Type, User, From date, To date |

**Total: 5 frames, 23 fields.** `NavBar` and `StatusBar` are custom JPanel forms placed on every main frame.

Roles: **Admin** can use everything. **Supervisor** can view everything and log users out, but cannot
block/unblock users or restart computers. Every risky action (log out all, block, restart) asks for confirmation.

## Running it

Requirements: JDK 17 or newer, and NetBeans (any recent version). The project uses no external libraries.

1. In NetBeans: **File → Open Project** → choose this folder (it is a Maven project).
2. **Run** (F6). The main class is `jo.edu.zuj.dlms.ui.LoginFrame`.
3. On the Login screen click **Load key…** and choose `keys/demo.key`.
4. Sign in with `admin` / `admin` (Admin role) or `super` / `super` (Supervisor role).

The demo key runs the panel against built-in sample data, so no server is needed.

From the command line: `mvn package` then `java -jar target/dlms-control-panel-1.0.jar`.

## API key

The panel controls the system through the DLMS server's REST API. Access is authorised by an API key
that the admin loads into the app as a small file:

```properties
# dlms-api.key
server.url=https://dlms-server.zuj.lab
api.key=PASTE-YOUR-API-KEY-HERE
```

* The key is sent in the `X-API-Key` header on every request. After login, the session token
  is also sent as `Authorization: Bearer <token>`.
* `server.url` must be `https://` (plain `http://` is only accepted for `localhost` testing), so the key
  never travels unencrypted. Redirects are not followed, so the key is never sent to another host.
* Only the key file's *path* is remembered between runs. The key itself is not copied anywhere.
* Real `*.key` files are listed in `.gitignore` and must never be committed. Only `keys/demo.key` is included.

## API contract (server side)

Base path `/api/v1`. All bodies are JSON.

| Method | Path | Body / query | Response |
|--------|------|--------------|----------|
| POST | `/auth/login` | `{username, password}` | `{token, role, fullName}`; 401 if wrong |
| POST | `/auth/logout` | – | – |
| GET | `/dashboard/summary` | – | `{computers, inUse, free, off, blockedUsers}` |
| GET | `/computers` | – | `[{name, ip, mac, status: IN_USE/FREE/OFF, user, since}]` |
| POST | `/computers/{name}/logout` | – | – |
| POST | `/computers/{name}/message` | `{text}` | – |
| POST | `/computers/{name}/restart` | – | – (Admin only) |
| POST | `/computers/logout-all` | – | `{loggedOut}` |
| GET | `/users?search=` | – | `[{username, fullName, blocked, blockedUntil, reason}]` |
| POST | `/users/{username}/block` | `{reason, until: yyyy-MM-dd or null}` | – (Admin only) |
| POST | `/users/{username}/unblock` | – | – (Admin only) |
| GET | `/logs?type=&user=&from=&to=` | – | `[{time, type, user, computer, details}]` |

Errors return a JSON body `{ "error": "message" }`. A wrong or missing API key returns 403.

## Project structure

```
src/main/java/jo/edu/zuj/dlms/
├── api/     DlmsApi (interface), HttpDlmsApi (real server), DemoDlmsApi (sample data),
│            ApiConfig (key file), Json, ApiException
├── model/   Computer, LabUser, LogEntry, Summary, Session
└── ui/      LoginFrame, DashboardFrame, ComputersFrame, UsersFrame, LogsFrame,
             NavBar, StatusBar, AppContext, Ui
```

Calls to the server run on a background thread (`SwingWorker`) so the window never freezes.
The Dashboard refreshes itself with a `javax.swing.Timer`.

## Team

Alhareth Rayyan · Abdalmalik Al-Bostanje
