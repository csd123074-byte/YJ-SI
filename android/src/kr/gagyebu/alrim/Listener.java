package kr.gagyebu.alrim;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class Listener extends NotificationListenerService {
    @Override public void onNotificationPosted(StatusBarNotification n) {
        if (n == null || n.getNotification() == null || (n.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        if (!new Store(this).apps().contains(n.getPackageName())) return; // 고르지 않은 앱의 내용은 열어 보지 않는다
        Bundle x = n.getNotification().extras;
        CharSequence big = x.getCharSequence(Notification.EXTRA_BIG_TEXT), text = x.getCharSequence(Notification.EXTRA_TEXT), title = x.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence body = big != null && (text == null || big.length() >= text.length()) ? big : text;
        Recorder.take(this, n.getPackageName(), title == null ? "" : title.toString(), body == null ? "" : body.toString(), n.getPostTime());
    }
}
