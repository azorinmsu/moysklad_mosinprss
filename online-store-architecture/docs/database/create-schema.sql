BEGIN;
CREATE SCHEMA shop;
SET LOCAL search_path = shop, pg_catalog;

CREATE TYPE order_status AS ENUM ('PENDING_RESERVATION', 'RESERVED', 'PICKING', 'PARTIALLY_SHIPPED', 'SHIPPED', 'COMPLETED', 'CANCELLING', 'CANCELLED', 'PARTIALLY_CANCELLED', 'FAILED');
CREATE TYPE payment_status AS ENUM ('UNPAID', 'PAYMENT_PENDING', 'PAYMENT_UNKNOWN', 'PAID', 'REFUND_PENDING', 'REFUND_UNKNOWN', 'PARTIALLY_REFUNDED', 'REFUNDED');
CREATE TYPE reservation_status AS ENUM ('PENDING', 'ACTIVE', 'RELEASING', 'RELEASED', 'CONSUMED', 'NEEDS_REVIEW');
CREATE TYPE shipment_status AS ENUM ('PREPARING', 'PENDING_CONFIRMATION', 'UNKNOWN', 'CONFIRMED', 'HANDED_OVER', 'REJECTED', 'NEEDS_REVIEW');
CREATE TYPE return_status AS ENUM ('REQUESTED', 'APPROVED', 'RECEIVING', 'STOCK_CONFIRMED', 'REFUNDING', 'COMPLETED', 'REJECTED', 'NEEDS_REVIEW');
CREATE TYPE operation_state AS ENUM ('NEW', 'IN_PROGRESS', 'UNKNOWN', 'CONFIRMED', 'REJECTED', 'NEEDS_REVIEW');
CREATE TYPE user_role AS ENUM ('CUSTOMER', 'ADMIN');
CREATE TYPE product_kind AS ENUM ('PRODUCT', 'VARIANT');
CREATE TYPE provider_kind AS ENUM ('LOCAL', 'MOYSKLAD', 'PAYMENT');
CREATE TYPE stock_quality AS ENUM ('FRESH', 'STALE', 'RECALCULATING', 'UNKNOWN');

CREATE TABLE users (
  id uuid DEFAULT gen_random_uuid() NOT NULL PRIMARY KEY,
  email varchar(254) UNIQUE,
  password_hash text,
  name varchar(200),
  phone varchar(32),
  role user_role DEFAULT 'CUSTOMER' NOT NULL,
  moysklad_counterparty_id uuid UNIQUE,
  cart_version bigint DEFAULT 0 NOT NULL,
  auth_data jsonb DEFAULT '{}'::jsonb NOT NULL,
  disabled_at timestamptz,
  created_at timestamptz DEFAULT now() NOT NULL,
  CONSTRAINT ck_users_1 CHECK (email IS NULL OR (email = lower(btrim(email)) AND length(email) > 0)),
  CONSTRAINT ck_users_2 CHECK (jsonb_typeof(auth_data) = 'object'),
  CONSTRAINT ck_users_3 CHECK (cart_version >= 0)
);
COMMENT ON TABLE users IS 'Пользователь и профиль. Сессии сохраняются внутри auth_data: только хеши случайных токенов, сроки, scope и reauthenticatedAt; сырых токенов нет.';

CREATE TABLE categories (
  id uuid DEFAULT gen_random_uuid() NOT NULL PRIMARY KEY,
  moysklad_id uuid NOT NULL UNIQUE,
  parent_id uuid,
  name varchar(255) NOT NULL,
  archived boolean DEFAULT false NOT NULL,
  CONSTRAINT ck_categories_1 CHECK (parent_id IS NULL OR parent_id <> id)
);
COMMENT ON TABLE categories IS 'Локальная проекция productfolder. Архивирование не удаляет ссылки из истории.';

CREATE TABLE products (
  id uuid DEFAULT gen_random_uuid() NOT NULL PRIMARY KEY,
  moysklad_id uuid NOT NULL,
  kind product_kind NOT NULL,
  parent_product_id uuid,
  category_id uuid,
  name varchar(255) NOT NULL,
  article varchar(255),
  description text,
  characteristics jsonb DEFAULT '{}'::jsonb NOT NULL,
  images jsonb DEFAULT '[]'::jsonb NOT NULL,
  unit_code varchar(32) NOT NULL,
  allows_fractional boolean DEFAULT false NOT NULL,
  sellable boolean DEFAULT true NOT NULL,
  archived boolean DEFAULT false NOT NULL,
  unit_price numeric(19,6),
  tax_data jsonb DEFAULT '{}'::jsonb NOT NULL,
  price_observed_at timestamptz,
  observed_at timestamptz,
  external_deleted_at timestamptz,
  UNIQUE (kind, moysklad_id),
  CONSTRAINT ck_products_1 CHECK ((kind = 'PRODUCT' AND parent_product_id IS NULL) OR (kind = 'VARIANT' AND parent_product_id IS NOT NULL)),
  CONSTRAINT ck_products_2 CHECK (parent_product_id IS NULL OR parent_product_id <> id),
  CONSTRAINT ck_products_3 CHECK (unit_price >= 0 AND unit_price <> 'NaN'::numeric),
  CONSTRAINT ck_products_4 CHECK (jsonb_typeof(images) = 'array'),
  CONSTRAINT ck_products_5 CHECK (jsonb_typeof(characteristics) = 'object')
);
COMMENT ON TABLE products IS 'PRODUCT и VARIANT в одной таблице; родитель с вариантами не продаётся. Один настроенный тип цены, RUB. images содержит ключи локальных копий.';

CREATE TABLE warehouses (
  id uuid DEFAULT gen_random_uuid() NOT NULL PRIMARY KEY,
  moysklad_id uuid NOT NULL UNIQUE,
  name varchar(255) NOT NULL,
  priority integer NOT NULL,
  archived boolean DEFAULT false NOT NULL
);
COMMENT ON TABLE warehouses IS 'Пять складов; весь заказ получает один склад, выбранный по priority и внешнему UUID.';

CREATE TABLE stock (
  product_id uuid NOT NULL,
  warehouse_id uuid NOT NULL,
  stock_quantity numeric(18,6),
  reserve_quantity numeric(18,6),
  in_transit_quantity numeric(18,6),
  free_stock numeric(18,6),
  quality stock_quality DEFAULT 'UNKNOWN' NOT NULL,
  observed_at timestamptz,
  gate_operation_id uuid,
  PRIMARY KEY (product_id, warehouse_id),
  CONSTRAINT ck_stock_1 CHECK (stock_quantity <> 'NaN'::numeric),
  CONSTRAINT ck_stock_2 CHECK (reserve_quantity <> 'NaN'::numeric),
  CONSTRAINT ck_stock_3 CHECK (in_transit_quantity <> 'NaN'::numeric),
  CONSTRAINT ck_stock_4 CHECK (free_stock <> 'NaN'::numeric)
);
COMMENT ON TABLE stock IS 'Проекция отчёта, не второй складской учёт. NULL означает неизвестность. gate_operation_id — долговечный владелец незавершённого обмена без числовой брони.';

CREATE TABLE cart_items (
  user_id uuid NOT NULL,
  product_id uuid NOT NULL,
  quantity numeric(18,6) NOT NULL,
  shown_unit_price numeric(19,6),
  updated_at timestamptz DEFAULT now() NOT NULL,
  PRIMARY KEY (user_id, product_id),
  CONSTRAINT ck_cart_items_1 CHECK (quantity > 0 AND quantity <> 'NaN'::numeric),
  CONSTRAINT ck_cart_items_2 CHECK (shown_unit_price >= 0 AND shown_unit_price <> 'NaN'::numeric)
);
COMMENT ON TABLE cart_items IS 'Корзина представлена строками. Повтор добавления увеличивает количество, но повтор одного Idempotency-Key не увеличивает его снова.';

CREATE TABLE orders (
  id uuid DEFAULT gen_random_uuid() NOT NULL PRIMARY KEY,
  number bigint GENERATED BY DEFAULT AS IDENTITY NOT NULL UNIQUE,
  user_id uuid NOT NULL,
  warehouse_id uuid NOT NULL,
  moysklad_order_id uuid UNIQUE,
  counterparty_id_snapshot uuid,
  status order_status DEFAULT 'PENDING_RESERVATION' NOT NULL,
  payment_status payment_status DEFAULT 'UNPAID' NOT NULL,
  reservation_status reservation_status DEFAULT 'PENDING' NOT NULL,
  total numeric(19,2) NOT NULL,
  customer_snapshot jsonb NOT NULL,
  payment_due_at timestamptz,
  commands_blocked boolean DEFAULT false NOT NULL,
  legal_hold boolean DEFAULT false NOT NULL,
  version bigint DEFAULT 0 NOT NULL,
  created_at timestamptz DEFAULT now() NOT NULL,
  updated_at timestamptz DEFAULT now() NOT NULL,
  CONSTRAINT ck_orders_1 CHECK (total >= 0 AND total <> 'NaN'::numeric),
  CONSTRAINT ck_orders_2 CHECK (version >= 0),
  CONSTRAINT ck_orders_3 CHECK (jsonb_typeof(customer_snapshot) = 'object')
);
COMMENT ON TABLE orders IS 'Независимые состояния исполнения, денег и резерва. Возврат не стирает исходную передачу. customer_snapshot хранит условия принятой покупки.';

CREATE TABLE order_items (
  id uuid DEFAULT gen_random_uuid() NOT NULL PRIMARY KEY,
  order_id uuid NOT NULL,
  product_id uuid NOT NULL,
  name_snapshot varchar(255) NOT NULL,
  characteristics_snapshot jsonb DEFAULT '{}'::jsonb NOT NULL,
  unit_snapshot varchar(32) NOT NULL,
  tax_snapshot jsonb DEFAULT '{}'::jsonb NOT NULL,
  unit_price numeric(19,6) NOT NULL,
  quantity numeric(18,6) NOT NULL,
  line_total numeric(19,2) NOT NULL,
  reserved_quantity numeric(18,6) DEFAULT 0 NOT NULL,
  cancelled_quantity numeric(18,6) DEFAULT 0 NOT NULL,
  shipped_quantity numeric(18,6) DEFAULT 0 NOT NULL,
  handed_over_quantity numeric(18,6) DEFAULT 0 NOT NULL,
  returned_quantity numeric(18,6) DEFAULT 0 NOT NULL,
  UNIQUE (id, order_id),
  CONSTRAINT ck_order_items_1 CHECK (quantity > 0 AND quantity <> 'NaN'::numeric),
  CONSTRAINT ck_order_items_2 CHECK (unit_price >= 0 AND unit_price <> 'NaN'::numeric),
  CONSTRAINT ck_order_items_3 CHECK (line_total >= 0 AND line_total <> 'NaN'::numeric),
  CONSTRAINT ck_order_items_4 CHECK (line_total = round(quantity * unit_price, 2)),
  CONSTRAINT ck_order_items_5 CHECK (reserved_quantity >= 0 AND reserved_quantity <> 'NaN'::numeric),
  CONSTRAINT ck_order_items_6 CHECK (cancelled_quantity >= 0 AND cancelled_quantity <> 'NaN'::numeric),
  CONSTRAINT ck_order_items_7 CHECK (shipped_quantity >= 0 AND shipped_quantity <> 'NaN'::numeric),
  CONSTRAINT ck_order_items_8 CHECK (handed_over_quantity >= 0 AND handed_over_quantity <> 'NaN'::numeric),
  CONSTRAINT ck_order_items_9 CHECK (returned_quantity >= 0 AND returned_quantity <> 'NaN'::numeric),
  CONSTRAINT ck_order_items_10 CHECK (cancelled_quantity + shipped_quantity <= quantity),
  CONSTRAINT ck_order_items_11 CHECK (handed_over_quantity <= shipped_quantity),
  CONSTRAINT ck_order_items_12 CHECK (returned_quantity <= handed_over_quantity)
);
COMMENT ON TABLE order_items IS 'Неизменяемые снимки. line_total = round(quantity * unit_price, 2). Счётчики — подтверждённые факты учёта и передачи, а не локальные физические движения.';

CREATE TABLE order_history (
  id uuid DEFAULT gen_random_uuid() NOT NULL PRIMARY KEY,
  order_id uuid NOT NULL,
  actor_user_id uuid,
  operation_id uuid,
  event_type varchar(64) NOT NULL,
  order_version bigint NOT NULL,
  details jsonb DEFAULT '{}'::jsonb NOT NULL,
  created_at timestamptz DEFAULT now() NOT NULL,
  UNIQUE (order_id, order_version),
  CONSTRAINT ck_order_history_1 CHECK (order_version >= 0)
);
COMMENT ON TABLE order_history IS 'Append-only история состояний и административных решений. Одной версии заказа соответствует одна запись.';

CREATE TABLE payments (
  id uuid DEFAULT gen_random_uuid() NOT NULL PRIMARY KEY,
  order_id uuid NOT NULL,
  operation_id uuid NOT NULL UNIQUE,
  provider_payment_id varchar(200) UNIQUE,
  amount numeric(19,2) NOT NULL,
  confirmed_at timestamptz,
  rejected_at timestamptz,
  moysklad_paymentin_id uuid UNIQUE,
  paymentin_operation_id uuid UNIQUE,
  created_at timestamptz DEFAULT now() NOT NULL,
  UNIQUE (id, order_id),
  CONSTRAINT ck_payments_1 CHECK (amount > 0 AND amount <> 'NaN'::numeric),
  CONSTRAINT ck_payments_2 CHECK (confirmed_at IS NULL OR rejected_at IS NULL)
);
COMMENT ON TABLE payments IS 'Одна попытка полной оплаты; деньги и paymentin подтверждаются отдельно. Активную/успешную попытку ограничивают частичные UNIQUE-индексы SQL.';

CREATE TABLE shipments (
  id uuid DEFAULT gen_random_uuid() NOT NULL PRIMARY KEY,
  order_id uuid NOT NULL,
  operation_id uuid NOT NULL UNIQUE,
  moysklad_demand_id uuid UNIQUE,
  status shipment_status DEFAULT 'PREPARING' NOT NULL,
  confirmed_at timestamptz,
  handed_over_at timestamptz,
  created_at timestamptz DEFAULT now() NOT NULL,
  UNIQUE (id, order_id),
  CONSTRAINT ck_shipments_1 CHECK (handed_over_at IS NULL OR confirmed_at IS NOT NULL),
  CONSTRAINT ck_shipments_2 CHECK (status <> 'HANDED_OVER' OR handed_over_at IS NOT NULL)
);
COMMENT ON TABLE shipments IS 'Одна частичная или полная отгрузка с исходного склада заказа; demand и HANDED_OVER — отдельные факты.';

CREATE TABLE shipment_items (
  id uuid DEFAULT gen_random_uuid() NOT NULL PRIMARY KEY,
  shipment_id uuid NOT NULL,
  order_id uuid NOT NULL,
  order_item_id uuid NOT NULL,
  quantity numeric(18,6) NOT NULL,
  UNIQUE (shipment_id, order_item_id),
  UNIQUE (id, shipment_id, order_id),
  CONSTRAINT ck_shipment_items_1 CHECK (quantity > 0 AND quantity <> 'NaN'::numeric)
);
COMMENT ON TABLE shipment_items IS 'order_id позволяет составными FK проверить принадлежность строк одному заказу.';

CREATE TABLE return_requests (
  id uuid DEFAULT gen_random_uuid() NOT NULL PRIMARY KEY,
  shipment_id uuid NOT NULL,
  order_id uuid NOT NULL,
  requested_by uuid NOT NULL,
  operation_id uuid UNIQUE,
  moysklad_salesreturn_id uuid UNIQUE,
  status return_status DEFAULT 'REQUESTED' NOT NULL,
  reason text,
  created_at timestamptz DEFAULT now() NOT NULL,
  completed_at timestamptz,
  UNIQUE (id, shipment_id, order_id),
  CONSTRAINT ck_return_requests_1 CHECK (status <> 'COMPLETED' OR completed_at IS NOT NULL)
);
COMMENT ON TABLE return_requests IS 'Одна заявка по одной исходной переданной shipment/demand. Завершение требует товара, денег и учётного отражения.';

CREATE TABLE return_items (
  id uuid DEFAULT gen_random_uuid() NOT NULL PRIMARY KEY,
  return_request_id uuid NOT NULL,
  shipment_id uuid NOT NULL,
  order_id uuid NOT NULL,
  shipment_item_id uuid NOT NULL,
  requested_quantity numeric(18,6) NOT NULL,
  approved_quantity numeric(18,6) DEFAULT 0 NOT NULL,
  received_quantity numeric(18,6) DEFAULT 0 NOT NULL,
  compensation numeric(19,2) DEFAULT 0 NOT NULL,
  UNIQUE (return_request_id, shipment_item_id),
  CONSTRAINT ck_return_items_1 CHECK (requested_quantity > 0 AND requested_quantity <> 'NaN'::numeric),
  CONSTRAINT ck_return_items_2 CHECK (approved_quantity >= 0 AND approved_quantity <> 'NaN'::numeric),
  CONSTRAINT ck_return_items_3 CHECK (received_quantity >= 0 AND received_quantity <> 'NaN'::numeric),
  CONSTRAINT ck_return_items_4 CHECK (compensation >= 0 AND compensation <> 'NaN'::numeric),
  CONSTRAINT ck_return_items_5 CHECK (approved_quantity <= requested_quantity),
  CONSTRAINT ck_return_items_6 CHECK (received_quantity <= approved_quantity)
);
COMMENT ON TABLE return_items IS 'Привязка к конкретной строке исходной отгрузки; одобренные незавершённые количества входят в лимит.';

CREATE TABLE refunds (
  id uuid DEFAULT gen_random_uuid() NOT NULL PRIMARY KEY,
  payment_id uuid NOT NULL,
  order_id uuid NOT NULL,
  operation_id uuid NOT NULL UNIQUE,
  return_request_id uuid,
  cancellation_operation_id uuid,
  provider_refund_id varchar(200) UNIQUE,
  amount numeric(19,2) NOT NULL,
  allocations jsonb NOT NULL,
  confirmed_at timestamptz,
  moysklad_paymentout_id uuid UNIQUE,
  paymentout_operation_id uuid UNIQUE,
  created_at timestamptz DEFAULT now() NOT NULL,
  CONSTRAINT ck_refunds_1 CHECK (amount > 0 AND amount <> 'NaN'::numeric),
  CONSTRAINT ck_refunds_2 CHECK ((return_request_id IS NOT NULL AND cancellation_operation_id IS NULL) OR (return_request_id IS NULL AND cancellation_operation_id IS NOT NULL)),
  CONSTRAINT ck_refunds_3 CHECK (jsonb_typeof(allocations) = 'array' AND jsonb_array_length(allocations) > 0)
);
COMMENT ON TABLE refunds IS 'Денежное обязательство на исходную оплату. allocations = массив orderItemId, quantity, amount в рублях. Отказ/UNKNOWN не освобождает долг.';

CREATE TABLE integration_operations (
  id uuid DEFAULT gen_random_uuid() NOT NULL PRIMARY KEY,
  parent_operation_id uuid,
  order_id uuid,
  actor_user_id uuid,
  provider provider_kind NOT NULL,
  kind varchar(64) NOT NULL,
  state operation_state DEFAULT 'NEW' NOT NULL,
  idempotency_scope varchar(200) NOT NULL,
  idempotency_key varchar(200),
  request_hash varchar(64) NOT NULL,
  sync_id uuid UNIQUE,
  external_id varchar(200),
  payload jsonb,
  result jsonb,
  error_message text,
  attempts integer DEFAULT 0 NOT NULL,
  next_attempt_at timestamptz,
  lease_owner uuid,
  lease_until timestamptz,
  fencing_token bigint DEFAULT 0 NOT NULL,
  version bigint DEFAULT 0 NOT NULL,
  created_at timestamptz DEFAULT now() NOT NULL,
  updated_at timestamptz DEFAULT now() NOT NULL,
  UNIQUE (idempotency_scope, kind, idempotency_key),
  CONSTRAINT ck_integration_operations_1 CHECK (attempts >= 0 AND fencing_token >= 0 AND version >= 0),
  CONSTRAINT ck_integration_operations_2 CHECK (parent_operation_id IS NULL OR parent_operation_id <> id),
  CONSTRAINT ck_integration_operations_3 CHECK (request_hash ~ '^[0-9a-f]{64}$'),
  CONSTRAINT ck_integration_operations_4 CHECK (length(idempotency_scope) > 0),
  CONSTRAINT ck_integration_operations_5 CHECK (idempotency_key IS NULL OR length(idempotency_key) > 0)
);
COMMENT ON TABLE integration_operations IS 'Команда, дедупликация, outbox и административное решение. Компенсация — дочерняя операция. payload/result без credentials. SYSTEM/анонимные команды имеют отдельный idempotency_scope.';

CREATE TABLE webhook_messages (
  id uuid DEFAULT gen_random_uuid() NOT NULL PRIMARY KEY,
  provider provider_kind NOT NULL,
  request_id varchar(200) NOT NULL,
  payload_hash varchar(64) NOT NULL,
  payload jsonb,
  event_results jsonb DEFAULT '{}'::jsonb NOT NULL,
  state operation_state DEFAULT 'NEW' NOT NULL,
  attempts integer DEFAULT 0 NOT NULL,
  next_attempt_at timestamptz,
  lease_owner uuid,
  lease_until timestamptz,
  fencing_token bigint DEFAULT 0 NOT NULL,
  received_at timestamptz DEFAULT now() NOT NULL,
  processed_at timestamptz,
  UNIQUE (provider, request_id),
  CONSTRAINT ck_webhook_messages_1 CHECK (attempts >= 0 AND fencing_token >= 0),
  CONSTRAINT ck_webhook_messages_2 CHECK (payload_hash ~ '^[0-9a-f]{64}$'),
  CONSTRAINT ck_webhook_messages_3 CHECK (jsonb_typeof(event_results) = 'object'),
  CONSTRAINT ck_webhook_messages_4 CHECK (provider <> 'LOCAL')
);
COMMENT ON TABLE webhook_messages IS 'Вся пачка до 204; event_results хранит результат каждого события, payload_hash и request_id остаются после очистки raw.';

CREATE TABLE synchronization_state (
  stream_key varchar(100) NOT NULL PRIMARY KEY,
  cursor jsonb,
  generation bigint DEFAULT 0 NOT NULL,
  last_increment_success_at timestamptz,
  last_full_success_at timestamptz,
  lease_owner uuid,
  lease_until timestamptz,
  last_error text,
  CONSTRAINT ck_synchronization_state_1 CHECK (generation >= 0)
);
COMMENT ON TABLE synchronization_state IS 'Курсор/поколение потока каталога или остатков. Ошибка страницы не продвигает курсор.';

ALTER TABLE categories ADD CONSTRAINT fk_categories_1 FOREIGN KEY (parent_id) REFERENCES categories (id) ON DELETE RESTRICT;
ALTER TABLE products ADD CONSTRAINT fk_products_2 FOREIGN KEY (parent_product_id) REFERENCES products (id) ON DELETE RESTRICT;
ALTER TABLE products ADD CONSTRAINT fk_products_3 FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT;
ALTER TABLE stock ADD CONSTRAINT fk_stock_4 FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE RESTRICT;
ALTER TABLE stock ADD CONSTRAINT fk_stock_5 FOREIGN KEY (warehouse_id) REFERENCES warehouses (id) ON DELETE RESTRICT;
ALTER TABLE stock ADD CONSTRAINT fk_stock_6 FOREIGN KEY (gate_operation_id) REFERENCES integration_operations (id) ON DELETE RESTRICT;
ALTER TABLE cart_items ADD CONSTRAINT fk_cart_items_7 FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE;
ALTER TABLE cart_items ADD CONSTRAINT fk_cart_items_8 FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE RESTRICT;
ALTER TABLE orders ADD CONSTRAINT fk_orders_9 FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT;
ALTER TABLE orders ADD CONSTRAINT fk_orders_10 FOREIGN KEY (warehouse_id) REFERENCES warehouses (id) ON DELETE RESTRICT;
ALTER TABLE order_items ADD CONSTRAINT fk_order_items_11 FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE RESTRICT;
ALTER TABLE order_items ADD CONSTRAINT fk_order_items_12 FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE RESTRICT;
ALTER TABLE order_history ADD CONSTRAINT fk_order_history_13 FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE RESTRICT;
ALTER TABLE order_history ADD CONSTRAINT fk_order_history_14 FOREIGN KEY (actor_user_id) REFERENCES users (id) ON DELETE RESTRICT;
ALTER TABLE order_history ADD CONSTRAINT fk_order_history_15 FOREIGN KEY (operation_id) REFERENCES integration_operations (id) ON DELETE RESTRICT;
ALTER TABLE payments ADD CONSTRAINT fk_payments_16 FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE RESTRICT;
ALTER TABLE payments ADD CONSTRAINT fk_payments_17 FOREIGN KEY (operation_id) REFERENCES integration_operations (id) ON DELETE RESTRICT;
ALTER TABLE payments ADD CONSTRAINT fk_payments_18 FOREIGN KEY (paymentin_operation_id) REFERENCES integration_operations (id) ON DELETE RESTRICT;
ALTER TABLE shipments ADD CONSTRAINT fk_shipments_19 FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE RESTRICT;
ALTER TABLE shipments ADD CONSTRAINT fk_shipments_20 FOREIGN KEY (operation_id) REFERENCES integration_operations (id) ON DELETE RESTRICT;
ALTER TABLE shipment_items ADD CONSTRAINT fk_shipment_items_21 FOREIGN KEY (shipment_id, order_id) REFERENCES shipments (id, order_id) ON DELETE RESTRICT;
ALTER TABLE shipment_items ADD CONSTRAINT fk_shipment_items_22 FOREIGN KEY (order_item_id, order_id) REFERENCES order_items (id, order_id) ON DELETE RESTRICT;
ALTER TABLE return_requests ADD CONSTRAINT fk_return_requests_23 FOREIGN KEY (shipment_id, order_id) REFERENCES shipments (id, order_id) ON DELETE RESTRICT;
ALTER TABLE return_requests ADD CONSTRAINT fk_return_requests_24 FOREIGN KEY (requested_by) REFERENCES users (id) ON DELETE RESTRICT;
ALTER TABLE return_requests ADD CONSTRAINT fk_return_requests_25 FOREIGN KEY (operation_id) REFERENCES integration_operations (id) ON DELETE RESTRICT;
ALTER TABLE return_items ADD CONSTRAINT fk_return_items_26 FOREIGN KEY (return_request_id, shipment_id, order_id) REFERENCES return_requests (id, shipment_id, order_id) ON DELETE RESTRICT;
ALTER TABLE return_items ADD CONSTRAINT fk_return_items_27 FOREIGN KEY (shipment_item_id, shipment_id, order_id) REFERENCES shipment_items (id, shipment_id, order_id) ON DELETE RESTRICT;
ALTER TABLE refunds ADD CONSTRAINT fk_refunds_28 FOREIGN KEY (payment_id, order_id) REFERENCES payments (id, order_id) ON DELETE RESTRICT;
ALTER TABLE refunds ADD CONSTRAINT fk_refunds_29 FOREIGN KEY (return_request_id) REFERENCES return_requests (id) ON DELETE RESTRICT;
ALTER TABLE refunds ADD CONSTRAINT fk_refunds_30 FOREIGN KEY (cancellation_operation_id) REFERENCES integration_operations (id) ON DELETE RESTRICT;
ALTER TABLE refunds ADD CONSTRAINT fk_refunds_31 FOREIGN KEY (operation_id) REFERENCES integration_operations (id) ON DELETE RESTRICT;
ALTER TABLE refunds ADD CONSTRAINT fk_refunds_32 FOREIGN KEY (paymentout_operation_id) REFERENCES integration_operations (id) ON DELETE RESTRICT;
ALTER TABLE integration_operations ADD CONSTRAINT fk_integration_operations_33 FOREIGN KEY (parent_operation_id) REFERENCES integration_operations (id) ON DELETE RESTRICT;
ALTER TABLE integration_operations ADD CONSTRAINT fk_integration_operations_34 FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE RESTRICT;
ALTER TABLE integration_operations ADD CONSTRAINT fk_integration_operations_35 FOREIGN KEY (actor_user_id) REFERENCES users (id) ON DELETE RESTRICT;
CREATE INDEX ix_categories_1 ON categories (parent_id);
CREATE INDEX ix_products_2 ON products (category_id, archived, name);
CREATE INDEX ix_products_3 ON products (parent_product_id);
CREATE INDEX ix_products_4 ON products (article);
CREATE INDEX ix_stock_2 ON stock (gate_operation_id);
CREATE INDEX ix_orders_1 ON orders (user_id, created_at);
CREATE INDEX ix_orders_2 ON orders (status, updated_at);
CREATE INDEX ix_order_items_1 ON order_items (order_id);
CREATE INDEX ix_payments_1 ON payments (order_id);
CREATE UNIQUE INDEX uq_payments_active ON payments (order_id) WHERE confirmed_at IS NULL AND rejected_at IS NULL;
CREATE UNIQUE INDEX uq_payments_confirmed ON payments (order_id) WHERE confirmed_at IS NOT NULL;
CREATE INDEX ix_shipments_1 ON shipments (order_id);
CREATE INDEX ix_return_requests_1 ON return_requests (shipment_id);
CREATE INDEX ix_refunds_1 ON refunds (payment_id);
CREATE INDEX ix_integration_operations_2 ON integration_operations (state, next_attempt_at);
CREATE INDEX ix_integration_operations_3 ON integration_operations (order_id);
CREATE INDEX ix_integration_operations_4 ON integration_operations (parent_operation_id);
CREATE INDEX ix_webhook_messages_2 ON webhook_messages (state, next_attempt_at);
CREATE INDEX ix_products_search ON products USING gin (to_tsvector('simple', name || ' ' || coalesce(article, '') || ' ' || coalesce(description, '')));

CREATE FUNCTION touch_updated_at() RETURNS trigger LANGUAGE plpgsql SET search_path = shop, pg_catalog AS $$
BEGIN NEW.updated_at := clock_timestamp(); RETURN NEW; END $$;
CREATE TRIGGER touch_orders BEFORE UPDATE ON orders FOR EACH ROW EXECUTE FUNCTION touch_updated_at();
CREATE TRIGGER touch_operations BEFORE UPDATE ON integration_operations FOR EACH ROW EXECUTE FUNCTION touch_updated_at();

CREATE FUNCTION protect_order_snapshot() RETURNS trigger LANGUAGE plpgsql SET search_path = shop, pg_catalog AS $$
BEGIN
  IF ROW(NEW.order_id, NEW.product_id, NEW.name_snapshot, NEW.characteristics_snapshot,
         NEW.unit_snapshot, NEW.tax_snapshot, NEW.unit_price, NEW.quantity, NEW.line_total)
     IS DISTINCT FROM
     ROW(OLD.order_id, OLD.product_id, OLD.name_snapshot, OLD.characteristics_snapshot,
         OLD.unit_snapshot, OLD.tax_snapshot, OLD.unit_price, OLD.quantity, OLD.line_total) THEN
    RAISE EXCEPTION 'Accepted order item snapshot is immutable' USING ERRCODE = '23514';
  END IF;
  RETURN NEW;
END $$;
CREATE TRIGGER protect_order_item BEFORE UPDATE ON order_items FOR EACH ROW EXECUTE FUNCTION protect_order_snapshot();

CREATE FUNCTION protect_operation_identity() RETURNS trigger LANGUAGE plpgsql SET search_path = shop, pg_catalog AS $$
BEGIN
  IF ROW(NEW.parent_operation_id, NEW.provider, NEW.kind, NEW.actor_user_id,
         NEW.idempotency_scope, NEW.idempotency_key, NEW.request_hash, NEW.sync_id)
     IS DISTINCT FROM ROW(OLD.parent_operation_id, OLD.provider, OLD.kind, OLD.actor_user_id,
         OLD.idempotency_scope, OLD.idempotency_key, OLD.request_hash, OLD.sync_id)
     OR (NEW.payload IS DISTINCT FROM OLD.payload AND NOT
         (NEW.payload IS NULL AND OLD.state IN ('CONFIRMED','REJECTED')
          AND OLD.updated_at < now() - interval '30 days')) THEN
    RAISE EXCEPTION 'Operation identity/body is immutable; restore the original operation' USING ERRCODE = '23514';
  END IF;
  RETURN NEW;
END $$;
CREATE TRIGGER protect_operation BEFORE UPDATE ON integration_operations FOR EACH ROW EXECUTE FUNCTION protect_operation_identity();

CREATE FUNCTION protect_history() RETURNS trigger LANGUAGE plpgsql SET search_path = shop, pg_catalog AS $$
BEGIN RAISE EXCEPTION 'Order history is append-only' USING ERRCODE = '23514'; END $$;
CREATE TRIGGER protect_history BEFORE UPDATE OR DELETE ON order_history FOR EACH ROW EXECUTE FUNCTION protect_history();

CREATE FUNCTION check_product_parent() RETURNS trigger LANGUAGE plpgsql SET search_path = shop, pg_catalog AS $$
DECLARE parent products%ROWTYPE;
BEGIN
  IF NEW.kind = 'VARIANT' THEN
    SELECT * INTO parent FROM products WHERE id = NEW.parent_product_id FOR UPDATE;
    IF parent.kind <> 'PRODUCT' OR parent.sellable THEN
      RAISE EXCEPTION 'Variant requires a non-sellable PRODUCT parent' USING ERRCODE = '23514';
    END IF;
  ELSIF NEW.sellable AND EXISTS (SELECT 1 FROM products WHERE parent_product_id = NEW.id) THEN
    RAISE EXCEPTION 'Product with variants cannot be sold as a standalone item' USING ERRCODE = '23514';
  END IF;
  RETURN NULL;
END $$;
CREATE CONSTRAINT TRIGGER product_parent_guard AFTER INSERT OR UPDATE ON products
  DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION check_product_parent();

CREATE FUNCTION check_order_integrity() RETURNS trigger LANGUAGE plpgsql SET search_path = shop, pg_catalog AS $$
DECLARE
  target_order uuid;
  ord orders%ROWTYPE;
  ln order_items%ROWTYPE;
  rf refunds%ROWTYPE;
  alloc jsonb;
  v_count integer;
  v_total numeric;
  v_shipped numeric;
  v_handed numeric;
  v_returned numeric;
  v_pinned numeric;
  v_cancel_pinned numeric;
  v_limit numeric;
  v_sum numeric;
BEGIN
  IF TG_TABLE_NAME = 'orders' THEN
    target_order := CASE WHEN TG_OP = 'DELETE' THEN OLD.id ELSE NEW.id END;
  ELSE
    target_order := CASE WHEN TG_OP = 'DELETE' THEN OLD.order_id ELSE NEW.order_id END;
  END IF;
  IF target_order IS NULL THEN RETURN NULL; END IF;
  SELECT * INTO ord FROM orders WHERE id = target_order FOR UPDATE;
  IF NOT FOUND THEN RETURN NULL; END IF;
  SELECT count(*), coalesce(sum(line_total),0) INTO v_count, v_total
    FROM order_items WHERE order_id = target_order;
  IF v_count = 0 OR v_total <> ord.total THEN
    RAISE EXCEPTION 'Order requires items and total equal to rounded line totals' USING ERRCODE = '23514';
  END IF;
  FOR ln IN SELECT * FROM order_items WHERE order_id = target_order LOOP
    SELECT coalesce(sum(si.quantity) FILTER (WHERE s.confirmed_at IS NOT NULL),0),
           coalesce(sum(si.quantity) FILTER (WHERE s.handed_over_at IS NOT NULL),0),
           coalesce(sum(si.quantity) FILTER (WHERE s.confirmed_at IS NULL AND s.status <> 'REJECTED'),0)
      INTO v_shipped,v_handed,v_pinned
      FROM shipment_items si JOIN shipments s ON s.id=si.shipment_id WHERE si.order_item_id=ln.id;
    SELECT coalesce(sum(ri.received_quantity),0) INTO v_returned
      FROM return_items ri JOIN return_requests rr ON rr.id=ri.return_request_id
      JOIN shipment_items si ON si.id=ri.shipment_item_id
      WHERE si.order_item_id=ln.id AND rr.moysklad_salesreturn_id IS NOT NULL
        AND rr.status IN ('STOCK_CONFIRMED','REFUNDING','COMPLETED','NEEDS_REVIEW');
    SELECT coalesce(sum((a.value->>'quantity')::numeric),0) INTO v_cancel_pinned
      FROM integration_operations op CROSS JOIN LATERAL jsonb_array_elements(op.payload->'items') a(value)
      WHERE op.order_id=target_order AND op.provider='LOCAL' AND op.kind='CANCEL_ORDER'
        AND op.state IN ('NEW','IN_PROGRESS','UNKNOWN','NEEDS_REVIEW')
        AND a.value->>'orderItemId'=ln.id::text;
    IF ln.shipped_quantity <> v_shipped OR ln.handed_over_quantity <> v_handed OR ln.returned_quantity <> v_returned THEN
      RAISE EXCEPTION 'Order item counters must match confirmed shipment/return facts' USING ERRCODE = '23514';
    END IF;
    IF ln.shipped_quantity+ln.cancelled_quantity+v_pinned+v_cancel_pinned > ln.quantity THEN
      RAISE EXCEPTION 'Concurrent shipment/cancellation exceeds remaining quantity' USING ERRCODE = '23514';
    END IF;
  END LOOP;
  IF EXISTS (
    SELECT 1 FROM shipment_items si JOIN shipments s ON s.id=si.shipment_id
    WHERE si.order_id=target_order AND (
      (SELECT coalesce(sum(ri.approved_quantity),0) FROM return_items ri
       JOIN return_requests rr ON rr.id=ri.return_request_id
       WHERE ri.shipment_item_id=si.id AND rr.status <> 'REJECTED') > si.quantity
      OR (s.handed_over_at IS NULL AND EXISTS
          (SELECT 1 FROM return_items ri JOIN return_requests rr ON rr.id=ri.return_request_id
           WHERE ri.shipment_item_id=si.id AND ri.approved_quantity>0 AND rr.status<>'REJECTED')))) THEN
    RAISE EXCEPTION 'Approved returns exceed handed-over shipment quantity' USING ERRCODE = '23514';
  END IF;
  IF EXISTS (SELECT 1 FROM payments WHERE order_id=target_order AND amount<>ord.total) THEN
    RAISE EXCEPTION 'Payment must match the full order total in RUB' USING ERRCODE = '23514';
  END IF;
  IF EXISTS (SELECT 1 FROM payments p JOIN integration_operations op ON op.id=p.operation_id
             WHERE p.order_id=target_order AND
             (op.order_id IS DISTINCT FROM target_order OR
              (p.confirmed_at IS NOT NULL AND op.state<>'CONFIRMED'))) THEN
    RAISE EXCEPTION 'Payment must reference its own confirmed capture operation' USING ERRCODE = '23514';
  END IF;
  IF EXISTS (SELECT 1 FROM payments p WHERE p.order_id=target_order AND
      (SELECT coalesce(sum(amount),0) FROM refunds r WHERE r.payment_id=p.id)>p.amount) THEN
    RAISE EXCEPTION 'Refunds and open refund obligations exceed payment' USING ERRCODE = '23514';
  END IF;
  FOR rf IN SELECT * FROM refunds WHERE order_id=target_order LOOP
    IF NOT EXISTS (SELECT 1 FROM payments WHERE id=rf.payment_id AND confirmed_at IS NOT NULL) THEN
      RAISE EXCEPTION 'Refund requires confirmed source payment' USING ERRCODE = '23514';
    END IF;
    IF rf.return_request_id IS NOT NULL AND NOT EXISTS
       (SELECT 1 FROM return_requests WHERE id=rf.return_request_id AND order_id=target_order
        AND moysklad_salesreturn_id IS NOT NULL
        AND status IN ('STOCK_CONFIRMED','REFUNDING','COMPLETED','NEEDS_REVIEW')) THEN
      RAISE EXCEPTION 'Refund return belongs to another order' USING ERRCODE = '23514';
    END IF;
    IF rf.cancellation_operation_id IS NOT NULL AND NOT EXISTS
       (SELECT 1 FROM integration_operations WHERE id=rf.cancellation_operation_id
        AND order_id=target_order AND provider='LOCAL' AND kind='CANCEL_ORDER') THEN
      RAISE EXCEPTION 'Refund cancellation basis is invalid' USING ERRCODE = '23514';
    END IF;
    v_sum:=0;
    FOR alloc IN SELECT value FROM jsonb_array_elements(rf.allocations) LOOP
      IF jsonb_typeof(alloc->'amount') IS DISTINCT FROM 'string'
         OR jsonb_typeof(alloc->'quantity') IS DISTINCT FROM 'string'
         OR (alloc->>'amount') !~ '^(0|[1-9][0-9]{0,16})\.[0-9]{2}$'
         OR (alloc->>'quantity') !~ '^(0|[1-9][0-9]{0,11})(\.[0-9]{1,6})?$'
         OR (alloc->>'amount')::numeric<=0 OR (alloc->>'quantity')::numeric<=0
         OR NOT EXISTS (SELECT 1 FROM order_items WHERE id=(alloc->>'orderItemId')::uuid AND order_id=target_order) THEN
        RAISE EXCEPTION 'Invalid refund allocation: decimal strings and own order item required' USING ERRCODE='23514';
      END IF;
      v_sum:=v_sum+(alloc->>'amount')::numeric;
    END LOOP;
    IF v_sum<>rf.amount THEN
      RAISE EXCEPTION 'Refund allocation total must equal refund amount' USING ERRCODE='23514';
    END IF;
    IF rf.return_request_id IS NOT NULL AND EXISTS (
      SELECT 1 FROM jsonb_array_elements(rf.allocations) a WHERE NOT EXISTS (
        SELECT 1 FROM return_items ri JOIN shipment_items si ON si.id=ri.shipment_item_id
        WHERE ri.return_request_id=rf.return_request_id AND si.order_item_id=(a->>'orderItemId')::uuid)) THEN
      RAISE EXCEPTION 'Refund allocation has no matching return item' USING ERRCODE='23514';
    END IF;
  END LOOP;
  FOR ln IN SELECT * FROM order_items WHERE order_id=target_order LOOP
    SELECT coalesce(sum((a->>'amount')::numeric),0) INTO v_sum FROM refunds r
      CROSS JOIN LATERAL jsonb_array_elements(r.allocations) a
      WHERE r.order_id=target_order AND a->>'orderItemId'=ln.id::text;
    IF v_sum>ln.line_total THEN
      RAISE EXCEPTION 'Refund allocations exceed original line value' USING ERRCODE='23514';
    END IF;
    SELECT coalesce(sum((a->>'quantity')::numeric),0) INTO v_sum FROM refunds r
      CROSS JOIN LATERAL jsonb_array_elements(r.allocations) a
      WHERE r.order_id=target_order AND r.cancellation_operation_id IS NOT NULL
        AND a->>'orderItemId'=ln.id::text;
    IF v_sum>ln.cancelled_quantity THEN
      RAISE EXCEPTION 'Refund quantity exceeds confirmed cancellation' USING ERRCODE='23514';
    END IF;
  END LOOP;
  IF EXISTS (
    SELECT 1 FROM (
      SELECT r.return_request_id, (a->>'orderItemId')::uuid AS order_item_id,
             sum((a->>'quantity')::numeric) AS allocated_quantity,
             sum((a->>'amount')::numeric) AS allocated_amount
      FROM refunds r CROSS JOIN LATERAL jsonb_array_elements(r.allocations) a
      WHERE r.order_id=target_order AND r.return_request_id IS NOT NULL
      GROUP BY r.return_request_id, (a->>'orderItemId')::uuid
    ) totals
    WHERE totals.allocated_quantity > (
      SELECT coalesce(sum(ri.received_quantity),0) FROM return_items ri
      JOIN shipment_items si ON si.id=ri.shipment_item_id
      WHERE ri.return_request_id=totals.return_request_id AND si.order_item_id=totals.order_item_id)
    OR totals.allocated_amount > (
      SELECT coalesce(sum(ri.compensation),0) FROM return_items ri
      JOIN shipment_items si ON si.id=ri.shipment_item_id
      WHERE ri.return_request_id=totals.return_request_id AND si.order_item_id=totals.order_item_id)) THEN
    RAISE EXCEPTION 'Refund allocations exceed received quantity or compensation of return' USING ERRCODE='23514';
  END IF;
  RETURN NULL;
END $$;

DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY['orders','order_items','payments','shipments','shipment_items',
    'return_requests','return_items','refunds','integration_operations'] LOOP
    EXECUTE format('CREATE CONSTRAINT TRIGGER integrity_%I AFTER INSERT OR UPDATE OR DELETE ON %I DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION check_order_integrity()',t,t);
  END LOOP;
END $$;

COMMIT;
