package kr.gagyebu.alrim;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;

public class MainActivity extends Activity {
    private static final int INK = 0xff4a352b, SOFT = 0xff7d6556, FIELD = 0xfffff0e2, ACC = 0xffffb57d, BAND = 0xffffdcbd;
    private Store s;
    private LinearLayout box;
    TextView status, log, tried;
    EditText code, sample;
    RadioGroup who, kind;
    LinearLayout apps;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        s = new Store(this);
        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(0xfffffaf5);
        box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(0, 0, 0, dp(40));
        sc.addView(box); setContentView(sc);

        TextView head = text("공동가계부 알림 도우미", 24, INK);
        head.setBackgroundColor(BAND); head.setPadding(dp(20), dp(24), dp(20), dp(20));
        box.addView(head, new LinearLayout.LayoutParams(-1, -2));
        status = put(text("", 17, INK), 16);
        Switch on = new Switch(this); on.setText("자동으로 기록하기"); on.setTextSize(17); on.setTextColor(INK); on.setMinHeight(dp(48)); on.setChecked(s.on());
        on.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { public void onCheckedChanged(CompoundButton v, boolean c) { s.p.edit().putBoolean("on", c).apply(); refresh(); } });
        put(on, 4);

        title("1. 가계부 연결");
        code = field("가계부 설정에서 보낸 초대 코드");
        code.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        button("연결하기", new View.OnClickListener() { public void onClick(View v) { connect(); } });

        title("2. 누구 폰인가요?");
        who = put(new RadioGroup(this), 4);
        who.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() { public void onCheckedChanged(RadioGroup g, int id) { View v = g.findViewById(id); if (v != null) { s.p.edit().putString("by", (String) v.getTag()).apply(); refresh(); } } });
        put(text("카드로 쓴 돈을 이렇게 적어요. 나중에 가계부에서 고칠 수 있어요.", 15, SOFT), 12);
        kind = put(new RadioGroup(this), 4);
        radio(kind, "공동지출로 적기", "joint", s.kind()); radio(kind, "내 개인지출로 적기", "own", s.kind());
        kind.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() { public void onCheckedChanged(RadioGroup g, int id) { View v = g.findViewById(id); if (v != null) s.p.edit().putString("kind", (String) v.getTag()).apply(); } });

        title("3. 알림을 읽을 앱");
        put(text("카드사 앱만 고르는 게 가장 정확해요. 카드 알림이 문자로만 온다면 메시지 앱을 고르세요. 고르지 않은 앱의 알림은 열어 보지 않아요.", 15, SOFT), 4);
        apps = put(new LinearLayout(this), 8); apps.setOrientation(LinearLayout.VERTICAL);
        listApps(false);

        title("4. 알림 읽기 허용");
        put(text("목록에서 '공동가계부 알림 도우미'를 켜 주세요. '제한된 설정'이라고 막히면 아래 앱 정보를 열고 오른쪽 위 ⋮에서 '제한된 설정 허용'을 누른 뒤 다시 켜세요.", 15, SOFT), 4);
        button("알림 접근 설정 열기", new View.OnClickListener() { public void onClick(View v) { startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); } });
        button("앱 정보 열기", new View.OnClickListener() { public void onClick(View v) { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } });

        title("시험해 보기");
        put(text("카드 알림 문장을 붙여 넣으면 어떻게 읽는지 보여 줘요. 가계부에는 적지 않아요.", 15, SOFT), 4);
        sample = field("알림 문장"); sample.setMinLines(3); sample.setGravity(android.view.Gravity.TOP);
        button("읽어 보기", new View.OnClickListener() { public void onClick(View v) { tryParse(); } });
        tried = put(text("", 16, INK), 8);

        title("최근 기록");
        log = put(text("", 15, SOFT), 4);
        if (!s.home().isEmpty()) loadMembers();
    }
    @Override protected void onResume() {
        super.onResume(); refresh();
        if (s.list("queue").length() > 0) Recorder.schedule(this);
    }

    boolean allowed() {
        String v = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        if (v != null) for (String c : v.split(":")) { ComponentName n = ComponentName.unflattenFromString(c); if (n != null && n.getPackageName().equals(getPackageName())) return true; }
        return false;
    }
    void refresh() {
        status.setText(!s.on() ? "지금은 꺼져 있어요." : s.home().isEmpty() ? "먼저 가계부를 연결해 주세요." : s.by().isEmpty() ? "누구 폰인지 골라 주세요." : s.apps().isEmpty() ? "알림을 읽을 앱을 골라 주세요." : !allowed() ? "알림 읽기를 허용해 주세요." : "준비됐어요. 카드를 쓰면 자동으로 적어요.");
        StringBuilder b = new StringBuilder(); JSONArray a = s.list("log");
        for (int i = a.length() - 1; i >= 0; i--) b.append(a.optJSONObject(i).optString("t")).append('\n');
        int q = s.list("queue").length();
        log.setText((q > 0 ? "보내기를 기다리는 내역 " + q + "건\n" + s.p.getString("stuck", "") + "\n" : "") + (b.length() > 0 ? b : "아직 없어요."));
    }
    void connect() {
        String[] c = code.getText().toString().trim().split("\\.");
        if (c.length != 2 || !c[0].matches("[a-z][a-z0-9-]{4,28}[a-z0-9]") || !c[1].matches("[a-z0-9]{24}")) { status.setText("초대 코드가 맞지 않아요. 받은 코드를 그대로 붙여 넣어 주세요."); code.setError("코드를 확인해 주세요"); return; }
        if (!c[1].equals(s.home())) s.p.edit().putString("project", c[0]).putString("home", c[1]).remove("by").remove("queue").remove("seen").apply();
        code.setError(null); code.setText("");
        loadMembers();
    }
    private void loadMembers() {
        new Thread() { @Override public void run() {
            try { final Map<String, String> m = Net.members(s); runOnUiThread(new Runnable() { public void run() { showMembers(m); } }); }
            catch (Exception e) { runOnUiThread(new Runnable() { public void run() { who.removeAllViews(); who.addView(text("가계부에 연결하지 못했어요. 인터넷과 초대 코드를 확인해 주세요.", 15, SOFT)); } }); }
        } }.start();
    }
    void showMembers(Map<String, String> m) {
        String by = s.by(); who.removeAllViews();
        for (Map.Entry<String, String> e : m.entrySet()) radio(who, e.getValue(), e.getKey(), by);
        if (m.isEmpty()) who.addView(text("가계부에 먼저 두 사람 이름을 적어 주세요.", 15, SOFT));
        refresh();
    }
    private void listApps(boolean all) {
        apps.removeAllViews();
        final PackageManager pm = getPackageManager(); final Set<String> on = s.apps();
        List<String[]> L = new ArrayList<String[]>();
        for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
            String pk = r.activityInfo.packageName, n = r.loadLabel(pm).toString(); boolean dup = pk.equals(getPackageName());
            for (String[] o : L) dup |= o[0].equals(pk);
            boolean money = n.matches("(?i).*(카드|페이|pay|뱅크|bank|은행|토스|toss|메시지|messages|페이코|ISP).*");
            if (!dup && (all || money || on.contains(pk))) L.add(new String[]{pk, n});
        }
        Collections.sort(L, new Comparator<String[]>() { public int compare(String[] a, String[] b) { int x = (on.contains(a[0]) ? 0 : 1) - (on.contains(b[0]) ? 0 : 1); return x != 0 ? x : a[1].compareTo(b[1]); } });
        for (final String[] a : L) {
            CheckBox c = new CheckBox(this); c.setText(a[1]); c.setTextSize(16); c.setTextColor(INK); c.setMinHeight(dp(48)); c.setChecked(on.contains(a[0]));
            c.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { public void onCheckedChanged(CompoundButton v, boolean k) { Set<String> x = s.apps(); if (k) x.add(a[0]); else x.remove(a[0]); s.p.edit().putStringSet("apps", x).apply(); refresh(); } });
            apps.addView(c);
        }
        if (!all) { Button b = make("다른 앱도 보기", new View.OnClickListener() { public void onClick(View v) { listApps(true); } }); apps.addView(b); }
    }
    void tryParse() {
        Parser.Result r = Parser.parse("", sample.getText().toString(), System.currentTimeMillis());
        tried.setText(r == null ? "카드 결제 알림으로 보지 않아서 적지 않아요." : (r.cancel ? "취소 알림이에요. 맞는 내역을 지워요.\n" : "") + Recorder.won(r.amount) + "\n가게: " + (r.shop.isEmpty() ? "못 읽음" : r.shop) + "\n분류: " + r.cat + "\n결제: " + r.pay + (r.inst > 1 ? " " + r.inst + "개월 할부" : "") + "\n날짜: " + r.date);
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private TextView text(String t, int size, int color) { TextView v = new TextView(this); v.setText(t); v.setTextSize(size); v.setTextColor(color); v.setLineSpacing(0, 1.2f); return v; }
    private <T extends View> T put(T v, int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.setMargins(dp(20), dp(top), dp(20), 0); box.addView(v, p); return v; }
    private void title(String t) { TextView v = text(t, 20, INK); v.setTypeface(null, android.graphics.Typeface.BOLD); put(v, 32); }
    private GradientDrawable round(int color) { GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(18)); return g; }
    private EditText field(String hint) { EditText e = new EditText(this); e.setHint(hint); e.setTextSize(16); e.setTextColor(INK); e.setHintTextColor(SOFT); e.setBackground(round(FIELD)); e.setPadding(dp(16), dp(14), dp(16), dp(14)); return put(e, 8); }
    private Button make(String t, View.OnClickListener l) { Button b = new Button(this); b.setText(t); b.setAllCaps(false); b.setTextSize(17); b.setTextColor(INK); b.setBackground(round(ACC)); b.setMinHeight(dp(50)); b.setStateListAnimator(null); b.setOnClickListener(l); return b; }
    private void button(String t, View.OnClickListener l) { put(make(t, l), 10); }
    private void radio(RadioGroup g, String t, String tag, String now) { RadioButton r = new RadioButton(this); r.setId(View.generateViewId()); r.setText(t); r.setTag(tag); r.setTextSize(16); r.setTextColor(INK); r.setMinHeight(dp(48)); g.addView(r, new RadioGroup.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT)); if (tag.equals(now)) g.check(r.getId()); }
}
