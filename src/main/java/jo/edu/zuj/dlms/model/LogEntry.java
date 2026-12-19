package jo.edu.zuj.dlms.model;

import java.util.Map;
import jo.edu.zuj.dlms.api.Json;

/** One line of the Logs screen. type = Login, Failed login or Admin action. */
public record LogEntry(String time, String type, String user, String computer, String details) {

    public static LogEntry fromJson(Object o) {
        Map<String, Object> m = Json.obj(o);
        return new LogEntry(Json.str(m, "time"), Json.str(m, "type"), Json.str(m, "user"),
                Json.str(m, "computer"), Json.str(m, "details"));
    }
}
