"use client";

export default function ErrorPage() {
  return (
    <>
      <h1>화면을 불러오지 못했습니다</h1>
      <button onClick={() => window.location.reload()}>다시 시도</button>
    </>
  );
}
