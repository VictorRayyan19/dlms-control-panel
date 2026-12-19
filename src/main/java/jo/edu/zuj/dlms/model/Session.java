package jo.edu.zuj.dlms.model;

/** Who is signed in to the panel. role = Admin or Supervisor. */
public record Session(String username, String fullName, String role) {

    public boolean isAdmin() {
        return "Admin".equalsIgnoreCase(role);
    }
}
