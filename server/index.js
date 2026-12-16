const express = require('express');
const session = require('express-session');
const PgSession = require('connect-pg-simple')(session);
const bcrypt = require('bcryptjs');
const db = require('./db');

const app = express();
app.use(express.json());

if (!process.env.SESSION_SECRET) {
    throw new Error('SESSION_SECRET is missing');
}

// Remembers who is logged in (the login lives in a cookie + the database)
app.use(session({
    name: 'budgetpath_js.sid',
    store: new PgSession({
        pool: db,
        tableName: 'auth_sessions',
        createTableIfMissing: true
    }),
    secret: process.env.SESSION_SECRET,
    resave: false,
    saveUninitialized: false,
    cookie: { httpOnly: true, sameSite: 'lax', secure: false }
}));


// ---------- HELPERS ----------

// Send an error message back to the app
function fail(res, status, message) {
    return res.status(status).json({ error: message });
}

// Returns the cleaned-up email, or '' if it doesn't look like an email
function cleanEmail(value) {
    if (typeof value !== 'string') return '';
    const email = value.trim().toLowerCase();
    const looksValid = email.length <= 254 && /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
    return looksValid ? email : '';
}

// bcrypt only reads the first 72 bytes, so longer passwords are rejected
function passwordIsOk(password) {
    return typeof password === 'string' &&
        password.length > 0 &&
        password.length <= 100 &&
        Buffer.byteLength(password) <= 72;
}

// Log the user in: start a fresh session and remember their id
function logIn(req, res, user, status) {
    req.session.regenerate(function (error) {
        if (error) {
            console.error(error);
            return fail(res, 500, 'Could not start session.');
        }
        req.session.userId = user.id;
        res.status(status).json({ user: user });
    });
}

// Log the user out: delete the session and the cookie
function logOut(req, res) {
    req.session.destroy(function (error) {
        if (error) console.error(error);
        res.clearCookie('budgetpath_js.sid', { path: '/' });
        res.status(204).end();
    });
}

// Put this in front of any route that needs a logged-in user
function requireLogin(req, res, next) {
    if (!req.session.userId) {
        return fail(res, 401, 'Not signed in.');
    }
    next();
}


// ---------- ACCOUNT ----------

app.get('/api/health', async function (req, res) {
    try {
        await db.query('SELECT 1');
        res.json({ status: 'ok' });
    } catch (error) {
        console.error(error);
        fail(res, 503, 'Database unavailable');
    }
});

app.post('/api/auth/register', async function (req, res) {
    const { password, confirmPassword } = req.body || {};
    const email = cleanEmail((req.body || {}).email);

    if (typeof (req.body || {}).email !== 'string' ||
        typeof password !== 'string' ||
        typeof confirmPassword !== 'string') {
        return fail(res, 400, 'All fields are required.');
    }
    if (email === '') return fail(res, 400, 'Enter a valid email address.');
    if (!passwordIsOk(password)) return fail(res, 400, 'Invalid password.');
    if (password !== confirmPassword) return fail(res, 400, 'The passwords do not match.');

    // the part before the @ becomes the starting username
    const username = email.split('@')[0].slice(0, 100);

    try {
        const hash = await bcrypt.hash(password, 12);
        const result = await db.query(
            `INSERT INTO auth_users (email, username, password_hash)
             VALUES ($1, $2, $3)
             RETURNING id, username, email`,
            [email, username, hash]
        );
        logIn(req, res, result.rows[0], 201);
    } catch (error) {
        if (error.code === '23505') return fail(res, 409, 'That email is already registered.');
        console.error(error);
        fail(res, 500, 'Registration failed.');
    }
});

app.post('/api/auth/login', async function (req, res) {
    const { password } = req.body || {};
    const email = cleanEmail((req.body || {}).email);

    if (email === '' || !passwordIsOk(password)) {
        return fail(res, 401, 'Invalid email or password.');
    }

    try {
        const result = await db.query(
            'SELECT id, username, email, password_hash FROM auth_users WHERE LOWER(email) = $1',
            [email]
        );
        const user = result.rows[0];

        // same message for "no such user" and "wrong password" on purpose
        if (!user || !(await bcrypt.compare(password, user.password_hash))) {
            return fail(res, 401, 'Invalid email or password.');
        }

        logIn(req, res, { id: user.id, username: user.username, email: user.email }, 200);
    } catch (error) {
        console.error(error);
        fail(res, 500, 'Login failed.');
    }
});

// The app calls this on startup to see if the user is still logged in
app.get('/api/auth/me', requireLogin, async function (req, res) {
    try {
        const result = await db.query(
            'SELECT id, username, email FROM auth_users WHERE id = $1',
            [req.session.userId]
        );
        if (result.rows.length === 0) return fail(res, 401, 'Not signed in.');
        res.json({ user: result.rows[0] });
    } catch (error) {
        console.error(error);
        fail(res, 500, 'Could not check session.');
    }
});

app.put('/api/auth/username', requireLogin, async function (req, res) {
    const name = typeof req.body.username === 'string' ? req.body.username.trim() : '';
    if (name === '' || name.length > 100) return fail(res, 400, 'Invalid name.');

    try {
        const result = await db.query(
            `UPDATE auth_users SET username = $1 WHERE id = $2
             RETURNING id, username, email`,
            [name, req.session.userId]
        );
        if (result.rows.length === 0) return fail(res, 401, 'Not signed in.');
        res.json({ user: result.rows[0] });
    } catch (error) {
        console.error(error);
        fail(res, 500, 'Could not change name.');
    }
});

app.put('/api/auth/email', requireLogin, async function (req, res) {
    const { password } = req.body || {};
    const email = cleanEmail((req.body || {}).email);

    if (email === '') return fail(res, 400, 'Enter a valid email address.');
    if (!passwordIsOk(password)) return fail(res, 403, 'Incorrect password.');

    try {
        // make sure the password they typed is really theirs
        const current = await db.query(
            'SELECT password_hash FROM auth_users WHERE id = $1',
            [req.session.userId]
        );
        if (current.rows.length === 0) return fail(res, 401, 'Not signed in.');
        if (!(await bcrypt.compare(password, current.rows[0].password_hash))) {
            return fail(res, 403, 'Incorrect password.');
        }

        const result = await db.query(
            `UPDATE auth_users SET email = $1 WHERE id = $2
             RETURNING id, username, email`,
            [email, req.session.userId]
        );
        res.json({ user: result.rows[0] });
    } catch (error) {
        if (error.code === '23505') return fail(res, 409, 'That email is already registered.');
        console.error(error);
        fail(res, 500, 'Could not change email.');
    }
});

app.delete('/api/auth/account', requireLogin, async function (req, res) {
    try {
        await db.query('DELETE FROM auth_users WHERE id = $1', [req.session.userId]);
    } catch (error) {
        console.error(error);
        return fail(res, 500, 'Could not delete account.');
    }
    logOut(req, res);
});

app.post('/api/auth/logout', logOut);


// ---------- SETTINGS ----------

const APPEARANCE_OPTIONS = ['System', 'Light', 'Dark'];
const CURRENCY_OPTIONS = ['USD ($)', 'EUR (€)', 'GBP (£)', 'MXN ($)'];
const LENGTH_OPTIONS = ['Weekly', 'Biweekly', 'Monthly'];

function settingsFromRow(row) {
    return {
        appearance: row.theme,
        currency: row.currency,
        budgetLength: row.budget_length,
        budgetTotal: Number(row.default_budget)
    };
}

app.get('/api/settings', requireLogin, async function (req, res) {
    try {
        const result = await db.query(
            'SELECT theme, currency, default_budget, budget_length FROM user_settings WHERE user_id = $1 LIMIT 1',
            [req.session.userId]
        );

        // brand-new user with nothing saved yet: send the defaults
        if (result.rows.length === 0) {
            return res.json({
                settings: {
                    appearance: 'System',
                    currency: 'USD ($)',
                    budgetLength: 'Monthly',
                    budgetTotal: 0
                }
            });
        }
        res.json({ settings: settingsFromRow(result.rows[0]) });
    } catch (error) {
        console.error(error);
        fail(res, 500, 'Could not load settings.');
    }
});

app.put('/api/settings', requireLogin, async function (req, res) {
    const { appearance, currency, budgetLength } = req.body || {};
    const total = Number((req.body || {}).budgetTotal);

    if (!APPEARANCE_OPTIONS.includes(appearance) ||
        !CURRENCY_OPTIONS.includes(currency) ||
        !LENGTH_OPTIONS.includes(budgetLength) ||
        !Number.isFinite(total) || total < 0 || total > 1000000000) {
        return fail(res, 400, 'Invalid settings.');
    }

    try {
        // try to update the saved row
        let result = await db.query(
            `UPDATE user_settings
             SET theme = $1, currency = $2, default_budget = $3, budget_length = $4,
                 updated_at = CURRENT_TIMESTAMP
             WHERE user_id = $5
             RETURNING theme, currency, default_budget, budget_length`,
            [appearance, currency, total, budgetLength, req.session.userId]
        );

        // if there wasn't one yet, create it
        if (result.rows.length === 0) {
            result = await db.query(
                `INSERT INTO user_settings (user_id, theme, currency, default_budget, budget_length)
                 VALUES ($1, $2, $3, $4, $5)
                 RETURNING theme, currency, default_budget, budget_length`,
                [req.session.userId, appearance, currency, total, budgetLength]
            );
        }
        res.json({ settings: settingsFromRow(result.rows[0]) });
    } catch (error) {
        console.error(error);
        fail(res, 500, 'Could not save settings.');
    }
});


// ---------- TRANSACTIONS ----------
const TRANSACTION_COLUMNS = `
    id,
    amount::float8 AS amount,
    INITCAP(transaction_type) AS "transactionType",
    category,
    description,
    TO_CHAR(COALESCE(transaction_date, CURRENT_TIMESTAMP), 'Mon DD, YYYY') AS date
`;

app.get('/api/transactions', requireLogin, async function (req, res) {
    try {
        const result = await db.query(
            `SELECT ${TRANSACTION_COLUMNS}
             FROM transactions
             WHERE user_id = $1
             ORDER BY transaction_date DESC NULLS LAST, id DESC`,
            [req.session.userId]
        );
        res.json({ transactions: result.rows });
    } catch (error) {
        console.error(error);
        fail(res, 500, 'Could not load transactions.');
    }
});

app.post('/api/transactions', requireLogin, async function (req, res) {
    const { category, description } = req.body || {};
    const amount = Number((req.body || {}).amount);
    const type = String((req.body || {}).transactionType || '').toLowerCase();

    if (!Number.isFinite(amount) || amount <= 0 || amount > 1000000000) {
        return fail(res, 400, 'Enter a valid amount.');
    }
    if (type !== 'expense' && type !== 'income') {
        return fail(res, 400, 'Invalid transaction type.');
    }
    if (typeof description !== 'string' || description.trim() === '' || description.length > 500) {
        return fail(res, 400, 'Enter a transaction name.');
    }
    if (category != null && (typeof category !== 'string' || category.length > 100)) {
        return fail(res, 400, 'Invalid category.');
    }

    try {
        const result = await db.query(
            `INSERT INTO transactions (user_id, amount, transaction_type, category, description)
             VALUES ($1, $2, $3, $4, $5)
             RETURNING ${TRANSACTION_COLUMNS}`,
            [req.session.userId, amount, type, category || null, description.trim()]
        );
        res.status(201).json({ transaction: result.rows[0] });
    } catch (error) {
        console.error(error);
        fail(res, 500, 'Could not save transaction.');
    }
});


// ---------- START ----------

app.listen(3002, '127.0.0.1', function () {
    console.log('API running at http://127.0.0.1:3002');
});