import asyncio
import json
import re
import ssl
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

import aiohttp

RADIO_BROWSER_MIRRORS = [
    "https://de1.api.radio-browser.info",
    "https://fr1.api.radio-browser.info",
    "https://at1.api.radio-browser.info",
]

CATEGORIES = [
    {"id": "pop", "name": "Türkçe Pop"},
    {"id": "arabesk", "name": "Arabesk & Damar"},
    {"id": "turku", "name": "Halk Müziği & Türkü"},
    {"id": "nostalji", "name": "Nostalji"},
    {"id": "rock", "name": "Rock & Alternatif"},
    {"id": "haber_spor", "name": "Haber & Spor"},
    {"id": "klasik_caz", "name": "Klasik & Caz"},
    {"id": "karadeniz", "name": "Karadeniz & Yöresel"},
    {"id": "yabanci", "name": "Yabancı Müzik"},
    {"id": "dini", "name": "Tasavvuf & Dini"},
    {"id": "karma", "name": "Genel & Karma"},
]

TURKISH_CITIES = [
    "İstanbul", "Ankara", "İzmir", "Bursa", "Antalya", "Adana", "Konya",
    "Gaziantep", "Şanlıurfa", "Kocaeli", "Mersin", "Diyarbakır", "Hatay",
    "Manisa", "Kayseri", "Samsun", "Balıkesir", "Kahramanmaraş", "Van",
    "Aydın", "Denizli", "Sakarya", "Tekirdağ", "Muğla", "Eskişehir",
    "Mardin", "Trabzon", "Malatya", "Erzurum", "Ordu", "Afyon", "Sivas",
    "Tokat", "Zonguldak", "Çanakkale", "Elazığ", "Rize", "Giresun",
]

CITY_NORMALIZE = {
    "adana": "Adana", "ceyhan": "Adana", "kozan": "Adana", "cukurova": "Adana", "seyhan": "Adana",
    "adiyaman": "Adıyaman",
    "afyon": "Afyonkarahisar", "afyonkarahisar": "Afyonkarahisar",
    "agri": "Ağrı",
    "aksaray": "Aksaray",
    "amasya": "Amasya",
    "ankara": "Ankara", "polatli": "Ankara",
    "antalya": "Antalya", "alanya": "Antalya", "manavgat": "Antalya", "kemer": "Antalya",
    "ardahan": "Ardahan",
    "artvin": "Artvin",
    "aydin": "Aydın", "kusadasi": "Aydın", "nazilli": "Aydın", "didim": "Aydın",
    "balikesir": "Balıkesir", "bandirma": "Balıkesir", "edremit": "Balıkesir", "ayvalik": "Balıkesir",
    "bartin": "Bartın",
    "batman": "Batman",
    "bayburt": "Bayburt",
    "bilecik": "Bilecik",
    "bingol": "Bingöl",
    "bitlis": "Bitlis",
    "bolu": "Bolu",
    "burdur": "Burdur",
    "bursa": "Bursa", "inegol": "Bursa", "gemlik": "Bursa",
    "canakkale": "Çanakkale",
    "cankiri": "Çankırı",
    "corum": "Çorum",
    "denizli": "Denizli",
    "diyarbakir": "Diyarbakır",
    "duzce": "Düzce",
    "edirne": "Edirne", "kesan": "Edirne",
    "elazig": "Elazığ",
    "erzincan": "Erzincan",
    "erzurum": "Erzurum",
    "eskisehir": "Eskişehir",
    "gaziantep": "Gaziantep", "antep": "Gaziantep",
    "giresun": "Giresun",
    "gumushane": "Gümüşhane",
    "hakkari": "Hakkari",
    "hatay": "Hatay", "antakya": "Hatay", "iskenderun": "Hatay",
    "igdir": "Iğdır",
    "isparta": "Isparta",
    "istanbul": "İstanbul", "kadikoy": "İstanbul", "besiktas": "İstanbul",
    "izmir": "İzmir", "cesme": "İzmir", "bornova": "İzmir",
    "kahramanmaras": "Kahramanmaraş", "maras": "Kahramanmaraş", "k.maras": "Kahramanmaraş", "elbistan": "Kahramanmaraş",
    "karabuk": "Karabük", "safranbolu": "Karabük",
    "karaman": "Karaman",
    "kars": "Kars",
    "kastamonu": "Kastamonu",
    "kayseri": "Kayseri",
    "kirikkale": "Kırıkkale",
    "kirklareli": "Kırklareli", "luleburgaz": "Kırklareli",
    "kirsehir": "Kırşehir",
    "kilis": "Kilis",
    "kocaeli": "Kocaeli", "izmit": "Kocaeli", "gebze": "Kocaeli",
    "konya": "Konya",
    "kutahya": "Kütahya",
    "malatya": "Malatya",
    "manisa": "Manisa", "akhisar": "Manisa",
    "mardin": "Mardin", "midyat": "Mardin",
    "mersin": "Mersin", "tarsus": "Mersin", "icel": "Mersin",
    "mugla": "Muğla", "bodrum": "Muğla", "fethiye": "Muğla", "marmaris": "Muğla",
    "mus": "Muş",
    "nevsehir": "Nevşehir", "kapadokya": "Nevşehir",
    "nigde": "Niğde",
    "ordu": "Ordu", "fatsa": "Ordu", "unye": "Ordu",
    "osmaniye": "Osmaniye",
    "rize": "Rize",
    "sakarya": "Sakarya", "adapazari": "Sakarya",
    "samsun": "Samsun", "bafra": "Samsun",
    "siirt": "Siirt",
    "sinop": "Sinop",
    "sivas": "Sivas",
    "sanliurfa": "Şanlıurfa", "urfa": "Şanlıurfa",
    "sirnak": "Şırnak",
    "tekirdag": "Tekirdağ", "corlu": "Tekirdağ",
    "tokat": "Tokat",
    "trabzon": "Trabzon", "akcaabat": "Trabzon",
    "tunceli": "Tunceli",
    "usak": "Uşak",
    "van": "Van",
    "yalova": "Yalova",
    "yozgat": "Yozgat",
    "zonguldak": "Zonguldak", "eregli": "Zonguldak",
}

VALID_AUDIO_CONTENT_TYPES = (
    "audio/",
    "application/vnd.apple.mpegurl",
    "application/x-mpegurl",
    "application/ogg",
    "application/octet-stream",
    "video/mp2t",
)


def clean_name(raw_name: str) -> str:
    name = re.sub(r"\s+", " ", raw_name).strip()
    name = re.sub(r"\b(128|192|256|320|64|96|48)\s*kbps\b", "", name, flags=re.IGNORECASE)
    name = re.sub(r"\b(mp3|aac|aac\+|hls|stream)\b", "", name, flags=re.IGNORECASE)
    name = re.sub(r"\s*[-|]+\s*$", "", name).strip()
    return re.sub(r"\s+", " ", name).strip()


def normalize_turkish_ascii(text: str) -> str:
    tr_map = str.maketrans("çğıöşüÇĞİÖŞÜ", "cgiosuCGIOSU")
    return text.translate(tr_map).lower()


def classify_category(name: str, tags: str) -> str:
    haystack = normalize_turkish_ascii(f"{name} {tags}")

    if any(k in haystack for k in ("arabesk", "damar", "fantezi", "baba radyo", "kral fm", "imparator")):
        return "arabesk"
    if any(k in haystack for k in ("karadeniz", "taka", "kemen", "trabzon", "rize", "horon", "yoresel")):
        return "karadeniz"
    if any(k in haystack for k in ("turku", "halk muzig", "trt turku", "baglama", "folk")):
        return "turku"
    if any(k in haystack for k in ("haber", "news", "ntv", "cnn", "trt haber", "a haber", "ekonomi", "spor", "lig radyo", "radyo spor", "trt spor", "talk")):
        return "haber_spor"
    if any(k in haystack for k in ("nostalji", "90", "80", "45lik", "retro", "oldies", "gold", "klasik turk")):
        return "nostalji"
    if any(k in haystack for k in ("rock", "metal", "alternatif", "alternative", "indie", "eks", "kafa")):
        return "rock"
    if any(k in haystack for k in ("klasik", "classical", "jazz", "caz", "lounge", "chill", "borusan")):
        return "klasik_caz"
    if any(k in haystack for k in ("kuran", "ilahi", "tasavvuf", "dini", "diyanet", "moral", "lalegul", "akraf", "semarkand")):
        return "dini"
    if any(k in haystack for k in ("foreign", "english", "virgin", "metro fm", "number one", "joy fm", "fenomen", "pal station", "capital", "hits", "dance", "club")):
        if "turk" not in haystack:
            return "yabanci"
    if any(k in haystack for k in ("pop", "slow", "powerturk", "super fm", "alem fm", "best fm", "joyturk", "kral pop", "show radyo", "radyo d", "trt fm")):
        return "pop"
    return "karma"


def detect_city(name: str, state: str) -> str:
    combined = normalize_turkish_ascii(f"{state} {name}")
    for key, canonical in CITY_NORMALIZE.items():
        if re.search(rf"\b{key}\b", combined):
            return canonical
    return "Ulusal"


async def fetch_raw_stations(session: aiohttp.ClientSession) -> list[dict[str, Any]]:
    headers = {"User-Agent": "RadyoKabin/1.0 (Android Auto Radio Builder)"}
    endpoints = [
        "/json/stations/bycountrycodeexact/TR?order=votes&reverse=true&limit=3000",
        "/json/stations/bylanguageexact/turkish?order=votes&reverse=true&limit=3000",
        "/json/stations/bytag/turkish?limit=1000",
        "/json/stations/bytag/arabesk?limit=500",
        "/json/stations/bytag/turku?limit=500",
    ] + [
        f"/json/stations/byname/{city}?limit=100"
        for city in (
            "adana", "adiyaman", "afyon", "agri", "aksaray", "amasya", "ankara", "antalya",
            "artvin", "aydin", "balikesir", "bartin", "batman", "bingol", "bolu", "burdur",
            "bursa", "canakkale", "corum", "denizli", "diyarbakir", "duzce", "edirne", "elazig",
            "erzincan", "erzurum", "eskisehir", "gaziantep", "giresun", "hatay", "isparta",
            "istanbul", "izmir", "maras", "karabuk", "karaman", "kars", "kastamonu", "kayseri",
            "kirikkale", "kirsehir", "kocaeli", "konya", "kutahya", "malatya", "manisa", "mardin",
            "mersin", "mugla", "nevsehir", "nigde", "ordu", "osmaniye", "rize", "sakarya",
            "samsun", "siirt", "sinop", "sivas", "urfa", "tekirdag", "tokat", "trabzon",
            "usak", "van", "yalova", "yozgat", "zonguldak",
        )
    ]
    all_raw: list[dict[str, Any]] = []
    seen_urls: set[str] = set()

    def add_station(st: dict[str, Any]) -> int:
        u = (st.get("url_resolved") or st.get("url") or "").strip()
        if not u or u in seen_urls:
            return 0
        seen_urls.add(u)
        all_raw.append(st)
        return 1

    for endpoint in endpoints:
        is_city_search = "/byname/" in endpoint
        for mirror in RADIO_BROWSER_MIRRORS:
            url = f"{mirror}{endpoint}"
            try:
                async with session.get(url, headers=headers, timeout=aiohttp.ClientTimeout(total=15)) as resp:
                    if resp.status == 200:
                        data = await resp.json()
                        if is_city_search:
                            data = [
                                st for st in data
                                if (st.get("countrycode") or "").upper() == "TR"
                                or "turk" in (st.get("language") or "").lower()
                                or "turk" in (st.get("country") or "").lower()
                            ]
                        added = sum(add_station(st) for st in data)
                        if added > 0:
                            print(f"Fetched {len(data)} ({added} new) from {endpoint.split('?')[0]}")
                        break
            except Exception as exc:
                print(f"Mirror {mirror} failed for {endpoint}: {exc}")

    # Also merge abdullahoguk/radio-tr curated JSON if reachable
    try:
        gh_url = "https://raw.githubusercontent.com/abdullahoguk/radio-tr/main/public/data/stations.json"
        async with session.get(gh_url, headers=headers, timeout=aiohttp.ClientTimeout(total=20)) as resp:
            if resp.status == 200:
                gh_data = await resp.json(content_type=None)
                gh_list = gh_data.get("stations", []) if isinstance(gh_data, dict) else gh_data
                added = 0
                for item in gh_list:
                    if not isinstance(item, dict):
                        continue
                    stream = item.get("url") or item.get("streamUrl") or item.get("stream") or ""
                    if not stream:
                        continue
                    added += add_station({
                        "stationuuid": str(item.get("id") or ""),
                        "name": item.get("name") or "",
                        "url": stream,
                        "url_resolved": stream,
                        "favicon": item.get("logo") or item.get("logoUrl") or item.get("image") or "",
                        "tags": f"{item.get('category', '')} {item.get('tags', '')}",
                        "state": item.get("city") or item.get("state") or "",
                        "bitrate": item.get("bitrate") or 128,
                        "codec": item.get("codec") or "MP3",
                        "votes": 500,
                    })
                print(f"Merged {added} new stations from abdullahoguk/radio-tr")
    except Exception as exc:
        print(f"GitHub radio-tr fetch skipped: {exc}")

    # Also merge public M3U Turkish radio playlists (reklamsiz-radyo-liste & IPRD)
    m3u_sources = [
        ("firatatass/reklamsiz-radyo-liste", "https://raw.githubusercontent.com/firatatass/reklamsiz-radyo-liste/main/radyo.m3u"),
        ("iprd-org/iprd", "https://raw.githubusercontent.com/iprd-org/iprd/main/streams/tr/tr.m3u"),
        ("mahirax/radyo-yansima-m3u", "https://raw.githubusercontent.com/mahirax/radyo-yansima-m3u/main/radyo-yansima.m3u"),
        ("eymenn570/IPTV-Radyo-TV", "https://raw.githubusercontent.com/eymenn570/IPTV-Radyo-TV/main/Radyo.m3u"),
        ("mostyy/radyotvlinkleri", "https://raw.githubusercontent.com/mostyy/radyotvlinkleri/master/radyo_linkleri.m3u"),
    ]
    for label, m3u_url in m3u_sources:
        try:
            async with session.get(m3u_url, headers=headers, timeout=aiohttp.ClientTimeout(total=20)) as resp:
                if resp.status == 200:
                    text = await resp.text()
                    added = 0
                    cur_name = ""
                    cur_logo = ""
                    cur_group = ""
                    for line in text.splitlines():
                        line = line.strip()
                        if line.startswith("#EXTINF"):
                            logo_m = re.search(r'tvg-logo="([^"]+)"', line)
                            group_m = re.search(r'group-title="([^"]+)"', line)
                            cur_logo = logo_m.group(1) if logo_m else ""
                            cur_group = group_m.group(1) if group_m else ""
                            cur_name = line.split(",", 1)[1].strip() if "," in line else ""
                        elif line.startswith(("http://", "https://")) and cur_name:
                            added += add_station({
                                "name": cur_name,
                                "url": line,
                                "url_resolved": line,
                                "favicon": cur_logo,
                                "tags": cur_group,
                                "state": cur_group,
                                "votes": 300,
                            })
                            cur_name = ""
                            cur_logo = ""
                            cur_group = ""
                    print(f"Merged {added} new stations from {label}")
        except Exception as exc:
            print(f"M3U source {label} skipped: {exc}")

    # Also merge bykeremx/TurkishRadioAndTvStreamsFrequencies
    try:
        bk_url = "https://raw.githubusercontent.com/bykeremx/TurkishRadioAndTvStreamsFrequencies/main/frequencies.json"
        async with session.get(bk_url, headers=headers, timeout=aiohttp.ClientTimeout(total=20)) as resp:
            if resp.status == 200:
                bk_data = await resp.json(content_type=None)
                added = 0
                for item in bk_data.get("radioStations", []):
                    stream = (item.get("streamUrl") or "").strip()
                    if not stream:
                        continue
                    added += add_station({
                        "name": item.get("name") or "",
                        "url": stream,
                        "url_resolved": stream,
                        "tags": item.get("region") or "",
                        "state": item.get("region") or "",
                        "votes": 400,
                    })
                print(f"Merged {added} new stations from bykeremx/TurkishRadioAndTvStreamsFrequencies")
    except Exception as exc:
        print(f"bykeremx fetch skipped: {exc}")

    # Curated Golden National + Local Provincial Stations (verified during probe)
    curated_local = [
        # National Golden List (high votes so they appear at top of Popular sort)
        {"name": "Türkiye Polis Radyosu", "url": "https://m.egm.gov.tr:8093/;", "state": "Ulusal", "tags": "haber pop", "votes": 2000},
        {"name": "Polis Radyosu", "url": "http://live4.radyotvonline.com:8040/", "state": "Ulusal", "tags": "haber pop", "votes": 2000},
        {"name": "Polis Radyosu TSM", "url": "https://m.egm.gov.tr:8095/;", "state": "Ulusal", "tags": "nostalji", "votes": 1500},
        {"name": "Slow Türk", "url": "https://r3.rocketcdn.com/slowturk/abr/playlist.m3u8", "state": "Ulusal", "tags": "pop slow", "votes": 2500},
        {"name": "Slow Türk (Yedek)", "url": "https://radyo.duhnet.tv/ak_dtvh_slowturk", "state": "Ulusal", "tags": "pop slow", "votes": 2400},
        {"name": "Joy Türk", "url": "https://17773.live.streamtheworld.com/JOY_TURKAAC.aac", "state": "Ulusal", "tags": "pop slow", "votes": 2500},
        {"name": "Joy Türk (MP3)", "url": "https://playerservices.streamtheworld.com/api/livestream-redirect/JOY_TURK_SC", "state": "Ulusal", "tags": "pop slow", "votes": 2400},
        {"name": "Joy Türk Akustik", "url": "https://21293.live.streamtheworld.com/SC004_SO1AAC.aac", "state": "Ulusal", "tags": "pop slow", "votes": 1800},
        {"name": "JoyTürk Rock", "url": "https://17733.live.streamtheworld.com/JOYTURK_ROCK128AAC.aac", "state": "Ulusal", "tags": "rock", "votes": 1800},
        {"name": "İstanbul FM", "url": "https://stream2.rtvtakip.com:7000/stream?icy=http", "state": "İstanbul", "tags": "pop", "votes": 2200},
        {"name": "İstanbul FM (Yedek)", "url": "http://45.32.154.169:9300/;", "state": "İstanbul", "tags": "pop", "votes": 2100},
        {"name": "TRT Radyo 1", "url": "https://radio-trtradyo1.live.trt.com.tr/master.m3u8", "state": "Ulusal", "tags": "haber", "votes": 2600},
        {"name": "TRT FM", "url": "https://radio-trtfm.live.trt.com.tr/master.m3u8", "state": "Ulusal", "tags": "pop", "votes": 2800},
        {"name": "TRT Türkü", "url": "https://radio-trtturku.live.trt.com.tr/master.m3u8", "state": "Ulusal", "tags": "turku", "votes": 2500},
        {"name": "Meteorolojinin Sesi Radyosu", "url": "https://radio-trttsr.medya.trt.com.tr/master.m3u8", "state": "Ulusal", "tags": "haber", "votes": 1900},
        # Provincial local stations
        {"name": "Adana FM", "url": "https://host.onlineradyotv.net:2020/stream/adanafm", "state": "Adana", "tags": "arabesk"},
        {"name": "Adana FM (Yedek)", "url": "http://yayin1.yayindakiler.com:3182/", "state": "Adana", "tags": "arabesk"},
        {"name": "Radyo Seyhan", "url": "https://stream.radyodinle.stream/listen/radyo_seyhan/stream", "state": "Adana", "tags": "pop"},
        {"name": "Adana Lider FM", "url": "http://yayin1.yayindakiler.com:3046/;", "state": "Adana", "tags": "arabesk"},
        {"name": "Amasya FM", "url": "https://ozelip547.yayintescil.com:3405/stream", "state": "Amasya", "tags": "turku"},
        {"name": "Radyo Hayat Amasya", "url": "https://sslyayin.radyoyayini.com:7059/i", "state": "Amasya", "tags": "arabesk"},
        {"name": "Radyo Melodi Çorum", "url": "http://radyo1.radyo-dinle.tc:8196/;", "state": "Çorum", "tags": "pop"},
        {"name": "Çankırı FM", "url": "https://sslyayin.radyoyayini.com:7066/;", "state": "Çankırı", "tags": "karma"},
        {"name": "Radyo Kent Düzce", "url": "https://sslyayin.radyoyayini.com:7072/stream", "state": "Düzce", "tags": "pop"},
        {"name": "Radyo Su Edirne", "url": "https://radyo1.radyo-dinle.tc/8022/stream", "state": "Edirne", "tags": "pop"},
        {"name": "Serhat FM Kırklareli", "url": "https://yayin2.serhatfm.com/stream", "state": "Kırklareli", "tags": "pop"},
        {"name": "Öz FM Kırıkkale", "url": "https://live.ozfm.com.tr:9914/;", "state": "Kırıkkale", "tags": "turku"},
        {"name": "Uşak Ses FM", "url": "https://yayin.sesfm.com.tr/8090/stream", "state": "Uşak", "tags": "pop"},
        {"name": "Radyo 75 Ardahan", "url": "https://anadolu.liderhost.com.tr/8126/stream", "state": "Ardahan", "tags": "turku"},
        {"name": "Radyo Zergan Mardin", "url": "https://sslyayin.netyayin.net/radyozergan/stream", "state": "Mardin", "tags": "turku"},
        {"name": "Eruh FM Siirt", "url": "https://yayin.eruhfm.com:9056/stream", "state": "Siirt", "tags": "turku"},
        {"name": "Radyo Yalova", "url": "https://studio25.radiolize.com/radio/8200/radio.mp3", "state": "Yalova", "tags": "turku"},
        {"name": "Ordu FM", "url": "https://radyo1.radyo-dinle.tc/8098/", "state": "Ordu", "tags": "karadeniz"},
        {"name": "Ordu FM (Yedek)", "url": "https://radyo.yayindakiler.com:8012/stream", "state": "Ordu", "tags": "karadeniz"},
        {"name": "Ordu Akkuş FM", "url": "http://akkusfm.radyodestek.com:8204/", "state": "Ordu", "tags": "karadeniz"},
        {"name": "Burdur FM", "url": "http://yayin.netyayin.net:4070/", "state": "Burdur", "tags": "turku"},
        {"name": "Burdur FM (Yedek)", "url": "http://radyo.yayin.com.tr:6185/", "state": "Burdur", "tags": "turku"},
        {"name": "Karaman Genç FM", "url": "http://yayin.yayindakiler.com:3026/;stream.mp3", "state": "Karaman", "tags": "pop"},
        {"name": "Karaman Radyo", "url": "http://sunucu.radyodinle.com:7042/", "state": "Karaman", "tags": "karma"},
        {"name": "Karaman FM", "url": "https://sp.radyotescil.com:7016/", "state": "Karaman", "tags": "karma"},
        {"name": "Radio Active Kütahya", "url": "http://yayin1.yayindakiler.com:3164/", "state": "Kütahya", "tags": "pop"},
        {"name": "Batman Süper FM", "url": "http://yayin.yayindakiler.com:4090/;stream.mp3", "state": "Batman", "tags": "karma"},
        {"name": "Batman Gençlik FM", "url": "http://yayin1.yayindakiler.com:3012/", "state": "Batman", "tags": "pop"},
        {"name": "Batman FM", "url": "http://yayin1.yayindakiler.com:3010/", "state": "Batman", "tags": "karma"},
        {"name": "Şırnak FM", "url": "http://yayin.netyayin.net:1499/", "state": "Şırnak", "tags": "karma"},
        {"name": "Hakkari FM", "url": "https://radyo.slmbilisim.net/8004/stream", "state": "Hakkari", "tags": "karma"},
        {"name": "Hakkari'nin Sesi", "url": "http://yayin.netyayin.net:3030/", "state": "Hakkari", "tags": "karma"},
        {"name": "Havin FM Mardin", "url": "http://havinfm.yayindinle.net:7764/", "state": "Mardin", "tags": "turku"},
        {"name": "Muş Radyo 49", "url": "http://sunucu.radyodinle.com:8850/", "state": "Muş", "tags": "karma"},
    ]
    for c in curated_local:
        add_station({
            "name": c["name"],
            "url": c["url"],
            "url_resolved": c["url"],
            "tags": c["tags"],
            "state": c["state"],
            "votes": c.get("votes", 150),
        })

    if not all_raw:
        raise RuntimeError("All station sources failed")
    return all_raw


async def probe_stream(
    semaphore: asyncio.Semaphore,
    session: aiohttp.ClientSession,
    station: dict[str, Any],
) -> dict[str, Any] | None:
    stream_url = (station.get("url_resolved") or station.get("url") or "").strip()
    if not stream_url.startswith(("http://", "https://")):
        return None

    name = clean_name(station.get("name", ""))
    if len(name) < 2:
        return None

    async with semaphore:
        try:
            headers = {"User-Agent": "VLC/3.0.18 LibVLC/3.0.18", "Icy-MetaData": "1"}
            async with session.get(
                stream_url,
                headers=headers,
                allow_redirects=True,
                timeout=aiohttp.ClientTimeout(total=8, connect=5, sock_read=4),
            ) as resp:
                if resp.status not in (200, 206):
                    return None
                ctype = (resp.headers.get("Content-Type") or "").lower()
                chunk = await resp.content.read(256)
                if not chunk:
                    return None
                is_hls = b"#EXTM3U" in chunk or stream_url.lower().endswith(".m3u8")
                if not is_hls and ctype and not any(ctype.startswith(v) for v in VALID_AUDIO_CONTENT_TYPES):
                    if "text/html" in ctype or "application/json" in ctype:
                        return None
                final_url = str(resp.url)
        except Exception:
            return None

    # Prefer HTTPS if available or keep resolved URL
    logo_url = (station.get("favicon") or "").strip()
    if logo_url and not logo_url.startswith(("http://", "https://")):
        logo_url = ""

    tags = station.get("tags") or ""
    state = station.get("state") or ""

    return {
        "id": station.get("stationuuid") or re.sub(r"[^a-z0-9]", "", name.lower()),
        "name": name,
        "streamUrl": final_url,
        "logoUrl": logo_url,
        "category": classify_category(name, tags),
        "city": detect_city(name, state),
        "bitrate": int(station.get("bitrate") or 0),
        "codec": (station.get("codec") or "MP3").upper(),
        "votes": int(station.get("votes") or 0),
    }


async def main() -> None:
    ssl_ctx = ssl.create_default_context()
    ssl_ctx.check_hostname = False
    ssl_ctx.verify_mode = ssl.CERT_NONE

    connector = aiohttp.TCPConnector(limit=60, ssl=ssl_ctx)
    async with aiohttp.ClientSession(connector=connector) as session:
        raw_stations = await fetch_raw_stations(session)

        # Deduplicate by normalized name before probing
        seen_names: set[str] = set()
        candidates: list[dict[str, Any]] = []
        for st in raw_stations:
            cname = clean_name(st.get("name", ""))
            norm = normalize_turkish_ascii(cname)
            if not norm or norm in seen_names:
                continue
            seen_names.add(norm)
            candidates.append(st)

        print(f"Probing {len(candidates)} unique candidate streams...")
        semaphore = asyncio.Semaphore(40)
        tasks = [probe_stream(semaphore, session, st) for st in candidates]
        results = await asyncio.gather(*tasks)

    verified = [r for r in results if r is not None]
    # Deduplicate by final resolved streamUrl
    seen_urls: set[str] = set()
    unique_verified: list[dict[str, Any]] = []
    for st in verified:
        if st["streamUrl"] not in seen_urls:
            seen_urls.add(st["streamUrl"])
            unique_verified.append(st)

    # Sort by votes descending, then name
    unique_verified.sort(key=lambda x: (-x["votes"], x["name"]))

    output = {
        "version": 1,
        "updatedAt": datetime.now(timezone.utc).isoformat(),
        "categories": CATEGORIES,
        "stations": unique_verified,
    }

    out_path = Path(__file__).resolve().parent.parent / "data" / "stations.json"
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(json.dumps(output, ensure_ascii=False, indent=2), encoding="utf-8")

    # Print category breakdown
    counts: dict[str, int] = {}
    for st in unique_verified:
        counts[st["category"]] = counts.get(st["category"], 0) + 1
    print(f"\nSaved {len(unique_verified)} verified working stations to {out_path}")
    print("Category breakdown:", json.dumps(counts, ensure_ascii=False))


if __name__ == "__main__":
    asyncio.run(main())
