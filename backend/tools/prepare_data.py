"""공공데이터 원본을 서버가 읽는 작은 파일로 바꿉니다. Python 3.8 이상, 추가 설치 없음.

python prepare_data.py --timetable 시각표.csv --stations 역좌표.csv --shops 서울상가.csv

원본 (모두 data.go.kr, 이용허락범위 제한 없음)
- 시각표: 15098251 서울교통공사_서울 도시철도 열차운행시각표 (1~9호선)
- 역좌표: 15099316 서울교통공사_1_8호선 역사 좌표(위경도) 정보
- 상가: 15083033 소상공인시장진흥공단_상가(상권)정보 중 서울 파일
"""
import argparse, csv, gzip, os
from collections import defaultdict

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "data")
GU = {"강남구", "마포구", "성동구"}
FROM = 18 * 60  # 저녁 6시 이후 열차만 남김
ALIAS = {"총신대입구": "이수", "서울": "서울역", "당고개": "불암산", "뚝섬유원지": "자양"}


def station(name):
    name = name.split("(")[0].strip()
    return ALIAS.get(name, name)


def minutes(text):
    value = int(text[:2]) * 60 + int(text[3:5])
    return value + 1440 if value < 180 else value


def rows(path, encoding):
    with open(path, encoding=encoding, newline="") as f:
        yield from csv.DictReader(f)


def write(name, lines):
    raw = "\n".join(lines).encode("utf-8")
    with open(os.path.join(OUT, name), "wb") as f:
        # 시각을 0으로 고정해 같은 입력이면 같은 파일이 나오게 함
        with gzip.GzipFile(fileobj=f, mode="wb", mtime=0, filename="") as g:
            g.write(raw)
    print(name, len(lines), "줄", os.path.getsize(os.path.join(OUT, name)) // 1024, "KB")


def timetable(path):
    trains = defaultdict(set)
    for r in rows(path, "cp949"):
        times = [minutes(r[c]) for c in ("열차도착시간", "열차출발시간") if r[c]]
        if not times:
            continue
        # 원본에는 빈 시각이 00:00:00으로 적힌 줄이 있음. 도착과 출발이 크게 다르면 자정으로 적힌 쪽을 버림
        if max(times) - min(times) > 20:
            times = [t for t in times if t != 1440]
        key = (r["주중주말"], r["호선"], r["방향"], r["열차코드"])
        trains[key].add((times[0], times[-1], station(r["역사명"])))
    lines = []
    for (day, line, _, _), stops in sorted(trains.items()):
        stops = [s for s in sorted(stops) if s[1] >= FROM]
        if len(stops) > 1:
            lines.append("\t".join([day, line] + [f"{n},{a},{d}" for a, d, n in stops]))
    write("trains.tsv.gz", lines)


def stations(path):
    lines = [f"{station(r['역명'])}\t{r['호선']}\t{r['위도']}\t{r['경도']}" for r in rows(path, "cp949")]
    write("stations.tsv.gz", lines)


def shops(path):
    with open(path, "rb") as f:
        encoding = "utf-8-sig" if f.read(3) == b"\xef\xbb\xbf" else "utf-8"
    lines = set()
    for r in rows(path, encoding):
        if r["시군구명"] in GU and r["상권업종대분류명"] == "음식":
            fields = [r["시군구명"], r["상호명"], r["지점명"], r["도로명주소"], r["위도"], r["경도"]]
            lines.add("\t".join(" ".join(v.split()) for v in fields))
    write("shops.tsv.gz", sorted(lines))


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    for name in ("timetable", "stations", "shops"):
        p.add_argument("--" + name)
    a = p.parse_args()
    os.makedirs(OUT, exist_ok=True)
    for name, job in (("timetable", timetable), ("stations", stations), ("shops", shops)):
        if getattr(a, name):
            job(getattr(a, name))
