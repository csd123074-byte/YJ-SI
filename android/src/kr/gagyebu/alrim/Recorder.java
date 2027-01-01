package kr.gagyebu.alrim;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** 읽은 알림을 한 건의 내역으로 만들어 보낼 줄에 세우고, 줄에 있는 것을 보낸다. */
final class Recorder {
    private static final long SAME = 5 * 60 * 1000L, KEEP = 60L * 24 * 3600 * 1000;

    static void take(Context c, String app, String title, String body, long when) {
        Store s = new Store(c);
        if (!s.ready() || !s.apps().contains(app)) return;
        Parser.Result r = Parser.parse(title, body, when);
        if (r == null) return;
        try {
            synchronized (Store.LOCK) {
                JSONArray seen = s.list("seen");
                int hash = (title + "\n" + body).hashCode();
                // 같은 결제를 카드 앱, 문자, 간편결제 앱이 함께 알려도 한 번만 적는다
                for (int i = 0; i < seen.length(); i++) {
                    JSONObject o = seen.getJSONObject(i);
                    if (o.getLong("amount") == r.amount && o.getBoolean("cancel") == r.cancel && Math.abs(when - o.getLong("when")) < SAME
                        && (!o.getString("app").equals(app) || o.getInt("hash") == hash)) return;
                }
                JSONObject me = new JSONObject().put("amount", r.amount).put("cancel", r.cancel).put("when", when).put("app", app).put("hash", hash).put("shop", r.shop);
                JSONObject job;
                if (r.cancel) {
                    JSONObject hit = null;
                    for (int i = seen.length() - 1; i >= 0; i--) {
                        JSONObject o = seen.getJSONObject(i);
                        if (o.getBoolean("cancel") || !o.has("id") || o.optBoolean("gone") || o.getLong("amount") != r.amount || when - o.getLong("when") > KEEP) continue;
                        if (o.getString("shop").equals(r.shop)) { hit = o; break; }
                    }
                    s.add("seen", me, 400);
                    if (hit == null) { s.log("취소 " + won(r.amount) + " " + r.shop + ": 맞는 내역이 없어 그대로 뒀어요"); return; }
                    String id = hit.getString("id");
                    JSONArray now = s.list("seen");
                    for (int i = 0; i < now.length(); i++) if (id.equals(now.getJSONObject(i).optString("id"))) now.getJSONObject(i).put("gone", true);
                    s.put("seen", now);
                    job = new JSONObject().put("id", id).put("del", true).put("text", "취소 " + won(r.amount) + " " + r.shop);
                } else {
                    String id = "auto-" + UUID.randomUUID().toString().replace("-", "");
                    JSONObject e = new JSONObject().put("type", "out").put("kind", s.kind()).put("amount", r.amount).put("cat", r.cat)
                        .put("memo", r.shop).put("by", s.by()).put("date", r.date).put("at", when).put("pay", r.pay).put("auto", true);
                    if (r.inst > 1) e.put("inst", r.inst);
                    s.add("seen", me.put("id", id), 400);
                    job = new JSONObject().put("id", id).put("entry", e).put("text", won(r.amount) + " " + r.shop);
                }
                s.add("queue", job, 500);
            }
            schedule(c);
        } catch (JSONException e) { s.log("알림을 처리하지 못했어요"); }
    }

    static void schedule(Context c) {
        JobScheduler j = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        j.schedule(new JobInfo.Builder(1, new ComponentName(c, SendJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setBackoffCriteria(30000, JobInfo.BACKOFF_POLICY_EXPONENTIAL).build());
    }

    private static final Object SENDING = new Object();
    /** 모두 보냈으면 true. 인터넷이 없거나 서버가 바쁘면 남겨 두고 나중에 다시 보낸다. */
    static boolean flush(Context c) {
        Store s = new Store(c);
        synchronized (SENDING) {
            while (true) {
                JSONObject job;
                synchronized (Store.LOCK) { job = s.list("queue").optJSONObject(0); }
                if (job == null) return true;
                try {
                    boolean del = job.optBoolean("del");
                    Net.Reply r = del ? Net.delete(s, job.getString("id")) : Net.create(s, job.getString("id"), job.getJSONObject("entry"));
                    boolean already = !del && r.code == 409;
                    if (r.code >= 300 && r.code != 400 && !already) { s.p.edit().putString("stuck", "가계부가 받지 않았어요 (" + r.code + "). 내역은 남겨 두고 다시 보낼게요.").commit(); return false; }
                    s.p.edit().remove("stuck").commit();
                    s.log(r.code < 300 || already ? job.getString("text") + (del ? ": 내역에서 지웠어요" : ": 적었어요") : job.getString("text") + ": 가계부가 거절했어요 (" + r.code + ")");
                } catch (java.io.IOException e) { return false; } catch (JSONException e) { s.log("보낼 내역 하나가 깨져서 건너뛰었어요"); }
                synchronized (Store.LOCK) {
                    JSONArray q = s.list("queue"), rest = new JSONArray();
                    for (int i = 0; i < q.length(); i++) if (!job.optString("id").equals(q.optJSONObject(i).optString("id")) || job.optBoolean("del") != q.optJSONObject(i).optBoolean("del")) rest.put(q.opt(i));
                    s.put("queue", rest);
                }
            }
        }
    }
    static String won(long n) { return String.format(java.util.Locale.KOREA, "%,d원", n); }
}
