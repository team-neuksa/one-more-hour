let context: AudioContext | undefined;
/** 읽는 도중에 지워지면 끝났다는 신호가 오지 않는 브라우저가 있어 붙잡아 둔다. */
let current: SpeechSynthesisUtterance | undefined;

export const wait = (ms: number) => new Promise<void>((done) => setTimeout(done, ms));

/** 브라우저는 누른 순간에만 소리를 허락하므로 버튼을 누른 자리에서 부른다. */
export function unlock() {
  try {
    context ??= new AudioContext();
    void context.resume();
    const silent = new SpeechSynthesisUtterance(" ");
    silent.volume = 0;
    speechSynthesis.speak(silent);
  } catch {
    // 소리를 못 내는 브라우저에서는 자막만 나온다.
  }
}

export function chime() {
  if (!context) return;
  const start = context.currentTime;
  [659, 784, 1047, 880].forEach((frequency, i) => {
    const tone = context!.createOscillator();
    const gain = context!.createGain();
    const at = start + i * 0.24;
    tone.type = "triangle";
    tone.frequency.value = frequency;
    gain.gain.setValueAtTime(0, at);
    gain.gain.linearRampToValueAtTime(0.22, at + 0.02);
    gain.gain.exponentialRampToValueAtTime(0.001, at + 0.9);
    tone.connect(gain).connect(context!.destination);
    tone.start(at);
    tone.stop(at + 1);
  });
}

/** 다 읽을 때까지 기다린다. 자막을 읽을 시간은 소리가 없어도 준다. */
export async function speak(text: string, muted: boolean) {
  const reading = wait(3600);
  if (muted || !("speechSynthesis" in window)) return reading;
  const talking = new Promise<void>((done) => {
    try {
      const speech = (current = new SpeechSynthesisUtterance(text));
      speech.lang = "ko-KR";
      speech.rate = 0.95;
      const voice = speechSynthesis.getVoices().find((v) => /^ko/i.test(v.lang));
      if (voice) speech.voice = voice;
      speech.onend = speech.onerror = () => done();
      speechSynthesis.speak(speech);
    } catch {
      done();
    }
  });
  await Promise.all([reading, Promise.race([talking, wait(12_000)])]);
}

export function silence() {
  try {
    speechSynthesis.cancel();
  } catch {
    // 음성 기능이 없는 브라우저
  }
}
