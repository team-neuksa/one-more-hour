import { ChairApp } from "./components/ChairApp";
import type { Finding, Plan } from "./lib/plan";
import finding from "./lib/finding.json";
import sample from "./lib/sample.json";

/** 서버가 자고 있어도 첫 화면이 보이도록, 미리 계산한 결과로 HTML을 만든다. */
export default function Home() {
  return <ChairApp sample={sample as Plan} savedFinding={finding as Finding} />;
}
