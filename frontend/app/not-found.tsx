import type { Metadata } from "next";
import Link from "next/link";

export const metadata: Metadata = { title: "없는 페이지" };

export default function NotFound() {
  return (
    <main className="in plain">
      <h1>없는 페이지입니다</h1>
      <Link href="/">처음으로</Link>
    </main>
  );
}
