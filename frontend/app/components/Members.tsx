"use client";

import { useEffect, useState } from "react";
import {
  AREAS,
  type Area,
  type Choice,
  MAX_FRIENDS,
  MIN_FRIENDS,
  type Meeting,
  type PlanError,
  clock,
  cutName,
  dateLabel,
  dayType,
  isDate,
  isFixedHoliday,
  nameOf,
} from "../lib/plan";

const DAY_LABEL = { DAY: "평일", SAT: "토요일", END: "휴일" };

/** 역 이름은 다 적었을 때만 계산에 넘긴다. */
function StationInput({ label, value, stations, onCommit }: {
  label: string;
  value: string;
  stations: string[];
  onCommit: (value: string) => void;
}) {
  const [text, setText] = useState(value);
  useEffect(() => setText(value), [value]);
  const commit = (next: string) => next.trim() !== value && onCommit(next.trim());
  return (
    <input
      aria-label={label}
      list="stations"
      placeholder="내릴 역"
      maxLength={20}
      value={text}
      enterKeyHint="done"
      onChange={(e) => {
        setText(e.target.value);
        // 목록에서 고른 경우. 한글을 조합하는 중에는 기다린다.
        const native = e.nativeEvent as InputEvent;
        if (!native.isComposing && native.inputType !== "insertText" && stations.includes(e.target.value)) {
          commit(e.target.value);
        }
      }}
      onBlur={() => commit(text)}
      onKeyDown={(e) => {
        if (e.key === "Enter" && !e.nativeEvent.isComposing) commit(text);
      }}
    />
  );
}

export function Members({ meeting, choice, error, loading, onChange, onRetry }: {
  meeting: Meeting;
  choice: Choice | null;
  error: PlanError | null;
  loading: boolean;
  onChange: (meeting: Meeting) => void;
  onRetry: () => void;
}) {
  const [stations, setStations] = useState<string[]>([]);
  useEffect(() => {
    if (stations.length || error) return;
    fetch("/api/stations")
      .then((r) => (r.ok ? r.json() : []))
      .then(setStations)
      .catch(() => {});
  }, [error, stations.length]);

  const { friends } = meeting;
  const edit = (index: number, change: Partial<Meeting["friends"][number]>) =>
    onChange({ ...meeting, friends: friends.map((f, i) => (i === index ? { ...f, ...change } : f)) });
  const empty = friends.some((f) => !f.to);

  return (
    <section className="in" id="members">
      <h2>누가 어디까지 가나요?</h2>
      <datalist id="stations">
        {stations.map((s) => (
          <option key={s} value={s} />
        ))}
      </datalist>
      <ul className="members">
        {friends.map((friend, i) => {
          const time = choice?.members[i];
          return (
            <li key={i}>
              <input
                aria-label={`${i + 1}번째 친구 이름`}
                value={friend.name}
                placeholder="이름"
                onChange={(e) => {
                  // 조합 중에 자르면 글자가 깨진다.
                  const composing = (e.nativeEvent as InputEvent).isComposing;
                  edit(i, { name: composing ? e.target.value : cutName(e.target.value) });
                }}
                onBlur={(e) => edit(i, { name: cutName(e.target.value) })}
              />
              <StationInput
                label={`${nameOf(friend)} 님이 내릴 역`}
                value={friend.to}
                stations={stations}
                onCommit={(to) => edit(i, { to })}
              />
              <div className="leave">
                {!time ? (
                  <span>{friend.to ? "…" : "역을 넣어 주세요"}</span>
                ) : time.leave !== null ? (
                  <>
                    <b>{clock(time.leave)}</b>
                    <span>
                      {time.station} {clock(time.train!)}
                    </span>
                  </>
                ) : (
                  <span>{time.way === "WALK" ? "걸어서 귀가" : "막차를 찾지 못함"}</span>
                )}
              </div>
              {friends.length > MIN_FRIENDS && (
                <button
                  className="remove"
                  aria-label={`${nameOf(friend)} 님 빼기`}
                  onClick={() => onChange({ ...meeting, friends: friends.filter((_, k) => k !== i) })}
                >
                  ×
                </button>
              )}
            </li>
          );
        })}
      </ul>
      {friends.length < MAX_FRIENDS && (
        <button className="line" onClick={() => onChange({ ...meeting, friends: [...friends, { name: "", to: "" }] })}>
          친구 추가
        </button>
      )}

      <div className="message" aria-live="polite">
        {error ? (
          <p className="error">
            {error.message}
            {!error.input && " 아래 결과는 마지막으로 계산한 값입니다. "}
            {!error.input && <button onClick={onRetry}>다시 시도</button>}
          </p>
        ) : empty ? (
          <p>내릴 역을 모두 넣으면 다시 계산합니다.</p>
        ) : loading ? (
          <p>막차를 계산하고 있습니다.</p>
        ) : null}
      </div>

      <div className="options">
        <label>
          모임 날
          <input
            type="date"
            value={meeting.date}
            onChange={(e) => {
              const date = e.target.value;
              if (isDate(date)) onChange({ ...meeting, date, holiday: isFixedHoliday(date) });
            }}
          />
        </label>
        <label>
          처음 생각한 동네
          <select value={meeting.start} onChange={(e) => onChange({ ...meeting, start: e.target.value as Area })}>
            {AREAS.map((a) => (
              <option key={a.id} value={a.id}>
                {a.label}
              </option>
            ))}
          </select>
        </label>
        <label>
          여유 시간
          <select value={meeting.buffer} onChange={(e) => onChange({ ...meeting, buffer: Number(e.target.value) })}>
            {[...new Set([0, 5, 10, 15, 20, 30, meeting.buffer])]
              .sort((a, b) => a - b)
              .map((n) => (
                <option key={n} value={n}>
                  {n}분
                </option>
              ))}
          </select>
        </label>
      </div>
      <label className="check">
        <input
          type="checkbox"
          checked={meeting.holiday}
          onChange={(e) => onChange({ ...meeting, holiday: e.target.checked })}
        />
        공휴일입니다
      </label>
      <p className="hint">
        {dateLabel(meeting.date)}, {DAY_LABEL[dayType(meeting)]} 시간표로 계산합니다.
      </p>
    </section>
  );
}
