"use client";

import { type RefObject, useEffect, useRef, useState } from "react";
import { type Choice, type Friend, type Meeting, minutesSince, nameOf, spoken } from "../lib/plan";
import { chime, silence, speak, unlock, wait } from "../lib/sound";
import type { Guest, StageHandle } from "./Stage";

/** 이만큼 남으면 가방을 챙긴다(분). */
const PACKING = 10;

type Mode = "idle" | "preview" | "live" | "done";

const packLine = (friend: Friend) =>
  `잠시 후 ${nameOf(friend)} 님의 ${friend.to}행 막차 시간입니다. 두고 가시는 물건이 없는지 확인해 주시기 바랍니다.`;
const leaveLine = (friend: Friend) =>
  `이번 열차는 ${nameOf(friend)} 님의 마지막 열차입니다. 지금 일어나 주시기 바랍니다.`;
const END_LINE = "오늘 운행을 모두 마쳤습니다. 안녕히 가십시오.";

export function useBroadcast(meeting: Meeting, choice: Choice, stage: RefObject<StageHandle | null>, idleLine: string) {
  const { friends } = meeting;
  const order = choice.members
    .flatMap((m, i) => (m.leave === null ? [] : [{ i, leave: m.leave }]))
    .sort((a, b) => a.leave - b.leave);
  const first = order[0]?.leave ?? 22 * 60;
  const opening = Math.floor((first - 30) / 10) * 10;

  const [mode, setMode] = useState<Mode>("idle");
  const [clock, setClock] = useState<number | null>(null);
  const [caption, setCaption] = useState("");
  const [gone, setGone] = useState<ReadonlySet<number>>(new Set());
  const [muted, setMuted] = useState(false);
  const mutedNow = useRef(false);
  const run = useRef(0);

  const now = mode === "idle" ? opening : (clock ?? opening);

  function stop() {
    run.current++;
    silence();
    stage.current?.reset();
    setMode("idle");
    setClock(null);
    setGone(new Set());
  }

  // 멤버, 날짜, 식당이 바뀌면 처음으로 돌아간다. 이름만 고칠 때는 그대로 둔다.
  const key = JSON.stringify([meeting.date, choice.restaurant.id, choice.members]);
  useEffect(() => stop, [key]); // eslint-disable-line react-hooks/exhaustive-deps

  async function announce(line: string, mine: number) {
    setCaption(line);
    if (!mutedNow.current) chime();
    await wait(1200);
    if (run.current === mine) await speak(line, mutedNow.current);
    return run.current === mine;
  }

  async function standUp(i: number, mine: number) {
    if (!(await announce(leaveLine(friends[i]), mine))) return false;
    // 일어나는 순간부터 의자는 비어 있다. 걷는 사람은 무대가 따로 그린다.
    const walking = stage.current?.leave(i);
    setGone((before) => new Set(before).add(i));
    await walking;
    return run.current === mine;
  }

  async function finish(mine: number) {
    if (await announce(END_LINE, mine)) setMode("done");
  }

  /** 시계를 빨리 돌려 미리 본다. */
  async function preview() {
    stop();
    const mine = run.current;
    unlock();
    setMode("preview");
    let time = opening;
    setClock(time);
    const turn = async (to: number) => {
      const from = time;
      const duration = Math.min(1900, 300 + (to - from) * 60);
      const begun = performance.now();
      while (time < to) {
        await wait(40);
        if (run.current !== mine) return false;
        time = Math.min(to, Math.round(from + ((to - from) * (performance.now() - begun)) / duration));
        setClock(time);
      }
      return true;
    };
    for (const { i, leave } of order) {
      setCaption(`다음은 ${nameOf(friends[i])} 님, ${friends[i].to} 방면입니다.`);
      if (!(await turn(Math.max(time, leave - PACKING)))) return;
      await wait(900);
      if (!(await turn(leave)) || !(await standUp(i, mine))) return;
    }
    await finish(mine);
  }

  /** 실제 시각에 맞춰 방송한다. 이미 지난 사람은 의자를 비운 채로 시작한다. */
  async function live() {
    stop();
    const mine = run.current;
    unlock();
    setMode("live");
    const time = () => Math.floor(minutesSince(meeting.date, Date.now()));
    const begun = time();
    setClock(begun);
    const left = order.filter((o) => o.leave > begun);
    setGone(new Set(order.filter((o) => o.leave <= begun).map((o) => o.i)));
    const packed = new Set<number>();
    // 화면이 꺼지면 방송이 멈추므로 켜 두기를 부탁한다. 지원하지 않는 기기도 있다.
    const lock = await navigator.wakeLock?.request("screen").catch(() => undefined);
    while (run.current === mine && left.length) {
      setClock(time());
      const next = left[0];
      const packing = left.find((o) => o.leave - time() <= PACKING && !packed.has(o.i));
      if (time() >= next.leave) {
        left.shift();
        if (!(await standUp(next.i, mine))) break;
      } else if (packing) {
        packed.add(packing.i);
        if (!(await announce(packLine(friends[packing.i]), mine))) break;
      } else {
        setCaption(`다음은 ${nameOf(friends[next.i])} 님, ${spoken(next.leave)}에 일어납니다.`);
        await wait(1000);
      }
    }
    void lock?.release();
    if (run.current === mine) await finish(mine);
  }

  const guests: Guest[] = friends.map((friend, i) => {
    const { leave, way } = choice.members[i] ?? { leave: null, way: "NONE" };
    const name = nameOf(friend);
    if (leave === null) return { name, status: way === "WALK" ? "걸어서 귀가" : "막차 없음", state: "seated" };
    if (gone.has(i)) return { name, status: "귀가", state: "gone" };
    const rest = Math.max(0, leave - now);
    const text = rest >= 100 ? `${Math.floor(rest / 60)}시간 ${rest % 60}분` : `${rest}분 남음`;
    return { name, status: text, state: rest <= PACKING ? "packing" : "seated" };
  });

  return {
    now,
    mode,
    guests,
    caption: mode === "idle" ? idleLine : caption,
    playing: mode === "preview" || mode === "live",
    hasTrains: order.length > 0,
    lastLeave: order.at(-1)?.leave ?? null,
    muted,
    preview,
    live,
    stop,
    toggleMute() {
      mutedNow.current = !muted;
      setMuted(!muted);
      if (!muted) silence();
    },
  };
}
