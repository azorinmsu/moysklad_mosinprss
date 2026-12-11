#!/usr/bin/env python3
"""Reproduce the dated Task9 planning arithmetic; this is not a load test."""
import argparse
import csv
import io
import json
import math
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DIR = ROOT / 'docs/integration/calculations'

def calculate(a):
    n = a['basket_lines']
    # Quote: price of each line + one filtered freeStock report.
    quote = n + 1
    # Create for a new counterparty: prices + stock + lookup/create/read agent
    # + POST customerorder + GET order + GET positions + post-action stock.
    create_new = n + 1 + 3 + 1 + 1 + 1 + 1
    payment = 3  # POST paymentin, GET paymentin, GET order.
    shipment = 7  # order, positions, template, create, read, positions, stock.
    costs = {
        'quote': quote, 'create_order_new_buyer': create_new,
        'create_order_known_buyer': create_new - 2,
        'payment_accounting': payment, 'shipment': shipment,
        'full_order_new_buyer': quote + create_new + payment + shipment,
        'full_order_known_buyer': quote + create_new - 2 + payment + shipment,
        'paid_cancellation_additional': 9, 'partial_return_additional': 11,
        'unknown_operation_recovery_allowance': a['recovery_requests_per_operation'],
    }
    capacity = a['project_units_per_window'] / a['ordinary_request_weight'] * 60 / a['window_seconds']
    full_refresh = a['catalog_full_pages'] + a['reference_requests_per_cycle'] + a['stock_types']
    # A full run starts every 23h to leave an execution margin to the 24h goal.
    full_run_minutes = (a['full_coverage_hours'] - 1) * 60
    background = {
        'catalog_increment': a['catalog_increment_pages'] / a['increment_minutes'],
        'stock_increment': a['stock_types'] / a['increment_minutes'],
        'reference_refresh': a['reference_requests_per_cycle'] / a['reference_minutes'],
        'changed_documents': a['document_poll_requests_per_minute'] + a['changed_document_details_per_minute'],
        'known_document_checks': a['known_document_checks_per_minute'],
        'images': a['images_per_minute'] * a['remap_requests_per_image'],
        'full_refresh_amortized': full_refresh / full_run_minutes,
        'retry_reserve': a['retry_reserve_requests_per_minute'],
    }
    peak = {
        'orders': a['peak_orders_per_minute'] * costs['full_order_new_buyer'],
        'abandoned_quotes': a['peak_abandoned_quotes_per_minute'] * costs['quote'],
        'paid_cancellations': a['peak_cancellations_per_minute'] * costs['paid_cancellation_additional'],
        'returns': a['peak_returns_per_minute'] * costs['partial_return_additional'],
        **background,
    }
    daily = a['orders_per_day'] * costs['full_order_new_buyer'] + a['daily_abandoned_quotes'] * quote + a['daily_cancellations'] * 9 + a['daily_returns'] * 11
    average = daily / 1440 + sum(background.values())
    total = sum(peak.values())
    spare = capacity - total
    assert spare > 0, 'Peak does not fit the selected request allowance'
    assert a['recovery_reserved_requests_per_minute'] + a['recovery_live_requests_per_minute'] + a['recovery_other_requests_per_minute'] <= capacity
    assert total * a['ordinary_request_weight'] < capacity * a['ordinary_request_weight']
    recovery = []
    for minutes in a['outage_minutes']:
        operations = math.ceil(a['orders_per_day'] * minutes / 1440)
        requests = operations * a['recovery_requests_per_operation'] + full_refresh
        recovery.append({
            'outage_minutes': minutes, 'assumed_pending_operations': operations,
            'requests_including_full_refresh': requests,
            'service_minutes_at_recovery_quota': requests / a['recovery_reserved_requests_per_minute'],
            'service_minutes_if_peak_continues': requests / spare,
            'first_pass_minutes_operations_and_stock': (operations + a['stock_types']) / a['recovery_reserved_requests_per_minute'],
        })
    return {
        'review_date': a['review_date'], 'mode': a['mode'],
        'ordinary_request_weight': a['ordinary_request_weight'],
        'local_http_requests_per_second': a['sessions'] / a['seconds_per_browser_request'],
        'ordinary_requests_per_minute_capacity': capacity,
        'costs_remap_requests': costs, 'background_requests_per_minute': background,
        'peak_requests_per_minute_by_flow': peak,
        'peak_requests_per_minute': total,
        'peak_units_per_minute': total * a['ordinary_request_weight'],
        'peak_utilization_percent': total / capacity * 100,
        'peak_spare_requests_per_minute': spare,
        'average_requests_per_minute_with_background_and_retry_reserve': average,
        'full_refresh_requests_excluding_images': full_refresh,
        'recovery': recovery,
        'cold_images_remap_requests': a['catalog_items'] * a['remap_requests_per_image'],
        'cold_images_service_hours_at_one_remap_request_per_second': a['catalog_items'] * a['remap_requests_per_image'] / 3600,
        'stock_max_pairs_per_type': a['catalog_items'] * a['warehouses'],
        'stock_worst_case_uncompressed_mb_at_100_bytes_per_pair': a['catalog_items'] * a['warehouses'] * a['stock_types'] * 100 / 1e6,
    }

def artifacts(result):
    js = json.dumps(result, ensure_ascii=False, indent=2) + '\n'
    stream = io.StringIO(newline='')
    writer = csv.writer(stream, lineterminator='\n')
    writer.writerow(['flow', 'requests_per_minute', 'units_per_minute'])
    for name, value in result['peak_requests_per_minute_by_flow'].items():
        writer.writerow([name, f'{value:.6f}', f'{value*result["ordinary_request_weight"]:.6f}'])
    writer.writerow(['TOTAL', f'{result["peak_requests_per_minute"]:.6f}', f'{result["peak_units_per_minute"]:.6f}'])
    return {'load-results.json': js, 'peak-request-budget.csv': stream.getvalue()}

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true', help='Verify stored results without writing')
    args = parser.parse_args()
    result = calculate(json.loads((DIR/'load-assumptions.json').read_text()))
    for name, text in artifacts(result).items():
        path = DIR/name
        if args.check:
            if not path.exists() or path.read_text() != text:
                raise SystemExit(f'Stale calculation: {path}')
        else:
            path.write_text(text)
    print(json.dumps({key:result[key] for key in ['peak_requests_per_minute','peak_utilization_percent','peak_spare_requests_per_minute','full_refresh_requests_excluding_images','recovery']}, ensure_ascii=False, indent=2))

if __name__ == '__main__':
    main()
