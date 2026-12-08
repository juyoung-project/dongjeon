"""국토교통부 법정동코드 CSV 로 regions 테이블 적재 SQL 을 만든다.

사용법:
    python3 scripts/generate_regions_sql.py <법정동코드.csv> <출력.sql>

- 입력: 공공데이터포털에서 받은 법정동코드 파일(CP949, 컬럼: 법정동코드, 법정동명, 폐지여부)
- 읍면동 단위(코드 끝 2자리가 00 이고 시군구 단위가 아닌 행)만 넣는다. 리 단위는 서비스에서 고르지 않는다.
- 같은 코드가 이미 있으면 이름을 갱신하므로 새 파일로 다시 만들어 적용해도 된다.
- 파일에서 폐지된 읍면동은 deleted_at 을 채워 목록에서 뺀다.
- 새로 들어가는 읍면동은 서비스 지역(is_active 기본값 1)이다. 이미 끈 지역은 다시 켜지 않는다.
"""

import csv
import sys

ALIVE = "존재"


def level(code):
    if code[2:] == "00000000":
        return "sido"
    if code[5:] == "00000":
        return "sigungu"
    if code[8:] == "00":
        return "dong"
    return "ri"


def quote(value):
    if value is None:
        return "NULL"
    return "'" + value.replace("'", "''") + "'"


def split_name(code, full_name, names):
    """법정동명(시도 시군구 읍면동)을 코드 계층에 맞춰 나눈다.

    세종특별자치시처럼 시군구가 없는 시도는 시도 행(XX00000000) 없이 시군구 단위 행이 시도 이름을 갖는다.
    """
    sido = names.get(code[:2] + "00000000")
    sigungu_full = names.get(code[:5] + "00000")
    if sido is None:
        sido, sigungu = sigungu_full, None
        prefix = sido
    else:
        sigungu = sigungu_full[len(sido):].strip()
        prefix = sigungu_full
    if sido is None or not full_name.startswith(prefix):
        raise ValueError(f"법정동명을 나눌 수 없습니다: {code} {full_name}")
    return sido, sigungu, full_name[len(prefix):].strip()


def main():
    if len(sys.argv) != 3:
        print(__doc__)
        sys.exit(1)
    source, target = sys.argv[1], sys.argv[2]

    with open(source, encoding="cp949", newline="") as f:
        reader = csv.reader(f)
        header = next(reader)
        if header != ["법정동코드", "법정동명", "폐지여부"]:
            raise ValueError(f"예상과 다른 컬럼입니다: {header}")
        rows = list(reader)

    alive = [r for r in rows if r[2] == ALIVE]
    names = {r[0]: r[1] for r in alive if level(r[0]) in ("sido", "sigungu")}
    dongs = [r for r in alive if level(r[0]) == "dong"]
    alive_codes = {r[0] for r in dongs}
    abolished = sorted({r[0] for r in rows if r[2] != ALIVE and level(r[0]) == "dong"} - alive_codes)

    lines = [
        f"-- {source.split('/')[-1]} 에서 scripts/generate_regions_sql.py 로 만든 파일. 직접 고치지 않는다.",
        f"-- 읍면동 {len(dongs)}개, 폐지 처리 {len(abolished)}개",
        "",
    ]
    values = []
    for code, full_name, _ in dongs:
        sido, sigungu, dong = split_name(code, full_name, names)
        values.append(f"({quote(code)}, {quote(sido)}, {quote(sigungu)}, {quote(dong)})")
    for start in range(0, len(values), 500):
        lines.append("INSERT INTO regions (code, sido, sigungu, dong) VALUES")
        lines.append(",\n".join(values[start:start + 500]))
        lines.append(
            "ON DUPLICATE KEY UPDATE sido = VALUES(sido), sigungu = VALUES(sigungu), "
            "dong = VALUES(dong), deleted_at = NULL;"
        )
        lines.append("")
    for start in range(0, len(abolished), 1000):
        codes = ", ".join(quote(c) for c in abolished[start:start + 1000])
        lines.append(
            f"UPDATE regions SET deleted_at = CURRENT_TIMESTAMP WHERE deleted_at IS NULL AND code IN ({codes});"
        )

    with open(target, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")
    print(f"{target}: 읍면동 {len(dongs)}개, 폐지 {len(abolished)}개")


if __name__ == "__main__":
    main()
