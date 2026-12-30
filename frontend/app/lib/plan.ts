/** 서버(PlanController)가 주는 모양. 시각은 모두 모임 날 0시부터 센 분이라 1440을 넘을 수 있다. */
export type Area = "GANGNAM" | "HONGDAE" | "SEONGSU";

export type Restaurant = {
  id: string;
  area: Area;
  name: string;
  aiRank: number;
  mentions: number;
  answers: number;
  quote: string | null;
  model: string | null;
  question: string | null;
  questionUrl: string | null;
  address: string | null;
};

export type MemberTime = {
  way: "TRAIN" | "WALK" | "NONE";
  leave: number | null;
  train: number | null;
  station: string | null;
  line: string | null;
  walk: number | null;
};

export type Choice = {
  restaurant: Restaurant;
  areaLabel: string;
  together: number | null;
  extra: number | null;
  members: MemberTime[];
};

/** 식당을 추천한 AI 답변이 막차를 말하는지 센 결과. 서버가 받아 온 답변에서 센다. */
export type Finding = {
  week: string;
  answers: number;
  lastTrain: number;
  /** 저장해 둔 값에는 없다. */
  hours: number | null;
  questions: { text: string; url: string }[];
};

export type Plan = {
  day: "DAY" | "SAT" | "END";
  dayLabel: string;
  buffer: number;
  destinations: string[];
  source: {
    state: "EXAMPLE" | "LOADING" | "READY" | "FAILED";
    example: boolean;
    finding: Finding | null;
  };
  baseline: string | null;
  choices: Choice[];
};

export type Friend = { name: string; to: string };

export type Meeting = {
  date: string;
  holiday: boolean;
  start: Area;
  buffer: number;
  friends: Friend[];
  /** 고른 식당. 비어 있으면 가장 오래 있을 수 있는 곳 */
  pick: string;
};

export const AREAS: { id: Area; label: string }[] = [
  { id: "GANGNAM", label: "강남" },
  { id: "HONGDAE", label: "홍대" },
  { id: "SEONGSU", label: "성수" },
];

export const MIN_FRIENDS = 2;
export const MAX_FRIENDS = 6;
const NAME_LENGTH = 5;

export const DEFAULT_FRIENDS: Friend[] = [
  { name: "민수", to: "인천" },
  { name: "지영", to: "수원" },
  { name: "서연", to: "의정부" },
  { name: "준호", to: "잠실" },
];

export const cutName = (name: string) => Array.from(name).slice(0, NAME_LENGTH).join("");
export const nameOf = (friend: Friend) => friend.name.trim() || "친구";
export const countWord = (n: number) => ["", "혼자", "둘", "셋", "넷", "다섯", "여섯"][n] ?? `${n}명`;

export const clock = (minute: number) =>
  `${String(Math.floor(minute / 60) % 24).padStart(2, "0")}:${String(minute % 60).padStart(2, "0")}`;

export const spoken = (minute: number) => {
  const hour = Math.floor(minute / 60) % 24;
  const rest = minute % 60;
  // "12시 25분"은 낮으로 읽힐 수 있어 자정 뒤는 0시로 쓴다.
  return `${hour > 12 ? hour - 12 : hour}시${rest ? ` ${rest}분` : ""}`;
};

const DAY_MS = 86_400_000;

/** 한국 시각으로 그 날짜 0시. */
export const midnight = (date: string) => Date.parse(`${date}T00:00:00+09:00`);

export const minutesSince = (date: string, now: number) => (now - midnight(date)) / 60_000;

export const koreanDate = (time: number) => new Date(time + 9 * 3_600_000).toISOString().slice(0, 10);

const weekday = (date: string) => new Date(`${date}T00:00:00Z`).getUTCDay();

/** 오늘을 포함해 가장 가까운 금요일. */
export const nextFriday = (now: number) => {
  const today = koreanDate(now);
  return koreanDate(midnight(today) + ((5 - weekday(today) + 7) % 7) * DAY_MS);
};

/** 날짜가 해마다 같은 공휴일. 설날이나 대체공휴일은 사용자가 직접 고른다. */
const FIXED_HOLIDAYS = ["01-01", "03-01", "05-05", "06-06", "08-15", "10-03", "10-09", "12-25"];

export const isFixedHoliday = (date: string) => FIXED_HOLIDAYS.includes(date.slice(5));

export const dateLabel = (date: string) =>
  `${Number(date.slice(5, 7))}월 ${Number(date.slice(8))}일 ${"일월화수목금토"[weekday(date)]}요일`;

export const dayType = (meeting: Meeting): Plan["day"] =>
  meeting.holiday || weekday(meeting.date) === 0 ? "END" : weekday(meeting.date) === 6 ? "SAT" : "DAY";

export const isDate = (text: string) => /^\d{4}-\d{2}-\d{2}$/.test(text) && !Number.isNaN(midnight(text));

/** 주소의 # 뒤에 모임을 담는다. # 뒤는 서버로 가지 않으므로 친구 이름이 서버에 남지 않는다. */
export function toHash(meeting: Meeting) {
  const query = new URLSearchParams({ d: meeting.date, a: meeting.start, b: String(meeting.buffer) });
  if (meeting.holiday) query.set("h", "1");
  if (meeting.pick) query.set("r", meeting.pick);
  meeting.friends.forEach((f) => query.append("m", `${f.name}~${f.to}`));
  return `#${query}`;
}

export function fromHash(hash: string): Meeting | null {
  const query = new URLSearchParams(hash.replace(/^#/, ""));
  const friends = query
    .getAll("m")
    .slice(0, MAX_FRIENDS)
    .map((text) => {
      const [name, to = ""] = text.split("~");
      return { name: cutName(name), to: to.slice(0, 20) };
    });
  const date = query.get("d") ?? "";
  if (friends.length < MIN_FRIENDS || !isDate(date)) return null;
  const buffer = Number(query.get("b"));
  return {
    date,
    holiday: query.get("h") === "1",
    start: AREAS.find((a) => a.id === query.get("a"))?.id ?? "GANGNAM",
    buffer: Number.isInteger(buffer) && buffer >= 0 && buffer <= 60 ? buffer : 10,
    friends,
    pick: query.get("r") ?? "",
  };
}

export class PlanError extends Error {
  /** 입력이 잘못됐으면 true, 서버에 닿지 못했으면 false */
  constructor(
    message: string,
    readonly input: boolean,
  ) {
    super(message);
  }
}

export async function fetchPlan(meeting: Meeting, signal: AbortSignal): Promise<Plan> {
  const query = new URLSearchParams({ day: dayType(meeting), buffer: String(meeting.buffer), area: meeting.start });
  meeting.friends.forEach((f) => query.append("dest", f.to));
  const response = await fetch(`/api/plan?${query}`, { signal });
  if (response.ok) return response.json();
  const body = response.status === 400 ? await response.json().catch(() => null) : null;
  throw new PlanError(body?.message ?? "막차 서버에 연결하지 못했습니다.", response.status === 400);
}
