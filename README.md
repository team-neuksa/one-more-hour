# 막차 의자 (one-more-hour)

> 어느 식당에 가야 우리가 제일 오래 놀까?

집이 서로 먼 친구 모임의 막차 시간을 비교해, 모두가 가장 오래 함께 있을 수 있는 식당을 찾는 서비스입니다. AI가 많이 추천한 강남, 홍대, 성수 식당을 후보로 씁니다.

**현재 상태:** 첫 동작 버전입니다. 막차는 실제 시간표로 계산합니다. 식당은 GenRank API 키가 있으면 AI가 추천한 식당을, 없으면 지어낸 예시를 보여 줍니다.

## 기능

- **식당 고르기:** 친구 2~6명이 내릴 역, 날짜, 처음 생각한 동네를 넣으면 식당마다 모두 함께 있을 수 있는 시각을 비교합니다.
- **의자와 방송:** 막차 시간이 되면 안내방송이 나오고 의자가 빕니다. 미리 듣거나, 모임 날 실제 시각에 맞춰 틀 수 있습니다.
- **단톡방에 보내기:** 결과를 글과 링크로 보내고, 각자 일어날 시간을 캘린더 파일로 저장합니다. 친구 이름은 주소의 `#` 뒤에만 있어 서버로 가지 않습니다.

## AI 답변에서 찾은 것

2026년 12월 27일 주에 강남, 홍대, 성수 식당을 추천한 AI 답변 84개 중 막차나 귀가를 말한 답은 0개였습니다. 서버는 답변을 받을 때마다 이 수를 다시 셉니다. 키가 없거나 서버가 쉬는 동안에는 저장해 둔 값(`frontend/app/lib/finding.json`)을 측정 주와 함께 보여 줍니다. (출처: GenRank.com)

## 실행

JDK 21과 Node.js 22 이상이 필요합니다. 터미널을 두 개 엽니다.

### 1. backend

Windows PowerShell:

```powershell
cd backend
$env:GENRANK_API_KEY="발급받은 키"   # 없으면 예시 식당으로 실행
.\gradlew.bat bootRun
```

macOS, Linux:

```bash
cd backend
GENRANK_API_KEY="발급받은 키" ./gradlew bootRun
```

매번 넣기 번거로우면 `backend/.env.example`을 `.env`로 복사해 적어도 됩니다. `.env`는 커밋되지 않습니다.

키를 넣고 처음 켜면 분당 한도를 지키느라 식당을 받는 데 1분쯤 걸립니다. 상태와 실패한 까닭은 http://localhost:8080/api/status 에서 볼 수 있습니다.

### 2. frontend

```
cd frontend
npm install
npm run dev
```

http://localhost:3000 을 엽니다. PowerShell이 `npm` 실행을 막으면 `npm.cmd`로 씁니다.

8080 포트를 이미 쓰고 있으면 백엔드를 띄우기 전에 `$env:PORT="8081"`, 프론트엔드를 띄우기 전에 `$env:BACKEND_URL="http://localhost:8081"`을 넣습니다. `npm run build`로 배포할 때는 빌드할 때의 값이 쓰입니다.

### 테스트

```
cd backend
./gradlew test
```

## 구조

```
backend/                Spring Boot (Java 21)
  timetable/            시간표를 거꾸로 훑어 환승까지 포함한 막차 계산
  restaurant/           GenRank 답변에서 식당을 고르고 상가 정보로 위치 찾기
  genrank/              GenRank 호출과 응답 저장
  plan/                 식당별로 함께 있을 수 있는 시각 비교
  tools/prepare_data.py 공공데이터 원본을 서버용 파일로 변환
frontend/               Next.js (TypeScript)
```

첫 화면은 미리 계산한 예시(`frontend/app/lib/sample.json`)로 만들어, 서버가 쉬고 있어도 내용이 보입니다.

## 계산과 한계

- 일어날 시간 = 막차 시각 − 역까지 도보 − 여유 시간. 가장 먼저 일어나는 사람의 시각이 함께 있을 수 있는 시각입니다.
- 환승은 모두 4분, 도보는 직선거리의 1.3배를 시속 4km로 걷는 것으로 추정합니다.
- 1~9호선만 됩니다. 수인분당선, 신분당선, 경의중앙선, 공항철도, 인천 1·2호선은 없습니다.
- 환승까지 포함한 막차는 아직 지하철 앱과 대조하지 않았습니다.
- 9호선 역은 좌표 자료가 없어 식당에서 걸어갈 역으로 쓰지 못합니다. 내릴 역으로는 됩니다.
- 상가 정보에서 지점까지 확인되지 않는 식당은 뺍니다.
- 설날, 추석, 대체공휴일은 화면에서 "공휴일입니다"를 직접 골라야 합니다.

## 쓰는 GenRank API

| 경로 | 쓰는 곳 |
| --- | --- |
| `/api/v2/regions` | 강남구, 마포구, 성동구에서 측정하는 식당 분야 찾기 |
| `/api/v2/categories/{key}/questions` | 분야에 속한 질문 찾기 |
| `/api/v2/questions/results` | AI 답변에서 식당 이름과 추천 문장 읽기 |

한 번 받는 데 하루 한도를 약 25회 씁니다. 응답은 `backend/raw/`에 저장해 3일 동안 다시 쓰며, 커밋하지 않습니다. API 키는 서버에서만 씁니다.

## 데이터 출처

- [GenRank.com](https://www.genrank.com): AI가 추천한 식당과 답변
- [서울교통공사 열차운행시각표](https://www.data.go.kr/data/15098251/fileData.do) (2026년 9월 1일 기준)
- [서울교통공사 역사 좌표](https://www.data.go.kr/data/15099316/fileData.do)
- [소상공인시장진흥공단 상가 정보](https://www.data.go.kr/data/15083033/fileData.do) (2026년 9월)
- 전광판 글꼴 [Galmuri11](https://github.com/quiple/galmuri) (SIL OFL 1.1, `frontend/app/led-LICENSE.txt`)

## AI 사용 범위

- Claude Code: 저장소 구조, 백엔드와 프론트엔드 코드, 테스트, 화면 그림, README 초안
