import { type Choice, type Meeting, clock, countWord, dateLabel, midnight, nameOf, spoken } from "./plan";

const example = (choice: Choice) => choice.restaurant.id.startsWith("example-");

export function togetherLine(meeting: Meeting, choice: Choice) {
  const all = `${countWord(meeting.friends.length)}이`;
  if (choice.together !== null) return `${spoken(choice.together)}까지 ${all} 함께`;
  return choice.members.some((m) => m.way === "NONE") ? "막차를 못 찾은 사람이 있음" : "모두 걸어서 귀가";
}

export function shareText(meeting: Meeting, choice: Choice) {
  const lines = meeting.friends.map((friend, i) => {
    const m = choice.members[i];
    if (m.way === "WALK") return `${nameOf(friend)} (${friend.to}) 걸어서 귀가`;
    if (m.leave === null) return `${nameOf(friend)} (${friend.to}) 막차 확인 필요`;
    return `${nameOf(friend)} (${friend.to}) ${clock(m.leave)}에 일어나기`;
  });
  return [
    `[막차 의자] ${dateLabel(meeting.date)}`,
    `${choice.areaLabel} ${choice.restaurant.name}: ${togetherLine(meeting, choice)}`,
    ...(example(choice) ? ["(예시 식당입니다)"] : []),
    "",
    ...lines,
    "",
    "막차는 출발 전에 지하철 앱으로 한 번 더 확인하세요.",
  ].join("\n");
}

const stamp = (time: number) => new Date(time).toISOString().replace(/[-:]|\.\d+/g, "");
const escape = (text: string) => text.replace(/[\\;,]/g, "\\$&").replace(/\n/g, "\\n");

/** 한 사람마다 일정 하나. 일어날 시각 10분 전에 알림이 울린다. */
export function calendarFile(meeting: Meeting, choice: Choice, now: number) {
  const events = meeting.friends.flatMap((friend, i) => {
    const { leave, train, station } = choice.members[i];
    if (leave === null || train === null) return [];
    const at = midnight(meeting.date) + leave * 60_000;
    const title = `${nameOf(friend)} 일어날 시간 (${friend.to} 막차 ${clock(train)})`;
    return [
      "BEGIN:VEVENT",
      `UID:${meeting.date}-${i}-${choice.restaurant.id.replace(/[^\w-]/g, "")}@one-more-hour`,
      `DTSTAMP:${stamp(now)}`,
      `DTSTART:${stamp(at)}`,
      `DTEND:${stamp(midnight(meeting.date) + train * 60_000)}`,
      `SUMMARY:${escape(title)}`,
      `DESCRIPTION:${escape(`${station}역에서 ${clock(train)} 열차입니다. 출발 전에 지하철 앱으로 확인하세요.`)}`,
      "BEGIN:VALARM",
      "ACTION:DISPLAY",
      `DESCRIPTION:${escape(title)}`,
      "TRIGGER:-PT10M",
      "END:VALARM",
      "END:VEVENT",
    ];
  });
  return ["BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//team-neuksa//one-more-hour//KO", ...events, "END:VCALENDAR", ""].join(
    "\r\n",
  );
}
