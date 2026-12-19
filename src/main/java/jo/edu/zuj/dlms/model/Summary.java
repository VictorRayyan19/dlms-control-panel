package jo.edu.zuj.dlms.model;

import java.util.Map;
import jo.edu.zuj.dlms.api.Json;

/** Numbers for the five Dashboard cards. */
public record Summary(int computers, int inUse, int free, int off, int blockedUsers) {

    public static Summary fromJson(Object o) {
        Map<String, Object> m = Json.obj(o);
        return new Summary(Json.num(m, "computers"), Json.num(m, "inUse"), Json.num(m, "free"),
                Json.num(m, "off"), Json.num(m, "blockedUsers"));
    }
}
