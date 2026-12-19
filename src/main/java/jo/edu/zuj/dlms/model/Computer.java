package jo.edu.zuj.dlms.model;

import java.util.Map;
import jo.edu.zuj.dlms.api.Json;

/** One lab computer as reported by its agent. status = IN_USE, FREE or OFF. */
public record Computer(String name, String ip, String mac, String status, String user, String since) {

    public static Computer fromJson(Object o) {
        Map<String, Object> m = Json.obj(o);
        return new Computer(Json.str(m, "name"), Json.str(m, "ip"), Json.str(m, "mac"),
                Json.str(m, "status").toUpperCase(), Json.str(m, "user"), Json.str(m, "since"));
    }

    public boolean inUse() {
        return "IN_USE".equals(status);
    }

    public boolean isOff() {
        return "OFF".equals(status);
    }

    /** Text shown in tables: "In use", "Free", "Off". */
    public String statusText() {
        return switch (status) {
            case "IN_USE" -> "In use";
            case "OFF" -> "Off";
            default -> "Free";
        };
    }
}
