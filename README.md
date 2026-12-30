# 막차 의자 (one-more-hour)

> 어느 식당에 가야 넷이 제일 오래 놀까?

집이 서로 먼 친구 모임의 막차 시간을 비교해, 모두가 가장 오래 함께 있을 수 있는 식당을 찾는 서비스입니다. AI가 많이 추천한 강남, 홍대, 성수 식당을 후보로 씁니다.

**현재 상태:** 뼈대만 있습니다. 막차 계산과 식당 비교는 아직 없습니다.

## 구조

```
backend/   Spring Boot (Java 21). GenRank를 호출하고 화면에 데이터를 준다
frontend/  Next.js (TypeScript). 화면을 보여 준다
```

GenRank API 키는 `backend/.env`에만 둡니다. 화면 코드와 저장소에는 넣지 않습니다. GenRank 원본 응답은 `backend/raw/`에 두며 커밋되지 않습니다.

## 실행

### backend (JDK 21)

```bash
cd backend
cp .env.example .env    # 발급받은 키를 채운다
./gradlew bootRun       # http://localhost:8080/api/health
./gradlew test
```

Windows 명령 프롬프트에서는 `./gradlew` 대신 `gradlew.bat`을 씁니다.

### frontend (Node.js 22 이상)

```bash
cd frontend
npm install
npm run dev                    # http://localhost:3000
```

## 쓰는 GenRank API

| 경로 | 쓰는 곳 |
| --- | --- |
| `/api/v2/regions` | 지역 목록 (호출 코드만 있고 아직 화면에 쓰지 않음) |

출처: [GenRank.com](https://www.genrank.com)

## AI 사용 범위

- Claude Code: 저장소 초기 구조, GenRank 호출 코드와 테스트, README 초안
