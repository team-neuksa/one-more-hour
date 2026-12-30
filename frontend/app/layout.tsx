import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: { default: "막차 의자: 어느 식당에 가야 넷이 제일 오래 놀까?", template: "%s | 막차 의자" },
  description: "친구들의 막차 시간으로 강남, 홍대, 성수 식당을 비교해 가장 오래 함께 있을 수 있는 곳을 찾습니다.",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="ko">
      <body>
        <main>{children}</main>
        <footer>출처: GenRank.com</footer>
      </body>
    </html>
  );
}
