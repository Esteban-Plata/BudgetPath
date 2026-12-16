
const express = require('express');
const pool = require('./db');

const router = express.Router();

// Available settings
const APPEARANCE = ['System', 'Light', 'Dark'];
const CURRENCY = ['USD ($)', 'EUR (€)', 'GBP (£)', 'MXN ($)'];

function getUserId(req) {
    return req.session && req.session.userId;
}

function requireLogin(req, res, next) {
    if (!getUserId(req)) {
        return res.status(401).json({ error: 'Not signed in.' });
    }

    next();
}

// Convert database settings into the format Android expects
function formatSettings(row) {
    return {
        appearance: row.theme,
        currency: row.currency,
        budgetLength: 'Monthly',
        budgetTotal: Number(row.default_budget)
    };
}

// GET SETTINGS
router.get('/', requireLogin, async function (req, res) {
    try {
        const result = await pool.query(
            `SELECT theme, currency, default_budget
             FROM user_settings
             WHERE user_id = $1`,
            [getUserId(req)]
        );

        // Return default settings if none exist yet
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

        res.json({
            settings: formatSettings(result.rows[0])
        });

    } catch (err) {
        console.log('Error loading settings:', err);
        res.status(500).json({ error: 'Could not load settings.' });
    }
});

// UPDATE SETTINGS
router.put('/', requireLogin, async function (req, res) {
    const userId = getUserId(req);
    const body = req.body || {};

    const appearance = body.appearance;
    const currency = body.currency;
    const budgetTotal = body.budgetTotal;

    if (appearance !== undefined && !APPEARANCE.includes(appearance)) {
        return res.status(400).json({ error: 'Invalid appearance.' });
    }

    if (currency !== undefined && !CURRENCY.includes(currency)) {
        return res.status(400).json({ error: 'Invalid currency.' });
    }

    if (budgetTotal !== undefined &&
        (typeof budgetTotal !== 'number' ||
         !Number.isFinite(budgetTotal) ||
         budgetTotal < 0 ||
         budgetTotal > 1000000000)) {

        return res.status(400).json({ error: 'Invalid budget amount.' });
    }

    try {
        // Check whether this user already has settings
        const existing = await pool.query(
            `SELECT user_id
             FROM user_settings
             WHERE user_id = $1`,
            [userId]
        );

        let result;

        if (existing.rows.length === 0) {
            // Create the user's settings
            result = await pool.query(
                `INSERT INTO user_settings
                    (user_id, theme, currency, default_budget)
                 VALUES ($1, $2, $3, $4)
                 RETURNING theme, currency, default_budget`,
                [
                    userId,
                    appearance ?? 'System',
                    currency ?? 'USD ($)',
                    budgetTotal ?? 0
                ]
            );
        } else {
            // Update the user's existing settings
            result = await pool.query(
                `UPDATE user_settings
                 SET
                    theme = COALESCE($2, theme),
                    currency = COALESCE($3, currency),
                    default_budget = COALESCE($4, default_budget),
                    updated_at = CURRENT_TIMESTAMP
                 WHERE user_id = $1
                 RETURNING theme, currency, default_budget`,
                [
                    userId,
                    appearance ?? null,
                    currency ?? null,
                    budgetTotal ?? null
                ]
            );
        }

        res.json({
            settings: formatSettings(result.rows[0])
        });

    } catch (err) {
        console.log('Error saving settings:', err);
        res.status(500).json({ error: 'Could not save settings.' });
    }
});

module.exports = router;
