-- V1__Create_trade_tables.sql
-- Initial schema for Trade Management System

-- ==========================================
-- ACCOUNT TABLE
-- ==========================================
CREATE TABLE account (
    account_id BIGINT IDENTITY(1,1) PRIMARY KEY,
    account_code VARCHAR(50) NOT NULL,
    account_name VARCHAR(200) NOT NULL,
    account_type VARCHAR(50) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'USD',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME2 NOT NULL DEFAULT GETUTCDATE(),
    updated_at DATETIME2 NOT NULL DEFAULT GETUTCDATE(),

    CONSTRAINT UK_account_code UNIQUE (account_code),
    CONSTRAINT CK_account_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED'))
);

-- ==========================================
-- INSTRUMENT TABLE
-- ==========================================
CREATE TABLE instrument (
    instrument_id BIGINT IDENTITY(1,1) PRIMARY KEY,
    symbol VARCHAR(20) NOT NULL,
    isin VARCHAR(12),
    sedol VARCHAR(7),
    cusip VARCHAR(9),
    instrument_name VARCHAR(200),
    asset_class VARCHAR(50) NOT NULL,
    currency CHAR(3) NOT NULL,
    exchange VARCHAR(50),
    country CHAR(2),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME2 NOT NULL DEFAULT GETUTCDATE(),
    updated_at DATETIME2 NOT NULL DEFAULT GETUTCDATE(),

    CONSTRAINT UK_instrument_symbol UNIQUE (symbol),
    CONSTRAINT CK_instrument_asset_class CHECK (asset_class IN ('EQUITY', 'FIXED_INCOME', 'FX', 'DERIVATIVE', 'COMMODITY', 'OTHER'))
);

-- ==========================================
-- COUNTERPARTY TABLE
-- ==========================================
CREATE TABLE counterparty (
    counterparty_id BIGINT IDENTITY(1,1) PRIMARY KEY,
    counterparty_code VARCHAR(50) NOT NULL,
    legal_name VARCHAR(200) NOT NULL,
    short_name VARCHAR(100),
    lei VARCHAR(20),
    bic VARCHAR(11),
    country CHAR(2),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME2 NOT NULL DEFAULT GETUTCDATE(),
    updated_at DATETIME2 NOT NULL DEFAULT GETUTCDATE(),

    CONSTRAINT UK_counterparty_code UNIQUE (counterparty_code)
);

-- ==========================================
-- TRADE TABLE
-- ==========================================
CREATE TABLE trade (
    trade_id BIGINT IDENTITY(1,1) PRIMARY KEY,
    external_trade_id VARCHAR(50) NOT NULL,
    order_id VARCHAR(50) NOT NULL,
    account_id BIGINT,
    account_code VARCHAR(50) NOT NULL,
    instrument_id BIGINT,
    symbol VARCHAR(20) NOT NULL,
    counterparty_id BIGINT,
    counterparty_code VARCHAR(50) NOT NULL,
    trade_type VARCHAR(20) NOT NULL,
    side VARCHAR(10) NOT NULL,
    quantity DECIMAL(18,8) NOT NULL,
    price DECIMAL(18,8) NOT NULL,
    gross_amount DECIMAL(18,4) NOT NULL,
    net_amount DECIMAL(18,4),
    currency CHAR(3) NOT NULL,
    trade_date DATE NOT NULL,
    settlement_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'RECEIVED',
    version INT NOT NULL DEFAULT 1,
    created_at DATETIME2 NOT NULL DEFAULT GETUTCDATE(),
    updated_at DATETIME2 NOT NULL DEFAULT GETUTCDATE(),
    created_by VARCHAR(100) NOT NULL,
    updated_by VARCHAR(100),

    CONSTRAINT UK_trade_external_id UNIQUE (external_trade_id),
    CONSTRAINT FK_trade_account FOREIGN KEY (account_id) REFERENCES account(account_id),
    CONSTRAINT FK_trade_instrument FOREIGN KEY (instrument_id) REFERENCES instrument(instrument_id),
    CONSTRAINT FK_trade_counterparty FOREIGN KEY (counterparty_id) REFERENCES counterparty(counterparty_id),
    CONSTRAINT CK_trade_type CHECK (trade_type IN ('NEW', 'AMEND', 'CANCEL')),
    CONSTRAINT CK_trade_side CHECK (side IN ('BUY', 'SELL')),
    CONSTRAINT CK_trade_status CHECK (status IN ('RECEIVED', 'VALIDATED', 'ENRICHED', 'BOOKED', 'SETTLED', 'CANCELLED', 'REJECTED'))
);

-- Indexes for common query patterns
CREATE INDEX IX_trade_account_code ON trade(account_code);
CREATE INDEX IX_trade_symbol ON trade(symbol);
CREATE INDEX IX_trade_trade_date ON trade(trade_date);
CREATE INDEX IX_trade_settlement_date ON trade(settlement_date);
CREATE INDEX IX_trade_status ON trade(status);
CREATE INDEX IX_trade_created_at ON trade(created_at);

-- ==========================================
-- TRADE_FEE TABLE
-- ==========================================
CREATE TABLE trade_fee (
    fee_id BIGINT IDENTITY(1,1) PRIMARY KEY,
    trade_id BIGINT NOT NULL,
    fee_type VARCHAR(50) NOT NULL,
    amount DECIMAL(18,4) NOT NULL,
    currency CHAR(3) NOT NULL,
    calculated_at DATETIME2 NOT NULL DEFAULT GETUTCDATE(),

    CONSTRAINT FK_fee_trade FOREIGN KEY (trade_id) REFERENCES trade(trade_id)
);

CREATE INDEX IX_fee_trade_id ON trade_fee(trade_id);

-- ==========================================
-- TRADE_AUDIT TABLE
-- ==========================================
CREATE TABLE trade_audit (
    audit_id BIGINT IDENTITY(1,1) PRIMARY KEY,
    trade_id BIGINT NOT NULL,
    action VARCHAR(20) NOT NULL,
    old_values NVARCHAR(MAX),
    new_values NVARCHAR(MAX),
    changed_by VARCHAR(100) NOT NULL,
    changed_at DATETIME2 NOT NULL DEFAULT GETUTCDATE(),
    correlation_id VARCHAR(50),

    CONSTRAINT FK_audit_trade FOREIGN KEY (trade_id) REFERENCES trade(trade_id),
    CONSTRAINT CK_audit_action CHECK (action IN ('CREATE', 'UPDATE', 'DELETE', 'STATUS_CHANGE'))
);

CREATE INDEX IX_audit_trade_id ON trade_audit(trade_id);
CREATE INDEX IX_audit_changed_at ON trade_audit(changed_at);
CREATE INDEX IX_audit_correlation_id ON trade_audit(correlation_id);
