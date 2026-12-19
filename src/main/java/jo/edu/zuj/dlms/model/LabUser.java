package jo.edu.zuj.dlms.model;

import java.util.Map;
import jo.edu.zuj.dlms.api.Json;

/** A FreeIPA account as seen by the panel. blockedUntil is dd/MM/yyyy or empty. */
public record LabUser(String username, String fullName, boolean blocked, String blockedUntil, String reason) {

    public static LabUser fromJson(Object o) {
        Map<String, Object> m = Json.obj(o);
        return new LabUser(Json.str(m, "username"), Json.str(m, "fullName"), Json.bool(m, "blocked"),
                Json.str(m, "blockedUntil"), Json.str(m, "reason"));
    }
}
