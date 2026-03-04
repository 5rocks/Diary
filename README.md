# Diary Android App

`우리의 일기장` 웹 서비스(`Tomcat + PostgreSQL`)에 접속하는 Android WebView 앱입니다.

## 기능
- 앱에서 `경석/성원` 탭 접근
- URL 설정(서버 주소 변경)
- Pull-to-refresh
- WebView 뒤로가기 지원

## 기본 접속 URL
- 에뮬레이터 기준: `http://10.0.2.2:8080/spaces`

실기기에서는 앱 메뉴 `URL 설정`에서 다음처럼 변경하세요.
- 예: `http://192.168.0.15:8080/spaces`

## 실행
1. Android Studio에서 `diary-android` 폴더 열기
2. Gradle Sync
3. 에뮬레이터/실기기에서 Run

## 참고
- PC에서 Docker 앱이 실행 중이어야 합니다.
- 명령어: `docker compose up -d --build` (서버 프로젝트 경로에서 실행)
