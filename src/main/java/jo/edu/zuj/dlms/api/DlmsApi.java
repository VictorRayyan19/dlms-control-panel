package jo.edu.zuj.dlms.api;

import java.time.LocalDate;
import java.util.List;
import jo.edu.zuj.dlms.model.Computer;
import jo.edu.zuj.dlms.model.LabUser;
import jo.edu.zuj.dlms.model.LogEntry;
import jo.edu.zuj.dlms.model.Session;
import jo.edu.zuj.dlms.model.Summary;

/**
 * Everything the control panel can ask the DLMS server to do.
 * The server talks to FreeIPA and to the agent on each lab computer;
 * the panel only talks to the server.
 */
public interface DlmsApi {

    /** Host name shown in the status bar. */
    String serverName();

    // ---- auth
    Session login(String username, char[] password) throws ApiException;

    void logout();

    // ---- dashboard
    Summary summary() throws ApiException;

    // ---- computers
    List<Computer> computers() throws ApiException;

    void logoutUser(String computer) throws ApiException;

    void sendMessage(String computer, String message) throws ApiException;

    void restart(String computer) throws ApiException;

    /** @return how many sessions were logged out */
    int logoutAll() throws ApiException;

    // ---- users (FreeIPA)
    List<LabUser> users(String search) throws ApiException;

    /** @param until null = blocked until manually unblocked */
    void block(String username, String reason, LocalDate until) throws ApiException;

    void unblock(String username) throws ApiException;

    // ---- logs
    List<LogEntry> logs(String type, String user, LocalDate from, LocalDate to) throws ApiException;
}
