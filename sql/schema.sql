-- UniShare MySQL Database Schema
CREATE DATABASE IF NOT EXISTS unishare_db;
USE unishare_db;

CREATE TABLE IF NOT EXISTS users (
    username VARCHAR(60) PRIMARY KEY,
    password_hash VARCHAR(64) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL
);

CREATE TABLE IF NOT EXISTS items (
    id INT PRIMARY KEY,
    item_class VARCHAR(40) NOT NULL,
    title VARCHAR(150) NOT NULL,
    category VARCHAR(30) NOT NULL,
    owner_username VARCHAR(60) NOT NULL,
    status VARCHAR(20) NOT NULL,
    listed_date DATE NOT NULL,
    daily_rate DOUBLE NOT NULL DEFAULT 0,
    security_deposit DOUBLE NOT NULL DEFAULT 0,
    pickup_location VARCHAR(150),
    extra_info VARCHAR(150)
);

CREATE TABLE IF NOT EXISTS borrow_requests (
    request_id INT PRIMARY KEY,
    item_id INT NOT NULL,
    item_title VARCHAR(150) NOT NULL,
    borrower_name VARCHAR(100) NOT NULL,
    borrow_days INT NOT NULL,
    request_date DATE NOT NULL,
    due_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    late_fee DOUBLE NOT NULL DEFAULT 0,
    CONSTRAINT fk_borrow_item FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS transactions (
    tx_id INT PRIMARY KEY,
    tx_type VARCHAR(20) NOT NULL,
    request_id INT NOT NULL,
    daily_rate DOUBLE NOT NULL DEFAULT 0,
    days INT NOT NULL DEFAULT 0,
    total_cost DOUBLE NOT NULL DEFAULT 0,
    pickup_location VARCHAR(150),
    tx_date DATE NOT NULL,
    CONSTRAINT fk_tx_request FOREIGN KEY (request_id) REFERENCES borrow_requests(request_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS reviews (
    review_id INT AUTO_INCREMENT PRIMARY KEY,
    item_id INT NOT NULL,
    rating INT NOT NULL,
    comment VARCHAR(300) NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS issue_reports (
    report_id INT PRIMARY KEY,
    item_id INT NOT NULL,
    issue_type VARCHAR(30) NOT NULL,
    description VARCHAR(300) NOT NULL,
    reported_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS user_feedback (
    feedback_id INT PRIMARY KEY,
    feedback_text VARCHAR(300) NOT NULL,
    submitted_at TIMESTAMP NOT NULL
);
