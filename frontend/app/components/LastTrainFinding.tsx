import type { Finding } from "../lib/plan";

export const findingLine = (f: Finding) => `AI 답변 ${f.answers}개 중 막차를 말한 답은 ${f.lastTrain}개`;

const weekLabel = (week: string) => `${week.slice(0, 4)}년 ${Number(week.slice(5, 7))}월 ${Number(week.slice(8))}일`;

/** saved이면 서버가 지금 센 값이 아니라 저장해 둔 값이라, 원본 질문도 일부만 있다. */
export function LastTrainFinding({ finding, saved }: { finding: Finding; saved: boolean }) {
  return (
    <section className="in" id="finding">
      <h2>{findingLine(finding)}입니다</h2>
      <p className="lead">
        AI에게 강남, 홍대, 성수 식당을 추천해 달라고 했을 때 나온 답입니다.
        {finding.hours !== null && ` 영업시간을 말한 답은 ${finding.hours}개였습니다.`} 막차 의자는 AI가 추천한 식당을
        막차 시간으로 다시 비교합니다.
      </p>
      <details>
        <summary>{saved ? "원본 질문 일부 보기" : `원본 질문 ${finding.questions.length}개 보기`}</summary>
        <ul>
          {finding.questions.map((q) => (
            <li key={q.url}>
              <a href={q.url} target="_blank" rel="noreferrer">
                {q.text}
              </a>
            </li>
          ))}
        </ul>
      </details>
      <p className="hint">
        {weekLabel(finding.week)} 주 측정. 막차, 귀가, 지하철이나 대중교통이 끊긴다는 말이 한 번이라도 나온 답을
        셌습니다. 데이터 출처 <a href="https://www.genrank.com/ko-kr">GenRank.com</a>
      </p>
    </section>
  );
}
