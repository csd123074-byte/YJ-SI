package kr.gagyebu.alrim;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** 이 폰에만 두는 설정과 기록. 알림 원문은 저장하지 않는다. */
final class Store {
    static final Object LOCK = new Object();
    final SharedPreferences p;
    Store(Context c) { p = c.getSharedPreferences("gagyebu", Context.MODE_PRIVATE); }

    String project() { return p.getString("project", ""); }
    String home() { return p.getString("home", ""); }
    String by() { return p.getString("by", ""); }
    String kind() { return p.getString("kind", "joint"); }
    boolean on() { return p.getBoolean("on", true); }
    Set<String> apps() { return new HashSet<String>(p.getStringSet("apps", Collections.<String>emptySet())); }
    boolean ready() { return on() && !project().isEmpty() && !home().isEmpty() && !by().isEmpty() && !apps().isEmpty(); }

    JSONArray list(String key) {
        try { return new JSONArray(p.getString(key, "[]")); } catch (JSONException e) { return new JSONArray(); }
    }
    /** 뒤에 붙이고 오래된 것부터 버린다. */
    void add(String key, JSONObject o, int max) {
        JSONArray a = list(key), b = new JSONArray();
        for (int i = Math.max(0, a.length() - max + 1); i < a.length(); i++) b.put(a.opt(i));
        b.put(o);
        put(key, b);
    }
    void put(String key, JSONArray a) { p.edit().putString(key, a.toString()).commit(); }
    void log(String s) {
        synchronized (LOCK) {
            try { add("log", new JSONObject().put("t", new SimpleDateFormat("M/d HH:mm", Locale.KOREA).format(new Date()) + "  " + s), 30); } catch (JSONException e) { /* 문자열만 넣으므로 생기지 않는다 */ }
        }
    }
}
