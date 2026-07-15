# ShiftFlow

물류센터 근무자(계약직·일용직)를 위한 근무 신청 · 우선순위 기반 자동 배정 · Wi-Fi 출퇴근 관리 플랫폼입니다.

## 📌 프로젝트 소개

ShiftFlow는 여러 물류센터(지점)의 근무 일정을 등록하고, 계약직/일용직 회원이 원하는 근무에 신청하면 **출근 이력과 패널티를 반영한 우선순위 점수**로 공정하게 자동 배정하는 서비스입니다. 결원 발생 시 대기열에서 자동 승급되며, Wi-Fi 기반 인증으로 실제 근무지 출퇴근을 검증합니다.

## 🚀 주요 기능

| 기능 | 설명 |
|---|---|
| 회원 관리 | 휴대폰 인증 회원가입, 로그인/로그아웃, 카카오 OAuth2 로그인 |
| 근무 조회 | 지점별 · 날짜별 근무 목록 및 상세 조회 |
| 근무 신청 | 근무 신청/취소, 중복 신청 방지, 신청 내역 조회 |
| 근무 배정 | 우선순위 점수 계산(출근이력 + 패널티), 자동 배정, 대기열, 자동 승급 |
| 출근 관리 | Wi-Fi 기반 체크인/체크아웃, 출근 이력 조회 |
| 알림 | 근무 확정 / 미선정 / 추가 TO / 프로모션 알림 |
| 관리자 | 지점·근무·TO·신청 현황 관리, 패널티 부여, 수동 승인/승급 |

## 🛠 기술 스택

- **Language**: Java
- **Framework**: Spring Boot
- **Persistence**: Spring Data JPA, QueryDSL
- **Database**: MySQL (local: H2)
- **Concurrency**: Redis Distributed Lock
- **Build Tool**: Gradle
- **API Docs**: OpenAPI 3.0 (Redoc)

> 확정되는 대로 버전 정보(Java/Spring Boot 버전 등)를 추가할 예정입니다.

## 🧩 도메인 구조

```
com.shiftflow
 ├── user           # 사용자 인증 및 정보 관리
 ├── workplace      # 근무지(지점) 관리
 ├── shift          # 근무 일정 및 모집 인원(TO) 관리
 ├── application    # 근무 신청 및 신청 상태 관리
 ├── allocation     # 우선순위 기반 근무 배정
 ├── waitqueue      # 대기열 등록 및 자동 승급
 ├── attendance     # Wi-Fi 기반 출퇴근 인증 및 이력
 └── notification   # 이벤트 기반 알림 발송
```

### 도메인 의존 관계

```
User, Workplace (기반 도메인)
        │
        ▼
      Shift
        │
        ▼
   Application
        │
   ┌────┴────┐
   ▼         ▼
Allocation  WaitQueue
        │
        ▼
   Attendance
        │
        ▼
  Notification (이벤트 구독)
```

## 📋 문서

설계 문서(기능명세서·도메인모델·FSD·ADR)는 Notion에서 관리하고, API 명세·ERD·화면 와이어프레임은 레포 내 `docs/`에서 확인할 수 있습니다.

**Notion**
- [기능명세서](https://app.notion.com/p/ShiftFlow-3815b0b4e56180faa871d0508c2cc7a9?source=copy_link)
- [도메인 식별](https://app.notion.com/p/ShiftFlow-3935b0b4e5618081aa58cd16a4717b7d?source=copy_link)
- [도메인 간 경계 인터페이스](https://app.notion.com/p/ShiftFlow-3935b0b4e56180449c08ef720d45e88c?source=copy_link)
- [기능 상세 명세서 (FSD)](https://app.notion.com/p/ShiftFlow-3815b0b4e56180dfafa7c3187b4fceec?source=copy_link)
- [아키텍처 의사결정 기록 (ADR)](https://app.notion.com/p/ShiftFlow-Architecture-Decision-Record-3895b0b4e5618025811ad972be7b76f2?source=copy_link)

**레포 내 문서**
- [API 명세](./docs/api-spec)
- [ERD](./docs/erd)
- [화면 와이어프레임](./docs/wireframe)

## 📂 프로젝트 구조

```
shiftflow
├── README.md
├── docs
│   ├── api-spec/
│   ├── erd/
│   └── wireframe/
├── src
│   └── main/java/com/shiftflow/
│       ├── user/
│       ├── workplace/
│       ├── shift/
│       ├── application/
│       ├── allocation/
│       ├── waitqueue/
│       ├── attendance/
│       └── notification/
├── build.gradle
├── settings.gradle
└── .gitignore
```

## 🏁 시작하기

```bash
git clone https://github.com/f-lab-edu/shiftflow.git
cd shiftflow
./gradlew bootRun
```

## 📅 진행 상황

작업 목록과 진행 상황은 [GitHub Project](https://github.com/orgs/f-lab-edu/projects) 보드에서 관리합니다.

## 📄 License

미정