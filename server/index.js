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

// Sessions saved in the database so you stay logged in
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

// Cleans up an email. Returns '' if it is not a real looking email.
function cleanEmail(value) {
    if (typeof value !== 'string') {
        return '';
    }

    const email = value.trim().toLowerCase();

    if (email.length > 254) {
        return '';
    }
    if (!email.includes('@') || email.includes(' ')) {
        return '';
    }
    // needs something before the @ and a dot after it
    const parts = email.split('@');
    if (parts.length !== 2 || parts[0] === '' || !parts[1].includes('.')) {
        return '';
    }

    return email;
}

// Checks that a password is a string that is not empty and not too long
function passwordIsOk(password) {
    if (typeof password !== 'string') {
        return false;
    }
    if (password.length === 0 || password.length > 100) {
        return false;
    }
    if (bcrypt.truncates(password)) {
        return false;
    }
    return true;
}

// Logs the user in by saving their id in the session, then sends the answer
function startSession(req, res, user, statusCode) {
    req.session.regenerate(function (error) {
        if (error) {
            console.error(error);
            return res.status(500).json({ error: 'Could not start session.' });
        }

        req.session.userId = user.id;

        req.session.save(function (error2) {
            if (error2) {
                console.error(error2);
                return res.status(500).json({ error: 'Could not start session.' });
            }
            return res.status(statusCode).json({ user: user });
        });
    });
}

// Put this before a route to make sure the user is logged in
function requireLogin(req, res, next) {
    if (!req.session.userId) {
        return res.status(401).json({ error: 'Not signed in.' });
    }
    next();
}


// Routes

// Checks that the server and database are running
app.get('/api/health', async function (req, res) {
    try {
        await db.query('SELECT 1');
        res.json({ status: 'ok' });
    } catch (error) {
        console.error(error);
        res.status(503).json({ error: 'Database unavailable' });
    }
});

// Register a new account
app.post('/api/auth/register', async function (req, res) {
    const body = req.body || {};
    const password = body.password;
    const confirmPassword = body.confirmPassword;
    const email = cleanEmail(body.email);

    if (typeof body.email !== 'string' ||
        typeof password !== 'string' ||
        typeof confirmPassword !== 'string') {
        return res.status(400).json({ error: 'All fields are required.' });
    }

    if (email === '') {
        return res.status(400).json({ error: 'Enter a valid email address.' });
    }

    if (!passwordIsOk(password)) {
        return res.status(400).json({ error: 'Invalid password.' });
    }

    if (password !== confirmPassword) {
        return res.status(400).json({ error: 'The passwords do not match.' });
    }

    // The name starts as the part before the @. The user can change it later.
    const displayName = email.split('@')[0].slice(0, 100);

    try {
        const passwordHash = await bcrypt.hash(password, 12);

        const result = await db.query(
            'INSERT INTO auth_users (email, username, password_hash) VALUES ($1, $2, $3) RETURNING id, username, email',
            [email, displayName, passwordHash]
        );

        startSession(req, res, result.rows[0], 201);
    } catch (error) {
        // 23505 means the email already exists in the database
        if (error.code === '23505') {
            return res.status(409).json({ error: 'That email is already registered.' });
        }
        console.error(error);
        return res.status(500).json({ error: 'Registration failed.' });
    }
});

// Log in
app.post('/api/auth/login', async function (req, res) {
    const body = req.body || {};
    const password = body.password;
    const email = cleanEmail(body.email);

    if (email === '' || !passwordIsOk(password)) {
        return res.status(401).json({ error: 'Invalid email or password.' });
    }

    try {
        const result = await db.query(
            'SELECT id, username, email, password_hash FROM auth_users WHERE LOWER(email) = $1',
            [email]
        );
        const user = result.rows[0];

        // Same message for "no such email" and "wrong password" on purpose
        if (!user) {
            return res.status(401).json({ error: 'Invalid email or password.' });
        }

        const passwordMatches = await bcrypt.compare(password, user.password_hash);
        if (!passwordMatches) {
            return res.status(401).json({ error: 'Invalid email or password.' });
        }

        // Only send back what the app needs (never the password hash)
        const safeUser = { id: user.id, username: user.username, email: user.email };
        startSession(req, res, safeUser, 200);
    } catch (error) {
        console.error(error);
        return res.status(500).json({ error: 'Login failed.' });
    }
});

//
app.get('/api/auth/me', requireLogin, async function (req, res) {
    try {
        const result = await db.query(
            'SELECT id, username, email FROM auth_users WHERE id = $1',
            [req.session.userId]
        );

        if (result.rows.length === 0) {
            return res.status(401).json({ error: 'Not signed in.' });
        }

        return res.json({ user: result.rows[0] });
    } catch (error) {
        console.error(error);
        return res.status(500).json({ error: 'Could not check session.' });
    }
});

// Change the display name
app.put('/api/auth/username', requireLogin, async function (req, res) {
    const body = req.body || {};
    let name = '';
    if (typeof body.username === 'string') {
        name = body.username.trim();
    }

    if (name === '' || name.length > 100) {
        return res.status(400).json({ error: 'Invalid name.' });
    }

    try {
        const result = await db.query(
            'UPDATE auth_users SET username = $1 WHERE id = $2 RETURNING id, username, email',
            [name, req.session.userId]
        );

        if (result.rows.length === 0) {
            return res.status(401).json({ error: 'Not signed in.' });
        }

        return res.json({ user: result.rows[0] });
    } catch (error) {
        console.error(error);
        return res.status(500).json({ error: 'Could not change name.' });
    }
});

// Change the login email
app.put('/api/auth/email', requireLogin, async function (req, res) {
    const body = req.body || {};
    const password = body.password;
    const email = cleanEmail(body.email);

    if (email === '') {
        return res.status(400).json({ error: 'Enter a valid email address.' });
    }

    if (!passwordIsOk(password)) {
        return res.status(403).json({ error: 'Incorrect password.' });
    }

    try {
        const current = await db.query(
            'SELECT password_hash FROM auth_users WHERE id = $1',
            [req.session.userId]
        );

        if (current.rows.length === 0) {
            return res.status(401).json({ error: 'Not signed in.' });
        }

        const passwordMatches = await bcrypt.compare(password, current.rows[0].password_hash);
        if (!passwordMatches) {
            return res.status(403).json({ error: 'Incorrect password.' });
        }

        const result = await db.query(
            'UPDATE auth_users SET email = $1 WHERE id = $2 RETURNING id, username, email',
            [email, req.session.userId]
        );

        return res.json({ user: result.rows[0] });
    } catch (error) {
        if (error.code === '23505') {
            return res.status(409).json({ error: 'That email is already registered.' });
        }
        console.error(error);
        return res.status(500).json({ error: 'Could not change email.' });
    }
});

// Delete the account
app.delete('/api/auth/account', requireLogin, async function (req, res) {
    try {
        await db.query('DELETE FROM auth_users WHERE id = $1', [req.session.userId]);
    } catch (error) {
        console.error(error);
        return res.status(500).json({ error: 'Could not delete account.' });
    }

    req.session.destroy(function (error) {
        if (error) {
            console.error(error);
        }
        res.clearCookie('budgetpath_js.sid', { path: '/' });
        return res.status(204).end();
    });
});

// Settings Management

const APPEARANCE_OPTIONS = ['System', 'Light', 'Dark'];
const CURRENCY_OPTIONS = ['USD ($)', 'EUR (€)', 'GBP (£)', 'MXN ($)'];
const LENGTH_OPTIONS = ['Weekly', 'Biweekly', 'Monthly'];

// Turns a database row into the JSON the app expects
function settingsFromRow(row) {
    return {
        appearance: row.appearance,
        currency: row.currency,
        budgetLength: row.budget_length,
        budgetTotal: Number(row.budget_total)
    };
}

// Get the logged-in user's settings
app.get('/api/settings', requireLogin, async function (req, res) {
    try {
        const result = await db.query(
            'SELECT appearance, currency, budget_length, budget_total FROM user_settings WHERE user_id = $1',
            [req.session.userId]
        );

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

        return res.json({ settings: settingsFromRow(result.rows[0]) });
    } catch (error) {
        console.error(error);
        return res.status(500).json({ error: 'Could not load settings.' });
    }
});

// Save the logged-in user's settings
app.put('/api/settings', requireLogin, async function (req, res) {
    const body = req.body || {};
    const total = Number(body.budgetTotal);

    if (!APPEARANCE_OPTIONS.includes(body.appearance) ||
        !CURRENCY_OPTIONS.includes(body.currency) ||
        !LENGTH_OPTIONS.includes(body.budgetLength) ||
        !Number.isFinite(total) || total < 0 || total > 1000000000) {
        return res.status(400).json({ error: 'Invalid settings.' });
    }

    try {
        // INSERT the row if it's new, otherwise UPDATE the existing one
        const result = await db.query(
            `INSERT INTO user_settings (user_id, appearance, currency, budget_length, budget_total)
             VALUES ($1, $2, $3, $4, $5)
             ON CONFLICT (user_id) DO UPDATE SET
                 appearance = EXCLUDED.appearance,
                 currency = EXCLUDED.currency,
                 budget_length = EXCLUDED.budget_length,
                 budget_total = EXCLUDED.budget_total
             RETURNING appearance, currency, budget_length, budget_total`,
            [req.session.userId, body.appearance, body.currency, body.budgetLength, total]
        );

        return res.json({ settings: settingsFromRow(result.rows[0]) });
    } catch (error) {
        console.error(error);
        return res.status(500).json({ error: 'Could not save settings.' });
    }
});

// Log out
app.post('/api/auth/logout', function (req, res) {
    req.session.destroy(function (error) {
        if (error) {
            console.error(error);
            return res.status(500).json({ error: 'Logout failed.' });
        }

        res.clearCookie('budgetpath_js.sid', { path: '/' });
        return res.status(204).end();
    });
});

// Start the server (127.0.0.1 means only this computer can reach it directly;
// the Android emulator reaches it through 10.0.2.2)
app.listen(3002, '127.0.0.1', function () {
    console.log('API running at http://127.0.0.1:3002');
});
