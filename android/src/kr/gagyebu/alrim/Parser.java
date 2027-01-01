package kr.gagyebu.alrim;

import java.util.Calendar;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 카드 알림 문장에서 금액, 가게, 날짜, 할부, 취소 여부를 뽑는다. 안드로이드 기능을 쓰지 않는다. */
final class Parser {
    static final class Result {
        long amount; int inst = 1; boolean cancel; String shop = "", pay, cat, date;
    }
    private static final Pattern MONEY = Pattern.compile("(?<![\\d,.])(\\d{1,3}(?:,\\d{3})+|\\d+)\\s*원");
    private static final Pattern TOTAL = Pattern.compile("(누적|잔액|잔여|한도|총\\s*이용|이용\\s*가능|합계|포인트|적립)[^\\n\\d]{0,12}[\\d,]+\\s*(원|P|점)?");
    private static final Pattern SKIP = Pattern.compile("광고|인증번호|본인확인|거절|실패|미승인|불가|한도\\s*초과|결제\\s*예정|예정\\s*금액|결제일|청구|명세서|이벤트|카드\\s*대금|이용\\s*대금|자동이체|송금|이체|충전|입금|환급|환불\\s*예정");
    private static final Pattern PAID = Pattern.compile("승인|결제|사용|취소");
    private static final Pattern INST = Pattern.compile("(\\d{1,2})\\s*개월");
    private static final Pattern DATE = Pattern.compile("(?<!\\d)(\\d{1,2})(?:/|\\.|월\\s*|-)(\\d{1,2})일?(?=\\s|$|\\(|,|\\d{2}:)");
    private static final String BRAND = "(?:신한|삼성|현대|KB\\s*국민|국민|KB|롯데|우리|하나|NH\\s*농협|농협|NH|BC|비씨|씨티|IBK|기업|카카오|네이버|토스|케이|삼성|페이코|SSG|스마일)";

    private static final String[][] CATS = {
        {"식비", "쿠팡이츠|배달의민족|배민|우아한|요기요|식당|김밥|치킨|피자|버거|맥도날드|롯데리아|국밥|분식|한식|고기|갈비|초밥|스시|반점|국수|냉면|족발|보쌈"},
        {"여가·여행", "메가박스|CGV|롯데시네마|야놀자|여기어때|항공|호텔|리조트|펜션|노래|볼링|PC방|헬스|골프"},
        {"카페·간식", "스타벅스|커피|카페|이디야|투썸|메가엠지씨|빽다방|컴포즈|할리스|파리바게|뚜레쥬르|베이커리|제과|배스킨|던킨|설빙|GS25|지에스25|씨유|CU|세븐일레븐|이마트24|편의점"},
        {"교통", "택시|티머니|버스|지하철|철도|코레일|KTX|SRT|주유|오일|에너지|충전소|주차|하이패스|도로공사|쏘카|T맵"},
        {"장보기", "이마트|홈플러스|롯데마트|하나로마트|코스트코|트레이더스|마트|슈퍼|쿠팡|컬리|정육|청과|시장"},
        {"의료", "병원|의원|약국|치과|한의원|안과|피부과"},
        {"통신·구독", "SKT|SK텔레콤|케이티|유플러스|LGU|넷플릭스|NETFLIX|유튜브|YOUTUBE|GOOGLE|구글|APPLE|애플|티빙|웨이브|멜론"},
        {"주거·관리비", "관리비|전력|도시가스|수도|아파트"},
        {"생활용품", "다이소|올리브영|무인양품|이케아|오늘의집"},
    };

    static String category(String shop) {
        String u = shop.toUpperCase();
        for (String[] c : CATS) if (Pattern.compile(c[1]).matcher(u).find()) return c[0];
        return "기타";
    }

    static Result parse(String title, String body, long when) {
        title = title == null ? "" : title.trim();
        body = body == null ? "" : body.trim();
        String all = (title + "\n" + body).replace('\u00a0', ' ').replace("\r", "");
        String money = TOTAL.matcher(all).replaceAll("\n");
        if (SKIP.matcher(all).find() || !PAID.matcher(all).find()) return null;
        Matcher m = MONEY.matcher(money);
        if (!m.find()) return null;
        Result r = new Result();
        try { r.amount = Long.parseLong(m.group(1).replace(",", "")); } catch (NumberFormatException e) { return null; }
        if (r.amount <= 0 || r.amount > 1000000000L) return null;
        r.cancel = all.contains("취소");
        Matcher i = INST.matcher(all);
        if (i.find()) { int n = Integer.parseInt(i.group(1)); if (n >= 2 && n <= 60) r.inst = n; }
        r.date = date(all, when);
        r.pay = all.contains("체크") || all.contains("뱅크") ? "체크카드"
            : Pattern.compile("(카카오|네이버|토스|삼성|애플)\\s*페이|페이코|간편결제").matcher(all).find() && !all.contains("카드") ? "간편결제" : "신용카드";
        if (!r.pay.equals("신용카드")) r.inst = 1;
        r.shop = shop(TOTAL.matcher(body).replaceAll("\n"));
        if (r.shop.isEmpty()) r.shop = shop(TOTAL.matcher(title).replaceAll("\n"));
        r.cat = category(r.shop);
        return r;
    }

    private static String shop(String t) {
        t = t.replaceAll("\\[[^\\]]*\\]|\\([^)]*\\)", "\n");
        t = MONEY.matcher(t).replaceAll("\n");
        t = t.replaceAll("\\d{1,2}\\s*개월|일시불|할부", "\n");
        t = t.replaceAll("\\d{1,2}:\\d{2}(:\\d{2})?", "\n");
        t = DATE.matcher(t).replaceAll("\n");
        t = t.replaceAll("\\S*\\*\\S*", "\n");
        t = t.replaceAll(BRAND + "\\s*(?:체크|신용)?\\s*(?:카드|페이|Pay|뱅크|은행|체크)\\s*\\d{0,4}", "\n");
        t = t.replaceAll(BRAND + "\\s*\\d{4}", "\n");
        t = t.replaceAll("승인\\s*취소|취소\\s*승인|승인|결제\\s*완료|결제|취소|사용|체크\\s*카드|신용\\s*카드|(?<=^|\\s)카드(?=\\s|$)", "\n");
        t = t.replaceAll("(되었|됐|했|하였|되)(습니다|어요)|완료|(?<=\\s|^)(고객님|회원님|님)(?=\\s|$|,)", "\n");
        String best = "";
        for (String s : t.split("[\\n|/,]+|\\s{2,}")) {
            s = s.trim().replaceAll("^[\\-:.·>\\s]+|[\\-:.·!\\s]+$", "").replaceAll("^(가맹점|사용처|이용처|내역)\\s*:?\\s*", "");
            s = s.replaceAll("(에서|에)$", "").trim();
            if (s.length() < 2 || !s.matches(".*[가-힣A-Za-z].*")) continue;
            if (s.matches("(체크|신용|국내|해외|일반|내역|안내|알림|금액|가맹점|본인|가족|이|가|을|를|" + BRAND + ")+")) continue;
            best = s;
        }
        return best.length() > 40 ? best.substring(0, 40) : best;
    }

    /** 문장에 적힌 날짜가 최근 7일 안이면 쓰고, 아니면 알림이 온 날로 한다. */
    private static String date(String t, long when) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(when);
        Matcher m = DATE.matcher(t);
        while (m.find()) {
            int mo = Integer.parseInt(m.group(1)), d = Integer.parseInt(m.group(2));
            if (mo < 1 || mo > 12 || d < 1 || d > 31) continue;
            for (int back = 0; back <= 7; back++) {
                Calendar x = (Calendar) c.clone();
                x.add(Calendar.DATE, -back);
                if (x.get(Calendar.MONTH) + 1 == mo && x.get(Calendar.DATE) == d) return fmt(x);
            }
        }
        return fmt(c);
    }
    private static String fmt(Calendar c) {
        return String.format(java.util.Locale.US, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DATE));
    }
}
