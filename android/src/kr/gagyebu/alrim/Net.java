package kr.gagyebu.alrim;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** 가계부 저장소(Firestore)와 직접 주고받는다. 다른 곳으로는 아무것도 보내지 않는다. */
final class Net {
    static String base = "https://firestore.googleapis.com";
    static final class Reply { int code; String body; }

    private static String docs(Store s) { return base + "/v1/projects/" + s.project() + "/databases/(default)/documents/homes/" + s.home() + "/"; }

    private static Reply call(String method, String url, String body) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(15000); c.setReadTimeout(15000);
            c.setRequestMethod(method);
            if (body != null) {
                c.setDoOutput(true); c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                OutputStream o = c.getOutputStream(); o.write(body.getBytes("UTF-8")); o.close();
            }
            Reply r = new Reply(); r.code = c.getResponseCode();
            InputStream in = r.code >= 400 ? c.getErrorStream() : c.getInputStream();
            ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] buf = new byte[4096];
            if (in != null) for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n);
            r.body = b.toString("UTF-8");
            return r;
        } finally { c.disconnect(); }
    }

    /** 이미 있는 내역은 덮어쓰지 않는다. 다시 보내도 한 건만 남고, 사람이 고친 내용도 지켜진다. */
    static Reply create(Store s, String id, JSONObject e) throws IOException, JSONException {
        JSONObject f = new JSONObject();
        for (Iterator<String> it = e.keys(); it.hasNext(); ) {
            String k = it.next(); Object v = e.get(k);
            f.put(k, v instanceof Boolean ? new JSONObject().put("booleanValue", v)
                : v instanceof Number ? new JSONObject().put("integerValue", String.valueOf(((Number) v).longValue()))
                : new JSONObject().put("stringValue", v));
        }
        return call("POST", docs(s) + "entries?documentId=" + id, new JSONObject().put("fields", f).toString());
    }
    static Reply delete(Store s, String id) throws IOException { return call("DELETE", docs(s) + "entries/" + id, null); }

    /** 함께 쓰는 사람: id → 이름 */
    static Map<String, String> members(Store s) throws IOException, JSONException {
        Reply r = call("GET", docs(s) + "members?pageSize=50", null);
        if (r.code != 200) throw new IOException("HTTP " + r.code);
        Map<String, String> out = new LinkedHashMap<String, String>();
        JSONArray a = new JSONObject(r.body).optJSONArray("documents");
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject d = a.getJSONObject(i); String n = d.getString("name");
            out.put(n.substring(n.lastIndexOf('/') + 1), d.getJSONObject("fields").getJSONObject("name").getString("stringValue"));
        }
        return out;
    }
}
