"use client";

import { useState } from "react";
import { type Choice, type Meeting, type Plan, countWord, spoken } from "../lib/plan";
import { togetherLine } from "../lib/share";

/** 이만큼 이내의 차이는 걷는 시간 추정 오차와 구별되지 않는다(분). */
const SAME = 5;
const FOLDED = 5;

const title = (c: Choice) => `${c.areaLabel} ${c.restaurant.name}`;

function headline(plan: Plan, meeting: Meeting) {
  const best = plan.choices[0];
  const base = plan.choices.find((c) => c.restaurant.id === plan.baseline);
  const rival = plan.choices.find((c) => c.areaLabel !== best.areaLabel);
  const all = `${countWord(meeting.friends.length)}이`;
  if (best.together === null) return `${title(best)}: ${togetherLine(meeting, best)}`;
  if (rival?.together != null && best.together - rival.together <= SAME) {
    return `${title(best)}, ${title(rival)}. 두 곳은 ${best.together - rival.together}분 차이라 거의 같습니다. 먹고 싶은 곳으로 가세요.`;
  }
  if (base && best !== base && best.extra !== null && best.extra > 0) {
    return `${title(best)}에 가면 ${title(base)}보다 ${best.extra}분 더 함께 있습니다.`;
  }
  return `${title(best)}에서 ${spoken(best.together)}까지 ${all} 함께 있습니다.`;
}

export function Restaurants({ plan, meeting, choice, onPick }: {
  plan: Plan;
  meeting: Meeting;
  choice: Choice;
  onPick: (id: string) => void;
}) {
  const [open, setOpen] = useState(false);
  const { source } = plan;
  const list = open ? plan.choices : plan.choices.filter((c, i) => i < FOLDED || c === choice);
  const base = plan.choices.find((c) => c.restaurant.id === plan.baseline);

  return (
    <section className="in">
      <h2>{headline(plan, meeting)}</h2>
      {base && (
        <p className="hint">
          {source.example
            ? `비교 기준은 ${base.areaLabel}의 첫 번째 예시 식당입니다.`
            : `비교 기준은 ${base.areaLabel}에서 AI가 가장 많이 추천한 ${base.restaurant.name}입니다.`}
        </p>
      )}
      <ol className="places">
        {list.map((c) => {
          const r = c.restaurant;
          const chosen = c === choice;
          return (
            <li key={r.id} className={chosen ? "chosen" : undefined}>
              <button aria-pressed={chosen} onClick={() => onPick(r.id)}>
                <b>{c.together === null ? "–" : spoken(c.together)}</b>
                <span className="name">
                  {r.name}
                  <small>
                    {c.areaLabel}
                    {!source.example && `, AI 답변 ${r.answers}개 중 ${r.mentions}개가 추천`}
                  </small>
                </span>
                <span className="extra">
                  {c === base ? "기준" : c.extra === null ? "" : c.extra > 0 ? `+${c.extra}분` : c.extra < 0 ? `−${-c.extra}분` : "같음"}
                </span>
              </button>
              {chosen && (
                <div className="detail">
                  <p>{togetherLine(meeting, c)}</p>
                  <p>
                    {[...new Set(c.members.filter((m) => m.station).map((m) => `${m.station}역까지 걸어서 약 ${m.walk}분`))].join(", ")}
                  </p>
                  {r.quote && (
                    <blockquote>
                      {r.quote}
                      <cite>AI 답변 중에서{r.model && ` (${r.model})`}</cite>
                    </blockquote>
                  )}
                  {r.address && <p>{r.address}</p>}
                  <p>영업시간은 가기 전에 확인하세요.</p>
                  {!source.example && (
                    <p className="links">
                      <a
                        href={`https://map.naver.com/p/search/${encodeURIComponent(`${r.name} ${r.address?.split(" ")[1] ?? c.areaLabel}`)}`}
                        target="_blank"
                        rel="noreferrer"
                      >
                        네이버 지도
                      </a>
                      {r.questionUrl && (
                        <a href={r.questionUrl} target="_blank" rel="noreferrer">
                          GenRank 원본 질문
                        </a>
                      )}
                    </p>
                  )}
                </div>
              )}
            </li>
          );
        })}
      </ol>
      {plan.choices.length > FOLDED && (
        <button className="line" onClick={() => setOpen(!open)}>
          {open ? "접기" : `식당 ${plan.choices.length}곳 모두 보기`}
        </button>
      )}
      {!source.example && (
        <p className="hint">
          동네마다 AI가 많이 추천한 식당을 모아 시간만 비교했습니다. AI 답변 {source.answers}개 중 막차나 귀가를 말한 답은{" "}
          {source.lastTrainAnswers}개였습니다. 데이터 출처 <a href="https://www.genrank.com/ko-kr">GenRank.com</a>
          {source.week && `, ${source.week} 주 측정`}
        </p>
      )}
    </section>
  );
}
