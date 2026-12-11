# Трассировка требований к письменным тестовым сценариям

Дата: **07.12.2026**. Покрытие означает наличие сценария, не прохождение теста. BPMN, API и ADR связаны через сами FR и AC.

## Функциональные требования

| Требование | Сценарии |
|---|---|
| FR-SECURITY-001 | [TC-SEC-001](test-scenarios.md#tc-sec-001), [TC-SEC-003](test-scenarios.md#tc-sec-003), [TC-SEC-008](test-scenarios.md#tc-sec-008) |
| FR-SECURITY-002 | [TC-SEC-002](test-scenarios.md#tc-sec-002), [TC-SEC-003](test-scenarios.md#tc-sec-003), [TC-SEC-004](test-scenarios.md#tc-sec-004), [TC-SEC-005](test-scenarios.md#tc-sec-005), [TC-SEC-008](test-scenarios.md#tc-sec-008) |
| FR-CATALOG-001 | [TC-CAT-001](test-scenarios.md#tc-cat-001), [TC-LOAD-001](test-scenarios.md#tc-load-001) |
| FR-CATALOG-002 | [TC-CAT-004](test-scenarios.md#tc-cat-004), [TC-LOAD-001](test-scenarios.md#tc-load-001) |
| FR-CATALOG-003 | [TC-CAT-001](test-scenarios.md#tc-cat-001), [TC-CAT-003](test-scenarios.md#tc-cat-003) |
| FR-CATALOG-004 | [TC-CAT-002](test-scenarios.md#tc-cat-002), [TC-CAT-003](test-scenarios.md#tc-cat-003) |
| FR-STOCK-001 | [TC-STOCK-001](test-scenarios.md#tc-stock-001), [TC-STOCK-002](test-scenarios.md#tc-stock-002), [TC-ORDER-002](test-scenarios.md#tc-order-002), [TC-SYNC-004](test-scenarios.md#tc-sync-004) |
| FR-CART-001 | [TC-CART-001](test-scenarios.md#tc-cart-001), [TC-CART-002](test-scenarios.md#tc-cart-002) |
| FR-ORDER-001 | [TC-ORDER-001](test-scenarios.md#tc-order-001), [TC-ORDER-002](test-scenarios.md#tc-order-002), [TC-ORDER-003](test-scenarios.md#tc-order-003), [TC-ORDER-006](test-scenarios.md#tc-order-006), [TC-ORDER-007](test-scenarios.md#tc-order-007), [TC-PAY-005](test-scenarios.md#tc-pay-005) |
| FR-ORDER-002 | [TC-ORDER-005](test-scenarios.md#tc-order-005), [TC-ORDER-008](test-scenarios.md#tc-order-008) |
| FR-ORDER-003 | [TC-ORDER-003](test-scenarios.md#tc-order-003), [TC-ORDER-004](test-scenarios.md#tc-order-004), [TC-INT-002](test-scenarios.md#tc-int-002), [TC-CART-002](test-scenarios.md#tc-cart-002), [TC-ORDER-006](test-scenarios.md#tc-order-006) |
| FR-STOCK-002 | [TC-STOCK-001](test-scenarios.md#tc-stock-001), [TC-ORDER-001](test-scenarios.md#tc-order-001), [TC-ORDER-003](test-scenarios.md#tc-order-003), [TC-INT-001](test-scenarios.md#tc-int-001) |
| FR-ORDER-004 | [TC-INT-010](test-scenarios.md#tc-int-010), [TC-SHIP-002](test-scenarios.md#tc-ship-002) |
| FR-PAYMENT-001 | [TC-PAY-001](test-scenarios.md#tc-pay-001) |
| FR-PAYMENT-002 | [TC-PAY-002](test-scenarios.md#tc-pay-002), [TC-PAY-003](test-scenarios.md#tc-pay-003), [TC-PAY-004](test-scenarios.md#tc-pay-004) |
| FR-PAYMENT-003 | [TC-PAY-001](test-scenarios.md#tc-pay-001) |
| FR-SHIPMENT-001 | [TC-CANCEL-003](test-scenarios.md#tc-cancel-003), [TC-SHIP-001](test-scenarios.md#tc-ship-001), [TC-SHIP-002](test-scenarios.md#tc-ship-002) |
| FR-CANCEL-001 | [TC-CANCEL-001](test-scenarios.md#tc-cancel-001), [TC-CANCEL-002](test-scenarios.md#tc-cancel-002), [TC-CANCEL-004](test-scenarios.md#tc-cancel-004), [TC-PAY-004](test-scenarios.md#tc-pay-004) |
| FR-CANCEL-002 | [TC-CANCEL-003](test-scenarios.md#tc-cancel-003) |
| FR-CANCEL-003 | [TC-PAY-003](test-scenarios.md#tc-pay-003) |
| FR-RETURN-001 | [TC-RET-001](test-scenarios.md#tc-ret-001), [TC-RET-004](test-scenarios.md#tc-ret-004), [TC-RET-002](test-scenarios.md#tc-ret-002) |
| FR-RETURN-002 | [TC-RET-001](test-scenarios.md#tc-ret-001), [TC-RET-004](test-scenarios.md#tc-ret-004), [TC-RET-002](test-scenarios.md#tc-ret-002), [TC-RET-003](test-scenarios.md#tc-ret-003) |
| FR-PAYMENT-004 | [TC-CANCEL-002](test-scenarios.md#tc-cancel-002), [TC-RET-001](test-scenarios.md#tc-ret-001), [TC-RET-004](test-scenarios.md#tc-ret-004), [TC-PAY-004](test-scenarios.md#tc-pay-004), [TC-PAY-005](test-scenarios.md#tc-pay-005), [TC-RET-002](test-scenarios.md#tc-ret-002), [TC-RET-003](test-scenarios.md#tc-ret-003) |
| FR-ADMIN-001 | [TC-SHIP-001](test-scenarios.md#tc-ship-001), [TC-SHIP-002](test-scenarios.md#tc-ship-002), [TC-SEC-002](test-scenarios.md#tc-sec-002), [TC-SEC-006](test-scenarios.md#tc-sec-006) |
| FR-SYNC-001 | [TC-CAT-002](test-scenarios.md#tc-cat-002), [TC-SYNC-001](test-scenarios.md#tc-sync-001), [TC-SYNC-002](test-scenarios.md#tc-sync-002), [TC-LOAD-002](test-scenarios.md#tc-load-002) |
| FR-SYNC-002 | [TC-SYNC-003](test-scenarios.md#tc-sync-003), [TC-STOCK-002](test-scenarios.md#tc-stock-002), [TC-REAL-001](test-scenarios.md#tc-real-001), [TC-SYNC-004](test-scenarios.md#tc-sync-004), [TC-LOAD-002](test-scenarios.md#tc-load-002) |
| FR-INTEGRATION-001 | [TC-INT-003](test-scenarios.md#tc-int-003), [TC-INT-004](test-scenarios.md#tc-int-004), [TC-INT-011](test-scenarios.md#tc-int-011), [TC-SEC-004](test-scenarios.md#tc-sec-004) |
| FR-INTEGRATION-002 | [TC-INT-001](test-scenarios.md#tc-int-001), [TC-INT-002](test-scenarios.md#tc-int-002), [TC-INT-005](test-scenarios.md#tc-int-005), [TC-REAL-001](test-scenarios.md#tc-real-001), [TC-INT-006](test-scenarios.md#tc-int-006), [TC-INT-007](test-scenarios.md#tc-int-007), [TC-INT-008](test-scenarios.md#tc-int-008), [TC-SEC-007](test-scenarios.md#tc-sec-007) |
| FR-INTEGRATION-003 | [TC-SYNC-002](test-scenarios.md#tc-sync-002), [TC-SYNC-003](test-scenarios.md#tc-sync-003), [TC-INT-005](test-scenarios.md#tc-int-005), [TC-PAY-002](test-scenarios.md#tc-pay-002), [TC-CANCEL-004](test-scenarios.md#tc-cancel-004), [TC-ORDER-007](test-scenarios.md#tc-order-007), [TC-INT-006](test-scenarios.md#tc-int-006), [TC-INT-008](test-scenarios.md#tc-int-008), [TC-INT-009](test-scenarios.md#tc-int-009), [TC-RET-003](test-scenarios.md#tc-ret-003), [TC-LOAD-002](test-scenarios.md#tc-load-002), [TC-DR-001](test-scenarios.md#tc-dr-001), [TC-OBS-001](test-scenarios.md#tc-obs-001) |
| FR-ADMIN-002 | [TC-STOCK-002](test-scenarios.md#tc-stock-002), [TC-INT-007](test-scenarios.md#tc-int-007), [TC-INT-010](test-scenarios.md#tc-int-010), [TC-SEC-006](test-scenarios.md#tc-sec-006) |
## Нефункциональные требования

| Требование | Сценарии |
|---|---|
| NFR-CAPACITY-001 | [TC-SYNC-001](test-scenarios.md#tc-sync-001), [TC-LOAD-001](test-scenarios.md#tc-load-001) |
| NFR-PERF-001 | [TC-CAT-001](test-scenarios.md#tc-cat-001), [TC-LOAD-001](test-scenarios.md#tc-load-001) |
| NFR-PERF-002 | [TC-ORDER-001](test-scenarios.md#tc-order-001), [TC-LOAD-002](test-scenarios.md#tc-load-002) |
| NFR-PERF-003 | [TC-LOAD-001](test-scenarios.md#tc-load-001) |
| NFR-SCALE-001 | [TC-ORDER-003](test-scenarios.md#tc-order-003), [TC-CANCEL-003](test-scenarios.md#tc-cancel-003), [TC-INT-006](test-scenarios.md#tc-int-006), [TC-INT-009](test-scenarios.md#tc-int-009) |
| NFR-AVAIL-001 | [TC-CAT-001](test-scenarios.md#tc-cat-001), [TC-LOAD-001](test-scenarios.md#tc-load-001) |
| NFR-RESILIENCE-001 | [TC-ORDER-007](test-scenarios.md#tc-order-007) |
| NFR-RESILIENCE-002 | [TC-INT-005](test-scenarios.md#tc-int-005), [TC-INT-006](test-scenarios.md#tc-int-006), [TC-INT-008](test-scenarios.md#tc-int-008), [TC-LOAD-002](test-scenarios.md#tc-load-002) |
| NFR-SYNC-001 | [TC-SYNC-001](test-scenarios.md#tc-sync-001) |
| NFR-SYNC-002 | [TC-SYNC-003](test-scenarios.md#tc-sync-003) |
| NFR-CONS-001 | [TC-ORDER-001](test-scenarios.md#tc-order-001), [TC-ORDER-003](test-scenarios.md#tc-order-003), [TC-ORDER-004](test-scenarios.md#tc-order-004), [TC-PAY-002](test-scenarios.md#tc-pay-002) |
| NFR-CONS-002 | [TC-PAY-001](test-scenarios.md#tc-pay-001) |
| NFR-OBS-001 | [TC-OBS-001](test-scenarios.md#tc-obs-001) |
| NFR-OBS-002 | [TC-OBS-001](test-scenarios.md#tc-obs-001) |
| NFR-DR-001 | [TC-PAY-002](test-scenarios.md#tc-pay-002), [TC-ORDER-007](test-scenarios.md#tc-order-007), [TC-INT-009](test-scenarios.md#tc-int-009) |
| NFR-DR-002 | [TC-DR-001](test-scenarios.md#tc-dr-001) |
| NFR-SEC-001 | [TC-SEC-001](test-scenarios.md#tc-sec-001), [TC-SEC-002](test-scenarios.md#tc-sec-002), [TC-SEC-003](test-scenarios.md#tc-sec-003), [TC-SEC-004](test-scenarios.md#tc-sec-004), [TC-SEC-005](test-scenarios.md#tc-sec-005), [TC-SEC-006](test-scenarios.md#tc-sec-006), [TC-SEC-007](test-scenarios.md#tc-sec-007), [TC-SEC-008](test-scenarios.md#tc-sec-008) |
| NFR-SEC-002 | [TC-SEC-001](test-scenarios.md#tc-sec-001), [TC-SEC-002](test-scenarios.md#tc-sec-002), [TC-SEC-003](test-scenarios.md#tc-sec-003), [TC-SEC-004](test-scenarios.md#tc-sec-004), [TC-SEC-005](test-scenarios.md#tc-sec-005), [TC-SEC-006](test-scenarios.md#tc-sec-006), [TC-SEC-007](test-scenarios.md#tc-sec-007), [TC-SEC-008](test-scenarios.md#tc-sec-008) |
| NFR-MAINT-001 | [TC-LOAD-002](test-scenarios.md#tc-load-002) |
| NFR-TEST-001 | [TC-SYNC-001](test-scenarios.md#tc-sync-001) |
## Сквозные критерии

| Требование | Сценарии |
|---|---|
| AC-ORDER-01 | [TC-ORDER-001](test-scenarios.md#tc-order-001), [TC-INT-001](test-scenarios.md#tc-int-001) |
| AC-ORDER-02 | [TC-STOCK-001](test-scenarios.md#tc-stock-001), [TC-ORDER-002](test-scenarios.md#tc-order-002), [TC-CAT-003](test-scenarios.md#tc-cat-003) |
| AC-ORDER-03 | [TC-ORDER-003](test-scenarios.md#tc-order-003) |
| AC-ORDER-04 | [TC-ORDER-004](test-scenarios.md#tc-order-004), [TC-CART-001](test-scenarios.md#tc-cart-001), [TC-CART-002](test-scenarios.md#tc-cart-002), [TC-ORDER-006](test-scenarios.md#tc-order-006) |
| AC-ORDER-05 | [TC-ORDER-005](test-scenarios.md#tc-order-005), [TC-ORDER-008](test-scenarios.md#tc-order-008) |
| AC-PAY-01 | [TC-PAY-001](test-scenarios.md#tc-pay-001) |
| AC-PAY-02 | [TC-PAY-002](test-scenarios.md#tc-pay-002) |
| AC-PAY-03 | [TC-PAY-003](test-scenarios.md#tc-pay-003) |
| AC-SHIP-01 | [TC-SHIP-002](test-scenarios.md#tc-ship-002) |
| AC-SHIP-02 | [TC-SHIP-001](test-scenarios.md#tc-ship-001) |
| AC-CANCEL-01 | [TC-CANCEL-004](test-scenarios.md#tc-cancel-004) |
| AC-CANCEL-02 | [TC-CANCEL-001](test-scenarios.md#tc-cancel-001) |
| AC-CANCEL-03 | [TC-CANCEL-002](test-scenarios.md#tc-cancel-002), [TC-PAY-004](test-scenarios.md#tc-pay-004) |
| AC-CANCEL-04 | [TC-CANCEL-003](test-scenarios.md#tc-cancel-003) |
| AC-RETURN-01 | [TC-RET-004](test-scenarios.md#tc-ret-004) |
| AC-RETURN-02 | [TC-RET-001](test-scenarios.md#tc-ret-001), [TC-PAY-005](test-scenarios.md#tc-pay-005), [TC-RET-002](test-scenarios.md#tc-ret-002), [TC-RET-003](test-scenarios.md#tc-ret-003) |
| AC-SYNC-01 | [TC-CAT-001](test-scenarios.md#tc-cat-001), [TC-SYNC-001](test-scenarios.md#tc-sync-001), [TC-SYNC-002](test-scenarios.md#tc-sync-002), [TC-CAT-004](test-scenarios.md#tc-cat-004), [TC-LOAD-001](test-scenarios.md#tc-load-001) |
| AC-SYNC-02 | [TC-CAT-002](test-scenarios.md#tc-cat-002) |
| AC-SYNC-03 | [TC-STOCK-002](test-scenarios.md#tc-stock-002), [TC-SYNC-004](test-scenarios.md#tc-sync-004) |
| AC-SYNC-04 | [TC-SYNC-003](test-scenarios.md#tc-sync-003), [TC-ORDER-007](test-scenarios.md#tc-order-007), [TC-LOAD-002](test-scenarios.md#tc-load-002) |
| AC-INT-01 | [TC-INT-002](test-scenarios.md#tc-int-002), [TC-REAL-001](test-scenarios.md#tc-real-001), [TC-INT-008](test-scenarios.md#tc-int-008), [TC-INT-009](test-scenarios.md#tc-int-009), [TC-DR-001](test-scenarios.md#tc-dr-001) |
| AC-INT-02 | [TC-INT-003](test-scenarios.md#tc-int-003), [TC-INT-011](test-scenarios.md#tc-int-011) |
| AC-INT-03 | [TC-INT-004](test-scenarios.md#tc-int-004), [TC-INT-010](test-scenarios.md#tc-int-010) |
| AC-INT-04 | [TC-INT-005](test-scenarios.md#tc-int-005), [TC-INT-006](test-scenarios.md#tc-int-006), [TC-OBS-001](test-scenarios.md#tc-obs-001) |
| AC-SEC-01 | [TC-SEC-001](test-scenarios.md#tc-sec-001) |
| AC-SEC-02 | [TC-SEC-002](test-scenarios.md#tc-sec-002) |
| AC-SEC-03 | [TC-SEC-003](test-scenarios.md#tc-sec-003) |
| AC-SEC-04 | [TC-SEC-004](test-scenarios.md#tc-sec-004) |
| AC-SEC-05 | [TC-SEC-005](test-scenarios.md#tc-sec-005) |
| AC-SEC-06 | [TC-SEC-006](test-scenarios.md#tc-sec-006) |
| AC-SEC-07 | [TC-INT-007](test-scenarios.md#tc-int-007), [TC-SEC-007](test-scenarios.md#tc-sec-007) |
| AC-SEC-08 | [TC-SEC-008](test-scenarios.md#tc-sec-008) |
