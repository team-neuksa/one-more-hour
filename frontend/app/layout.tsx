import type { Metadata } from "next";
import { Gothic_A1 } from "next/font/google";
import localFont from "next/font/local";
import "./globals.css";

const body = Gothic_A1({ weight: ["500", "700", "900"], preload: false, variable: "--body" });
const led = localFont({ src: "./led.woff2", variable: "--led-font" });

export const metadata: Metadata = {
  title: { default: "막차 의자: 어느 식당에 가야 우리가 제일 오래 놀까?", template: "%s | 막차 의자" },
  description: "친구들의 막차 시간으로 강남, 홍대, 성수 식당을 비교해 가장 오래 함께 있을 수 있는 곳을 찾습니다.",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="ko" className={`${body.variable} ${led.variable}`}>
      <body>
        {children}
        <footer className="in">
          데이터 출처 <a href="https://www.genrank.com/ko-kr">GenRank.com</a>, 서울교통공사, 소상공인시장진흥공단
        </footer>
      </body>
    </html>
  );
}
