# HS AIR 항공권 예매 시스템

한성대학교 객체지향프로그래밍 팀 프로젝트 · 9조 · Java 17 · Swing · 외부 라이브러리 없음

## 목차
1. [프로젝트 개요](#1-프로젝트-개요)
2. [팀 구성](#2-팀-구성)
3. [개발 환경](#3-개발-환경)
4. [프로젝트 폴더 구조](#4-프로젝트-폴더-구조)
5. [실행 방법](#5-실행-방법)
6. [OOP 적용 내용](#6-oop-적용-내용)
7. [객체지향 설계 개선 내용](#7-객체지향-설계-개선-내용)
8. [기능 테스트 결과](#8-기능-테스트-결과)
9. [생성형 AI 활용](#9-생성형-ai-활용)

---

## 1. 프로젝트 개요

### 프로젝트명
HS AIR 항공권 예매 시스템

### 작업저장소
https://github.com/cozyaroma/hs-air-booking

### 개발 목적
항공사 예매 흐름(항공권 검색 → 항공권 선택 → 승객 정보 → 좌석 → 결제 → 예약 조회·체크인·취소)을 객체지향 설계로 구현한다.
국내선/국제선, 성인/소아/유아, 일반석/비상구석/비즈니스석, 결제 수단마다 규칙이 다르므로
상속·다형성·추상화가 실제로 필요한 구조를 만들고, 규칙은 해당 객체가 스스로 판단하도록 설계하는 것을 목표로 했다.

### 주요 기능
| 영역 | 기능 |
| --- | --- |
| 회원 | 회원가입(가입 즉시 로그인), 로그인, 로그아웃, 비밀번호 해시 저장 |
| 항공권 검색 | 편도/왕복, 출발지별 운항 도착지만 표시, 달력 날짜 선택(날짜별 최저가 표시), 인원 규칙 검사, 만 나이 계산기, 요금 안내 |
| 항공권 선택 | 시간대 필터, 정렬(출발순·가격순), 왕복은 가는 편 도착 1시간 이후 오는 편만 선택, 예상 합계 |
| 승객 정보 | 승객 유형별 입력 카드, 국제선 여권번호, 나이·여권·유아 보호자 규칙 검사 |
| 좌석 선택 | 구간별 좌석 배치도, 비상구석 제한(만 15세 이상·유아 동반 불가)·추가 요금, 자동 배정 |
| 결제 | 추가 수하물, 승객×구간 요금표, 신용카드/계좌이체/간편결제, 결제 정보 마스킹, 취소·환불 규정 표 |
| 예약 조회 | 예약 목록·상세, 구간별 온라인 체크인, 남은 시간에 따른 취소 수수료 견적과 취소 |
| 요금 | 좌석 등급 배율, 승객 유형별 운임 비율, 임박 예약 할인(7일 5%, 72시간 10%, 24시간 20%) |

### 화면
| 1. 항공권 검색 | 2. 항공권 선택 |
| --- | --- |
| ![항공권 검색](docs/images/1-search.png) | ![항공권 선택](docs/images/2-flight-select.png) |
| **3. 승객 정보** | **4. 좌석 선택** |
| ![승객 정보](docs/images/3-passenger.png) | ![좌석 선택](docs/images/4-seat.png) |
| **5. 결제** | **6. 예약 완료** |
| ![결제](docs/images/5-payment.png) | ![예약 완료](docs/images/6-confirmation.png) |
| **7. 내 예약** | |
| ![내 예약](docs/images/7-my-bookings.png) | |

## 2. 팀 구성

팀: **9조** (김예찬, 나경민, 남상현)

| 담당 | 이름 (학번) | 맡은 부분 | 실제 담당 기능 |
| --- | --- | --- | --- |
| A | 김예찬 (2271142) | 항공권 검색 · 항공권 선택 | `ui/page/search`: 검색 조건 입력, 달력, 만 나이 계산기, 요금 안내, 항공권 목록 필터·정렬, 왕복 연결 선택, 예상 합계 / 시연용 노선 데이터 확장 |
| B | 남상현 (2293046) | 승객 정보 · 좌석 선택 | `ui/page/passenger`: 승객 입력 카드, 승객 객체 생성·검증 요청, 좌석 배치도, 좌석 배정·해제, 자동 배정 |
| C | 나경민 (2271013) | 결제 · 예약 완료 · 내 예약, 통합 | `ui/page/payment`: 결제 폼 구조, 수하물·요금표, 예약 확정, 체크인·취소, 규정 표 / 저장소 관리와 A·B·C 코드 통합 |

공용 코드(도메인·서비스·페이지 틀·로그인·테스트 도구)는 프로젝트 시작 시 함께 정한 설계를 바탕으로 생성하고, 각 담당이 자기 파트에 필요한 부분을 검토했다.

## 3. 개발 환경

| 항목 | 내용 |
| --- | --- |
| 언어 | Java 17 (JDK 17, 21에서 확인) |
| UI | Java Swing (Metal Look and Feel) |
| 외부 라이브러리 | 없음 |
| 개발 도구 | IntelliJ IDEA, Git, GitHub |
| 생성형 AI | Claude (C), Codex (A), Gemini (B) |
| 인코딩 | UTF-8 |

## 4. 프로젝트 폴더 구조

```
(프로젝트 루트 = 제출 폴더)
├─ README.md
├─ *_최종발표자료.pdf          최종 발표 자료
├─ run.bat / run.sh            프로그램 실행 (컴파일 포함)
├─ test.bat / test.sh          전체 자동 테스트
├─ build.sh                    macOS/Linux 공통 컴파일 (run.sh, test.sh 등이 사용)
├─ page.bat / page.sh          페이지 하나만 시연 데이터로 열기 (개발용)
├─ context.bat / context.sh    담당별 AI 작업 자료 묶음 만들기 (개발용)
├─ AGENTS.md, CLAUDE.md, GEMINI.md, .github/   AI 작업 규칙 (팀 공통)
├─ docs/
│  ├─ class-diagram.md         UML 클래스 다이어그램 (최종 설계)
│  ├─ ARCHITECTURE.md          계층 구조와 페이지 연결 방식
│  ├─ pages/                   담당별 기능 요구사항 (A, B, C)
│  ├─ images/                  실행 화면
│  ├─ ai-log/                  팀원별 AI 활용 및 코드 검토·수정 내역
│  └─ AI-GUIDE.md, GIT-GUIDE.md   AI 요청 방법, 브랜치·PR 규칙 (팀 작업용)
├─ src/airline/
│  ├─ app/          시작점(Main), 객체 조립(AppFactory), 샘플 데이터
│  ├─ domain/       user · flight · seat · passenger · booking (업무 규칙을 가진 객체)
│  ├─ policy/       취소 수수료·수하물 규정
│  ├─ payment/      결제 수단 (신용카드, 계좌이체, 간편결제)
│  ├─ repository/   저장소 인터페이스와 메모리 구현
│  ├─ service/      회원 · 항공권 검색 · 예약 서비스, 요금 계산
│  ├─ exception/    업무 규칙 예외 계층
│  ├─ util/         앱 시계(시연용 시각 이동), 표시 형식
│  ├─ dev/          개발 도구 (페이지 단독 실행, 시연 데이터)
│  └─ ui/           공용 틀(BasePanel, MainFrame, BookingSession) + login + common(공용 화면 부품)
│     └─ page/      search(A) · passenger(B) · payment(C)
└─ test/airline/    자동 테스트 (공용, A, B, C, 페이지, 화면 흐름)
```

## 5. 실행 방법

### 준비
- JDK 17 이상을 설치하고 `java -version`으로 확인한다.

### 명령줄 실행
| 운영체제 | 실행 | 테스트 |
| --- | --- | --- |
| Windows | `run.bat` 더블클릭, 또는 PowerShell에서 `.\run.bat` | `test.bat` (PowerShell: `.\test.bat`) |
| macOS / Linux | `sh ./run.sh` | `sh ./test.sh` |

스크립트가 `src`를 `out` 폴더로 컴파일한 뒤 `airline.app.Main`을 실행한다. 반드시 README가 있는 폴더에서 실행한다.

### IntelliJ IDEA 실행
1. `File → Open`으로 README가 있는 프로젝트 폴더를 연다.
2. `File → Project Structure → Project`에서 SDK를 JDK 17 이상으로 지정한다.
3. `src` 폴더 우클릭 → `Mark Directory as → Sources Root`, `test` 폴더 → `Test Sources Root`로 지정한다.
   (지정하지 않으면 실행 버튼이 활성화되지 않는다.)
4. `src/airline/app/Main.java`를 열고 실행한다. 테스트는 `test/airline/AllTests.java`를 실행한다.

### 사용 방법
- 시연 계정: `demo` / `demo1234` (예약 2건 포함). 새 계정 가입도 가능하다.
- 승객 정보, 신용카드, 계좌이체 화면의 **[시연용 예시 입력]** 버튼으로 올바른 입력값을 채울 수 있다.
- 헤더의 **[시각 이동]** 메뉴로 현재 시각을 앞당겨 임박 예약 할인, 체크인 가능 시간, 취소 수수료 변화를 확인할 수 있다.
- 회원·예약은 메모리에 저장되므로 프로그램을 종료하면 초기화된다.
- 결제는 모의 결제이며 실제 결제가 일어나지 않는다. 카드번호는 가린 형태로만 저장된다.

## 6. OOP 적용 내용

### 6-1. 네 가지 원리

| 원리 | 적용 클래스 · 메서드 | 적용 이유 |
| --- | --- | --- |
| **은닉성** | `Seat.reserve()/release()` (필드 `reserved`는 private) | 이미 예약된 좌석의 중복 예약을 좌석 객체가 직접 막는다. 상태 변경 경로가 하나다. |
| | `Booking.cancel()/checkIn()`, `BookingStatus.canTransitionTo()` | 취소된 예약의 재취소처럼 잘못된 상태 변경을 예약 객체가 거부한다. |
| | `Itinerary` (private 생성자 + `oneWay()/roundTrip()`) | 시간이 맞지 않는 왕복 여정은 객체 자체가 만들어지지 않는다. |
| | `User.checkPassword()`, `PasswordHasher` | 비밀번호 원문은 저장하지 않고, 꺼내는 메서드도 두지 않는다. |
| | `CreditCardPayment` | CVC·카드 비밀번호는 검사만 하고 저장하지 않으며, 가린 카드번호만 보관한다. |
| | `BookingSession` | 페이지 간 데이터 전달 통로. 앞 단계가 바뀌면 뒤 단계 값(좌석·수하물)을 스스로 비운다. |
| **상속성** | `Flight ← DomesticFlight / InternationalFlight` | 편명·시각·좌석 관리는 부모에 두고, 성인 기준 나이·체크인 시간·규정만 자식이 정한다. |
| | `Seat ← EconomySeat ← ExitRowSeat`, `Seat ← BusinessSeat` | 비상구석은 일반석이면서 추가 요금과 나이 제한만 더한다. `super.checkOccupant()`로 부모 규칙을 유지한다. |
| | `Passenger ← AdultPassenger / ChildPassenger / InfantPassenger` | 이름 정리·여권 검사는 부모에, 운임 비율·나이 검사는 자식에 둔다. |
| | `AbstractPayment ← CreditCard / BankTransfer / SimplePayment` | 결제 순서는 부모가 고정하고(템플릿 메서드) 수단별 검사만 자식이 구현한다. |
| | `BasePanel ← 7개 페이지`, `AbstractPaymentForm ← 결제 폼 3개` | 화면 틀과 입력칸 배치 코드를 한 번만 작성한다. |
| | `AirlineException ← 상황별 예외 11개` | 예외마다 알림창 제목만 다르게 정한다. |
| **다형성** | `passenger.getFareRate(flight)` (`FareCalculator`) | 승객 종류를 if 문으로 나누지 않는다. 유아는 항공권에게 다시 물어 국내선 0, 국제선 0.1을 받는다. |
| | `seat.checkOccupant()`, `seat.getExtraFee()` | 좌석 종류를 묻지 않고 좌석에게 규칙과 요금을 묻는다. |
| | `flight.getCancellationPolicy()` | 국내선/국제선이 각자 다른 수수료 규정 객체를 돌려준다. |
| | `PaymentForm.createPayment()` (`PaymentPage`) | 결제 페이지는 선택된 폼이 무엇인지 모르고 결제 객체만 받는다. |
| | `TimeFilter.matches()`, `FlightSort.comparator()` | 필터·정렬 항목마다 메서드를 재정의한 enum. 페이지는 선택된 항목에게 판단을 맡긴다. |
| | `AirlineException.getTitle()` | `BasePanel.showError()` 한 곳에서 모든 예외를 처리해도 제목이 예외마다 달라진다. |
| **추상성** | `PaymentMethod`, `CancellationPolicy`, `BaggagePolicy` (인터페이스) | 서비스는 결제 수단·규정의 구체 클래스를 모르고 약속(인터페이스)에만 의존한다. |
| | `UserRepository`, `FlightRepository`, `BookingRepository` | 메모리 저장을 파일 저장으로 바꿔도 `AppFactory`만 수정하면 된다. |
| | `AppContext` | 페이지는 `MainFrame`이 아닌 인터페이스에 의존하므로 화면 없이 테스트할 수 있다(`HeadlessAppContext`). |
| | `Flight`, `Seat`, `Passenger`, `BasePanel`의 추상 메서드 | 공통 흐름은 부모가 정하고, 반드시 달라야 하는 부분만 비워 둔다. |

### 6-2. 함께 사용한 설계 원칙과 패턴

| 원칙·패턴 | 위치 | 효과 |
| --- | --- | --- |
| 단일 책임 원칙 | `CalendarMonth`, `SeatMapPanel`, `SeatButton`, `InputFormats`, `PriceTablePanel` | 계산·그리기·흐름 제어를 분리해 각 클래스가 바뀌는 이유를 하나로 줄였다. |
| 개방-폐쇄 원칙 | 결제 수단, 승객 유형, 좌석 종류, 정렬 기준 | 새 종류를 클래스·상수 추가로 늘리고 기존 코드는 수정하지 않는다. |
| 의존성 역전 원칙 | `BookingService → PaymentMethod, BookingRepository`, 페이지 → `AppContext` | 상위 코드가 구체 클래스 대신 추상에 의존한다. |
| 템플릿 메서드 | `AbstractPayment.pay()`, `BasePanel.refresh()` | 순서는 `final`로 고정하고 일부 단계만 하위 클래스가 채운다. |
| 팩토리 | `PassengerFactory`, `PageRegistry` | 어떤 클래스를 만들지 한 곳에서 결정한다. |
| 의존성 주입 | `AppFactory` | 저장소·서비스 조립을 한 곳에 모은다. |

### 6-3. 확장 예시 (수정 범위)

| 변경 요청 | 수정할 곳 |
| --- | --- |
| 비상구석 나이 제한 변경 | `ExitRowSeat.MIN_AGE` |
| 소아 운임 비율 변경 | `ChildPassenger.FARE_RATE` |
| 국내선 취소 수수료 변경 | `DomesticCancellationPolicy`의 구간표 (규정 표 화면에 자동 반영) |
| 임박 예약 할인율 변경 | `FareCalculator.lastMinuteDiscountRate()` |
| 결제 수단 추가 | `AbstractPayment` 하위 클래스 + `AbstractPaymentForm` 하위 클래스 + `PaymentPage.forms`에 한 줄 |
| 정렬 기준 추가 | `FlightSort`에 상수 하나 (`FlightSelectPage` 수정 없음) |
| 저장 방식 변경 | `BookingRepository` 구현 클래스 추가 + `AppFactory`에서 교체 |

전체 클래스 관계는 [`docs/class-diagram.md`](docs/class-diagram.md)에 영역별 UML로 정리했다.

## 7. 객체지향 설계 개선 내용

AI가 생성한 파트별 코드를 하나로 통합한 초기 설계 버전을 팀이 검토해 개선점을 정리하고, AI에게 수정을 요청해 최종 버전으로 개선했다.
검토 기준은 "타입을 직접 묻는 코드", "같은 규칙이 두 곳 이상에 있는 코드", "한 클래스에 몰린 기능", "페이지 안에 들어간 업무 규칙"이다.

### 7-1. 변경 요약

| # | 파트 | 초기 설계 버전의 문제 | 최종 버전 | 관련 원리 |
| --- | --- | --- | --- | --- |
| 1 | B | 좌석 버튼이 `instanceof ExitRowSeat`로 좌석 종류를 직접 검사 | 좌석 객체에게 `getExtraFee()`를 묻는다 | 다형성, 개방-폐쇄 |
| 2 | B | `SeatPage`(473줄)가 배치도 그리기·좌석 색·승객 선택·배정을 모두 처리 | `SeatPage`(흐름) / `SeatMapPanel`(배치도) / `SeatButton`(좌석 하나)로 분리 | 단일 책임, 캡슐화 |
| 3 | A | 시간대 콤보에 문자열과 enum을 섞고 `instanceof`로 구분, 정렬은 선택 번호로 if 분기 | `TimeFilter.matches()`, `FlightSort.comparator()`를 재정의한 enum | 다형성, 개방-폐쇄 |
| 4 | A | 만 나이 계산기가 국내선 판단식을 따로 작성 (`Route.isDomestic()`과 중복) | `Route.isDomestic()` 하나만 사용 | 캡슐화, 중복 제거 |
| 5 | A | 왕복 연결 가능 여부 검사가 `SearchPage` 안에 있음 | `SearchResult.outboundOptions()/hasOptions()`로 이동 | 책임 위치 정리 |
| 6 | B | 승객 정보 비교 코드가 `PassengerPage` 안에 있음 | `Passenger.hasSameInfoAs()`로 이동 | 캡슐화 |
| 7 | 공용 | 임박 예약 시 고정 금액 할증 (국내선 저가 운임과 맞지 않음) | `FareCalculator.lastMinuteDiscountRate()` 비율 할인 한 곳에서 계산 | 단일 책임 |
| 8 | A·B·C | 설명·유지보수가 어려운 부가 기능이 많음 | 핵심 흐름과 무관한 기능 정리 (7-3) | 단순화 |

### 7-2. 개선 전후 코드 비교

**① 좌석 종류 검사 → 다형성** (`SeatButton`)
```java
// 초기 설계 버전: SeatPage 내부 클래스, 좌석 종류를 직접 검사
} else if (seat instanceof ExitRowSeat) {
    setBackground(UiTheme.SEAT_EXIT);

// 최종 버전: 좌석에게 추가 요금을 묻는다. ExitRowSeat가 getExtraFee()를 재정의한다.
} else if (seat.getExtraFee() > 0) {
    paint(UiTheme.SEAT_EXIT, UiTheme.WARNING, UiTheme.WARNING);
```
유료 좌석 종류가 추가되어도 버튼 코드는 바뀌지 않는다.

**② 좌석 페이지 책임 분리**
```mermaid
---
config:
  class:
    hideEmptyMembersBox: true
---
classDiagram
    direction LR
    class SeatPage_old["SeatPage (초기 설계 버전, 473줄)"] {
        승객 선택
        좌석 배치도 그리기
        좌석 색 결정, instanceof 검사
        좌석 배정·해제
        좌석 요약 카드
    }
    class SeatPage["SeatPage (최종 버전)"] {
        승객 선택
        좌석 배정·해제
    }
    class SeatMapPanel["SeatMapPanel (최종 버전)"] {
        범례 + 좌석 격자 배치
    }
    class SeatButton["SeatButton (최종 버전)"] {
        좌석 하나의 색 결정
    }
    SeatPage *-- SeatMapPanel
    SeatMapPanel *-- SeatButton
```

**③ 필터·정렬 → 상수별 메서드 재정의** (`FlightSelectPage`)
```java
// 초기 설계 버전: 콤보박스 항목이 Object(문자열 "전체" + TimeBand), 정렬은 번호로 분기
if (flight.isBookable(now) && (!(chosenBand instanceof TimeBand) || chosenBand == flight.getTimeBand())) {
int direction = sort.getSelectedIndex();
if (direction == 1) flights.sort(priceComparator...);
else if (direction == 2) flights.sort(priceComparator.reversed()...);

// 최종 버전: 항목 타입을 enum으로 통일하고 판단을 항목에게 맡긴다
.filter(flight -> flight.isBookable(now) && filter.matches(flight))
.sorted(sort.comparator(flight -> app.getSearchService().getAdultPrice(flight, criteria.cabin())))
```

**④ 국내선 판단 중복 제거** (`AgeCalculatorDialog`)
```java
// 초기 설계 버전
boolean domestic = origin.isInKorea() && destination.isInKorea();
// 최종 버전: 노선 객체 한 곳에서만 판단
boolean domestic = route.isDomestic();
```

**⑤ 페이지 안의 업무 규칙 → 도메인·서비스로 이동**
```java
// 초기 설계 버전 (SearchPage): 왕복 연결 가능 여부를 페이지에서 직접 계산
if (!result.hasOptions() || result.criteria().isRoundTrip()
        && result.outbound().stream().noneMatch(flight -> !result.inboundOptionsFor(flight).isEmpty())) {
// 최종 버전: SearchResult가 판단
if (!result.hasOptions()) {
```

### 7-3. 기능 정리 (설명·유지보수 범위 축소)

| 파트 | 정리한 기능 | 이유 |
| --- | --- | --- |
| A | 모든 목적지 일괄 검색 (`DestinationSearch`, `DestinationResultsDialog`) | 핵심 흐름과 별도의 검색 경로. 제거로 도착지 목록이 `JComboBox<Airport>` 단일 타입이 되어 `instanceof`도 사라짐 |
| B | 입력 중 만 나이 표시, 입력칸 강조, 보호자 안내 문구, 입력 중 대문자 변환 | 같은 규칙을 서비스·도메인이 이미 검사함 (대문자 변환은 `Passenger` 생성자, 나이 확인은 A의 계산기와 `validatePassengers()`) |
| B | 좌석 요약 카드, 다음 승객 자동 이동, 좌석 툴팁 | 결제 페이지 요금표와 중복되는 표시 |
| C | 탑승권 창, 예약번호 검색 | 요구사항의 선택 항목. 체크인 기능과 예약 목록은 유지 |

## 8. 기능 테스트 결과

### 8-1. 자동 테스트
`test.bat` (`sh ./test.sh`) 실행 결과 **68개 테스트 모두 통과**.

| 테스트 파일 | 범위 |
| --- | --- |
| `CoreTest` | 로그인·회원가입, 페이지 입장 조건(`Screen.check`), 세션 초기화 규칙 |
| `SearchTest` | 검색 조건 검사, 왕복 연결, 달력 계산, 필터·정렬, 임박 예약 할인 |
| `PassengerSeatTest` | 승객 나이·여권·보호자 규칙, 비상구석 제한, 자동 배정 |
| `PaymentBookingTest` | 결제 형식 검사·마스킹, 예약 생성·실패 시 좌석 복구, 체크인, 취소 수수료, 규정 표 |
| `PageSmokeTest` | 7개 페이지 × 데이터 4종(국내선 편도·왕복, 국제선 유아 동반, 국제선 왕복 가족) 화면 생성 |
| `FlowTest` | 실제 화면 버튼으로 검색 → 선택 → 승객 → 좌석 → 계좌이체 결제 → 예약 완료 → 체크인까지 진행 |

### 8-2. 주요 기능별 결과

| 기능 | 입력 / 조작 | 예상 결과 | 실제 결과 |
| --- | --- | --- | --- |
| 왕복 검색 | 김포 → 제주, 오는 날이 가는 날보다 빠름 | 검색 불가, 날짜 오류 표시 | 일치 |
| 왕복 연결 | 19:50 도착 가는 편 선택 | 20:50 이후 출발 오는 편만 표시 | 일치 |
| 인원 규칙 | 성인 0명 또는 유아 > 성인 | 인원 칸 아래 오류 표시 | 일치 |
| 승객 검증 | 국제선에서 여권번호 누락 | 다음 단계 이동 차단, 알림창 | 일치 |
| 비상구석 | 소아가 비상구석 선택 | 좌석 제한 알림, 배정 안 됨 | 일치 |
| 좌석 미선택 | 한 구간만 선택 후 결제로 이동 | 빠진 구간·승객 목록 표시 | 일치 |
| 요금 | 추가 수하물 선택 | 요금표·결제 버튼 금액 즉시 갱신 | 일치 |
| 임박 예약 할인 | [시각 이동]으로 출발 72시간 이내 | 운임 10% 할인, 세금 그대로 | 일치 |
| 결제 | 잘못된 카드번호 | 결제 정보 오류 알림, 예약 미생성 | 일치 |
| 결제 정보 보호 | 카드 결제 완료 | 예약에는 가린 번호만 저장, 입력칸 초기화 | 일치 |
| 체크인 | 체크인 시작 전 / 후 | 버튼 비활성 / 체크인 완료 표시 | 일치 |
| 취소 | 출발까지 남은 시간별 취소 | 규정 표의 수수료율 적용, 환불 금액 표시 | 일치 |

### 8-3. 발견한 오류와 수정 내용

| 발견한 오류 | 원인 | 수정 |
| --- | --- | --- |
| 왕복 검색 시 연결 가능한 조합이 없어도 선택 화면으로 이동 | 가는 편·오는 편 각각의 존재만 확인 | 연결 가능한 조합이 있을 때만 결과 있음으로 판단 (`SearchResult.hasOptions()`) |
| 새로 검색해도 이전 선택이 남음 | 선택 화면이 이전 결과의 선택을 유지 | 새 검색 결과면 선택 초기화 |
| 승객 정보 페이지를 다시 지나가면 고른 좌석이 사라짐 | 입력이 같아도 세션의 승객을 새 객체로 교체 | 입력이 같으면 교체하지 않음 (`Passenger.hasSameInfoAs()`) |
| 자동 배정 후 다른 구간 탭의 화면이 갱신되지 않음 | 현재 탭만 다시 그림 | 모든 구간 화면 갱신 |
| 결제 수단 선택 버튼이 흰 바탕에 흰 글자로 보임 | 토글 버튼의 배경 그리기 비활성 | 일반 버튼에 선택 색 직접 지정 |
| 내 예약 상세의 오른쪽이 잘림 | 스크롤 영역 안에서 폭을 맞추지 않음 | `Scrollable` 구현 패널로 화면 폭에 맞춤 |
| 시각을 이동해도 항공권 목록 요금이 그대로임 | 화면용 예상 요금 클래스가 공용 계산과 따로 계산 | 공용 `FareCalculator`로 통일 |
| 좌석 페이지 컴파일 오류 | `Optional<Passenger>`를 `Passenger`에 직접 대입 | `.orElse(null)` 사용 |
| 국내선 임박 예약 시 운임이 음수가 됨 | 고정 금액 할인이 국내선 운임보다 큼 | 비율 할인(5%·10%·20%)으로 변경 |

## 9. 생성형 AI 활용

### 9-1. 사용 도구와 활용 수준

| 담당 | 사용 도구 | 활용 수준 | 근거 |
| --- | --- | --- | --- |
| A | Codex | 4단계 | 바이브코딩 중심으로 담당 페이지 구현 |
| B | Gemini | 4단계 | 바이브코딩 중심으로 담당 페이지 구현 |
| C | Claude | 4단계 | 바이브코딩 중심으로 담당 페이지 구현, 공용 코드 생성, 코드 통합·검토 |

활용 수준 기준: 0 직접 개발 / 1 개념 이해·오류 확인 / 2 일부 클래스·메서드 구현 / 3 주요 기능·클래스 구조 생성 / 4 바이브코딩 중심 대부분 구현

### 9-2. 주요 활용 내용

| 항목 | 활용 내용 |
| --- | --- |
| 설계 | 팀이 정한 기능 목록(로그인, 편도·왕복, 달력, 좌석 제한, 결제 수단, 체크인·취소)을 바탕으로 클래스 구조와 페이지 연결 방식 생성 |
| 코드 생성 | 도메인·서비스·공용 화면 틀, 파트별 페이지 구현 |
| 코드 검토 | 통합 코드에서 개선점(7장)과 정리할 기능 후보를 정리하는 데 활용, 팀이 적용 여부 결정 |
| 오류 수정 | 8-3의 오류 원인 분석과 수정 |
| 테스트 | 자동 테스트 작성, 화면 흐름 테스트 작성 |
| 학습 | OOP 개념 설명, 코드 읽는 순서 정리, 발표 준비 자료 작성 |

### 9-3. 주요 프롬프트

A 담당 (Codex)

| 프롬프트 (요약) | 결과 |
| --- | --- |
| 항공권 목록을 카드형으로 바꾸고, 오는 편 갱신·시간대 필터·가격 정렬·예상 합계·달력 최저가를 구현해 줘 | 카드형 목록, 달력 최저가, 왕복 오는 편 갱신 |
| 출발지와 날짜만으로 여러 목적지의 항공권을 비교할 수 있게 해 줘 | '모든 목적지' 검색과 결과 창 (이후 기능 정리에서 제거, 7-3) |
| 성인·소아·유아의 운임 차이를 요금 안내 버튼에서 확인할 수 있게 해 줘 | 검색·선택 화면 공용 `FareGuide` |
| 공항과 노선을 확장하고, 출발이 가까운 예약에 시간 구간별 요금을 적용해 줘 | 시연용 운항 데이터 확장, 공용 요금 계산에 시간 구간 반영 (최종 통합에서 비율 할인으로 변경, 7-1) |
| 통합 브랜치에서 A·B·C 구현을 확인하고 중복·누락·오류를 수정한 뒤 실행 검증까지 해 줘 | 왕복 조합 검사, 새 검색 시 선택 초기화 |
| '모든 목적지' 항목만 제거하고 팀 정리 양식에 맞춰 줘 | 전용 클래스 2개와 검색 분기 제거 |

B 담당 (Gemini)

| 프롬프트 (요약) | 결과 |
| --- | --- |
| B파트 구현에 필요한 담당 파일 범위와 공용 세션·검증 서비스의 연결 규칙을 정리해 줘 | `validatePassengers()`, `checkSeat()` 등 호출할 메서드 확정 |
| 여정과 인원 수에 맞춰 입력 칸을 만들고, 국제선 여권 검증을 거쳐 좌석 화면으로 넘기는 화면을 구현해 줘 | `PassengerRow`로 승객별 입력 카드 분리 |
| 가는 편·오는 편 탭과 기종별 좌석 배치도, 승객별 좌석 배정과 제한 좌석 경고를 구현해 줘 | 구간별 탭, 좌석 상태 색, 배정·해제 |
| 화면 이동 규칙표의 세션 입출력 조건을 작성한 코드가 지키고 있는지 점검해 줘 | `requireItinerary()`, `setPassengers()`, `assignSeat()` 전달 규칙 준수 확인 |
| 핵심 기능은 두고 설명하기 부담스러운 부가 UI를 덜어내 줘 | 실시간 리스너, 하단 요약 박스 등 제거 |
| 수정한 코드의 검증 절차와 팀원 검토용 제거 후보 문서를 정리해 줘 | `test.bat`·`page.bat` 검증, 제거 항목과 설계 이유 문서 |

C 담당 (Claude)

| 프롬프트 (요약) | 결과 |
| --- | --- |
| C 파트를 만든다면 어떤 기능과 화면 구성이 될지 예시를 알려 줘 | 결제·예약 완료·내 예약 화면 구성안 |
| 결제 페이지에서 불필요한 안내 문구는 빼고, 취소 확인창에 시간대별 수수료 표를 같이 보여 줘 | 결제 페이지, 취소 견적 창, 규정 표 |
| 다른 사람들이 작업한 부분이 훼손되지 않도록 병합해 줘 | 파일 단위 비교로 A·B·C 통합 |
| 코드 읽을 순서를 정리하면서 OOP를 이해할 수 있게 설명해 줘 | 코드 읽기 순서와 OOP 설명 자료 |
| OOP 특성과 관계없이 빼도 되는 부분을 찾아 줘 | 파트별 정리 후보 목록 |
| A·B가 정리한 부분을 반영하고, 문구를 정리하고, 설계를 확인하고, 모든 메서드에 주석을 달아 줘 | 최종 통합 코드, 설계 개선 (7장) |
| 임박 예약 할증을 할인으로 바꾸고, 퍼센트 할인으로 조정해 줘 | `FareCalculator` 비율 할인과 테스트 |

팀원별 전체 프롬프트와 상세 내역은 [`docs/ai-log/`](docs/ai-log)에 정리했다.

### 9-4. AI 생성 코드 검토 및 수정 내용

| 검토한 코드 | 발견한 문제 | 요청한 수정 | 결과 |
| --- | --- | --- | --- |
| 결제 페이지 | 실제 서비스에 맞지 않는 안내 문구 | 안내 문구 제거 | 화면 문구 정리 |
| 결제 수단 선택 버튼 | 선택 상태가 보이지 않음 | 버튼 색 수정 | 8-3 반영 |
| 통합 코드 전체 | 타입 검사, 중복 규칙, 큰 클래스 | 설계 개선 | 7장 |
| 파트별 부가 기능 | 설명·유지보수 부담 | 기능 정리 | 7-3 |
| 요금 계산 | 고정 할증이 이상함, 국내선 운임 음수 | 비율 할인으로 변경 | 8-3 반영 |
| 전체 코드 | 메서드 용도 설명 부족 | 모든 클래스·메서드에 주석 작성 | 최종 코드 반영 |
| A `SearchPage`, `CalendarPicker` | 달력 표시와 날짜 배치 계산이 한곳에 섞일 수 있음 | 표시와 계산 분리 | `CalendarMonth` 분리, 화면 없이 테스트 |
| A `SearchPage.search()`, `FlightSelectPage` 오는 편 목록 | 연결할 수 없는 오는 편이 표시되고, 왕복 조합이 없어도 선택 화면으로 이동 | 가는 편에 따라 오는 편 갱신, 검색 단계에서 연결 조합 확인 | `Itinerary.canPair()` 공통 기준, 8-3 반영 |
| A `FlightSelectPage.onShow()` | 새 검색에 이전 선택이 남고, 예상 합계를 중복 갱신 | 새 검색 시 선택 초기화, 갱신 호출 정리 | 8-3 반영 |
| A `FareEstimate` | 화면용 예상 요금을 공용 계산과 별도로 계산해 시각 이동이 반영되지 않음 | 공용 요금 계산 사용 | `FareEstimate` 삭제, `FareCalculator`로 통일 |
| B `SeatPage` | `findPassengerAt()`의 `Optional`을 `Passenger`에 직접 대입해 컴파일 오류 | `.orElse(null)`로 꺼내기 | 컴파일 오류 해결 |
| B `PassengerPage`, `SeatPage` | 부가 UI 코드가 많아 핵심 흐름이 잘 보이지 않음 | 부가 UI 제거 | 7-3 반영 |

### 9-5. 팀이 직접 결정한 객체지향 설계

AI에게 코드를 요청하기 전에 팀이 먼저 정한 구조 원칙이다. 생성된 코드는 이 원칙에 맞는지를 기준으로 검토했고, 맞지 않는 부분은 7장처럼 수정했다.

| 설계 결정 | 적용 위치 | OOP 특성 | 이유 |
| --- | --- | --- | --- |
| 규칙은 그 규칙을 가진 객체가 판단하고, 페이지와 서비스는 묻기만 한다 | 나이 기준 `Passenger.validateAge()`, 착석 제한 `Seat.checkOccupant()`, 상태 변경 `Booking.cancel()/checkIn()`, 수수료 `CancellationPolicy` | 은닉성 | 규칙이 한 객체 안에만 있으므로 규칙이 바뀌어도 그 클래스만 수정한다. 화면마다 같은 검사를 반복하지 않는다. |
| 노선·승객·좌석·결제 수단처럼 규칙이 갈리는 지점마다 상속 계층을 둔다 | `Flight`, `Passenger`, `Seat`, `AbstractPayment`, `TieredCancellationPolicy` | 상속성, 추상성 | 공통 기능은 부모에 한 번만 작성하고, 반드시 달라야 하는 부분만 추상 메서드로 남겨 자식이 구현하게 한다. |
| 종류를 묻는 `if`·`instanceof` 대신 부모 타입으로 메서드를 호출한다 | `getFareRate()`, `checkOccupant()`, `getCancellationPolicy()`, `createPayment()`, `getTitle()` | 다형성 | 승객 유형·좌석·결제 수단이 추가되어도 호출하는 코드는 바뀌지 않는다(개방-폐쇄). 통합 후 검토에서도 이 기준으로 타입 검사 코드를 찾아 고쳤다(7-1). |
| 서비스는 구체 클래스가 아닌 인터페이스에 의존하고, 구현 객체 조립은 한 곳에서 한다 | `PaymentMethod`, `CancellationPolicy`, `BaggagePolicy`, 저장소 인터페이스 3종, `AppFactory` | 추상성 | 결제 수단이나 저장 방식을 바꿔도 `BookingService`는 수정하지 않는다(의존성 역전). |
| A·B·C 페이지는 서로를 참조하지 않고 `BookingSession`으로만 데이터를 주고받는다. 페이지는 `MainFrame` 대신 `AppContext` 인터페이스에 의존한다 | `BookingSession`, `Screen.check()`, `AppContext`, `HeadlessAppContext` | 은닉성, 추상성 | 세 명이 각자 페이지를 동시에 개발할 수 있다. 앞 단계가 바뀌면 세션이 뒤 단계 값을 스스로 비우고, 화면 없이도 페이지를 테스트할 수 있다. |
| 처리 순서는 부모가 `final` 메서드로 고정하고, 단계별 내용만 자식이 채운다 | `BasePanel.refresh()` → `onShow()`, `AbstractPayment.pay()` → `validate()` | 상속성, 추상성 (템플릿 메서드) | 7개 페이지와 3개 결제 수단이 같은 순서를 지키도록 강제한다. |
| 잘못된 상태의 객체는 아예 만들어지지 않게 한다 | `Itinerary`의 private 생성자와 `oneWay()/roundTrip()`, 결제 객체·`Passenger` 생성자의 형식 검사 | 은닉성 | 연결할 수 없는 왕복 여정이나 형식이 틀린 결제 정보가 다음 단계로 넘어가지 않는다. |
| 업무 규칙 위반은 `AirlineException` 하위 예외로 표현하고, 화면은 한 곳에서 처리한다 | `AirlineException` 하위 예외 11개, `BasePanel.showError()` | 상속성, 다형성 | 페이지는 `catch (AirlineException e)` 하나로 처리하고, 알림창 제목은 예외마다 재정의한 `getTitle()`이 정한다. |

그 밖에 팀이 정한 범위와 원칙
- 주제와 범위: 항공권 예매, 로그인 포함, 편도·왕복, 국내선·국제선, 성인·소아·유아
- 결제는 모의 결제로 하고, 카드 정보는 CVC를 저장하지 않으며 가린 번호만 보관
- 화면 문구는 필요한 것만 두고, 코드에는 모든 클래스·메서드에 용도 주석 작성
- 통합 후 검토에서 설계 개선 항목(7-1)과 기능 정리 범위(7-3), 임박 예약 할인율(5%·10%·20%) 결정
