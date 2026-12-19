package jo.edu.zuj.dlms.api;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import jo.edu.zuj.dlms.model.Computer;
import jo.edu.zuj.dlms.model.LabUser;
import jo.edu.zuj.dlms.model.LogEntry;
import jo.edu.zuj.dlms.model.Session;
import jo.edu.zuj.dlms.model.Summary;

/**
 * Offline sample data (the same lab as in the wireframes) so the panel can be
 * shown without a server. Enabled by {@code server.url=demo} in the key file.
 * Demo logins: admin / admin  (Admin)   and   super / super  (Supervisor).
 */
public class DemoDlmsApi implements DlmsApi {

    private static final DateTimeFormatter LOG_TIME = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final List<Computer> pcs = new ArrayList<>();
    private final List<LabUser> users = new ArrayList<>();
    private final List<LogEntry> logs = new ArrayList<>();
    private String me = "admin";

    public DemoDlmsApi() {
        String[] who = {"ahmad", "sara", "", "#", "omar", "", "lina", "yazan", "", "rami", "#", "noor",
            "", "hala", "", "zaid", "#", "dana", "", "tariq", "mona", "", "", "basel"};
        for (int k = 0; k < who.length; k++) {
            String name = String.format("PC-%02d", k + 1);
            String ip = "10.10.1." + (101 + k);
            String mac = String.format("52:54:00:aa:%02x", k + 1);
            if (who[k].equals("#")) {
                pcs.add(new Computer(name, ip, mac, "OFF", "", ""));
            } else if (who[k].isEmpty()) {
                pcs.add(new Computer(name, ip, mac, "FREE", "", ""));
            } else {
                pcs.add(new Computer(name, ip, mac, "IN_USE", who[k], String.format("22:%02d", 10 + k)));
            }
        }
        users.addAll(Arrays.asList(
                new LabUser("ahmad", "Ahmad K.", false, "", ""),
                new LabUser("khaled", "Khaled S.", true, "30/11/2026", "Misuse of lab PC"),
                new LabUser("sara", "Sara M.", false, "", ""),
                new LabUser("omar", "Omar A.", false, "", ""),
                new LabUser("lina", "Lina H.", false, "", ""),
                new LabUser("yazan", "Yazan T.", true, "", "Shared his password"),
                new LabUser("rami", "Rami F.", false, "", ""),
                new LabUser("noor", "Noor D.", false, "", "")));
        logs.add(new LogEntry("21/11 22:40", "Admin action", "admin", "–", "Blocked khaled until 30/11"));
        logs.add(new LogEntry("21/11 22:58", "Failed login", "khaled", "PC-02", "Account blocked"));
        logs.add(new LogEntry("21/11 23:02", "Login", "omar", "PC-05", "Success"));
    }

    @Override
    public String serverName() {
        return "demo (offline sample data)";
    }

    @Override
    public synchronized Session login(String username, char[] password) throws ApiException {
        pause();
        String pw = new String(password);
        if (username.equals("admin") && pw.equals("admin")) {
            me = "admin";
            return new Session("admin", "Lab Administrator", "Admin");
        }
        if (username.equals("super") && pw.equals("super")) {
            me = "super";
            return new Session("super", "Lab Supervisor", "Supervisor");
        }
        throw new ApiException("Wrong username or password", 401);
    }

    @Override
    public void logout() {
        // nothing to do offline
    }

    @Override
    public synchronized Summary summary() {
        int inUse = 0, off = 0, blocked = 0;
        for (Computer c : pcs) {
            if (c.inUse()) {
                inUse++;
            } else if (c.isOff()) {
                off++;
            }
        }
        for (LabUser u : users) {
            if (u.blocked()) {
                blocked++;
            }
        }
        return new Summary(pcs.size(), inUse, pcs.size() - inUse - off, off, blocked);
    }

    @Override
    public synchronized List<Computer> computers() {
        pause();
        return new ArrayList<>(pcs);
    }

    @Override
    public synchronized void logoutUser(String computer) throws ApiException {
        int k = indexOf(computer);
        Computer c = pcs.get(k);
        if (!c.inUse()) {
            throw new ApiException(computer + " has no user logged in.");
        }
        pcs.set(k, new Computer(c.name(), c.ip(), c.mac(), "FREE", "", ""));
        log("Admin action", me, computer, "Logged out " + c.user());
    }

    @Override
    public synchronized void sendMessage(String computer, String message) throws ApiException {
        Computer c = pcs.get(indexOf(computer));
        if (c.isOff()) {
            throw new ApiException(computer + " is off.");
        }
        log("Admin action", me, computer, "Message: " + message);
    }

    @Override
    public synchronized void restart(String computer) throws ApiException {
        int k = indexOf(computer);
        Computer c = pcs.get(k);
        if (c.isOff()) {
            throw new ApiException(computer + " is off.");
        }
        pcs.set(k, new Computer(c.name(), c.ip(), c.mac(), "FREE", "", ""));
        log("Admin action", me, computer, "Restarted");
    }

    @Override
    public synchronized int logoutAll() {
        int n = 0;
        for (int k = 0; k < pcs.size(); k++) {
            Computer c = pcs.get(k);
            if (c.inUse()) {
                pcs.set(k, new Computer(c.name(), c.ip(), c.mac(), "FREE", "", ""));
                n++;
            }
        }
        log("Admin action", me, "–", "Logged out ALL users (" + n + ")");
        return n;
    }

    @Override
    public synchronized List<LabUser> users(String search) {
        pause();
        String q = search == null ? "" : search.toLowerCase();
        List<LabUser> out = new ArrayList<>();
        for (LabUser u : users) {
            if (u.username().toLowerCase().contains(q) || u.fullName().toLowerCase().contains(q)) {
                out.add(u);
            }
        }
        return out;
    }

    @Override
    public synchronized void block(String username, String reason, LocalDate until) throws ApiException {
        int k = userIndex(username);
        LabUser u = users.get(k);
        String untilText = until == null ? "" : until.format(DMY);
        users.set(k, new LabUser(u.username(), u.fullName(), true, untilText, reason));
        for (int i = 0; i < pcs.size(); i++) { // blocking also ends any active session
            Computer c = pcs.get(i);
            if (username.equals(c.user())) {
                pcs.set(i, new Computer(c.name(), c.ip(), c.mac(), "FREE", "", ""));
            }
        }
        log("Admin action", me, "–", "Blocked " + username + (until == null ? "" : " until " + untilText)
                + (reason.isBlank() ? "" : " – " + reason));
    }

    @Override
    public synchronized void unblock(String username) throws ApiException {
        int k = userIndex(username);
        LabUser u = users.get(k);
        users.set(k, new LabUser(u.username(), u.fullName(), false, "", ""));
        log("Admin action", me, "–", "Unblocked " + username);
    }

    @Override
    public synchronized List<LogEntry> logs(String type, String user, LocalDate from, LocalDate to) {
        pause();
        List<LogEntry> out = new ArrayList<>();
        for (int k = logs.size() - 1; k >= 0; k--) { // newest first
            LogEntry e = logs.get(k);
            boolean typeOk = type == null || type.isEmpty() || type.equals("All") || type.equals(e.type());
            boolean userOk = user == null || user.isBlank() || e.user().contains(user.trim());
            if (typeOk && userOk) {
                out.add(e); // dates are not filtered in demo mode
            }
        }
        return out;
    }

    // --------------------------------------------------------------------------
    private int indexOf(String computer) throws ApiException {
        for (int k = 0; k < pcs.size(); k++) {
            if (pcs.get(k).name().equals(computer)) {
                return k;
            }
        }
        throw new ApiException("Unknown computer " + computer, 404);
    }

    private int userIndex(String username) throws ApiException {
        for (int k = 0; k < users.size(); k++) {
            if (users.get(k).username().equals(username)) {
                return k;
            }
        }
        throw new ApiException("Unknown user " + username, 404);
    }

    private void log(String type, String user, String computer, String details) {
        logs.add(new LogEntry(LocalDateTime.now().format(LOG_TIME), type, user, computer, details));
    }

    /** Small delay so the demo feels like a real network call. */
    private static void pause() {
        try {
            Thread.sleep(150);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
