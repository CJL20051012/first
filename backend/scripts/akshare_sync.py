#!/usr/bin/env python
import argparse
import json
import math
import os
import socket
import sys
from datetime import date, datetime, timedelta


def disable_proxy():
    for key in (
        "HTTP_PROXY",
        "HTTPS_PROXY",
        "ALL_PROXY",
        "http_proxy",
        "https_proxy",
        "all_proxy",
    ):
        os.environ[key] = ""
    os.environ["NO_PROXY"] = "*"
    os.environ["no_proxy"] = "*"


disable_proxy()

_getaddrinfo = socket.getaddrinfo


def _prefer_ipv4(host, port, family=0, type=0, proto=0, flags=0):
    infos = _getaddrinfo(host, port, family, type, proto, flags)
    ipv4_infos = [info for info in infos if info[0] == socket.AF_INET]
    return ipv4_infos or infos


socket.getaddrinfo = _prefer_ipv4

import requests  # noqa: E402
import akshare as ak  # noqa: E402
import pandas as pd  # noqa: E402


_session_init = requests.sessions.Session.__init__


def _disable_proxy_session_init(self, *args, **kwargs):
    _session_init(self, *args, **kwargs)
    self.trust_env = False


requests.sessions.Session.__init__ = _disable_proxy_session_init


DATE_COL = "\u65e5\u671f"
CLOSE_COL = "\u6536\u76d8"
CHANGE_PERCENT_COL = "\u6da8\u8dcc\u5e45"
METRIC_COL = "\u6307\u6807"
REVENUE_KEY = "\u8425\u4e1a\u603b\u6536\u5165"
NET_PROFIT_KEY = "\u5f52\u6bcd\u51c0\u5229\u6da6"
CASHFLOW_KEY = "\u7ecf\u8425\u73b0\u91d1\u6d41\u91cf\u51c0\u989d"
GROSS_MARGIN_KEY = "\u9500\u552e\u6bdb\u5229\u7387(%)"
ROE_KEY = "\u51c0\u8d44\u4ea7\u6536\u76ca\u7387(%)"
DEBT_RATIO_KEY = "\u8d44\u4ea7\u8d1f\u503a\u7387(%)"
YOY_REVENUE_KEY = "\u4e3b\u8425\u4e1a\u52a1\u6536\u5165\u589e\u957f\u7387(%)"
YOY_NET_PROFIT_KEY = "\u51c0\u5229\u6da6\u589e\u957f\u7387(%)"
INDEX_CODE_COL = "\u4ee3\u7801"
INDEX_NAME_COL = "\u540d\u79f0"
INDEX_POINT_COL = "\u6700\u65b0\u4ef7"
INDEX_CHANGE_AMOUNT_COL = "\u6da8\u8dcc\u989d"
INDEX_CHANGE_PERCENT_COL = "\u6da8\u8dcc\u5e45"
INDEX_VOLUME_COL = "\u6210\u4ea4\u91cf"
INDEX_AMOUNT_COL = "\u6210\u4ea4\u989d"
INDEX_UPDATE_TIME_COL = "\u66f4\u65b0\u65f6\u95f4"
SECTOR_NAME_COL = "\u677f\u5757\u540d\u79f0"
SECTOR_CHANGE_PERCENT_COL = "\u6da8\u8dcc\u5e45"
SECTOR_TURNOVER_AMOUNT_COL = "\u6210\u4ea4\u989d"
SECTOR_LEADING_STOCK_COL = "\u9886\u6da8\u80a1\u7968"
SECTOR_STOCK_COUNT_COL = "\u603b\u5bb6\u6570"
SECTOR_RISE_COUNT_COL = "\u4e0a\u6da8\u5bb6\u6570"
SECTOR_FALL_COUNT_COL = "\u4e0b\u8dcc\u5bb6\u6570"
SECTOR_FLAT_COUNT_COL = "\u5e73\u76d8\u5bb6\u6570"
NEWS_KEYWORD = "A\u80a1"
NEWS_TITLE_COL = "\u65b0\u95fb\u6807\u9898"
NEWS_CONTENT_COL = "\u65b0\u95fb\u5185\u5bb9"
NEWS_PUBLISH_TIME_COL = "\u53d1\u5e03\u65f6\u95f4"
NEWS_SOURCE_COL = "\u6587\u7ae0\u6765\u6e90"
NEWS_URL_COL = "\u65b0\u95fb\u94fe\u63a5"

TARGET_MARKET_INDICES = (
    {"code": "000001", "name": "\u4e0a\u8bc1\u6307\u6570"},
    {"code": "399001", "name": "\u6df1\u8bc1\u6210\u6307"},
    {"code": "399006", "name": "\u521b\u4e1a\u677f\u6307"},
    {"code": "000688", "name": "\u79d1\u521b50"},
    {"code": "HSI", "name": "\u6052\u751f\u6307\u6570"},
)


def warn(message):
    sys.stderr.write(f"[warn] {message}\n")


def clean_scalar(value):
    if value is None:
        return None
    if hasattr(value, "item"):
        value = value.item()
    if isinstance(value, pd.Timestamp):
        return value.strftime("%Y-%m-%d")
    if isinstance(value, (datetime, date)):
        return value.strftime("%Y-%m-%d")
    if isinstance(value, float):
        if math.isnan(value) or math.isinf(value):
            return None
        return value
    return value


def clean_float(value):
    value = clean_scalar(value)
    if value in (None, "", "-", "--"):
        return None
    try:
        return float(value)
    except (TypeError, ValueError):
        return None


def clean_int(value):
    number = clean_float(value)
    if number is None:
        return None
    return int(number)


def format_date(value):
    text = str(clean_scalar(value) or "").strip()
    if not text:
        return ""
    if len(text) == 8 and text.isdigit():
        return f"{text[:4]}-{text[4:6]}-{text[6:8]}"
    if len(text) >= 10 and text[4] == "-" and text[7] == "-":
        return text[:10]
    return text


def pick_value(row, *columns):
    for column in columns:
        if column in row and clean_scalar(row.get(column)) not in (None, ""):
            return row.get(column)
    return None


def to_exchange_code(code):
    if code.startswith("92") or code.startswith(("4", "8")):
        return f"{code}.BJ"
    if code.startswith(("6", "9")):
        return f"{code}.SH"
    if code.startswith(("0", "2", "3")):
        return f"{code}.SZ"
    raise ValueError(f"Unsupported stock code: {code}")


def to_exchange(code):
    if code.startswith("92") or code.startswith(("4", "8")):
        return "BSE"
    if code.startswith(("6", "9")):
        return "SSE"
    if code.startswith(("0", "2", "3")):
        return "SZSE"
    raise ValueError(f"Unsupported stock code: {code}")


def to_market(code):
    if code.startswith("688"):
        return "\u79d1\u521b\u677f"
    if code.startswith(("300", "301")):
        return "\u521b\u4e1a\u677f"
    if code.startswith("92") or code.startswith(("4", "8")):
        return "\u5317\u4ea4\u6240"
    return "\u4e3b\u677f"


def parse_watchlist(raw):
    if not raw:
        return []
    return [item.strip() for item in raw.split(",") if item.strip()]


def company_profile(symbol):
    try:
        profile_df = ak.stock_profile_cninfo(symbol=symbol)
    except Exception as exc:  # pragma: no cover
        warn(f"stock_profile_cninfo failed for {symbol}: {exc}")
        return {}
    if profile_df is None or profile_df.empty:
        return {}
    return {
        "companyFullName": str(clean_scalar(profile_df.iloc[0].get("\u516c\u53f8\u540d\u79f0")) or "").strip(),
        "industry": str(clean_scalar(profile_df.iloc[0].get("\u6240\u5c5e\u884c\u4e1a")) or "").strip(),
        "listingDate": format_date(profile_df.iloc[0].get("\u4e0a\u5e02\u65e5\u671f")),
        "website": str(clean_scalar(profile_df.iloc[0].get("\u5b98\u65b9\u7f51\u7ad9")) or "").strip(),
        "area": str(clean_scalar(profile_df.iloc[0].get("\u6ce8\u518c\u5730\u5740")) or "").strip(),
        "city": str(clean_scalar(profile_df.iloc[0].get("\u529e\u516c\u5730\u5740")) or "").strip(),
    }


def to_sina_symbol(code):
    if code.startswith("92") or code.startswith(("4", "8")):
        return f"bj{code}"
    if code.startswith(("6", "9")):
        return f"sh{code}"
    if code.startswith(("0", "2", "3")):
        return f"sz{code}"
    raise ValueError(f"Unsupported stock code: {code}")


def fetch_stock_basics(watchlist):
    basics_df = ak.stock_info_a_code_name()
    records = []
    watchlist_set = set(watchlist)

    if watchlist_set:
        basics_df = basics_df[
            basics_df["code"].astype(str).str.strip().isin(watchlist_set)
        ]

    for _, row in basics_df.iterrows():
        code = str(row["code"]).strip()
        name = str(row["name"]).strip()
        record = {
            "code": code,
            "name": name,
            "companyFullName": name,
            "industry": "",
            "market": to_market(code),
            "exchange": to_exchange(code),
            "listingDate": "",
            "website": "",
            "area": "",
            "city": "",
            "tsCode": to_exchange_code(code),
        }

        if code in watchlist_set:
            profile = company_profile(code)
            record["companyFullName"] = profile.get("companyFullName") or name
            record["industry"] = profile.get("industry") or ""
            if profile.get("listingDate"):
                record["listingDate"] = profile["listingDate"]
            else:
                try:
                    record["listingDate"] = first_trading_date(code)
                except Exception as exc:  # pragma: no cover
                    warn(f"first_trading_date failed for {code}: {exc}")
                    record["listingDate"] = ""
            record["website"] = profile.get("website") or ""
            record["area"] = profile.get("area") or ""
            record["city"] = profile.get("city") or ""

        records.append(record)

    return records


def daily_history(symbol, start_date):
    end_date = date.today()
    return ak.stock_zh_a_daily(
        symbol=to_sina_symbol(symbol),
        start_date=start_date.strftime("%Y%m%d"),
        end_date=end_date.strftime("%Y%m%d"),
        adjust="",
    )


def first_trading_date(symbol):
    hist_df = daily_history(symbol, date(1990, 1, 1))
    if hist_df is None or hist_df.empty:
        return ""
    return format_date(hist_df.iloc[0]["date"])


def latest_hist_rows(symbol):
    end_date = date.today()
    start_date = end_date - timedelta(days=45)
    hist_df = daily_history(symbol, start_date)
    if hist_df is None or hist_df.empty:
        return []
    return hist_df.tail(2).to_dict("records")


def fetch_quotes(watchlist):
    records = []
    for code in watchlist:
        try:
            hist_rows = latest_hist_rows(code)
        except Exception as exc:  # pragma: no cover
            warn(f"quote history failed for {code}: {exc}")
            continue
        if not hist_rows:
            warn(f"quote history is empty for {code}")
            continue
        latest_row = hist_rows[-1]
        previous_row = hist_rows[-2] if len(hist_rows) > 1 else None
        latest_close = clean_float(latest_row["close"])
        previous_close = clean_float(previous_row["close"]) if previous_row else None
        change_percent = None
        if latest_close is not None and previous_close not in (None, 0):
            change_percent = (latest_close / previous_close - 1) * 100
        outstanding_share = clean_float(latest_row.get("outstanding_share"))
        records.append(
            {
                "code": code,
                "tsCode": to_exchange_code(code),
                "tradeDate": format_date(latest_row["date"]),
                "closePrice": latest_close,
                "changePercent": change_percent,
                "pe": None,
                "pb": None,
                "marketValue": (
                    latest_close * outstanding_share / 100000000
                    if latest_close is not None and outstanding_share is not None
                    else None
                ),
            }
        )
    return records


def metric_row(frame, name):
    filtered = frame.loc[frame[METRIC_COL] == name]
    if filtered.empty:
        return None
    return filtered.iloc[0]


def annual_columns(frame, min_year):
    columns = []
    for column in frame.columns:
        text = str(column)
        if len(text) == 8 and text.endswith("1231") and text.isdigit():
            if int(text[:4]) >= min_year:
                columns.append(text)
    return sorted(columns)


def annual_indicator_rows(frame, min_year):
    if frame is None or frame.empty:
        return []
    result = []
    for _, row in frame.iterrows():
        date_text = format_date(row[DATE_COL])
        if not date_text.endswith("-12-31"):
            continue
        if int(date_text[:4]) < min_year:
            continue
        result.append(row)
    return result


def metric_value_in_yi(row, column):
    if row is None:
        return None
    value = clean_float(row[column])
    if value is None:
        return None
    return value / 100000000


def fetch_financials(symbol, years):
    current_year = date.today().year
    min_year = current_year - years
    abstract_df = ak.stock_financial_abstract(symbol=symbol)
    analysis_df = ak.stock_financial_analysis_indicator(symbol=symbol, start_year=str(min_year))

    revenue_row = metric_row(abstract_df, REVENUE_KEY)
    net_profit_row = metric_row(abstract_df, NET_PROFIT_KEY)
    cashflow_row = metric_row(abstract_df, CASHFLOW_KEY)

    records = {}
    for column in annual_columns(abstract_df, min_year):
        year = int(column[:4])
        records[year] = {
            "code": symbol,
            "tsCode": to_exchange_code(symbol),
            "year": year,
            "reportDate": format_date(column),
            "announcementDate": format_date(column),
            "revenue": metric_value_in_yi(revenue_row, column),
            "netProfit": metric_value_in_yi(net_profit_row, column),
            "grossMargin": None,
            "roe": None,
            "debtRatio": None,
            "operatingCashFlow": metric_value_in_yi(cashflow_row, column),
            "yoyRevenue": None,
            "yoyNetProfit": None,
        }

    for row in annual_indicator_rows(analysis_df, min_year):
        date_text = format_date(row[DATE_COL])
        year = int(date_text[:4])
        record = records.setdefault(
            year,
            {
                "code": symbol,
                "tsCode": to_exchange_code(symbol),
                "year": year,
                "reportDate": date_text,
                "announcementDate": date_text,
                "revenue": None,
                "netProfit": None,
                "grossMargin": None,
                "roe": None,
                "debtRatio": None,
                "operatingCashFlow": None,
                "yoyRevenue": None,
                "yoyNetProfit": None,
            },
        )
        record["grossMargin"] = percentage_to_ratio(row.get(GROSS_MARGIN_KEY))
        record["roe"] = percentage_to_ratio(row.get(ROE_KEY))
        record["debtRatio"] = percentage_to_ratio(row.get(DEBT_RATIO_KEY))
        record["yoyRevenue"] = percentage_to_ratio(row.get(YOY_REVENUE_KEY))
        record["yoyNetProfit"] = percentage_to_ratio(row.get(YOY_NET_PROFIT_KEY))

    return [records[year] for year in sorted(records)]


def normalize_index_code(value):
    text = str(clean_scalar(value) or "").strip()
    if not text:
        return ""
    lower_text = text.lower()
    if lower_text.startswith(("sh", "sz")) and len(text) > 2:
        text = text[2:]
    if "." in text:
        integer_part, decimal_part = text.split(".", 1)
        if integer_part.isdigit() and set(decimal_part) <= {"0"}:
            text = integer_part
    if text.isdigit() and len(text) < 6:
        return text.zfill(6)
    return text.upper()


def normalize_index_update_time(value):
    text = str(clean_scalar(value) or "").strip()
    if not text:
        return datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    if len(text) == 8 and text.count(":") == 2:
        return f"{date.today().isoformat()} {text}"
    if len(text) >= 19 and text[4] == "-" and text[7] == "-":
        return text[:19]
    if len(text) == 8 and text.isdigit():
        return f"{text[:4]}-{text[4:6]}-{text[6:8]} 00:00:00"
    return text


def normalize_datetime(value):
    text = str(clean_scalar(value) or "").strip()
    if not text:
        return ""
    parsed = pd.to_datetime(text, errors="coerce")
    if pd.isna(parsed):
        return text
    return parsed.strftime("%Y-%m-%d %H:%M:%S")


def empty_market_index(code, name):
    return {
        "code": code,
        "name": name,
        "point": None,
        "changeAmount": None,
        "changePercent": None,
        "volume": None,
        "amount": None,
        "updateTime": None,
    }


def infer_sector_stock_count(row):
    direct_count = clean_int(pick_value(row, SECTOR_STOCK_COUNT_COL, "\u6210\u5206\u80a1\u6570"))
    if direct_count is not None:
        return direct_count

    rise_count = clean_int(pick_value(row, SECTOR_RISE_COUNT_COL))
    fall_count = clean_int(pick_value(row, SECTOR_FALL_COUNT_COL))
    flat_count = clean_int(pick_value(row, SECTOR_FLAT_COUNT_COL))
    counts = [count for count in (rise_count, fall_count, flat_count) if count is not None]
    if counts:
        return sum(counts)
    return None


def fetch_sector_constituents_count(sector_name):
    try:
        constituents_df = ak.stock_board_industry_cons_em(symbol=sector_name)
    except Exception as exc:  # pragma: no cover
        warn(f"stock_board_industry_cons_em failed for {sector_name}: {exc}")
        return None
    if constituents_df is None or constituents_df.empty:
        return None
    return len(constituents_df.index)


def sync_hot_sectors():
    sector_df = ak.stock_board_industry_name_em()
    trade_date = date.today().isoformat()
    records = []

    if sector_df is None or sector_df.empty:
        return records

    for _, row in sector_df.iterrows():
        sector_name = str(clean_scalar(pick_value(row, SECTOR_NAME_COL, "name")) or "").strip()
        if not sector_name:
            continue

        stock_count = infer_sector_stock_count(row)
        if stock_count is None:
            stock_count = fetch_sector_constituents_count(sector_name)

        records.append(
            {
                "sectorName": sector_name,
                "changePercent": clean_float(pick_value(row, SECTOR_CHANGE_PERCENT_COL)),
                "turnoverAmount": clean_float(
                    pick_value(row, SECTOR_TURNOVER_AMOUNT_COL, "\u6210\u4ea4\u989d(\u4ebf)")
                ),
                "leadingStock": str(
                    clean_scalar(pick_value(row, SECTOR_LEADING_STOCK_COL, "\u9886\u6da8\u80a1")) or ""
                ).strip()
                or None,
                "stockCount": stock_count,
                "tradeDate": trade_date,
            }
        )

    return records


def sync_market_indices():
    index_df = ak.stock_zh_index_spot_em()
    target_names = {item["code"]: item["name"] for item in TARGET_MARKET_INDICES}
    records_by_code = {}

    if index_df is not None and not index_df.empty:
        for _, row in index_df.iterrows():
            code = normalize_index_code(pick_value(row, INDEX_CODE_COL, "code", "symbol"))
            if code not in target_names:
                continue

            name = str(
                clean_scalar(pick_value(row, INDEX_NAME_COL, "name")) or target_names[code]
            ).strip()
            records_by_code[code] = {
                "code": code,
                "name": name,
                "point": clean_float(pick_value(row, INDEX_POINT_COL, "\u6700\u65b0\u70b9\u4f4d", "close")),
                "changeAmount": clean_float(pick_value(row, INDEX_CHANGE_AMOUNT_COL)),
                "changePercent": clean_float(pick_value(row, INDEX_CHANGE_PERCENT_COL)),
                "volume": clean_float(pick_value(row, INDEX_VOLUME_COL)),
                "amount": clean_float(pick_value(row, INDEX_AMOUNT_COL)),
                "updateTime": normalize_index_update_time(
                    pick_value(row, INDEX_UPDATE_TIME_COL, "\u65f6\u95f4", "time")
                ),
            }

    return [
        records_by_code.get(item["code"]) or empty_market_index(item["code"], item["name"])
        for item in TARGET_MARKET_INDICES
    ]


def sync_financial_news():
    news_df = ak.stock_news_em(symbol=NEWS_KEYWORD)
    records = []

    if news_df is None or news_df.empty:
        return records

    for _, row in news_df.iterrows():
        title = str(clean_scalar(pick_value(row, NEWS_TITLE_COL)) or "").strip()
        if not title:
            continue

        records.append(
            {
                "title": title,
                "content": str(clean_scalar(pick_value(row, NEWS_CONTENT_COL)) or "").strip() or None,
                "source": str(clean_scalar(pick_value(row, NEWS_SOURCE_COL)) or "").strip() or None,
                "publishTime": normalize_datetime(pick_value(row, NEWS_PUBLISH_TIME_COL)),
                "url": str(clean_scalar(pick_value(row, NEWS_URL_COL)) or "").strip() or None,
            }
        )

    return records


def percentage_to_ratio(value):
    number = clean_float(value)
    if number is None:
        return None
    return number / 100


def write_output(path, payload):
    content = json.dumps(payload, ensure_ascii=False, indent=2)
    if path == "-":
        sys.stdout.write(content)
    else:
        with open(path, "w", encoding="utf-8") as file:
            file.write(content)


def build_parser():
    parser = argparse.ArgumentParser()
    subparsers = parser.add_subparsers(dest="command", required=True)

    basics_parser = subparsers.add_parser("stock-basics")
    basics_parser.add_argument("--watchlist", default="")
    basics_parser.add_argument("--output", required=True)

    quotes_parser = subparsers.add_parser("quotes")
    quotes_parser.add_argument("--watchlist", default="")
    quotes_parser.add_argument("--output", required=True)

    financials_parser = subparsers.add_parser("financials")
    financials_parser.add_argument("--symbol", required=True)
    financials_parser.add_argument("--years", type=int, default=6)
    financials_parser.add_argument("--output", required=True)

    hot_sectors_parser = subparsers.add_parser("hot-sectors")
    hot_sectors_parser.add_argument("--output", required=True)

    market_indices_parser = subparsers.add_parser("market-indices")
    market_indices_parser.add_argument("--output", required=True)

    financial_news_parser = subparsers.add_parser("financial-news")
    financial_news_parser.add_argument("--output", required=True)

    return parser


def main():
    parser = build_parser()
    args = parser.parse_args()

    try:
        if args.command == "stock-basics":
            payload = fetch_stock_basics(parse_watchlist(args.watchlist))
        elif args.command == "quotes":
            payload = fetch_quotes(parse_watchlist(args.watchlist))
        elif args.command == "hot-sectors":
            payload = sync_hot_sectors()
        elif args.command == "market-indices":
            payload = sync_market_indices()
        elif args.command == "financial-news":
            payload = sync_financial_news()
        else:
            payload = fetch_financials(args.symbol, args.years)

        write_output(args.output, payload)
    except Exception as exc:  # pragma: no cover
        sys.stderr.write(str(exc))
        sys.exit(1)


if __name__ == "__main__":
    main()
