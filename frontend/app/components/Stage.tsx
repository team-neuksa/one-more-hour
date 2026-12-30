"use client";

import { type Ref, useImperativeHandle, useRef, useState } from "react";
import { flushSync } from "react-dom";
import { Person } from "./Person";

export type Guest = { name: string; status: string; state: "seated" | "packing" | "gone" };

export type StageHandle = {
  /** 자리에서 일어나 오른쪽으로 걸어 나간 뒤, 창밖 열차를 타고 지나간다. */
  leave: (index: number) => Promise<void>;
  /** 움직이던 것을 멈추고 모두 자리로 돌린다. */
  reset: () => void;
};

const WIDTH = 400;
const HEIGHTS = [44, 62, 30, 54, 72, 38, 58, 26, 66, 48];
const TRAIN_WINDOWS = [22, 142, 262, 382, 502];
const RIDER_WINDOW = 262;

const calm = () => matchMedia("(prefers-reduced-motion: reduce)").matches;

function Chair() {
  return (
    <>
      <path d="M-41 130V-2Q-41-14-29-14H29Q41-14 41-2V130Z" fill="#ff5a36" />
      <path d="M27-14h2Q41-14 41-2V130H29Z" fill="#cf3a1a" />
      <path d="M-41 6V-2Q-41-14-29-14H27v4H-27Q-37-10-37 0z" fill="#ff8a6c" />
      <rect x="-24" y="6" width="46" height="13" rx="6.5" fill="#00552b" />
      <rect x="-24" y="30" width="46" height="13" rx="6.5" fill="#00552b" />
    </>
  );
}

function City() {
  return Array.from({ length: 68 }, (_, i) => {
    const height = HEIGHTS[i % 10];
    const x = -1500 + i * 50;
    return (
      <g key={i}>
        <path d={`M${x} ${124 - height}h${36 + (i % 3) * 7}v${height}H${x}z`} fill={i % 2 ? "#1b355f" : "#16294d"} />
        {i % 3 > 0 && (
          <path d={`M${x + 8} ${132 - height}h6v6h-6zM${x + 22} ${140 - height}h6v6h-6z`} fill="#ffe08a" />
        )}
      </g>
    );
  });
}

function Pot() {
  return (
    <>
      <ellipse cx="203" cy="285" rx="58" ry="6" fill="#d9b47c" />
      <path d="M152 258h96l-7 22q-3 6-10 6h-62q-7 0-10-6z" fill="#2c3430" />
      <path d="M222 258h26l-7 22q-3 6-10 6h-14z" fill="#1c221f" />
      <path d="M140 259h16v7h-16zM244 259h16v7h-16z" fill="#1c221f" />
      <ellipse cx="200" cy="258" rx="48" ry="8" fill="#49534e" />
      <ellipse cx="200" cy="258" rx="43" ry="6" fill="#d8391c" />
      <path d="M170 256q8-5 16 0t16-1M206 260q8-4 18-1" stroke="#ffe9c8" strokeWidth="3" fill="none" strokeLinecap="round" />
      <circle cx="222" cy="256" r="3.5" fill="#fff" />
      <circle cx="192" cy="260" r="3" fill="#fff" />
    </>
  );
}

export function Stage({ guests, ref }: { guests: Guest[]; ref: Ref<StageHandle> }) {
  const [walking, setWalking] = useState<number | null>(null);
  const [rider, setRider] = useState(0);
  const box = useRef<HTMLDivElement>(null);
  const walker = useRef<SVGGElement>(null);
  const train = useRef<SVGGElement>(null);
  const run = useRef(0);

  const gap = (WIDTH - 16) / guests.length;
  const x = (seat: number) => 8 + gap * (seat + 0.5);
  const scale = Math.min(1, gap / 92);
  const place = (seat: number) => `translate(${x(seat)} ${160 + (1 - scale) * 60}) scale(${scale})`;

  useImperativeHandle(ref, () => ({
    reset() {
      run.current++;
      walker.current?.getAnimations().forEach((a) => a.cancel());
      train.current?.getAnimations().forEach((a) => a.cancel());
      setWalking(null);
    },
    async leave(index) {
      if (calm() || !box.current) return;
      const mine = ++run.current;
      const half = window.innerWidth / 2 / (box.current.clientWidth / WIDTH);
      flushSync(() => {
        setWalking(index);
        setRider(index);
      });
      try {
        const body = walker.current!;
        await body.animate([{ transform: "none" }, { transform: "translateY(-34px)" }], {
          duration: 500,
          easing: "ease-out",
          fill: "forwards",
        }).finished;
        const far = (half + WIDTH / 2 - x(index) + 60) / scale;
        const steps = Array.from({ length: 13 }, (_, k) => ({
          transform: `translate(${(far * k) / 12}px, ${k % 2 ? -40 : -34}px)`,
        }));
        await body.animate(steps, { duration: Math.max(1500, far * 3.4), fill: "forwards" }).finished;
        const stop = `translate(${WIDTH / 2 - RIDER_WINDOW - 33}px, 0)`;
        await train.current!.animate(
          [
            { transform: `translate(${WIDTH / 2 + half + 20}px, 0)` },
            { transform: stop, offset: 0.42 },
            { transform: stop, offset: 0.62 },
            { transform: `translate(${WIDTH / 2 - half - 620}px, 0)` },
          ],
          { duration: 3600, easing: "ease-in-out" },
        ).finished;
      } catch {
        // 도중에 reset하면 애니메이션이 취소된다.
      } finally {
        if (run.current === mine) setWalking(null);
      }
    },
  }));

  const left = guests.filter((g) => g.state !== "gone").length;

  return (
    <div className="stage" ref={box}>
      <svg viewBox={`0 0 ${WIDTH} 322`} role="img" aria-label={`식당 테이블. 의자 ${guests.length}개 중 ${left}개에 앉아 있음`}>
        <defs>
          <linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">
            <stop stopColor="#10264a" />
            <stop offset="1" stopColor="#3d5a8c" />
          </linearGradient>
          <clipPath id="outside">
            <rect x="-1500" y="26" width="3400" height="112" />
          </clipPath>
          <clipPath id="pane">
            <rect x={RIDER_WINDOW} y="60" width="66" height="42" rx="5" />
          </clipPath>
        </defs>

        <g clipPath="url(#outside)">
          <rect x="-1500" y="26" width="3400" height="112" fill="url(#sky)" />
          <City />
          <rect x="-1500" y="122" width="3400" height="16" fill="#0a1830" />
          <g ref={train} transform="translate(-3000 0)">
            <rect y="46" width="590" height="80" rx="14" fill="#e8eef0" />
            <path d="M14 112h562v14H14q-14 0-14-14z" fill="#aebcc0" />
            <rect y="106" width="590" height="8" fill="#ff5a36" />
            {TRAIN_WINDOWS.map((wx) => (
              <rect key={wx} x={wx} y="60" width="66" height="42" rx="5" fill="#ffe9a8" />
            ))}
            <path
              d="M98 56h34v66H98zM218 56h34v66h-34zM338 56h34v66h-34zM458 56h34v66h-34z"
              fill="#cdd8db"
              stroke="#93a3a8"
              strokeWidth="1.5"
            />
            <g clipPath="url(#pane)">
              <g transform={`translate(${RIDER_WINDOW + 33} 91) scale(.62)`}>
                <Person look={rider} bag />
              </g>
            </g>
          </g>
        </g>
        <path d="M-1500 20h3400v8h-3400zM-1500 136h3400v9h-3400z" fill="#00552b" />
        <path d="M-1500 145h3400v5h-3400z" fill="#00632f" />
        {Array.from({ length: 18 }, (_, i) => (
          <rect key={i} x={-1492 + i * 192} y="26" width="8" height="112" fill="#00552b" />
        ))}

        {walking !== null && (
          <g transform={place(walking)}>
            <g ref={walker}>
              <Person look={walking} bag />
            </g>
          </g>
        )}
        {guests.map((guest, i) => (
          <g key={i} transform={place(i)}>
            <Chair />
            {guest.state !== "gone" && walking !== i && <Person look={i} bag={guest.state === "packing"} />}
          </g>
        ))}

        <path d="M-1500 262h3400v32h-3400z" fill="#f4d6a6" />
        <path d="M-1500 262h3400v4h-3400z" fill="#fff0d2" />
        <path d="M-1500 294h3400v40h-3400z" fill="#c98f4e" />
        <path d="M-1500 294h3400v5h-3400z" fill="#a87033" />
        <Pot />
        {[34, 112, 288, 366].map((cx) => (
          <g key={cx}>
            <ellipse cx={cx + 3} cy="287" rx="13" ry="3" fill="#d9b47c" />
            <path d={`M${cx - 10} 262h20l-2 25h-16z`} fill="#eaf6f4" />
            <path d={`M${cx - 9.4} 269h18.8l-1.5 17h-15.8z`} fill="#ffd257" />
            <path d={`M${cx - 9.6} 266h19.2v4h-19.2z`} fill="#fff" />
          </g>
        ))}
        {guests.map((guest, i) => {
          const width = Math.min(84, gap - 4);
          const small = guests.length > 4;
          return (
            <g key={i} transform={`translate(${x(i)} 0)`} textAnchor="middle">
              <rect x={-width / 2} y="284" width={width} height="35" rx="4" fill={guest.state === "gone" ? "#e2d3ba" : "#fff"} />
              <text y="299" fontSize={small ? 11.5 : 14} fontWeight="900" fill="#11261b">
                {guest.name}
              </text>
              <text
                y="313.5"
                fontSize={small ? 10 : 12}
                fontWeight="700"
                fill={guest.state === "gone" ? "#4d4436" : guest.state === "packing" ? "#c22e0e" : "#006b36"}
              >
                {guest.status}
              </text>
            </g>
          );
        })}
      </svg>
    </div>
  );
}
