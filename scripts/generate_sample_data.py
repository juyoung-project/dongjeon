"""로컬 확인용 샘플 데이터 SQL 과 전단 사진 파일을 만든다.

사용법:
    python3 scripts/generate_sample_data.py <저장 폴더> <출력.sql>

- 저장 폴더: 백엔드의 FILE_STORAGE_DIR 과 같은 폴더. 아래 leaflets/sample/ 에 단색 PNG(800x1100)를 쓴다.
- 출력.sql: 로컬 DB 에 적용한다. 저장소에 올리지 않도록 out/ 아래(예: scripts/out/sample.sql)에 만든다.
- schema.sql, regions.sql, categories.sql 을 먼저 적용해야 한다.
- USERS 의 샘플 이메일(sample1~4@example.com)과 일치하는 회원, 그 가게·전단·하위 행만 먼저 지우고 다시 넣으므로 여러 번 적용해도 같은 결과가 된다.
  운영 DB 에는 적용하지 않는다.
- 회원은 비밀번호와 소셜 연결이 없어 로그인할 수 없다. 화면 확인용 관리자 계정은 README 의 절차로 따로 만든다.
- 날짜는 적용하는 DB 세션의 CURDATE()/NOW() 기준 상대값이므로 DB 시간대는 앱과 같은 Asia/Seoul 이어야 한다. 같은 입력이면 SQL 과 PNG 는 항상 같다.
- 심사 처리자(reviewed_by)는 ADMIN 회원 중 하나로 채우므로, ADMIN 계정을 만든 뒤에 적용한다. 없으면 NULL 로 남는다.
- 게시 중인 전단(APPROVED 이고 오늘이 노출 기간 안)마다 최근 14일(시작일 이후만)의 leaflet_events 와 샘플 회원의 leaflet_saves 를 넣고,
  view_count 는 (기기, 날짜)별 VIEW 의 서로 다른 쌍 수(서버의 하루 한 번 집계와 같다), save_count 는 저장 행 수로 맞춘다.
  event_id·device_id 는 고정 네임스페이스의 uuid5 이고 시각은 CURDATE()/NOW() 기준 상대값이라 출력은 항상 같다.
- 게시 중인 앞쪽 두 전단에 받음 상태 신고(leaflet_issues)를 넣는다. 관리자 신고 화면에 두 묶음이 보인다.
- 업종은 categories.code 로 조회하고, 지역은 regions.sql 의 법정동코드를 쓴다. 주소·전화·사업자번호·좌표는 가짜 값이다.
"""

import struct
import sys
import uuid
import zlib
from pathlib import Path

WIDTH, HEIGHT = 800, 1100

# 샘플 이벤트의 기기·이벤트 ID 를 만드는 고정 네임스페이스. 바꾸면 ID 가 모두 달라진다.
EVENT_NAMESPACE = uuid.UUID("5f0c3b52-8d3e-4c7a-9a55-3f1d2e6b7a10")
EVENT_DAYS = 14
DEVICES_PER_LEAFLET = 6
VIEW_SOURCES = ["HOME", "CATEGORY", "SEARCH", "SAVED"]
PHOTO_DIR = "leaflets/sample"

# 단색 사진 색(RGB). 사진마다 구분되도록 순환해서 쓴다.
COLORS = [
    (244, 162, 97), (42, 157, 143), (231, 111, 81), (38, 70, 83), (233, 196, 106),
    (106, 76, 147), (82, 183, 136), (69, 123, 157), (214, 40, 57), (131, 197, 190),
]

USERS = [
    ("sample1@example.com", "샘플사장1"),
    ("sample2@example.com", "샘플사장2"),
    ("sample3@example.com", "샘플사장3"),
    ("sample4@example.com", "샘플사장4"),
]

# (이름, 사업자번호, 대표자, 전화, 우편번호, 도로명주소, 지번주소, 지역코드, 위도, 경도)
STORES = [
    ("[샘플] 둔산마트", "9990000001", "김샘플", "0420000001", "35235", "대전 서구 둔산로 100", "대전 서구 둔산동 1", "3017011200", "36.3510000", "127.3780000"),
    ("[샘플] 탄방헬스", "9990000002", "이샘플", "0420000002", "35262", "대전 서구 문정로 50", "대전 서구 탄방동 1", "3017010600", "36.3440000", "127.3890000"),
    ("[샘플] 월평학원", "9990000003", "박샘플", "0420000003", "35209", "대전 서구 월평로 30", "대전 서구 월평동 1", "3017011300", "36.3590000", "127.3650000"),
    ("[샘플] 봉명미용실", "9990000004", "최샘플", "0420000004", "34115", "대전 유성구 봉명로 20", "대전 유성구 봉명동 1", "3020011100", "36.3560000", "127.3430000"),
]

# start·end 는 오늘 기준 일 수, approved_hours_ago 는 최초 승인 시각(없으면 None)이다.
# reviews 는 (상태, 요청 시각이 몇 시간 전인지, 처리 시각이 몇 시간 전인지 또는 None, 반려 사유) 목록이다.
# 게시 중·예약·마감은 상태 컬럼이 아니라 start·end 로 가른다. 첫 등록 업체는 승인된 전단이 없는 가게,
# 다시 심사는 approved_at 이 있는 PENDING 전단이다.
LEAFLETS = [
    {
        "store": 0, "category": "mart", "title": "[샘플] 주말 특가 세일", "summary": "생필품 최대 30% 할인",
        "status": "PENDING", "start": -18, "end": 12, "approved_hours_ago": 19 * 24,
        "regions": ["3017011200", "3017011300"], "photos": 3,
        "reviews": [("APPROVED", 20 * 24, 19 * 24, None), ("PENDING", 24, None, None)],
    },
    {
        "store": 0, "category": "mart", "title": "[샘플] 신선식품 모음전", "summary": "과일·채소 1+1",
        "status": "APPROVED", "start": -5, "end": 9, "approved_hours_ago": 6 * 24,
        "regions": ["3017011200"], "photos": 2,
        "reviews": [("APPROVED", 7 * 24, 6 * 24, None)],
    },
    {
        "store": 0, "category": "mart", "title": "[샘플] 작성 중인 전단", "summary": "준비 중",
        "status": "DRAFT", "start": 3, "end": 10, "approved_hours_ago": None,
        "regions": ["3017011200"], "photos": 1,
        "reviews": [],
    },
    {
        "store": 1, "category": "fitness", "title": "[샘플] 신규 회원 이벤트", "summary": "첫 달 50% 할인",
        "status": "PENDING", "start": 1, "end": 14, "approved_hours_ago": None,
        "regions": ["3017010600", "3017011200"], "photos": 2,
        "reviews": [("PENDING", 48, None, None)],
    },
    {
        "store": 1, "category": "fitness", "title": "[샘플] 여름 PT 패키지", "summary": "PT 10회 + 2회",
        "status": "REJECTED", "start": 2, "end": 16, "approved_hours_ago": None,
        "regions": ["3017010600"], "photos": 1,
        "reviews": [("REJECTED", 4 * 24, 3 * 24, "BLURRY_IMAGE")],
    },
    {
        "store": 2, "category": "academy", "title": "[샘플] 겨울방학 특강", "summary": "수강료 20% 할인",
        "status": "PENDING", "start": 2, "end": 9, "approved_hours_ago": None,
        "regions": ["3017011300", "3017011200"], "photos": 2,
        "reviews": [("PENDING", 5, None, None)],
    },
    {
        "store": 2, "category": "academy", "title": "[샘플] 초등 수학 무료 체험", "summary": "첫 수업 무료",
        "status": "APPROVED", "start": -3, "end": 11, "approved_hours_ago": 4 * 24,
        "regions": ["3017011300"], "photos": 3,
        "reviews": [("APPROVED", 5 * 24, 4 * 24, None)],
    },
    {
        "store": 2, "category": "academy", "title": "[샘플] 봄학기 사전 등록", "summary": "조기 등록 혜택",
        "status": "APPROVED", "start": 5, "end": 19, "approved_hours_ago": 2 * 24,
        "regions": ["3017011300", "3017011200"], "photos": 1,
        "reviews": [("APPROVED", 3 * 24, 2 * 24, None)],
    },
    {
        "store": 3, "category": "beauty", "title": "[샘플] 펌·염색 할인", "summary": "시술 20% 할인",
        "status": "APPROVED", "start": -7, "end": 3, "approved_hours_ago": 8 * 24,
        "regions": ["3020011100"], "photos": 2,
        "reviews": [("APPROVED", 9 * 24, 8 * 24, None)],
    },
    {
        "store": 3, "category": "beauty", "title": "[샘플] 지난 가을 이벤트", "summary": "커트 5천원 할인",
        "status": "APPROVED", "start": -20, "end": -5, "approved_hours_ago": 22 * 24,
        "regions": ["3020011100", "3017011200"], "photos": 1,
        "reviews": [("APPROVED", 23 * 24, 22 * 24, None)],
    },
]


def quote(value):
    if value is None:
        return "NULL"
    return "'" + value.replace("\\", "\\\\").replace("'", "''") + "'"


def png_chunk(kind, data):
    body = kind + data
    return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)


def solid_png(color):
    """단색 RGB PNG 를 만든다. 행마다 필터 0 을 앞에 붙인다."""
    row = b"\x00" + bytes(color) * WIDTH
    header = struct.pack(">IIBBBBB", WIDTH, HEIGHT, 8, 2, 0, 0, 0)
    return (
        b"\x89PNG\r\n\x1a\n"
        + png_chunk(b"IHDR", header)
        + png_chunk(b"IDAT", zlib.compress(row * HEIGHT, 9))
        + png_chunk(b"IEND", b"")
    )


def write_photos(storage_dir):
    """전단별 사진을 쓰고 (전단 순번, 장 순번) -> (경로, 파일명, 크기) 를 돌려준다."""
    photo_dir = Path(storage_dir) / PHOTO_DIR
    photo_dir.mkdir(parents=True, exist_ok=True)
    files = {}
    color_index = 0
    for number, leaflet in enumerate(LEAFLETS, start=1):
        for order in range(1, leaflet["photos"] + 1):
            name = f"leaflet-{number:02d}-{order}.png"
            data = solid_png(COLORS[color_index % len(COLORS)])
            color_index += 1
            (photo_dir / name).write_bytes(data)
            files[(number, order)] = (f"{PHOTO_DIR}/{name}", name, len(data))
    return files


def delete_statements():
    sample_emails = ", ".join(quote(email) for email, _ in USERS)
    users = f"SELECT id FROM users WHERE email IN ({sample_emails})"
    stores = f"SELECT id FROM stores WHERE user_id IN ({users})"
    leaflets = f"SELECT id FROM leaflets WHERE store_id IN ({stores})"
    return [
        f"DELETE FROM leaflet_events WHERE leaflet_id IN ({leaflets}) OR store_id IN ({stores});",
        f"DELETE FROM leaflet_saves WHERE leaflet_id IN ({leaflets}) OR user_id IN ({users});",
        f"DELETE FROM leaflet_issues WHERE leaflet_id IN ({leaflets});",
        f"DELETE FROM leaflet_reviews WHERE leaflet_id IN ({leaflets});",
        f"DELETE FROM leaflet_attachments WHERE leaflet_id IN ({leaflets});",
        f"DELETE FROM leaflet_regions WHERE leaflet_id IN ({leaflets});",
        f"DELETE FROM leaflets WHERE store_id IN ({stores});",
        f"DELETE FROM stores WHERE user_id IN ({users});",
        f"DELETE FROM terms_agreements WHERE user_id IN ({users});",
        f"DELETE FROM user_social_info WHERE user_id IN ({users});",
        f"DELETE FROM users WHERE email IN ({sample_emails});",
    ]


def day(offset, end_of_day=False):
    time = "'23:59:59'" if end_of_day else "'00:00:00'"
    return f"TIMESTAMP(CURDATE() + INTERVAL {offset} DAY, {time})"


def hours_ago(hours):
    return f"NOW() - INTERVAL {hours} HOUR"


def sample_uuid(name):
    return str(uuid.uuid5(EVENT_NAMESPACE, name))


def event_time(days_ago, minute_of_day):
    """days_ago 일 전 해당 시각. 오늘은 미래 시각이 되지 않도록 NOW() 를 넘지 않는다."""
    clock = f"{minute_of_day // 60:02d}:{minute_of_day % 60:02d}:00"
    return f"LEAST(NOW(), TIMESTAMP(CURDATE() - INTERVAL {days_ago} DAY, '{clock}'))"


def is_published(leaflet):
    return leaflet["status"] == "APPROVED" and leaflet["start"] <= 0 <= leaflet["end"]


def build_events(number, leaflet, published_index):
    """전단 하나의 (이벤트 행 목록, 저장 행 목록, view_count, save_count)를 만든다.

    이벤트 행은 (event_id, 유형, 기기, 회원 순번 또는 None, source, days_ago, 분) 이다.
    """
    max_day = min(EVENT_DAYS - 1, -leaflet["start"])
    events, view_pairs = [], set()
    for days_ago in range(max_day + 1):
        for device in range(DEVICES_PER_LEAFLET):
            if (number + days_ago + device) % 3 == 0:
                continue
            repeat = 2 if (number + days_ago * device) % 4 == 0 else 1
            for visit in range(repeat):
                minute = 540 + ((device * 97 + days_ago * 31 + visit * 211) % 600)
                events.append((
                    sample_uuid(f"event-{number}-{days_ago}-{device}-VIEW-{visit}"), "VIEW",
                    sample_uuid(f"device-{number}-{device}"), None,
                    VIEW_SOURCES[(device + days_ago) % len(VIEW_SOURCES)], days_ago, minute,
                ))
                view_pairs.add((device, days_ago))
        for event_type, modulus in (("CALL", 4), ("DIRECTIONS", 5)):
            if (number + days_ago) % modulus == 0:
                device = days_ago % DEVICES_PER_LEAFLET
                events.append((
                    sample_uuid(f"event-{number}-{days_ago}-{device}-{event_type}"), event_type,
                    sample_uuid(f"device-{number}-{device}"), None, None, days_ago,
                    600 + (device * 53 + days_ago * 17) % 480,
                ))

    saves = []
    for user in range(len(USERS)):
        if (published_index + user) % 4 <= published_index:
            days_ago = (published_index + user * 2) % (max_day + 1)
            minute = 720 + (user * 71 + days_ago * 13) % 360
            saves.append((user, days_ago, minute))
            events.append((
                sample_uuid(f"event-{number}-save-{user}"), "SAVE",
                sample_uuid(f"user-device-{user}"), user, None, days_ago, minute,
            ))
    return events, saves, len(view_pairs), len(saves)


def build_event_sql(number, store_var, leaflet, published_index):
    events, saves, view_count, save_count = build_events(number, leaflet, published_index)
    lines = []
    for user, days_ago, minute in saves:
        lines.append(
            "INSERT INTO leaflet_saves (leaflet_id, user_id, created_at) VALUES "
            f"(@leaflet{number}, @user{user + 1}, {event_time(days_ago, minute)});"
        )
    rows = []
    for event_id, event_type, device, user, source, days_ago, minute in events:
        user_value = f"@user{user + 1}" if user is not None else "NULL"
        rows.append(
            f"({quote(event_id)}, @leaflet{number}, {store_var}, {quote(event_type)}, {quote(device)}, "
            f"{user_value}, {quote(source)}, 'WEB', {event_time(days_ago, minute)})"
        )
    lines.append(
        "INSERT INTO leaflet_events (event_id, leaflet_id, store_id, event_type, device_id, user_id, "
        "source, platform, occurred_at) VALUES\n  " + ",\n  ".join(rows) + ";"
    )
    # updated_at 은 사용자 활동으로 바뀌는 값이 아니므로 그대로 둔다.
    lines.append(
        f"UPDATE leaflets SET view_count = {view_count}, save_count = {save_count}, updated_at = updated_at "
        f"WHERE id = @leaflet{number};"
    )
    return lines


# 게시 중 전단 순번별 신고: (사유, 설명, 회원 순번 또는 None, 몇 시간 전)
ISSUES = {
    0: [
        ("FALSE_INFO", "전단 가격과 매장 가격이 달라요", None, 5),
        ("FALSE_INFO", None, None, 3),
        ("CLOSED", "이번 주에 문을 닫았어요", 1, 1),
    ],
    1: [
        ("ETC", "전화번호가 다른 가게로 연결돼요", None, 2),
    ],
}


def build_issue_sql(number, published_index):
    rows = []
    for order, (reason, detail, user, hours) in enumerate(ISSUES.get(published_index, [])):
        user_value = f"@user{user + 1}" if user is not None else "NULL"
        rows.append(
            f"(@leaflet{number}, {user_value}, {quote(sample_uuid(f'issue-device-{number}-{order}'))}, "
            f"{quote(reason)}, {quote(detail)}, {hours_ago(hours)})"
        )
    if not rows:
        return []
    return [
        "INSERT INTO leaflet_issues (leaflet_id, user_id, device_id, reason_code, detail, created_at) VALUES\n  "
        + ",\n  ".join(rows) + ";"
    ]


def build_sql(files):
    lines = [
        "-- generate_sample_data.py 가 만든 로컬 확인용 샘플 데이터. 운영 DB 에 적용하지 않는다.",
        "",
    ]
    lines += delete_statements()
    lines.append("")

    for number, (email, name) in enumerate(USERS, start=1):
        lines.append(
            "INSERT INTO users (email, name, role) VALUES "
            f"({quote(email)}, {quote(name)}, 'MERCHANT');"
        )
        lines.append(f"SET @user{number} := LAST_INSERT_ID();")
    lines.append("")

    for number, store in enumerate(STORES, start=1):
        (store_name, business_no, ceo, phone, zip_code, road, jibun, region, lat, lng) = store
        lines.append(
            "INSERT INTO stores (user_id, name, business_no, ceo_name, phone, zip_code, road_address, "
            "jibun_address, region_code, latitude, longitude, created_by, updated_by) VALUES "
            f"(@user{number}, {quote(store_name)}, {quote(business_no)}, {quote(ceo)}, {quote(phone)}, "
            f"{quote(zip_code)}, {quote(road)}, {quote(jibun)}, {quote(region)}, {lat}, {lng}, "
            f"@user{number}, @user{number});"
        )
        lines.append(f"SET @store{number} := LAST_INSERT_ID();")
    lines.append("")

    published_index = 0
    for number, leaflet in enumerate(LEAFLETS, start=1):
        store_var = f"@store{leaflet['store'] + 1}"
        owner_var = f"@user{leaflet['store'] + 1}"
        approved = leaflet["approved_hours_ago"]
        approved_at = hours_ago(approved) if approved is not None else "NULL"
        lines.append(
            "INSERT INTO leaflets (store_id, category_id, title, summary, status, start_at, end_at, "
            "approved_at, created_by, updated_by) VALUES "
            f"({store_var}, (SELECT id FROM categories WHERE code = {quote(leaflet['category'])}), "
            f"{quote(leaflet['title'])}, {quote(leaflet['summary'])}, {quote(leaflet['status'])}, "
            f"{day(leaflet['start'])}, {day(leaflet['end'], True)}, {approved_at}, {owner_var}, {owner_var});"
        )
        lines.append(f"SET @leaflet{number} := LAST_INSERT_ID();")

        for region in leaflet["regions"]:
            lines.append(
                f"INSERT INTO leaflet_regions (leaflet_id, region_code) VALUES (@leaflet{number}, {quote(region)});"
            )
        for order in range(1, leaflet["photos"] + 1):
            path, file_name, size = files[(number, order)]
            lines.append(
                "INSERT INTO leaflet_attachments (leaflet_id, file_type, file_name, file_path, file_ext, "
                "mime_type, file_size, width, height, sort_order, created_by) VALUES "
                f"(@leaflet{number}, 'ORIGINAL', {quote(file_name)}, {quote(path)}, 'png', 'image/png', "
                f"{size}, {WIDTH}, {HEIGHT}, {order - 1}, {owner_var});"
            )
        for status, requested, reviewed, reason in leaflet["reviews"]:
            reviewed_at = hours_ago(reviewed) if reviewed is not None else "NULL"
            reviewed_by = "(SELECT MIN(id) FROM users WHERE role = 'ADMIN')" if reviewed is not None else "NULL"
            lines.append(
                "INSERT INTO leaflet_reviews (leaflet_id, status, reject_reason_code, requested_by, "
                "requested_at, reviewed_by, reviewed_at) VALUES "
                f"(@leaflet{number}, {quote(status)}, {quote(reason)}, {owner_var}, {hours_ago(requested)}, "
                f"{reviewed_by}, {reviewed_at});"
            )
        if is_published(leaflet):
            lines += build_event_sql(number, store_var, leaflet, published_index)
            lines += build_issue_sql(number, published_index)
            published_index += 1
        lines.append("")

    return "\n".join(lines)


def main():
    if len(sys.argv) != 3:
        print(__doc__)
        sys.exit(1)
    storage_dir, output = sys.argv[1], Path(sys.argv[2])
    files = write_photos(storage_dir)
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(build_sql(files), encoding="utf-8")
    photo_count = sum(leaflet["photos"] for leaflet in LEAFLETS)
    print(f"{len(USERS)}명, 가게 {len(STORES)}곳, 전단 {len(LEAFLETS)}개, 사진 {photo_count}장 -> {output}")


if __name__ == "__main__":
    main()
