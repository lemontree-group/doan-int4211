const { Pool } = require('pg');

if (!process.env.DATABASE_URL) {
    throw new Error('Thiếu cấu hình DATABASE_URL trong file .env');
}

const isLocalDatabase =
    process.env.DATABASE_URL.includes('localhost') ||
    process.env.DATABASE_URL.includes('127.0.0.1');

const pool = new Pool({
    connectionString: process.env.DATABASE_URL,
    ssl: isLocalDatabase
        ? false
        : { rejectUnauthorized: false },
    max: 10,
    idleTimeoutMillis: 30000,
    connectionTimeoutMillis: 10000
});

pool.on('error', (err) => {
    console.error('Lỗi PostgreSQL:', err.message);
});

module.exports = {
    pool,
    query: (text, params) => pool.query(text, params)
};