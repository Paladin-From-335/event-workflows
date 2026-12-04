CREATE USER inventory_user WITH PASSWORD 'inventory';
CREATE USER order_user WITH PASSWORD 'orders';
CREATE USER payment_user WITH PASSWORD 'payment';

CREATE DATABASE inventory_db OWNER inventory_user;
CREATE DATABASE order_db OWNER order_user;
CREATE DATABASE payment_db OWNER payment_user;

REVOKE CONNECT ON DATABASE inventory_db FROM PUBLIC;
REVOKE CONNECT ON DATABASE order_db FROM PUBLIC;
REVOKE CONNECT ON DATABASE payment_db FROM PUBLIC;