package jo.edu.zuj.dlms.ui;

import java.awt.Rectangle;
import javax.swing.JFrame;
import jo.edu.zuj.dlms.api.DlmsApi;
import jo.edu.zuj.dlms.model.Session;

/**
 * Holds the signed-in session and handles moving between the frames.
 * Each screen is its own JFrame; opening one closes the current one and keeps
 * the window in the same place and size, so it feels like one window.
 */
public final class AppContext {

    /** The screens reachable from the left navigation bar. */
    public enum Screen { DASHBOARD, COMPUTERS, USERS, LOGS }

    private static DlmsApi api;
    private static Session session;

    private AppContext() {
    }

    static void start(DlmsApi client, Session s) {
        api = client;
        session = s;
    }

    public static DlmsApi api() {
        return api;
    }

    public static Session session() {
        return session;
    }

    /** Opens a screen in place of the current frame. */
    static void open(Screen screen, JFrame from) {
        open(screen, from, null);
    }

    /** Opens a screen; for COMPUTERS, {@code select} is the PC to select (may be null). */
    static void open(Screen screen, JFrame from, String select) {
        JFrame next = switch (screen) {
            case DASHBOARD -> new DashboardFrame();
            case COMPUTERS -> new ComputersFrame(select);
            case USERS -> new UsersFrame();
            case LOGS -> new LogsFrame();
        };
        if (from != null) {
            Rectangle r = from.getBounds();
            next.setBounds(r);
            next.setExtendedState(from.getExtendedState());
            from.dispose();
        } else {
            next.setLocationRelativeTo(null);
        }
        next.setVisible(true);
    }

    /** "Log out" in the navigation bar: end the session and return to Login. */
    static void signOut(JFrame from) {
        if (!Ui.confirm(from, "Log out of the DLMS control panel?")) {
            return;
        }
        DlmsApi old = api;
        api = null;
        session = null;
        from.dispose();
        new Thread(old::logout, "dlms-logout").start();
        new LoginFrame().setVisible(true);
    }
}
