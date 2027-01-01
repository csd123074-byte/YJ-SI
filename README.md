# YJ-SI

둘이 함께 쓰는 설치형 가계부 웹앱. 공동지출, 개인지출, 수입을 기록하고 월별로 봅니다.

- `docs/`: GitHub Pages로 올라가는 완성된 웹앱. 직접 고치지 않습니다.
- `src/`: 원본. 고친 뒤 `python3 src/build.py`를 실행하면 `docs/`에 반영됩니다.

내역은 이 저장소가 아니라 각자 만든 Firebase Firestore에 저장됩니다. 연결 정보와 초대 코드는 사용하는 기기에만 있으니 여기에 올리지 마세요.

## 카드 알림 자동 기록 (안드로이드)

`android/`는 카드 결제 알림을 읽어 가계부에 적는 도우미 앱이고, 만든 파일은 `docs/gagyebu-alrim.apk`입니다.
읽는 규칙은 `Parser.java`, 예시 확인은 `android/test/ParserCheck.java`에 있습니다.
만들 때는 `android/build.sh`를 씁니다. 서명 키는 저장소에 올리지 않으며, 키가 바뀌면 폰에서 앱을 지우고 다시 설치해야 합니다.
