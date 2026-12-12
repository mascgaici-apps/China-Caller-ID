#!/usr/bin/env python3
"""Download the pinned MIT-licensed phone.dat and convert it into the app's CSV asset."""
import csv
import io
import struct
import urllib.request
from pathlib import Path

PINNED_COMMIT = "62ad757490c8cd71d7456101bf7ea2629ca62f13"
DATA_URL = (
    "https://raw.githubusercontent.com/jieeit/phone/"
    + PINNED_COMMIT
    + "/src/data/phone.dat"
)
OUTPUT = Path("app/src/main/assets/phone_prefixes.csv")
CARRIERS = {
    1: "中国移动", 2: "中国联通", 3: "中国电信", 4: "中国广电",
    5: "铁通", 6: "天音移动", 7: "小米移动", 8: "星美通讯",
    9: "星美通信", 10: "长江时代", 11: "海航通信", 12: "国美极信",
    13: "民生通讯", 14: "朗玛移动", 15: "迪信通", 16: "京东通信",
    17: "分享在线", 18: "话机通信", 19: "话机世界", 20: "用友通信",
    21: "三五互联", 22: "联想懂的", 23: "连连科技", 24: "丰信通信",
    25: "乐语通信", 26: "爱施德", 27: "虚拟运营商", 28: "中兴视通",
    29: "中邮世纪", 30: "世纪互联", 31: "银盛通信", 32: "中邮普泰",
    33: "华翔联信", 34: "苏宁互联", 35: "鹏博士移动", 36: "国美通信",
    37: "优友互联", 38: "博元讯息", 39: "阿里通信", 40: "中期移动",
    41: "远特信时空", 42: "广东恒大", 43: "红豆集团", 44: "星美生活",
    45: "网信移动", 46: "分享通信", 47: "无限互联", 48: "日日顺通信",
    49: "北纬通信", 50: "远特通信", 51: "长城移动", 52: "中麦通信",
    53: "巴士在线", 54: "普泰移动", 55: "蜗牛移动", 56: "全民优打",
    57: "豆电信", 58: "优酷移动", 59: "华云互联",
    60: "中国移动卫星电话", 61: "电信增值业务", 62: "易索得移动",
    63: "银盛移动", 64: "迪信通通信",
}
VIRTUAL_IDS = set(range(5, 60)) | {62, 63, 64}
BASE_NAMES = {1: "中国移动", 2: "中国联通", 3: "中国电信", 4: "中国广电"}


def read_len_string(blob: bytes, offset: int):
    if offset + 2 > len(blob):
        raise ValueError("dictionary length prefix out of bounds")
    length = struct.unpack_from("<H", blob, offset)[0]
    offset += 2
    end = offset + length
    if end > len(blob):
        raise ValueError("dictionary string out of bounds")
    return blob[offset:end].decode("utf-8"), end


def main():
    request = urllib.request.Request(DATA_URL, headers={"User-Agent": "ChinaCallerID-build/1"})
    with urllib.request.urlopen(request, timeout=45) as response:
        data = response.read()

    if len(data) < 36:
        raise ValueError("phone.dat is shorter than its header")
    magic, version, _reserved, count, index_offset, index_length, dict_offset, dict_length, city_count, _tail = struct.unpack_from(
        "<4sHH7I", data, 0
    )
    if magic != b"JPHN" or version != 3:
        raise ValueError(f"unexpected phone.dat format: magic={magic!r}, version={version}")
    if index_length != count * 12:
        raise ValueError("index length does not match record count")
    if count < 500_000:
        raise ValueError(f"phone.dat record count is unexpectedly small: {count}")
    if index_offset < 36 or dict_offset < 36:
        raise ValueError("phone.dat section overlaps its header")
    if index_offset + index_length > len(data) or dict_offset + dict_length > len(data):
        raise ValueError("phone.dat sections exceed file bounds")
    if index_offset < dict_offset + dict_length and dict_offset < index_offset + index_length:
        raise ValueError("phone.dat index and dictionary sections overlap")

    dictionary_blob = data[dict_offset:dict_offset + dict_length]
    cities = []
    cursor = 0
    for _ in range(city_count):
        province, cursor = read_len_string(dictionary_blob, cursor)
        city, cursor = read_len_string(dictionary_blob, cursor)
        cities.append((province, city))
    if cursor != len(dictionary_blob):
        raise ValueError("unexpected trailing dictionary bytes")

    seen_prefixes = set()
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    with OUTPUT.open("w", encoding="utf-8", newline="") as target:
        writer = csv.writer(target)
        writer.writerow(["prefix", "province", "city", "carrier", "virtual_operator"])
        for i in range(count):
            phone7, city_id, carrier_id, base_carrier_id = struct.unpack_from(
                "<IIHH", data, index_offset + i * 12
            )
            if city_id >= len(cities):
                raise ValueError(f"city dictionary index out of range at record {i}")
            if not 1_000_000 <= phone7 <= 1_999_999:
                raise ValueError(f"invalid seven-digit mainland mobile prefix at record {i}: {phone7:07d}")
            if phone7 in seen_prefixes:
                raise ValueError(f"duplicate phone prefix at record {i}: {phone7:07d}")
            seen_prefixes.add(phone7)
            carrier_name = CARRIERS.get(carrier_id, f"未知运营商({carrier_id})")
            if carrier_id in VIRTUAL_IDS:
                carrier_name = BASE_NAMES.get(base_carrier_id, carrier_name)
                virtual_name = CARRIERS.get(carrier_id, "虚拟运营商")
            else:
                virtual_name = ""
                if carrier_id in BASE_NAMES:
                    carrier_name = BASE_NAMES[carrier_id]
            province, city = cities[city_id]
            if not province.strip() or not city.strip():
                raise ValueError(f"empty province or city for prefix {phone7:07d}")
            writer.writerow([f"{phone7:07d}", province, city, carrier_name, virtual_name])

    if len(seen_prefixes) != count:
        raise ValueError(f"generated prefix count mismatch: {len(seen_prefixes)} != {count}")
    print(f"Generated {OUTPUT} from {count:,} unique records (source commit {PINNED_COMMIT}).")


if __name__ == "__main__":
    main()
