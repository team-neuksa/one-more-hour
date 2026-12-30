"use client";

import { useEffect, useRef, useState } from "react";
import {
  DEFAULT_FRIENDS,
  type Finding,
  type Meeting,
  type Plan,
  PlanError,
  clock,
  countWord,
  dayType,
  fetchPlan,
  fromHash,
  isFixedHoliday,
  minutesSince,
  nextFriday,
  spoken,
  toHash,
} from "../lib/plan";
import { togetherLine } from "../lib/share";
import { LastTrainFinding, findingLine } from "./LastTrainFinding";
import { Members } from "./Members";
import { Restaurants } from "./Restaurants";
import { Send } from "./Send";
import { Stage, type StageHandle } from "./Stage";
import { useBroadcast } from "./useBroadcast";

const FIRST: Meeting = {
  date: "2027-01-08",
  holiday: false,
  start: "GANGNAM",
  buffer: 10,
  friends: DEFAULT_FRIENDS,
  pick: "",
};

const RETRY_MS = 8000;

export function ChairApp({ sample, savedFinding }: { sample: Plan; savedFinding: Finding }) {
  const [meeting, setMeeting] = useState(FIRST);
  // 화면에 보이는 결과와 그 결과를 계산한 모임. 입력을 고치는 동안에도 짝이 맞게 함께 둔다.
  const [shown, setShown] = useState({ plan: sample, meeting: FIRST });
  const [error, setError] = useState<PlanError | null>(null);
  const [loading, setLoading] = useState(false);
  const [attempt, setAttempt] = useState(0);
  const [started, setStarted] = useState(false);
  const [now, setNow] = useState(0);
  const stage = useRef<StageHandle>(null);

  useEffect(() => {
    const open = () => {
      const date = nextFriday(Date.now());
      setMeeting(fromHash(location.hash) ?? { ...FIRST, date, holiday: isFixedHoliday(date) });
    };
    open();
    setStarted(true);
    setNow(Date.now());
    const timer = setInterval(() => setNow(Date.now()), 30_000);
    // 열어 둔 화면에 친구가 보낸 다른 링크를 붙여 넣은 경우
    addEventListener("hashchange", open);
    return () => {
      clearInterval(timer);
      removeEventListener("hashchange", open);
    };
  }, []);

  const complete = meeting.friends.every((f) => f.to);
  const question = JSON.stringify([meeting.friends.map((f) => f.to), dayType(meeting), meeting.buffer, meeting.start]);

  useEffect(() => {
    if (!started || !complete) return;
    const abort = new AbortController();
    let retry: ReturnType<typeof setTimeout> | undefined;
    setLoading(true);
    fetchPlan(meeting, abort.signal)
      .then((plan) => {
        setShown({ plan, meeting });
        setError(null);
        setLoading(false);
        if (plan.source.state === "LOADING") retry = setTimeout(() => setAttempt((n) => n + 1), RETRY_MS);
      })
      .catch((reason: unknown) => {
        if (abort.signal.aborted) return;
        const problem = reason instanceof PlanError ? reason : new PlanError("막차 서버에 연결하지 못했습니다.", false);
        setError(problem);
        setLoading(false);
        // 무료 서버는 쉬다가 깨어나는 데 시간이 걸린다.
        if (!problem.input) retry = setTimeout(() => setAttempt((n) => n + 1), RETRY_MS);
      });
    return () => {
      abort.abort();
      clearTimeout(retry);
    };
  }, [question, attempt, started, complete]); // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    if (started) history.replaceState(null, "", toHash(meeting));
  }, [meeting, started]);

  const { plan } = shown;
  const finding = plan.source.finding ?? savedFinding;
  // 막차를 말하는 답이 늘면 "그래서"가 말이 되지 않는다.
  const rare = finding.lastTrain * 10 <= finding.answers;
  const current = complete && !error && !loading;
  // 이름, 날짜, 고른 식당은 다시 계산하지 않아도 되므로 바로 보여 준다.
  const view: Meeting = {
    ...shown.meeting,
    date: current ? meeting.date : shown.meeting.date,
    pick: meeting.pick,
    friends: shown.meeting.friends.map((f, i) =>
      meeting.friends.length === shown.meeting.friends.length ? { ...f, name: meeting.friends[i].name } : f,
    ),
  };
  const best = plan.choices[0];
  const choice = plan.choices.find((c) => c.restaurant.id === meeting.pick) ?? best;
  const all = `${countWord(view.friends.length)}이`;
  const tops = plan.choices.filter((c, i) => plan.choices.findIndex((o) => o.areaLabel === c.areaLabel) === i);

  const broadcast = useBroadcast(
    view,
    choice,
    stage,
    choice.together === null
      ? `${choice.areaLabel} ${choice.restaurant.name}: ${togetherLine(view, choice)}`
      : `${choice.areaLabel} ${choice.restaurant.name}, ${spoken(choice.together)}까지 ${all} 함께입니다.`,
  );

  const elapsed = minutesSince(view.date, now);
  const tonight = broadcast.lastLeave !== null && elapsed >= 17 * 60 && elapsed < broadcast.lastLeave;
  const pick = (id: string) => setMeeting((m) => ({ ...m, pick: id }));

  return (
    <>
      <header className="hero">
        <div className="in">
          <p className="brand">막차 의자</p>
          <h1>어느 식당에 가야 {countWord(view.friends.length)}이 제일 오래 놀까?</h1>
          <p className="finding">{findingLine(finding)}. {rare && "그래서 "}막차 시간으로 비교합니다.</p>
          <a className="jump" href="#members" onClick={(e) => {
            e.preventDefault();
            document.getElementById("members")?.scrollIntoView({ behavior: "smooth" });
          }}>
            우리 이름과 내릴 역 넣기
          </a>
          <div className="tops">
            {tops
              .toSorted((a, b) => a.areaLabel.localeCompare(b.areaLabel, "ko"))
              .map((c) => (
                <button
                  key={c.areaLabel}
                  aria-pressed={c.restaurant.id === choice.restaurant.id}
                  onClick={() => pick(c.restaurant.id)}
                >
                  <span>{c === best ? `${c.areaLabel}, 제일 오래` : c.areaLabel}</span>
                  <b>{c.together === null ? "막차 무관" : spoken(c.together)}</b>
                  <span className="cut">{c.restaurant.name}</span>
                </button>
              ))}
          </div>
          <div className="led">
            <div className="time">{clock(broadcast.now)}</div>
            <div aria-live="polite">{broadcast.caption}</div>
          </div>
        </div>
        <Stage ref={stage} guests={broadcast.guests} />
        <div className="controls">
          <div className="in row">
            <button className="main" disabled={!broadcast.hasTrains} onClick={broadcast.playing ? broadcast.stop : broadcast.preview}>
              {broadcast.playing ? "멈추기" : broadcast.mode === "done" ? "다시 듣기" : "방송 미리 듣기"}
            </button>
            <button className="sub" aria-pressed={broadcast.muted} onClick={broadcast.toggleMute}>
              {broadcast.muted ? "소리 켜기" : "소리 끄기"}
            </button>
          </div>
          <div className="in">
            {tonight && !broadcast.playing ? (
              <button className="live" onClick={broadcast.live}>
                지금 시각에 맞춰 방송하기
              </button>
            ) : (
              <p>
                {broadcast.mode === "live"
                  ? "화면을 켜 두면 일어날 시간마다 방송합니다."
                  : "모임 날 저녁에 이 화면을 열면 실제 시각에 맞춰 방송할 수 있습니다."}
              </p>
            )}
          </div>
        </div>
      </header>

      <main>
        {plan.source.example && (
          <p className="in notice" role="note">
            {plan.source.state === "LOADING"
              ? "GenRank에서 식당을 받는 중입니다. 받을 때까지 예시 식당을 보여 줍니다."
              : "식당은 지어낸 예시입니다. 막차 시각은 실제 시간표로 계산했습니다."}
          </p>
        )}
        <Members
          meeting={meeting}
          choice={shown.meeting.friends.length === meeting.friends.length && current ? choice : null}
          error={error}
          loading={loading}
          onChange={setMeeting}
          onRetry={() => setAttempt((n) => n + 1)}
        />
        <Restaurants plan={plan} meeting={view} choice={choice} onPick={pick} />
        <LastTrainFinding finding={finding} saved={!plan.source.finding} />
        <Send meeting={view} choice={choice} ready={current} />
        <section className="in small">
          <h2>계산 방법</h2>
          <p>
            일어날 시간은 막차 시각에서 역까지 걷는 시간과 여유 시간을 뺀 값입니다. 막차는 서울교통공사 1~9호선
            시간표(2026년 9월 1일 기준)로 구했고, 갈아타는 데 4분이 걸린다고 봤습니다. 걷는 시간은 직선거리로
            추정했습니다.
          </p>
          <p>
            수인분당선, 신분당선, 경의중앙선, 공항철도, 인천 1·2호선은 아직 넣지 못했습니다. 이 노선으로 갈 수 있는
            역은 실제 막차가 더 늦을 수 있습니다. 출발 전에 지하철 앱으로 한 번 더 확인하세요.
          </p>
        </section>
      </main>
    </>
  );
}
