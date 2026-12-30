"use client";

import { useState } from "react";
import { type Choice, type Meeting, toHash } from "../lib/plan";
import { calendarFile, shareText } from "../lib/share";

export function Send({ meeting, choice, ready }: { meeting: Meeting; choice: Choice; ready: boolean }) {
  const [message, setMessage] = useState("");
  const text = shareText(meeting, choice);

  async function send() {
    // 지금 1위라서 보이는 식당도 받는 사람에게 그대로 보이게 id를 넣는다.
    const url = `${location.origin}${location.pathname}${toHash({ ...meeting, pick: choice.restaurant.id })}`;
    if (navigator.share && matchMedia("(pointer: coarse)").matches) {
      try {
        await navigator.share({ text, url });
        return;
      } catch (reason) {
        if (reason instanceof DOMException && reason.name === "AbortError") return;
      }
    }
    try {
      await navigator.clipboard.writeText(`${text}\n${url}`);
      setMessage("복사했습니다. 단톡방에 붙여 넣으세요.");
    } catch {
      setMessage("복사하지 못했습니다. 아래 글을 길게 눌러 복사해 주세요.");
    }
  }

  function saveCalendar() {
    const file = new Blob([calendarFile(meeting, choice, Date.now())], { type: "text/calendar;charset=utf-8" });
    const link = document.createElement("a");
    link.href = URL.createObjectURL(file);
    link.download = `막차의자-${meeting.date}.ics`;
    link.click();
    setTimeout(() => URL.revokeObjectURL(link.href), 10_000);
    setMessage("받은 파일을 열면 일어날 시간 10분 전에 알림이 옵니다.");
  }

  return (
    <section className="in">
      <h2>단톡방에 보내기</h2>
      <pre className="card">{text}</pre>
      <div className="row">
        <button className="main" disabled={!ready} onClick={send}>
          글과 링크 보내기
        </button>
        <button className="sub" disabled={!ready || choice.members.every((m) => m.leave === null)} onClick={saveCalendar}>
          캘린더 저장
        </button>
      </div>
      <p className="hint" aria-live="polite">
        {message || "링크에는 친구 이름과 내릴 역이 들어 있습니다. 아는 사람에게만 보내세요."}
      </p>
    </section>
  );
}
