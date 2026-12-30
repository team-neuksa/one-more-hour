type Look = { skin: string; top: string; shade: string; hair: string; back?: React.ReactNode; front: string };

const LOOKS: Look[] = [
  {
    skin: "#f3bd94", top: "#ffc933", shade: "#e0a400", hair: "#2a1c17",
    front: "M-24-4Q-28-31 0-31 28-31 24-4 20-14 12-17-4-12-18-16-22-12-24-4Z",
  },
  {
    skin: "#fbd3b2", top: "#f7f3ea", shade: "#d6cfbf", hair: "#5a2c1a",
    back: <path d="M-27-6Q-30-32 0-33 30-32 27-6L29 34Q18 40 14 30L-14 30Q-18 40-29 34Z" />,
    front: "M-25 2Q-28-32 0-32 28-32 25 2 20-12 4-22-8-10-25 2Z",
  },
  {
    skin: "#f0b88f", top: "#ff9db0", shade: "#e2748b", hair: "#1c1a22",
    back: <circle cy="-36" r="11" />,
    front: "M-24-2Q-27-30 0-30 27-30 24-2 21-14 14-16L-14-16Q-21-14-24-2Z",
  },
  {
    skin: "#f7c8a2", top: "#3b7ddd", shade: "#265fb3", hair: "#1c1a22",
    front: "M-25-2Q-30-26-14-29-4-37 8-31 28-30 25-2 22-10 18-12 6-8-4-16-12-8-20-10Z",
  },
  {
    skin: "#f6c49c", top: "#7a5bd0", shade: "#5c40ab", hair: "#6b3a1e",
    back: <path d="M-26-8Q-28-32 0-33 28-32 26-8L26 14Q20 20 16 12L-16 12Q-20 20-26 14Z" />,
    front: "M-24-3Q-27-31 0-31 27-31 24-3 18-13 0-15-18-13-24-3Z",
  },
  {
    skin: "#e9ad82", top: "#2d3b36", shade: "#1b2521", hair: "#2a1c17",
    front: "M-23-8Q-24-30 0-30 24-30 23-8 18-18 0-19-18-18-23-8Z",
  },
];

/** 원점은 얼굴 가운데. bag이면 가방을 멘다. */
export function Person({ look, bag = false }: { look: number; bag?: boolean }) {
  const p = LOOKS[look % LOOKS.length];
  return (
    <>
      <path d="M-37 170V54Q-37 30-12 27 0 36 12 27 37 30 37 54V170Z" fill={p.top} />
      <path d="M16 28Q37 32 37 54V170H20Z" fill={p.shade} />
      <path d="M-12 27Q0 40 12 27" fill="none" stroke={p.shade} strokeWidth="4" />
      <path d="M-22 62v60" stroke={p.shade} strokeWidth="2.5" />
      {bag && (
        <g>
          <path d="M-21 30 22 78" stroke="#4a2c14" strokeWidth="6" />
          <rect x="4" y="66" width="38" height="32" rx="5" fill="#8a5427" />
          <path d="M4 71q0-5 5-5h28q5 0 5 5v9H4z" fill="#a8692f" />
          <rect x="19" y="76" width="8" height="8" rx="1.5" fill="#f4d6a6" />
        </g>
      )}
      <g fill={p.hair}>{p.back}</g>
      <path d="M-9 14h18v18H-9z" fill={p.skin} />
      <path d="M-9 20q9 8 18 0v7q-9 6-18 0z" fill="#0002" />
      <path d="M-22-6Q-22-28 0-28 22-28 22-6 22 23 0 23-22 23-22-6Z" fill={p.skin} />
      <path d={p.front} fill={p.hair} />
      <g fill="#231815">
        <circle cx="-8.5" cy="-1" r="2.3" />
        <circle cx="8.5" cy="-1" r="2.3" />
      </g>
      <path
        d={bag ? "M-5 11q5-4 10 0" : "M-5.5 9q5.5 5 11 0"}
        stroke="#8d3a26"
        strokeWidth="2.2"
        fill="none"
        strokeLinecap="round"
      />
      <g fill="#ff7a5c" opacity=".35">
        <circle cx="-14" cy="7" r="4" />
        <circle cx="14" cy="7" r="4" />
      </g>
    </>
  );
}
