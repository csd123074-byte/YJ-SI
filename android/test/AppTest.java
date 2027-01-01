package kr.gagyebu.alrim;
import static org.junit.Assert.*;
import android.app.Notification;
import android.content.*;
import android.service.notification.StatusBarNotification;
import android.view.*; import android.widget.*;
import java.io.*; import java.net.*; import java.util.*;
import org.robolectric.annotation.GraphicsMode; import org.json.*; import org.junit.*; import org.junit.runner.RunWith;
import org.robolectric.*; import org.robolectric.annotation.Config;

@GraphicsMode(GraphicsMode.Mode.NATIVE) @RunWith(RobolectricTestRunner.class) @Config(sdk = 34, qualifiers = "w360dp-h740dp-xhdpi", manifest = Config.NONE)
public class AppTest {
    static final String H = "abcdefghij0123456789abcd"; Context c; Store s; Listener l; long now = System.currentTimeMillis(); int n = 0;
    static String http(String m, String u, String b) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL("http://127.0.0.1:8085" + u).openConnection(); c.setRequestMethod(m); c.setRequestProperty("Content-Type", "application/json");
        if (b != null) { c.setDoOutput(true); c.getOutputStream().write(b.getBytes("UTF-8")); }
        InputStream i = c.getResponseCode() < 400 ? c.getInputStream() : c.getErrorStream(); return new String(i.readAllBytes(), "UTF-8");
    }
    static JSONArray entries() throws Exception { JSONArray a = new JSONObject(http("GET", "/v1/projects/demo-gagyebu/databases/(default)/documents/homes/" + H + "/entries", null)).optJSONArray("documents"); return a == null ? new JSONArray() : a; }
    @Before public void up() throws Exception {
        Net.base = "http://127.0.0.1:8085"; c = RuntimeEnvironment.getApplication(); s = new Store(c);
        http("DELETE", "/emulator/v1/projects/demo-gagyebu/databases/(default)/documents", null);
        String rules = "rules_version = '2';\nservice cloud.firestore {\n match /databases/{database}/documents {\n match /homes/" + H + "/{doc=**} { allow read, write: if true; } } }";
        http("PUT", "/emulator/v1/projects/demo-gagyebu:securityRules", new JSONObject().put("rules", new JSONObject().put("files", new JSONArray().put(new JSONObject().put("name", "r").put("content", rules)))).toString());
        http("POST", "/v1/projects/demo-gagyebu/databases/(default)/documents/homes/" + H + "/members?documentId=me1", "{\"fields\":{\"name\":{\"stringValue\":\"가나\"},\"at\":{\"integerValue\":\"1\"}}}");
        s.p.edit().putString("project", "demo-gagyebu").putString("home", H).putString("by", "me1").putStringSet("apps", new HashSet<String>(Arrays.asList("card", "sms", "pay"))).commit();
        l = Robolectric.setupService(Listener.class);
    }
    void noti(String pkg, String title, String text, long at) {
        Notification x = new Notification.Builder(c, "a").setContentTitle(title).setContentText("짧은 글").setStyle(new Notification.BigTextStyle().bigText(text)).build();
        l.onNotificationPosted(new StatusBarNotification(pkg, pkg, ++n, null, 1, 1, 0, x, android.os.Process.myUserHandle(), at));
    }
    static String f(JSONObject d, String k) throws Exception { JSONObject v = d.getJSONObject("fields").optJSONObject(k); return v == null ? null : v.get(v.keys().next()).toString(); }
    @Test public void 알림이_내역이_된다() throws Exception {
        noti("card", "신한카드", "승인 가*나\n300,000원 3개월\n이마트 성수점\n누적 1,000,000원", now);
        noti("sms", "1544", "[Web발신]\n신한카드(1234)승인 가*나 300,000원 이마트성수", now + 20000); // 같은 결제를 문자로도
        noti("card", "신한카드", "승인 가*나\n300,000원 3개월\n이마트 성수점\n누적 1,000,000원", now + 1000); // 같은 알림 갱신
        noti("other", "신한카드", "승인 9,000원 스타벅스", now);       // 고르지 않은 앱
        noti("card", "신한카드", "결제 예정 금액 1,000원", now);
        noti("card", "신한카드", "승인 4,500원 스타벅스", now + 30000);
        assertEquals(2, s.list("queue").length()); assertTrue(Recorder.flush(c)); assertEquals(0, s.list("queue").length());
        JSONArray a = entries(); assertEquals(2, a.length());
        JSONObject e = f(a.getJSONObject(0), "amount").equals("300000") ? a.getJSONObject(0) : a.getJSONObject(1);
        assertEquals("out", f(e, "type")); assertEquals("joint", f(e, "kind")); assertEquals("이마트 성수점", f(e, "memo")); assertEquals("장보기", f(e, "cat")); assertEquals("me1", f(e, "by")); assertEquals("3", f(e, "inst")); assertEquals("신용카드", f(e, "pay")); assertEquals("true", f(e, "auto"));
        // 취소하면 그 내역만 지운다. 금액이 다른 취소는 아무것도 지우지 않는다
        noti("card", "신한카드", "승인취소 가*나 4,500원 스타벅스", now + 600000); noti("card", "신한카드", "승인취소 77,000원 스타벅스", now + 700000); Recorder.flush(c);
        a = entries(); assertEquals(1, a.length()); assertEquals("300000", f(a.getJSONObject(0), "amount"));
        System.out.println("기록: " + s.list("log"));
    }
    @Test public void 끊겨도_나중에_보내고_겹치지_않는다() throws Exception {
        Net.base = "http://127.0.0.1:1"; noti("card", "신한카드", "승인 4,500원 스타벅스", now);
        assertFalse(Recorder.flush(c)); assertEquals(1, s.list("queue").length());
        JSONArray q = s.list("queue"); Net.base = "http://127.0.0.1:8085"; assertTrue(Recorder.flush(c)); assertEquals(1, entries().length());
        String id = q.getJSONObject(0).getString("id");
// 권한이 막히면 버리지 않고 남겨 둔다
        s.put("queue", q); s.p.edit().putString("home", "zzzzzzzzzzzzzzzzzzzzzzzz").commit(); assertFalse(Recorder.flush(c)); assertEquals(1, s.list("queue").length());
        s.p.edit().putString("home", H).commit();
        s.put("queue", q); assertTrue(Recorder.flush(c)); assertEquals(1, entries().length()); assertEquals(0, s.list("queue").length());
    }
    static void walk(View v, StringBuilder b) { if (v instanceof TextView) b.append(((TextView) v).getText()).append(" / "); if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) walk(((ViewGroup) v).getChildAt(i), b); }
    @Test public void 화면() throws Exception {
        s.p.edit().clear().commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get(); org.robolectric.shadows.ShadowWebView w = Shadows.shadowOf(a.web);
        assertEquals(MainActivity.URL, w.getLastLoadedUrl());
        assertTrue(MainActivity.ours(MainActivity.URL + "#analysis")); assertFalse(MainActivity.ours("https://console.firebase.google.com/"));
        assertTrue(w.getWebViewClient().shouldOverrideUrlLoading(a.web, "https://console.firebase.google.com/")); assertEquals(Intent.ACTION_VIEW, Shadows.shadowOf(a).getNextStartedActivity().getAction());
        MainActivity.Bridge b = a.new Bridge(); assertEquals("", b.code()); assertTrue(b.status().contains("연결"));
        b.connect("demo-gagyebu." + H); assertEquals("demo-gagyebu." + H, b.code()); assertTrue(b.status().contains("누구"));
        s.p.edit().putString("by", "me1").commit(); b.connect("demo-gagyebu." + H); assertEquals("me1", s.by()); // 같은 가계부면 설정을 지킨다
        b.connect(""); assertEquals("", b.code()); assertEquals("", s.by()); b.connect("demo-gagyebu." + H);
        b.openAlarm(); assertEquals(AlarmActivity.class.getName(), Shadows.shadowOf(a).getNextStartedActivity().getComponent().getClassName());
        b.share("코드"); assertEquals(Intent.ACTION_CHOOSER, Shadows.shadowOf(a).getNextStartedActivity().getAction());
        b.save("gagyebu.csv", "가,나"); org.robolectric.shadows.ShadowLooper.idleMainLooper(); assertEquals(Intent.ACTION_CREATE_DOCUMENT, Shadows.shadowOf(a).getNextStartedActivity().getAction());
        AlarmActivity m = Robolectric.buildActivity(AlarmActivity.class).setup().get(); for (int i = 0; i < 50 && m.who.getChildCount() == 0; i++) { Thread.sleep(100); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        ((RadioButton) m.who.getChildAt(0)).setChecked(true); assertEquals("me1", s.by());
        m.sample.setText("승인 12,000원 3개월 스타벅스"); m.tryParse(); System.out.println(m.tried.getText());
        m.sample.setText("승인 12,000원 3개월 스타벅스");
        ((CompoundButton) m.kind.getChildAt(0)).setChecked(true); s.p.edit().putStringSet("apps", new HashSet<String>(Arrays.asList("card"))).commit(); s.log("12,000원 스타벅스: 적었어요"); m.refresh();
        ViewGroup sc = (ViewGroup) ((ViewGroup) m.findViewById(android.R.id.content)).getChildAt(0); View v = sc.getChildAt(0);
        v.measure(View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY), 0); v.layout(0, 0, 720, v.getMeasuredHeight());
        android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(720, v.getMeasuredHeight(), android.graphics.Bitmap.Config.ARGB_8888); android.graphics.Canvas cv = new android.graphics.Canvas(bm); cv.drawColor(0xfffffaf5); v.draw(cv);
        StringBuilder sb = new StringBuilder(); walk(m.getWindow().getDecorView(), sb); System.out.println(sb);
    }
}
